package com.confluence.repository;

import com.confluence.entity.PageAccess;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PageAccessRepository extends JpaRepository<PageAccess, Long> {

    List<PageAccess> findByPageId(Long pageId);

    List<PageAccess> findByUserId(Long userId);

    List<PageAccess> findByPageIdAndUserId(Long pageId, Long userId);

    Optional<PageAccess> findByPageIdAndUserIdAndPermission(
            Long pageId,
            Long userId,
            PageAccess.AccessPermission permission
    );
    void deleteByPageIdAndUserId(Long pageId, Long userId);

    //  ADD THIS METHOD (Missing One)
    boolean existsByPageIdAndUserId(Long pageId, Long userId);

    boolean existsByPageIdAndUserIdAndPermission(
            Long pageId,
            Long userId,
            PageAccess.AccessPermission permission
    );

    boolean existsByPageIdAndUserIdAndPermissionIn(
            Long pageId,
            Long userId,
            List<PageAccess.AccessPermission> permissions
    );


    @Modifying
    @Query("DELETE FROM PageAccess pa WHERE pa.page.id = :pageId")
    void deleteByPageId(@Param("pageId") Long pageId);
}
