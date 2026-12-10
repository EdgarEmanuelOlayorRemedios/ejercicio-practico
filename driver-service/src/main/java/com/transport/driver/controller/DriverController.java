package com.transport.driver.controller;

import com.transport.driver.dto.CreateDriverRequest;
import com.transport.driver.dto.DriverResponse;
import com.transport.driver.service.DriverService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@Tag(
        name = "Conductores",
        description = "Operaciones para la gestión de conductores"
)
@RestController
@RequestMapping("/api/v1/drivers")
public class DriverController {

    private final DriverService driverService;

    public DriverController(DriverService driverService) {
        this.driverService = driverService;
    }

    @Operation(
            summary = "Registrar conductor",
            description = "Registra un conductor con un número de licencia único"
    )
    @PostMapping
    public ResponseEntity<DriverResponse> create(
            @Valid @RequestBody CreateDriverRequest request
    ) {

        DriverResponse response = driverService.create(request);

        URI location = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(response.id())
                .toUri();

        return ResponseEntity.created(location).body(response);
    }

    @Operation(
            summary = "Consultar conductores activos",
            description = "Devuelve únicamente los conductores activos"
    )
    @GetMapping
    public ResponseEntity<List<DriverResponse>> findAllActive() {

        return ResponseEntity.ok(driverService.findAllActive());
    }

    @Operation(
            summary = "Consultar conductor por ID",
            description = "Devuelve un conductor activo o inactivo por su UUID"
    )
    @GetMapping("/{id}")
    public ResponseEntity<DriverResponse> findById(
            @PathVariable UUID id
    ) {

        return ResponseEntity.ok(driverService.findById(id));
    }
}
