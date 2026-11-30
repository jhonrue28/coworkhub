package com.academy.coworkhub.business.service.impl;

import com.academy.coworkhub.business.exception.BusinessRuleException;
import com.academy.coworkhub.business.exception.ResourceNotFoundException;
import com.academy.coworkhub.business.service.ReviewService;
import com.academy.coworkhub.persistence.entity.Booking;
import com.academy.coworkhub.persistence.entity.BookingStatus;
import com.academy.coworkhub.persistence.entity.Review;
import com.academy.coworkhub.persistence.repository.BookingRepository;
import com.academy.coworkhub.persistence.repository.ReviewRepository;
import com.academy.coworkhub.persistence.repository.RoomRepository;
import com.academy.coworkhub.presentation.dto.request.ReviewRequest;
import com.academy.coworkhub.presentation.dto.response.ReviewResponse;
import com.academy.coworkhub.presentation.dto.response.ReviewSummaryResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ReviewServiceImpl implements ReviewService {

    private final ReviewRepository reviewRepository;
    private final BookingRepository bookingRepository;
    private final RoomRepository roomRepository;
    private final Clock clock;

    public ReviewServiceImpl(ReviewRepository reviewRepository, BookingRepository bookingRepository,
                             RoomRepository roomRepository, Clock clock) {
        this.reviewRepository = reviewRepository;
        this.bookingRepository = bookingRepository;
        this.roomRepository = roomRepository;
        this.clock = clock;
    }

    @Override
    @Transactional
    public ReviewResponse create(Long bookingId, ReviewRequest request) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Reserva", bookingId));
        if (booking.getStatus() != BookingStatus.COMPLETED) {
            throw new BusinessRuleException("EX-01",
                    "Solo se puede calificar una reserva COMPLETED; esta está " + booking.getStatus());
        }
        if (reviewRepository.existsByBookingId(bookingId)) {
            throw new BusinessRuleException("EX-02", "La reserva " + bookingId + " ya fue calificada");
        }

        Review review = new Review();
        review.setBooking(booking);
        review.setScore(request.puntaje());
        review.setComment(request.comentario().strip());
        // Sin fracciones de segundo: el enunciado muestra la fecha como 2030-06-03T13:00:00
        review.setCreatedAt(LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS));
        return ReviewResponse.from(reviewRepository.save(review));
    }

    @Override
    public List<ReviewResponse> findByRoom(Long roomId) {
        requireRoom(roomId);
        return reviewRepository.findByBookingRoomIdOrderByCreatedAtDesc(roomId).stream()
                .map(ReviewResponse::from)
                .toList();
    }

    @Override
    public ReviewSummaryResponse summary(Long roomId) {
        requireRoom(roomId);
        ReviewRepository.RatingSummary s = reviewRepository.summarizeByRoomId(roomId);
        double average = s.getAverage() == null ? 0
                : BigDecimal.valueOf(s.getAverage()).setScale(1, RoundingMode.HALF_UP).doubleValue();
        return new ReviewSummaryResponse(roomId, s.getTotal(), average);
    }

    private void requireRoom(Long roomId) {
        if (!roomRepository.existsById(roomId)) {
            throw new ResourceNotFoundException("Sala", roomId);
        }
    }
}
