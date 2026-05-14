package com.mywebsite.backend.dto;

import com.mywebsite.backend.model.CardStatus;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class CardResponse {
    private Long id;
    private String title;
    private String description;
    private CardStatus status;
    private int position;
    private Long boardId;
    private LocalDateTime createdAt;
}
