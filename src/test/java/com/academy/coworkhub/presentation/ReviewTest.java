package com.academy.coworkhub.presentation;

import com.academy.coworkhub.persistence.entity.Review;
import com.academy.coworkhub.persistence.repository.BookingRepository;
import com.academy.coworkhub.persistence.repository.ReviewRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Escenarios de aceptación de calificaciones. En import.sql: ana (miembro 1) tiene la reserva 1 COMPLETED sin calificar
 * y la 8 CONFIRMED; carlos (miembro 2) la 2 COMPLETED. La sala 4 tiene calificaciones 5 y 4.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ReviewTest {

    private static final String VALID = "{\"puntaje\": 4, \"comentario\": \"Buena sala, el proyector tarda en encender\"}";

    @Autowired MockMvc mvc;
    @Autowired ReviewRepository reviews;
    @Autowired BookingRepository bookings;
    @Autowired Clock clock; // el real: con un reloj fijo los JWT nacerían vencidos

    private String login(String username, String password) throws Exception {
        String body = mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return body.replaceAll(".*\"token\":\"([^\"]+)\".*", "$1");
    }

    private ResultActions rate(String token, long bookingId, String body) throws Exception {
        return mvc.perform(post("/api/reservas/" + bookingId + "/calificacion")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void escenario1y2_calificaSuReservaCompletada_201_yOtraVez_409EX02() throws Exception {
        String ana = login("ana", "ana123");
        rate(ana, 1, VALID)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.reservaId").value(1))
                .andExpect(jsonPath("$.puntaje").value(4))
                .andExpect(jsonPath("$.comentario").value("Buena sala, el proyector tarda en encender"))
                .andExpect(jsonPath("$.fecha", startsWith(LocalDate.now(clock).toString())))
                .andExpect(jsonPath("$.fecha", matchesPattern("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}(:\\d{2})?"))) // sin fracciones
                .andExpect(jsonPath("$.miembroId").doesNotExist());

        rate(ana, 1, VALID)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("EX-02"))
                .andExpect(jsonPath("$.error").isString())
                .andExpect(jsonPath("$.timestamp").isString());
    }

    @Test
    void escenario3_reservaConfirmada_409EX01() throws Exception {
        rate(login("ana", "ana123"), 8, VALID)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("EX-01"));
    }

    @Test
    void escenario4_puntajeFueraDeRangoOComentarioEnBlanco_400() throws Exception {
        String ana = login("ana", "ana123");
        rate(ana, 1, "{\"puntaje\": 6, \"comentario\": \"Bien\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("DATOS_INVALIDOS"));
        rate(ana, 1, "{\"puntaje\": 4, \"comentario\": \"   \"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("DATOS_INVALIDOS"));
        rate(ana, 1, "{\"puntaje\": 4, \"comentario\": \"" + "a".repeat(501) + "\"}")
                .andExpect(status().isBadRequest());
        rate(ana, 1, "{\"comentario\": \"Bien\"}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void escenario5_reservaDeOtro_403() throws Exception {
        rate(login("ana", "ana123"), 2, VALID)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("ACCESO_DENEGADO"));
        // Solo MEMBER califica
        rate(login("admin", "admin123"), 1, VALID).andExpect(status().isForbidden());
    }

    @Test
    void escenario6_sinToken_401() throws Exception {
        mvc.perform(post("/api/reservas/1/calificacion").contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("NO_AUTENTICADO"));
    }

    @Test
    void escenario7_resumenDeSalaConCalificaciones_200() throws Exception {
        String token = login("carlos", "carlos123");
        mvc.perform(get("/api/salas/4/calificaciones/resumen").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.salaId").value(4))
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.promedio").value(4.5));

        // sala 1: 3 (import.sql) + 4 de ana → 3.5
        rate(login("ana", "ana123"), 1, VALID).andExpect(status().isCreated());
        mvc.perform(get("/api/salas/1/calificaciones/resumen").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.promedio").value(3.5));
    }

    @Test
    void resumenDeSalaSinCalificaciones_ceros() throws Exception {
        mvc.perform(get("/api/salas/2/calificaciones/resumen").header("Authorization", "Bearer " + login("ana", "ana123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0))
                .andExpect(jsonPath("$.promedio").value(0.0));
    }

    @Test
    void listaCalificacionesDeLaSala_sinDatosDelMiembro() throws Exception {
        mvc.perform(get("/api/salas/4/calificaciones").header("Authorization", "Bearer " + login("ana", "ana123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].reservaId").isNumber())
                .andExpect(jsonPath("$[0].miembroId").doesNotExist());
    }

    @Test
    void escenario8_calificacionesDeSalaInexistente_404() throws Exception {
        String token = login("ana", "ana123");
        mvc.perform(get("/api/salas/999/calificaciones").header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("NO_ENCONTRADO"));
        mvc.perform(get("/api/salas/999/calificaciones/resumen").header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void ex02_laBaseDeDatosImpideDosCalificacionesDeLaMismaReserva() {
        Review duplicate = new Review();
        duplicate.setBooking(bookings.getReferenceById(3L)); // ya calificada en import.sql
        duplicate.setScore(1);
        duplicate.setComment("Duplicada");
        duplicate.setCreatedAt(LocalDateTime.now());
        assertThrows(DataIntegrityViolationException.class, () -> reviews.saveAndFlush(duplicate));
    }

    @Test
    void importSqlTraeAlMenosDosCalificaciones() {
        assertTrue(reviews.count() >= 2);
    }

    @Test
    void swaggerDocumentaLosEndpoints() throws Exception {
        mvc.perform(get("/v3/api-docs/todo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/reservas/{id}/calificacion'].post.responses['201']").exists())
                .andExpect(jsonPath("$.paths['/api/reservas/{id}/calificacion'].post.responses['409']").exists())
                .andExpect(jsonPath("$.paths['/api/salas/{id}/calificaciones'].get").exists())
                .andExpect(jsonPath("$.paths['/api/salas/{id}/calificaciones/resumen'].get").exists());
    }
}
