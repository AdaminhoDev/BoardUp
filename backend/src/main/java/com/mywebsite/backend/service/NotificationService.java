package com.mywebsite.backend.service;

import com.mywebsite.backend.dto.BoardEvent;
import com.mywebsite.backend.dto.BoardEventType;
import com.mywebsite.backend.dto.CardResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final SimpMessagingTemplate messagingTemplate;

    public void cardCreated(Long boardId, CardResponse card, String performedBy) {
        send(boardId, BoardEvent.builder()
                .type(BoardEventType.CARD_CREATED)
                .boardId(boardId)
                .card(card)
                .performedBy(performedBy)
                .build());
    }

    public void cardMoved(Long boardId, CardResponse card, String performedBy, String tabId) {
        send(boardId, BoardEvent.builder()
                .type(BoardEventType.CARD_MOVED)
                .boardId(boardId)
                .card(card)
                .performedBy(performedBy)
                .tabId(tabId)
                .build());
    }

    public void cardDeleted(Long boardId, Long cardId, String performedBy) {
        send(boardId, BoardEvent.builder()
                .type(BoardEventType.CARD_DELETED)
                .boardId(boardId)
                .cardId(cardId)
                .performedBy(performedBy)
                .build());
    }

    private void send(Long boardId, BoardEvent event) {
        messagingTemplate.convertAndSend("/topic/boards/" + boardId, event);
    }
}
