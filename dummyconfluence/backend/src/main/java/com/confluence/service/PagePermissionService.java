package com.confluence.service;

import com.confluence.entity.Page;
import com.confluence.entity.PagePermission;
import com.confluence.entity.User;
import com.confluence.repository.PagePermissionRepository;
import com.confluence.repository.PageRepository;
import com.confluence.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class PagePermissionService {
    
    @Autowired
    private PagePermissionRepository permissionRepository;
    
    @Autowired
    private PageRepository pageRepository;
    
    @Autowired
    private UserRepository userRepository;
    
    public void grantPermission(Long pageId, Long userId, PagePermission.PermissionType permissionType, Long grantedBy) {
        Page page = pageRepository.findById(pageId)
                .orElseThrow(() -> new RuntimeException("Page not found"));
        
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        User granter = userRepository.findById(grantedBy)
                .orElseThrow(() -> new RuntimeException("Grantor not found"));
        
        // Check if permission already exists
        if (permissionRepository.existsByPageIdAndUserIdAndPermissionType(pageId, userId, permissionType)) {
            return; // Already granted
        }
        
        PagePermission permission = PagePermission.builder()
                .page(page)
                .user(user)
                .permissionType(permissionType)
                .grantedBy(granter)
                .build();
        
        permissionRepository.save(permission);
    }
    
    public boolean hasPermission(Long pageId, Long userId, PagePermission.PermissionType permissionType) {
        Page page = pageRepository.findById(pageId)
                .orElseThrow(() -> new RuntimeException("Page not found"));
        
        // Space owner has all permissions
        if (page.getSpace().getOwner().getId().equals(userId)) {
            return true;
        }
        
        // Page creator has WRITE permission
        if (page.getCreatedBy().getId().equals(userId) && 
            (permissionType == PagePermission.PermissionType.WRITE || 
             permissionType == PagePermission.PermissionType.READ ||
             permissionType == PagePermission.PermissionType.COMMENT)) {
            return true;
        }
        
        // Check explicit permissions
        List<PagePermission> permissions = permissionRepository.findByPageIdAndUserId(pageId, userId);
        
        // WRITE implies READ and COMMENT
        if (permissionType == PagePermission.PermissionType.READ || 
            permissionType == PagePermission.PermissionType.COMMENT) {
            return permissions.stream().anyMatch(p -> 
                p.getPermissionType() == PagePermission.PermissionType.WRITE ||
                p.getPermissionType() == permissionType
            );
        }
        
        return permissions.stream()
                .anyMatch(p -> p.getPermissionType() == permissionType);
    }
    
    public List<PagePermission> getPagePermissions(Long pageId) {
        return permissionRepository.findByPageId(pageId);
    }
    
    public void revokePermission(Long pageId, Long userId, PagePermission.PermissionType permissionType) {
        permissionRepository.findByPageIdAndUserId(pageId, userId).stream()
                .filter(p -> p.getPermissionType() == permissionType)
                .forEach(permissionRepository::delete);
    }
}
