package projekat.voznipark2.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import projekat.voznipark2.model.Reservation;
import projekat.voznipark2.model.Vehicle;
import projekat.voznipark2.model.enums.ReservationStatus;
import projekat.voznipark2.model.enums.ServiceStatus;
import projekat.voznipark2.model.enums.VehicleStatus;
import projekat.voznipark2.repository.ReservationRepository;
import projekat.voznipark2.repository.VehicleRepository;
import projekat.voznipark2.repository.VehicleServiceRecordRepository;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ReservationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private VehicleRepository vehicleRepository;

    @Autowired
    private VehicleServiceRecordRepository serviceRecordRepository;

    private String createRequest(
            Long userId,
            Long vehicleId,
            LocalDate startDate,
            LocalDate endDate
    ) {
        return """
                {
                    "userId": %d,
                    "vehicleId": %d,
                    "startDate": "%s",
                    "endDate": "%s"
                }
                """.formatted(
                userId,
                vehicleId,
                startDate,
                endDate
        );
    }

    private Long createReservation(
            Long userId,
            Long vehicleId,
            LocalDate startDate,
            LocalDate endDate
    ) throws Exception {

        String request = createRequest(
                userId,
                vehicleId,
                startDate,
                endDate
        );

        MvcResult result = mockMvc.perform(
                        post("/api/reservations")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andReturn();

        return objectMapper.readTree(
                result.getResponse().getContentAsString()
        ).get("id").asLong();
    }

    @Test
    void shouldCreateReservationAndSaveToDatabase()
            throws Exception {

        Long id = createReservation(
                1L,
                1L,
                LocalDate.now().plusDays(5),
                LocalDate.now().plusDays(8)
        );

        reservationRepository.flush();

        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow();

        assertNotNull(reservation.getId());
        assertEquals(1L, reservation.getUser().getId());
        assertEquals(1L, reservation.getVehicle().getId());

        assertEquals(
                ReservationStatus.ACTIVE,
                reservation.getStatus()
        );

        assertEquals(1L, reservationRepository.count());
    }

    @Test
    void shouldRejectOverlappingReservation() throws Exception {

        createReservation(
                1L,
                1L,
                LocalDate.now().plusDays(5),
                LocalDate.now().plusDays(8)
        );

        String secondRequest = createRequest(
                2L,
                1L,
                LocalDate.now().plusDays(6),
                LocalDate.now().plusDays(9)
        );

        mockMvc.perform(post("/api/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(secondRequest))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        assertEquals(1L, reservationRepository.count());
    }

    @Test
    void shouldRejectMoreThanTwoActiveReservations()
            throws Exception {

        createReservation(
                1L,
                1L,
                LocalDate.now().plusDays(5),
                LocalDate.now().plusDays(8)
        );

        createReservation(
                1L,
                2L,
                LocalDate.now().plusDays(10),
                LocalDate.now().plusDays(12)
        );

        String thirdRequest = createRequest(
                1L,
                3L,
                LocalDate.now().plusDays(15),
                LocalDate.now().plusDays(17)
        );

        mockMvc.perform(post("/api/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(thirdRequest))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        long count = reservationRepository.countByUser_IdAndStatus(
                1L,
                ReservationStatus.ACTIVE
        );

        assertEquals(2L, count);
    }

    @Test
    void shouldRejectReservationLongerThanSixDays()
            throws Exception {

        String request = createRequest(
                1L,
                1L,
                LocalDate.now().plusDays(5),
                LocalDate.now().plusDays(12)
        );

        mockMvc.perform(post("/api/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        assertEquals(0L, reservationRepository.count());
    }

    @Test
    void shouldAllowReservationOfExactlySixDays()
            throws Exception {

        Long id = createReservation(
                1L,
                1L,
                LocalDate.now().plusDays(5),
                LocalDate.now().plusDays(11)
        );

        assertNotNull(id);
        assertEquals(1L, reservationRepository.count());
    }

    @Test
    void shouldRejectVehicleInService() throws Exception {

        String request = createRequest(
                1L,
                5L,
                LocalDate.now().plusDays(5),
                LocalDate.now().plusDays(8)
        );

        mockMvc.perform(post("/api/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        assertEquals(0L, reservationRepository.count());
    }

    @Test
    void shouldReturnNotFoundForUnknownVehicle()
            throws Exception {

        String request = createRequest(
                1L,
                999L,
                LocalDate.now().plusDays(5),
                LocalDate.now().plusDays(8)
        );

        mockMvc.perform(post("/api/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        assertEquals(0L, reservationRepository.count());
    }

    @Test
    void shouldCancelReservation() throws Exception {

        Long id = createReservation(
                1L,
                1L,
                LocalDate.now().plusDays(5),
                LocalDate.now().plusDays(8)
        );

        mockMvc.perform(post(
                        "/api/reservations/{id}/cancel", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        reservationRepository.flush();

        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow();

        assertEquals(
                ReservationStatus.CANCELLED,
                reservation.getStatus()
        );

        assertFalse(
                reservationRepository.existsByVehicle_IdAndStatus(
                        1L,
                        ReservationStatus.ACTIVE
                )
        );
    }

    @Test
    void shouldReturnVehicleWithoutService() throws Exception {

        Long id = createReservation(
                1L,
                1L,
                LocalDate.now(),
                LocalDate.now().plusDays(3)
        );

        String request = """
                {
                    "returnedKm": 86000
                }
                """;

        mockMvc.perform(post(
                        "/api/reservations/{id}/return", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.returnedKm").value(86000));

        vehicleRepository.flush();

        Vehicle vehicle = vehicleRepository.findById(1L)
                .orElseThrow();

        assertEquals(86000, vehicle.getKilometers());
        assertEquals(VehicleStatus.AVAILABLE, vehicle.getStatus());
    }

    @Test
    void shouldSendVehicleToServiceAfterThreshold()
            throws Exception {

        Long id = createReservation(
                1L,
                1L,
                LocalDate.now(),
                LocalDate.now().plusDays(3)
        );

        String request = """
                {
                    "returnedKm": 93000
                }
                """;

        mockMvc.perform(post(
                        "/api/reservations/{id}/return", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        vehicleRepository.flush();

        Vehicle vehicle = vehicleRepository.findById(1L)
                .orElseThrow();

        assertEquals(93000, vehicle.getKilometers());

        assertEquals(
                VehicleStatus.IN_SERVICE,
                vehicle.getStatus()
        );

        boolean pendingServiceExists =
                serviceRecordRepository.findAll()
                        .stream()
                        .anyMatch(record ->
                                record.getVehicle().getId().equals(1L)
                                        && record.getStatus() == ServiceStatus.PENDING
                                        && record.getKilometers() == 93000
                        );

        assertTrue(pendingServiceExists);
    }

    @Test
    void shouldNotSendVehicleToServiceAtExactThreshold()
            throws Exception {

        Long id = createReservation(
                1L,
                1L,
                LocalDate.now(),
                LocalDate.now().plusDays(3)
        );

        String request = """
                {
                    "returnedKm": 92000
                }
                """;

        mockMvc.perform(post(
                        "/api/reservations/{id}/return", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isOk());

        vehicleRepository.flush();

        Vehicle vehicle = vehicleRepository.findById(1L)
                .orElseThrow();

        assertEquals(
                VehicleStatus.AVAILABLE,
                vehicle.getStatus()
        );

        assertEquals(92000, vehicle.getKilometers());
    }

    @Test
    void shouldRejectLowerReturnedKilometers()
            throws Exception {

        Long id = createReservation(
                1L,
                1L,
                LocalDate.now(),
                LocalDate.now().plusDays(3)
        );

        String request = """
                {
                    "returnedKm": 80000
                }
                """;

        mockMvc.perform(post(
                        "/api/reservations/{id}/return", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        Vehicle vehicle = vehicleRepository.findById(1L)
                .orElseThrow();

        assertEquals(85000, vehicle.getKilometers());
    }

    @Test
    void shouldCompleteVehicleService() throws Exception {

        mockMvc.perform(post("/api/services/1/complete"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.completedDate").exists());

        vehicleRepository.flush();

        Vehicle vehicle = vehicleRepository.findById(5L)
                .orElseThrow();

        assertEquals(
                VehicleStatus.AVAILABLE,
                vehicle.getStatus()
        );

        assertEquals(
                vehicle.getKilometers(),
                vehicle.getLastServiceKm()
        );
    }
}