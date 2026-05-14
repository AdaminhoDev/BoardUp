package com.mywebsite.backend.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class BoardRequest {

    @NotBlank(message = "Le nom du board est obligatoire")
    private String name;
}
