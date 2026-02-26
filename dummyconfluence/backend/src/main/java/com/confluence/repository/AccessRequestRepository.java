package com.confluence.repository;

import com.confluence.entity.AccessRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AccessRequestRepository extends JpaRepository<AccessRequest, Long> {

    List<AccessRequest> findByPageIdAndStatus(Long pageId, AccessRequest.RequestStatus status);

    Optional<AccessRequest> findByPageIdAndRequestedByIdAndStatus(
            Long pageId,
            Long userId,
            AccessRequest.RequestStatus status
    );
    List<AccessRequest> findByOwnerIdAndStatus(
            Long ownerId,
            AccessRequest.RequestStatus status
    );


    List<AccessRequest> findByRequestedById(Long userId);
}

