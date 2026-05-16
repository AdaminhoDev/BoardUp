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
    private CardResponse card;   // present for CARD_CREATED and CARD_MOVED
    private Long cardId;         // present for CARD_DELETED only
    private String performedBy;  // display name used by clients to attribute the event
}
