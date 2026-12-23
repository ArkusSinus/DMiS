package projekat.voznipark2.rest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import projekat.voznipark2.dto.ReservationRequest;
import projekat.voznipark2.dto.ReservationResponse;
import projekat.voznipark2.dto.ReturnVehicleRequest;
import projekat.voznipark2.model.enums.ReservationStatus;
import projekat.voznipark2.service.ReservationService;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/reservations")
@Tag(
        name = "Rezervacije",
        description = "Upravljanje rezervacijama vozila"
)
public class ReservationController {

    private final ReservationService reservationService;

    public ReservationController(
            ReservationService reservationService
    ) {
        this.reservationService = reservationService;
    }

    @GetMapping
    @Operation(
            summary = "Prikaz svih rezervacija",
            description = "Filtriranje rezervacija po korisniku, vozilu i statusu uz paginaciju."
    )
    public List<ReservationResponse> findAll(
            @RequestParam(required = false) @Positive Long userId,
            @RequestParam(required = false) @Positive Long vehicleId,
            @RequestParam(required = false) ReservationStatus status,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size
    ) {
        return reservationService.findAll(
                userId,
                vehicleId,
                status,
                page,
                size
        );
    }

    @GetMapping("/{id}")
    @Operation(
            summary = "Prikaz rezervacije po ID-u",
            description = "Pronalazi rezervaciju na osnovu prosledjenog identifikatora."
    )
    public ReservationResponse findById(
            @PathVariable @Positive Long id
    ) {
        return reservationService.findById(id);
    }

    @PostMapping
    @Operation(
            summary = "Kreiranje rezervacije",
            description = "Rezervise vozilo uz proveru dostupnosti, termina i ogranicenja korisnika."
    )
    public ResponseEntity<ReservationResponse> create(
            @Valid @RequestBody ReservationRequest request
    ) {
        ReservationResponse response =
                reservationService.create(request);

        URI location = ServletUriComponentsBuilder
                .fromCurrentRequestUri()
                .path("/{id}")
                .buildAndExpand(response.id())
                .toUri();

        return ResponseEntity.created(location).body(response);
    }

    @PostMapping("/{id}/cancel")
    @Operation(
            summary = "Otkazivanje rezervacije",
            description = "Otkazuje aktivnu rezervaciju vozila."
    )
    public ReservationResponse cancel(
            @PathVariable @Positive Long id
    ) {
        return reservationService.cancel(id);
    }

    @PostMapping("/{id}/return")
    @Operation(
            summary = "Vracanje vozila",
            description = "Zavrsava rezervaciju, azurira kilometrazu i po potrebi salje vozilo na servis."
    )
    public ReservationResponse returnVehicle(
            @PathVariable @Positive Long id,
            @Valid @RequestBody ReturnVehicleRequest request
    ) {
        return reservationService.returnVehicle(id, request);
    }
}