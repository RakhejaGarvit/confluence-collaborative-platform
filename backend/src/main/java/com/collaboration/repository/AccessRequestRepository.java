package com.collaboration.repository;

import com.collaboration.entity.AccessRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AccessRequestRepository extends JpaRepository<AccessRequest, Long> {

    List<AccessRequest> findByDocumentIdAndStatus(Long documentId, AccessRequest.RequestStatus status);

    Optional<AccessRequest> findByDocumentIdAndRequestedByIdAndStatus(
            Long documentId, Long userId, AccessRequest.RequestStatus status);

    List<AccessRequest> findByAdminIdAndStatus(Long adminId, AccessRequest.RequestStatus status);

    List<AccessRequest> findByRequestedById(Long userId);
}
