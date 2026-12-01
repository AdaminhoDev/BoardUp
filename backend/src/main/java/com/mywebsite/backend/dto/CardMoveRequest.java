package com.mywebsite.backend.dto;

import com.mywebsite.backend.model.CardStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

// PATCH — mise à jour partielle : seulement le statut et la position changent
@Data
public class CardMoveRequest {

    @NotNull
    private CardStatus status;

    private int position;

    private String tabId;
}
