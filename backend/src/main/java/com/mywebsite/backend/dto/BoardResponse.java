package com.mywebsite.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class BoardResponse {
    private Long id;
    private String name;
    private Long projectId;
    private LocalDateTime createdAt;
}
