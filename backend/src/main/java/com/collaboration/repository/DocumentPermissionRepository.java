package com.collaboration.repository;

import com.collaboration.entity.DocumentPermission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DocumentPermissionRepository extends JpaRepository<DocumentPermission, Long> {

    List<DocumentPermission> findByDocumentId(Long documentId);

    List<DocumentPermission> findByUserId(Long userId);

    List<DocumentPermission> findByDocumentIdAndUserId(Long documentId, Long userId);

    Optional<DocumentPermission> findByDocumentIdAndUserIdAndPermissionLevel(
            Long documentId, Long userId, DocumentPermission.PermissionLevel permissionLevel);

    boolean existsByDocumentIdAndUserId(Long documentId, Long userId);

    boolean existsByDocumentIdAndUserIdAndPermissionLevel(
            Long documentId, Long userId, DocumentPermission.PermissionLevel permissionLevel);

    boolean existsByDocumentIdAndUserIdAndPermissionLevelIn(
            Long documentId, Long userId, List<DocumentPermission.PermissionLevel> levels);

    void deleteByDocumentIdAndUserId(Long documentId, Long userId);

    @Modifying
    @Query("DELETE FROM DocumentPermission dp WHERE dp.document.id = :documentId")
    void deleteByDocumentId(@Param("documentId") Long documentId);
}
