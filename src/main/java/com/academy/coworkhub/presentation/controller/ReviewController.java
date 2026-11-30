package com.academy.coworkhub.presentation.controller;

import com.academy.coworkhub.business.service.ReviewService;
import com.academy.coworkhub.presentation.dto.request.ReviewRequest;
import com.academy.coworkhub.presentation.dto.response.ReviewResponse;
import com.academy.coworkhub.presentation.dto.response.ReviewSummaryResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@Tag(name = "Calificaciones", description = "Calificaciones de reservas terminadas y promedio por sala (EX-01, EX-02)")
@RequestMapping("/api")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @Operation(summary = "Califica una reserva",
            description = "Acceso: MEMBER (solo si la reserva es suya). Solo reservas COMPLETED (EX-01), una vez por reserva (EX-02).")
    @PreAuthorize("hasRole('MEMBER') and @ownership.isBookingOwner(#id)")
    @PostMapping("/reservas/{id}/calificacion")
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewResponse create(@PathVariable Long id, @Valid @RequestBody ReviewRequest request) {
        return reviewService.create(id, request);
    }

    @Operation(summary = "Lista las calificaciones de una sala",
            description = "Acceso: cualquier usuario autenticado. Las más recientes primero.")
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/salas/{id}/calificaciones")
    public List<ReviewResponse> findByRoom(@PathVariable Long id) {
        return reviewService.findByRoom(id);
    }

    @Operation(summary = "Resumen de calificaciones de una sala",
            description = "Acceso: cualquier usuario autenticado. Total y promedio con un decimal; sin calificaciones, ambos son 0.")
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/salas/{id}/calificaciones/resumen")
    public ReviewSummaryResponse summary(@PathVariable Long id) {
        return reviewService.summary(id);
    }
}
