package com.confluence.service;

import com.confluence.entity.Page;
import com.confluence.entity.PageAccess;
import com.confluence.repository.PageAccessRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class PageAccessService {

    @Autowired
    private PageAccessRepository pageAccessRepository;

    //  Cleaner constant for readability
    private static final List<PageAccess.AccessPermission> VIEW_PERMISSIONS =
            List.of(
                    PageAccess.AccessPermission.VIEW,
                    PageAccess.AccessPermission.EDIT
            );

    /* =====================================================
       CHECK OWNER
       ===================================================== */
    public boolean isOwner(Page page, Long userId) {
        return page.getOwner().getId().equals(userId);
    }

    /* =====================================================
       CHECK VIEW PERMISSION
       ===================================================== */
    public boolean canView(Page page, Long userId) {

        if (isOwner(page, userId)) {
            return true;
        }

        return pageAccessRepository
                .existsByPageIdAndUserIdAndPermissionIn(
                        page.getId(),
                        userId,
                        VIEW_PERMISSIONS
                );
    }

    /* =====================================================
       CHECK EDIT PERMISSION
       ===================================================== */
    public boolean canEdit(Page page, Long userId) {

        if (isOwner(page, userId)) {
            return true;
        }

        return pageAccessRepository
                .existsByPageIdAndUserIdAndPermission(
                        page.getId(),
                        userId,
                        PageAccess.AccessPermission.EDIT
                );
    }
}
