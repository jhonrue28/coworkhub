package com.academy.coworkhub.persistence.repository;

import com.academy.coworkhub.persistence.entity.Review;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    // EX-02: la reserva ya tiene calificación
    boolean existsByBookingId(Long bookingId);

    // Calificaciones de una sala con su reserva en una sola consulta (sin N+1)
    @EntityGraph(attributePaths = "booking")
    List<Review> findByBookingRoomIdOrderByCreatedAtDesc(Long roomId);

    // Total y promedio de una sala en una sola consulta; average es null si no hay calificaciones
    @Query("select count(r) as total, avg(r.score) as average from Review r where r.booking.room.id = :roomId")
    RatingSummary summarizeByRoomId(@Param("roomId") Long roomId);

    interface RatingSummary {
        long getTotal();

        Double getAverage();
    }
}
