package projekat.voznipark2.rest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import org.springframework.web.bind.annotation.*;
import projekat.voznipark2.dto.VehicleServiceRecordResponse;
import projekat.voznipark2.model.enums.ServiceStatus;
import projekat.voznipark2.service.MaintenanceService;

import java.util.List;

@RestController
@RequestMapping("/api/services")
@Tag(
        name = "Servisi",
        description = "Upravljanje servisima vozila"
)
public class MaintenanceController {

    private final MaintenanceService maintenanceService;

    public MaintenanceController(
            MaintenanceService maintenanceService
    ) {
        this.maintenanceService = maintenanceService;
    }

    @GetMapping
    @Operation(
            summary = "Prikaz svih servisa",
            description = "Prikaz servisnih zapisa sa filtriranjem po statusu i paginacijom."
    )
    public List<VehicleServiceRecordResponse> findAll(
            @RequestParam(required = false) ServiceStatus status,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size
    ) {
        return maintenanceService.findAll(
                status,
                page,
                size
        );
    }

    @PostMapping("/{id}/complete")
    @Operation(
            summary = "Zavrsetak servisa",
            description = "Zavrsava servis, azurira kilometrazu poslednjeg servisa i oslobadja vozilo."
    )
    public VehicleServiceRecordResponse complete(
            @PathVariable @Positive Long id
    ) {
        return maintenanceService.complete(id);
    }
}