package com.confluence.service;

import com.confluence.dto.PageDto;
import com.confluence.entity.*;
import com.confluence.exception.ForbiddenException;
import com.confluence.exception.NotFoundException;
import com.confluence.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import java.util.Map;


import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class PageService {

    @Autowired
    private PageRepository pageRepository;

    @Autowired
    private SpaceRepository spaceRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PageVersionRepository pageVersionRepository;

    @Autowired
    private PageAccessRepository pageAccessRepository;

    @Autowired
    private PageAccessService pageAccessService;

    @Autowired
    private SimpMessagingTemplate messagingTemplate;


    /* =====================================================
        CREATE PAGE
       ===================================================== */
    public PageDto createPage(PageDto pageDto, Long userId) {

        Space space = spaceRepository.findById(pageDto.getSpaceId())
                .orElseThrow(() -> new NotFoundException("Space not found"));

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));

        Page parent = null;
        if (pageDto.getParentId() != null) {
            parent = pageRepository.findById(pageDto.getParentId())
                    .orElseThrow(() -> new NotFoundException("Parent page not found"));
        }

        Page page = Page.builder()
                .title(pageDto.getTitle())
                .content(pageDto.getContent() != null ? pageDto.getContent() : "{}")
                .space(space)
                .parent(parent)
                .owner(user)
                .createdBy(user)
                .updatedBy(user)
                .build();

        page = pageRepository.save(page);
        createVersion(page, user);

        return mapToDto(page, userId);
    }

    /* =====================================================
        UPDATE PAGE
       ===================================================== */
    public PageDto updatePage(Long id, PageDto pageDto, Long userId) {

        Page page = pageRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Page not found"));

        if (!pageAccessService.canEdit(page, userId)) {
            throw new ForbiddenException("You do not have permission to edit this page");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));

        createVersion(page, user);

        page.setTitle(pageDto.getTitle());
        page.setContent(pageDto.getContent());
        page.setUpdatedBy(user);
        page.setLastEditedBy(user);
        page.setLastEditedAt(LocalDateTime.now());

        page = pageRepository.save(page);

        return mapToDto(page, userId);
    }

    /* =====================================================
        GET PAGE BY ID (SECURE)
       ===================================================== */
    public PageDto getPageById(Long id, Long userId) {

        Page page = pageRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Page not found"));

        if (!pageAccessService.canView(page, userId)) {
            throw new ForbiddenException("You do not have access to this page");
        }

        return mapToDto(page, userId);
    }

    /* =====================================================
        GET PAGES BY SPACE
       ===================================================== */
    public List<PageDto> getPagesBySpace(Long spaceId, Long userId) {

        return pageRepository
                .findAccessibleBySpaceIdAndUserId(spaceId, userId)
                .stream()
                .map(p -> mapToDto(p, userId))
                .collect(Collectors.toList());
    }

    public List<PageDto> getRootPagesBySpace(Long spaceId, Long userId) {

        return pageRepository
                .findAccessibleRootBySpaceIdAndUserId(spaceId, userId)
                .stream()
                .map(p -> mapToDto(p, userId))
                .collect(Collectors.toList());
    }

    public List<PageDto> getChildPages(Long parentId, Long userId) {

        return pageRepository.findByParentId(parentId)
                .stream()
                .filter(p -> pageAccessService.canView(p, userId))
                .map(p -> mapToDto(p, userId))
                .collect(Collectors.toList());
    }
    @Transactional
    public void revokeAccess(Long pageId, Long targetUserId, Long currentUserId) {

        Page page = pageRepository.findById(pageId)
                .orElseThrow(() -> new NotFoundException("Page not found"));

        if (!page.getOwner().getId().equals(currentUserId)) {
            throw new ForbiddenException("Only owner can revoke access");
        }

        if (page.getOwner().getId().equals(targetUserId)) {
            throw new ForbiddenException("Cannot revoke owner access");
        }

        PageAccess access = pageAccessRepository
                .findByPageIdAndUserId(pageId, targetUserId)
                .stream()
                .findFirst()
                .orElseThrow(() -> new NotFoundException("Access not found"));

        pageAccessRepository.delete(access);
        // ===== REALTIME EVENT =====
        messagingTemplate.convertAndSend(
                "/topic/page/" + pageId,
                Map.of(
                        "type", "ACCESS_REVOKED",
                        "pageId", pageId
                )
        );

    }

    @Transactional
    public void downgradeAccess(Long pageId, Long targetUserId, Long currentUserId) {

        Page page = pageRepository.findById(pageId)
                .orElseThrow(() -> new NotFoundException("Page not found"));

        if (!page.getOwner().getId().equals(currentUserId)) {
            throw new ForbiddenException("Only owner can modify access");
        }

        if (page.getOwner().getId().equals(targetUserId)) {
            throw new ForbiddenException("Cannot modify owner access");
        }

        PageAccess access = pageAccessRepository
                .findByPageIdAndUserId(pageId, targetUserId)
                .stream()
                .findFirst()
                .orElseThrow(() -> new NotFoundException("Access not found"));

        if (access.getPermission() == PageAccess.AccessPermission.VIEW) {
            throw new ForbiddenException("User already has VIEW permission");
        }

        access.setPermission(PageAccess.AccessPermission.VIEW);
        pageAccessRepository.save(access);
        // ===== REALTIME EVENT =====
        messagingTemplate.convertAndSend(
                "/topic/page/" + pageId,
                Map.of(
                        "type", "ACCESS_UPDATED",
                        "pageId", pageId
                )
        );

    }





    /* =====================================================
        DELETE PAGE (OWNER ONLY)
       ===================================================== */
    public void deletePage(Long id, Long userId) {

        Page page = pageRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Page not found"));

        if (!pageAccessService.isOwner(page, userId)) {
            throw new ForbiddenException("Only the page owner can delete this page");
        }

        pageAccessRepository.deleteByPageId(id);
        pageRepository.delete(page);
    }

    /* =====================================================
        SEARCH
       ===================================================== */
    public List<PageDto> searchPages(Long userId, String q) {

        if (q == null || q.trim().isEmpty()) {
            return List.of();
        }

        return pageRepository
                .searchAccessibleByUserIdAndTitle(userId, q.trim())
                .stream()
                .map(p -> mapToDto(p, userId))
                .collect(Collectors.toList());
    }

    /* =====================================================
       VERSIONING
       ===================================================== */
    private void createVersion(Page page, User user) {

        Integer nextVersion = pageVersionRepository
                .findFirstByPageIdOrderByVersionNumberDesc(page.getId())
                .map(v -> v.getVersionNumber() + 1)
                .orElse(1);

        PageVersion version = PageVersion.builder()
                .page(page)
                .versionNumber(nextVersion)
                .content(page.getContent())
                .title(page.getTitle())
                .createdBy(user)
                .build();

        pageVersionRepository.save(version);
    }

    /* =====================================================
       DTO MAPPING
       ===================================================== */
    private PageDto mapToDto(Page page, Long userId) {

        String ownerName = page.getOwner().getFullName() != null
                ? page.getOwner().getFullName()
                : page.getOwner().getUsername();

        String createdByName = page.getCreatedBy().getFullName() != null
                ? page.getCreatedBy().getFullName()
                : page.getCreatedBy().getUsername();

        String updatedByName = page.getUpdatedBy().getFullName() != null
                ? page.getUpdatedBy().getFullName()
                : page.getUpdatedBy().getUsername();

        String lastEditedByName = page.getLastEditedBy() != null
                ? (page.getLastEditedBy().getFullName() != null
                ? page.getLastEditedBy().getFullName()
                : page.getLastEditedBy().getUsername())
                : updatedByName;

        PageDto.PageDtoBuilder builder = PageDto.builder()
                .id(page.getId())
                .title(page.getTitle())
                .content(page.getContent())
                .spaceId(page.getSpace().getId())
                .spaceName(page.getSpace().getName())
                .ownerId(page.getOwner().getId())
                .ownerName(ownerName)
                .createdById(page.getCreatedBy().getId())
                .createdByName(createdByName)
                .updatedById(page.getUpdatedBy().getId())
                .updatedByName(updatedByName)
                .lastEditedById(page.getLastEditedBy() != null
                        ? page.getLastEditedBy().getId()
                        : page.getUpdatedBy().getId())
                .lastEditedByName(lastEditedByName)
                .lastEditedAt(page.getLastEditedAt() != null
                        ? page.getLastEditedAt()
                        : page.getUpdatedAt())
                .createdAt(page.getCreatedAt())
                .updatedAt(page.getUpdatedAt())
                .isOwner(pageAccessService.isOwner(page, userId))
                .canEdit(pageAccessService.canEdit(page, userId))
                .canView(pageAccessService.canView(page, userId));


        if (page.getParent() != null) {
            builder.parentId(page.getParent().getId())
                    .parentTitle(page.getParent().getTitle());
        }

        return builder.build();
    }
}
