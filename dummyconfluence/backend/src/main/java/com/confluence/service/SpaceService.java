package com.confluence.service;

import com.confluence.dto.SpaceDto;
import com.confluence.entity.Space;
import com.confluence.entity.User;
import com.confluence.repository.SpaceRepository;
import com.confluence.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class SpaceService {
    
    @Autowired
    private SpaceRepository spaceRepository;
    
    @Autowired
    private UserRepository userRepository;
    
    public SpaceDto createSpace(SpaceDto spaceDto, Long ownerId) {
        if (spaceRepository.existsBySpaceKey(spaceDto.getKey())) {
            throw new RuntimeException("Space key already exists");
        }
        
        User owner = userRepository.findById(ownerId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        Space space = Space.builder()
                .name(spaceDto.getName())
                .spaceKey(spaceDto.getKey())
                .description(spaceDto.getDescription())
                .owner(owner)
                .build();
        
        space = spaceRepository.save(space);
        return mapToDto(space);
    }
    
    public List<SpaceDto> getAllSpaces() {
        return spaceRepository.findAll().stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }
    
    public SpaceDto getSpaceById(Long id) {
        Space space = spaceRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Space not found"));
        return mapToDto(space);
    }
    
    public SpaceDto getSpaceByKey(String key) {
        Space space = spaceRepository.findBySpaceKey(key)
                .orElseThrow(() -> new RuntimeException("Space not found"));
        return mapToDto(space);
    }
    
    public SpaceDto updateSpace(Long id, SpaceDto spaceDto, Long userId) {
        Space space = spaceRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Space not found"));
        
        if (!space.getOwner().getId().equals(userId)) {
            throw new RuntimeException("Only space owner can update");
        }
        
        space.setName(spaceDto.getName());
        space.setDescription(spaceDto.getDescription());
        
        space = spaceRepository.save(space);
        return mapToDto(space);
    }
    
    public void deleteSpace(Long id, Long userId) {
        Space space = spaceRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Space not found"));
        
        if (!space.getOwner().getId().equals(userId)) {
            throw new RuntimeException("Only space owner can delete");
        }
        
        spaceRepository.delete(space);
    }
    
    private SpaceDto mapToDto(Space space) {
        return SpaceDto.builder()
                .id(space.getId())
                .name(space.getName())
                .key(space.getSpaceKey())
                .description(space.getDescription())
                .ownerId(space.getOwner().getId())
                .ownerName(space.getOwner().getFullName() != null ? space.getOwner().getFullName() : space.getOwner().getUsername())
                .createdAt(space.getCreatedAt())
                .updatedAt(space.getUpdatedAt())
                .build();
    }
}
