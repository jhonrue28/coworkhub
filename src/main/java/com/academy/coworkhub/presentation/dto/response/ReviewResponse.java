package com.academy.coworkhub.presentation.dto.response;

import com.academy.coworkhub.persistence.entity.Review;

import java.time.LocalDateTime;

/** Calificación sin datos del miembro. */
public record ReviewResponse(Long id, Long reservaId, int puntaje, String comentario, LocalDateTime fecha) {

    public static ReviewResponse from(Review r) {
        return new ReviewResponse(r.getId(), r.getBooking().getId(), r.getScore(), r.getComment(), r.getCreatedAt());
    }
}
