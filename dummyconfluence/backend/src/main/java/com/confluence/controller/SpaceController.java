package com.confluence.controller;

import com.confluence.dto.SpaceDto;
import com.confluence.security.JwtUtil;
import com.confluence.service.SpaceService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/spaces")
@CrossOrigin(origins = "http://localhost:5173")
public class SpaceController {
    
    @Autowired
    private SpaceService spaceService;
    
    @Autowired
    private JwtUtil jwtUtil;
    
    private Long getUserIdFromRequest(HttpServletRequest request) {
        String token = request.getHeader("Authorization").substring(7);
        return jwtUtil.extractUserId(token);
    }
    
    @PostMapping
    public ResponseEntity<SpaceDto> createSpace(@RequestBody SpaceDto spaceDto, HttpServletRequest request) {
        Long userId = getUserIdFromRequest(request);
        SpaceDto created = spaceService.createSpace(spaceDto, userId);
        return ResponseEntity.ok(created);
    }
    
    @GetMapping
    public ResponseEntity<List<SpaceDto>> getAllSpaces() {
        return ResponseEntity.ok(spaceService.getAllSpaces());
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<SpaceDto> getSpaceById(@PathVariable Long id) {
        return ResponseEntity.ok(spaceService.getSpaceById(id));
    }
    
    @GetMapping("/key/{key}")
    public ResponseEntity<SpaceDto> getSpaceByKey(@PathVariable String key) {
        return ResponseEntity.ok(spaceService.getSpaceByKey(key));
    }
    
    @PutMapping("/{id}")
    public ResponseEntity<SpaceDto> updateSpace(@PathVariable Long id, 
                                                @RequestBody SpaceDto spaceDto,
                                                HttpServletRequest request) {
        Long userId = getUserIdFromRequest(request);
        return ResponseEntity.ok(spaceService.updateSpace(id, spaceDto, userId));
    }
    
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteSpace(@PathVariable Long id, HttpServletRequest request) {
        Long userId = getUserIdFromRequest(request);
        spaceService.deleteSpace(id, userId);
        return ResponseEntity.noContent().build();
    }
}
