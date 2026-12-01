package com.mywebsite.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BoardEvent {
    private BoardEventType type;
    private Long boardId;
    private CardResponse card;
    private Long cardId;
    private String performedBy;
    private String tabId;
}
