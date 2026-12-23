package projekat.voznipark2.rest;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import projekat.voznipark2.dto.ReservationRequest;
import projekat.voznipark2.dto.ReservationResponse;
import projekat.voznipark2.exception.ConflictException;
import projekat.voznipark2.exception.NotFoundException;
import projekat.voznipark2.model.enums.ReservationStatus;
import projekat.voznipark2.service.ReservationService;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ReservationController.class)
class ReservationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReservationService reservationService;

    private ReservationResponse createResponse() {

        return new ReservationResponse(
                1L,
                1L,
                1L,
                LocalDate.now().plusDays(5),
                LocalDate.now().plusDays(8),
                ReservationStatus.ACTIVE,
                null,
                3L
        );
    }

    private String validRequest() {

        return """
                {
                    "userId": 1,
                    "vehicleId": 1,
                    "startDate": "%s",
                    "endDate": "%s"
                }
                """.formatted(
                LocalDate.now().plusDays(5),
                LocalDate.now().plusDays(8)
        );
    }

    @Test
    void shouldReturnAllReservations() throws Exception {

        when(reservationService.findAll(
                null, null, null, 0, 10
        )).thenReturn(List.of(createResponse()));

        mockMvc.perform(get("/api/reservations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].status").value("ACTIVE"));
    }

    @Test
    void shouldReturnReservationById() throws Exception {

        when(reservationService.findById(1L))
                .thenReturn(createResponse());

        mockMvc.perform(get("/api/reservations/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.userId").value(1))
                .andExpect(jsonPath("$.vehicleId").value(1))
                .andExpect(jsonPath("$.durationDays").value(3));
    }

    @Test
    void shouldCreateReservation() throws Exception {

        when(reservationService.create(any(ReservationRequest.class)))
                .thenReturn(createResponse());

        mockMvc.perform(post("/api/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequest()))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void shouldReturnBadRequestForInvalidData() throws Exception {

        String request = """
                {
                    "userId": -1,
                    "vehicleId": 0,
                    "startDate": null,
                    "endDate": null
                }
                """;

        mockMvc.perform(post("/api/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").exists());

        verifyNoInteractions(reservationService);
    }

    @Test
    void shouldReturnNotFound() throws Exception {

        when(reservationService.findById(999L))
                .thenThrow(new NotFoundException(
                        "Rezervacija nije pronadjena."
                ));

        mockMvc.perform(get("/api/reservations/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail")
                        .value("Rezervacija nije pronadjena."));
    }

    @Test
    void shouldReturnConflictForOverlappingReservation()
            throws Exception {

        when(reservationService.create(any(ReservationRequest.class)))
                .thenThrow(new ConflictException(
                        "Vozilo je vec rezervisano u trazenom terminu."
                ));

        mockMvc.perform(post("/api/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequest()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail")
                        .value("Vozilo je vec rezervisano u trazenom terminu."));
    }

    @Test
    void shouldReturnBadRequestForInvalidPagination()
            throws Exception {

        mockMvc.perform(get("/api/reservations")
                        .param("page", "-1")
                        .param("size", "150"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(reservationService);
    }

    @Test
    void shouldReturnBadRequestForInvalidJson() throws Exception {

        String request = """
                {
                    "userId": "abc",
                    "vehicleId": 1
                }
                """;

        mockMvc.perform(post("/api/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(reservationService);
    }
}