package com.confluence.dto;

import com.confluence.entity.PagePermission;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PagePermissionDto {
    private Long id;
    private Long pageId;
    private Long userId;
    private String userName;
    private PagePermission.PermissionType permissionType;
    private Long grantedById;
    private LocalDateTime createdAt;
}
