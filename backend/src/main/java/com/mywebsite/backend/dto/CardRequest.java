package com.mywebsite.backend.dto;

import com.mywebsite.backend.model.CardStatus;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CardRequest {

    @NotBlank(message = "Le titre est obligatoire")
    private String title;

    private String description;

    private CardStatus status = CardStatus.TODO;
}
