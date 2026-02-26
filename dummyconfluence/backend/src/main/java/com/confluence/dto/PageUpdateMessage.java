package com.confluence.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PageUpdateMessage {
    private Long pageId;
    private String content;
    private String title;
    private Long userId;
    private String username;
    private String type; // "content", "title", "cursor"
}
