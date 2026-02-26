package com.confluence.repository;

import com.confluence.entity.Page;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PageRepository extends JpaRepository<Page, Long> {
    List<Page> findBySpaceId(Long spaceId);
    List<Page> findBySpaceIdAndParentIdIsNull(Long spaceId);
    List<Page> findByParentId(Long parentId);
    Optional<Page> findByIdAndSpaceId(Long id, Long spaceId);
    List<Page> findByOwnerId(Long ownerId);

    @Query("SELECT p FROM Page p WHERE p.space.id = :spaceId AND (p.owner.id = :userId OR EXISTS (SELECT 1 FROM PageAccess pa WHERE pa.page = p AND pa.user.id = :userId))")
    List<Page> findAccessibleBySpaceIdAndUserId(@Param("spaceId") Long spaceId, @Param("userId") Long userId);

    @Query("SELECT p FROM Page p WHERE p.space.id = :spaceId AND p.parent IS NULL AND (p.owner.id = :userId OR EXISTS (SELECT 1 FROM PageAccess pa WHERE pa.page = p AND pa.user.id = :userId))")
    List<Page> findAccessibleRootBySpaceIdAndUserId(@Param("spaceId") Long spaceId, @Param("userId") Long userId);

    @Query("SELECT p FROM Page p WHERE (p.owner.id = :userId OR EXISTS (SELECT 1 FROM PageAccess pa WHERE pa.page = p AND pa.user.id = :userId)) AND LOWER(p.title) LIKE LOWER(CONCAT('%', :q, '%'))")
    List<Page> searchAccessibleByUserIdAndTitle(@Param("userId") Long userId, @Param("q") String q);
}
