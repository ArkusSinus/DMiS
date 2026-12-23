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
import projekat.voznipark2.dto.VehicleRequest;
import projekat.voznipark2.dto.VehicleResponse;
import projekat.voznipark2.model.enums.VehicleCategory;
import projekat.voznipark2.model.enums.VehicleStatus;
import projekat.voznipark2.service.VehicleService;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/vehicles")
@Tag(
        name = "Vozila",
        description = "Upravljanje vozilima u voznom parku"
)
public class VehicleController {

    private final VehicleService vehicleService;

    public VehicleController(VehicleService vehicleService) {
        this.vehicleService = vehicleService;
    }

    @GetMapping
    @Operation(
            summary = "Prikaz svih vozila",
            description = "Prikaz vozila sa filtriranjem po statusu i kategoriji uz paginaciju."
    )
    public List<VehicleResponse> findAll(
            @RequestParam(required = false) VehicleStatus status,
            @RequestParam(required = false) VehicleCategory category,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size
    ) {
        return vehicleService.findAll(
                status,
                category,
                page,
                size
        );
    }

    @GetMapping("/{id}")
    @Operation(
            summary = "Prikaz vozila po ID-u",
            description = "Pronalazi vozilo na osnovu prosledjenog identifikatora."
    )
    public VehicleResponse findById(
            @PathVariable @Positive Long id
    ) {
        return vehicleService.findById(id);
    }

    @PostMapping
    @Operation(
            summary = "Kreiranje vozila",
            description = "Dodaje novo vozilo u vozni park uz proveru poslovnih pravila."
    )
    public ResponseEntity<VehicleResponse> create(
            @Valid @RequestBody VehicleRequest request
    ) {
        VehicleResponse response = vehicleService.create(request);

        URI location = ServletUriComponentsBuilder
                .fromCurrentRequestUri()
                .path("/{id}")
                .buildAndExpand(response.id())
                .toUri();

        return ResponseEntity.created(location).body(response);
    }

    @PutMapping("/{id}")
    @Operation(
            summary = "Izmena vozila",
            description = "Azurira podatke postojeceg vozila."
    )
    public VehicleResponse update(
            @PathVariable @Positive Long id,
            @Valid @RequestBody VehicleRequest request
    ) {
        return vehicleService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(
            summary = "Brisanje vozila",
            description = "Brise vozilo ukoliko su ispunjeni uslovi za brisanje."
    )
    public ResponseEntity<Void> delete(
            @PathVariable @Positive Long id
    ) {
        vehicleService.delete(id);

        return ResponseEntity.noContent().build();
    }
}