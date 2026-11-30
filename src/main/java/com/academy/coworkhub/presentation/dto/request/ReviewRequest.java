package com.academy.coworkhub.presentation.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReviewRequest(
        @Schema(description = "Puntaje de 1 a 5", example = "4") @NotNull @Min(1) @Max(5) Integer puntaje,
        @Schema(description = "Comentario (máximo 500 caracteres)", example = "Buena sala, el proyector tarda en encender")
        @NotBlank @Size(max = 500) String comentario) {
}
