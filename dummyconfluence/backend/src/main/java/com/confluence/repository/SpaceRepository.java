package com.confluence.repository;

import com.confluence.entity.Space;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SpaceRepository extends JpaRepository<Space, Long> {
    Optional<Space> findBySpaceKey(String spaceKey);
    List<Space> findByOwnerId(Long ownerId);
    boolean existsBySpaceKey(String spaceKey);
}
