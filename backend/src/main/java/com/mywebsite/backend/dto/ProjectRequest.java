package com.mywebsite.backend.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ProjectRequest {

    @NotBlank(message = "Le nom du projet est obligatoire")
    private String name;

    private String description;
}
