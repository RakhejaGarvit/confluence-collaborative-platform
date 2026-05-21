package com.collaboration.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class WorkspaceRequest {
    @NotBlank(message = "Name is required")
    @Size(max = 255, message = "Name cannot exceed 255 characters")
    private String name;

    @NotBlank(message = "Key is required")
    @Size(max = 50, message = "Key cannot exceed 50 characters")
    private String key;

    @Size(max = 1000, message = "Description cannot exceed 1000 characters")
    private String description;
}
