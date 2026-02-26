package com.confluence.service;

import com.confluence.dto.PageDto;
import com.confluence.dto.PageVersionDto;
import com.confluence.entity.Page;
import com.confluence.entity.PageVersion;
import com.confluence.exception.ForbiddenException;
import com.confluence.exception.NotFoundException;
import com.confluence.repository.PageRepository;
import com.confluence.repository.PageVersionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class PageVersionService {

    @Autowired
    private PageVersionRepository versionRepository;

    @Autowired
    private PageRepository pageRepository;

    @Autowired
    private PageService pageService;

    @Autowired
    private PageAccessService pageAccessService;

    public List<PageVersionDto> getVersionsByPage(Long pageId, Long userId) {

        Page page = pageRepository.findById(pageId)
                .orElseThrow(() -> new NotFoundException("Page not found"));

        if (!pageAccessService.canView(page, userId)) {
            throw new ForbiddenException("You do not have access to this page");
        }

        return versionRepository.findByPageIdOrderByVersionNumberDesc(pageId).stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }


public PageVersionDto getVersion(Long pageId, Integer versionNumber, Long userId) {

    Page page = pageRepository.findById(pageId)
            .orElseThrow(() -> new NotFoundException("Page not found"));

    if (!pageAccessService.canView(page, userId)) {
        throw new ForbiddenException("You do not have access to this page");
    }

    PageVersion version = versionRepository
            .findByPageIdAndVersionNumber(pageId, versionNumber)
            .orElseThrow(() -> new NotFoundException("Version not found"));

    return mapToDto(version);
}


    public PageDto restoreVersion(Long pageId, Integer versionNumber, Long userId) {
        PageVersion version = versionRepository.findByPageIdAndVersionNumber(pageId, versionNumber)
                .orElseThrow(() -> new NotFoundException("Version not found"));
        
        Page page = pageRepository.findById(pageId)
                .orElseThrow(() -> new com.confluence.exception.NotFoundException("Page not found"));

        pageService.updatePage(pageId, PageDto.builder()
                .title(version.getTitle())
                .content(version.getContent())
                .build(), userId);

        return pageService.getPageById(pageId, userId);
    }
    
    private PageVersionDto mapToDto(PageVersion version) {
        return PageVersionDto.builder()
                .id(version.getId())
                .pageId(version.getPage().getId())
                .versionNumber(version.getVersionNumber())
                .content(version.getContent())
                .title(version.getTitle())
                .createdById(version.getCreatedBy().getId())
                .createdByName(version.getCreatedBy().getFullName() != null ? 
                        version.getCreatedBy().getFullName() : version.getCreatedBy().getUsername())
                .createdAt(version.getCreatedAt())
                .build();
    }
}
