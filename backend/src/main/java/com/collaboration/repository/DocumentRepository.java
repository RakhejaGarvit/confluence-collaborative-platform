package com.collaboration.repository;

import com.collaboration.entity.Document;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DocumentRepository extends JpaRepository<Document, Long> {

    List<Document> findByWorkspaceId(Long workspaceId);

    Page<Document> findByWorkspaceId(Long workspaceId, Pageable pageable);

    List<Document> findByWorkspaceIdAndParentDocumentIsNull(Long workspaceId);

    List<Document> findByParentDocumentId(Long parentId);

    List<Document> findByOwnerId(Long ownerId);

    @Query("SELECT d FROM Document d WHERE d.workspace.id = :workspaceId " +
           "AND (d.owner.id = :userId OR EXISTS " +
           "(SELECT 1 FROM DocumentPermission dp WHERE dp.document = d AND dp.user.id = :userId))")
    List<Document> findAccessibleByWorkspaceIdAndUserId(
            @Param("workspaceId") Long workspaceId,
            @Param("userId") Long userId);

    @Query("SELECT d FROM Document d WHERE d.workspace.id = :workspaceId " +
           "AND d.parentDocument IS NULL " +
           "AND (d.owner.id = :userId OR EXISTS " +
           "(SELECT 1 FROM DocumentPermission dp WHERE dp.document = d AND dp.user.id = :userId))")
    List<Document> findAccessibleRootByWorkspaceIdAndUserId(
            @Param("workspaceId") Long workspaceId,
            @Param("userId") Long userId);

    @Query("SELECT d FROM Document d WHERE " +
           "(d.owner.id = :userId OR EXISTS " +
           "(SELECT 1 FROM DocumentPermission dp WHERE dp.document = d AND dp.user.id = :userId)) " +
           "AND LOWER(d.title) LIKE LOWER(CONCAT('%', :q, '%'))")
    List<Document> searchAccessibleByUserIdAndTitle(
            @Param("userId") Long userId,
            @Param("q") String q);

    @Query("SELECT d FROM Document d WHERE LOWER(d.title) LIKE LOWER(CONCAT('%', :q, '%'))")
    List<Document> searchAllByTitle(@Param("q") String q);
}
