package com.mywebsite.backend.controller;

import com.mywebsite.backend.dto.CardMoveRequest;
import com.mywebsite.backend.dto.CardRequest;
import com.mywebsite.backend.dto.CardResponse;
import com.mywebsite.backend.service.CardService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/boards/{boardId}/cards")
@RequiredArgsConstructor
public class CardController {

    private final CardService cardService;

    @GetMapping
    public List<CardResponse> getCards(@PathVariable Long boardId) {
        return cardService.getCards(boardId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CardResponse createCard(
            @PathVariable Long boardId,
            @Valid @RequestBody CardRequest request) {
        return cardService.createCard(boardId, request);
    }

    // PATCH (pas PUT) : mise à jour partielle — seuls statut et position changent
    @PatchMapping("/{cardId}/move")
    public CardResponse moveCard(
            @PathVariable Long boardId,
            @PathVariable Long cardId,
            @Valid @RequestBody CardMoveRequest request) {
        return cardService.moveCard(boardId, cardId, request);
    }

    @DeleteMapping("/{cardId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCard(@PathVariable Long boardId, @PathVariable Long cardId) {
        cardService.deleteCard(boardId, cardId);
    }
}
