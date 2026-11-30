package com.academy.coworkhub.business.service;

import com.academy.coworkhub.presentation.dto.request.ReviewRequest;
import com.academy.coworkhub.presentation.dto.response.ReviewResponse;
import com.academy.coworkhub.presentation.dto.response.ReviewSummaryResponse;

import java.util.List;

public interface ReviewService {

    /** Califica una reserva COMPLETED (EX-01) que aún no tiene calificación (EX-02). */
    ReviewResponse create(Long bookingId, ReviewRequest request);

    /** Calificaciones de una sala, las más recientes primero. */
    List<ReviewResponse> findByRoom(Long roomId);

    ReviewSummaryResponse summary(Long roomId);
}
