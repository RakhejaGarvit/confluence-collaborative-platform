package com.confluence.repository;

import com.confluence.entity.PagePermission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PagePermissionRepository extends JpaRepository<PagePermission, Long> {
    List<PagePermission> findByPageId(Long pageId);
    List<PagePermission> findByUserId(Long userId);
    List<PagePermission> findByPageIdAndUserId(Long pageId, Long userId);
    boolean existsByPageIdAndUserIdAndPermissionType(Long pageId, Long userId, PagePermission.PermissionType permissionType);
}
