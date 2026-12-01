package com.mywebsite.backend.service;

import com.mywebsite.backend.dto.CardMoveRequest;
import com.mywebsite.backend.dto.CardRequest;
import com.mywebsite.backend.dto.CardResponse;
import com.mywebsite.backend.model.Board;
import com.mywebsite.backend.model.Card;
import com.mywebsite.backend.model.User;
import com.mywebsite.backend.repository.BoardRepository;
import com.mywebsite.backend.repository.CardRepository;
import com.mywebsite.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CardService {

    private final CardRepository cardRepository;
    private final BoardRepository boardRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    private User getCurrentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email).orElseThrow();
    }

    private Board getBoardForCurrentUser(Long boardId) {
        User user = getCurrentUser();
        return boardRepository.findByIdAndProjectOwner(boardId, user)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Board not found"));
    }

    private CardResponse toResponse(Card card) {
        return new CardResponse(
                card.getId(),
                card.getTitle(),
                card.getDescription(),
                card.getStatus(),
                card.getPosition(),
                card.getBoard().getId(),
                card.getCreatedAt()
        );
    }

    @Transactional(readOnly = true)
    public List<CardResponse> getCards(Long boardId) {
        Board board = getBoardForCurrentUser(boardId);
        return cardRepository.findByBoardOrderByPosition(board)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public CardResponse createCard(Long boardId, CardRequest request) {
        User user = getCurrentUser();
        Board board = boardRepository.findByIdAndProjectOwner(boardId, user)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Board not found"));

        long count = cardRepository.findByBoardOrderByPosition(board)
                .stream()
                .filter(c -> c.getStatus() == request.getStatus())
                .count();

        Card card = Card.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .status(request.getStatus())
                .position((int) count)
                .board(board)
                .build();

        CardResponse response = toResponse(cardRepository.save(card));
        notificationService.cardCreated(boardId, response, user.getDisplayName());
        return response;
    }

    // PATCH : seuls le statut et la position sont mis à jour (pas le titre ni la description)
    @Transactional
    public CardResponse moveCard(Long boardId, Long cardId, CardMoveRequest request) {
        User user = getCurrentUser();
        boardRepository.findByIdAndProjectOwner(boardId, user)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Board not found"));

        Card card = cardRepository.findByIdAndBoardProjectOwner(cardId, user)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Card not found"));

        card.setStatus(request.getStatus());
        card.setPosition(request.getPosition());

        CardResponse response = toResponse(cardRepository.save(card));
        notificationService.cardMoved(boardId, response, user.getDisplayName(), request.getTabId());
        return response;
    }

    @Transactional
    public void deleteCard(Long boardId, Long cardId) {
        User user = getCurrentUser();
        boardRepository.findByIdAndProjectOwner(boardId, user)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Board not found"));

        Card card = cardRepository.findByIdAndBoardProjectOwner(cardId, user)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Card not found"));

        cardRepository.delete(card);
        notificationService.cardDeleted(boardId, cardId, user.getDisplayName());
    }
}
