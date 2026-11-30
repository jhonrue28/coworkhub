package com.academy.coworkhub.presentation.dto.response;

/** Total y promedio (un decimal) de las calificaciones de una sala; 0 y 0 si no tiene. */
public record ReviewSummaryResponse(Long salaId, long total, double promedio) {
}
