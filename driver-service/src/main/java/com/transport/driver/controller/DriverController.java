package com.transport.driver.controller;

import com.transport.driver.dto.CreateDriverRequest;
import com.transport.driver.dto.DriverResponse;
import com.transport.driver.service.DriverService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@Tag(
        name = "Conductores",
        description = "Operaciones para la gestión de conductores"
)
@ApiResponse(
        responseCode = "401",
        description = "Token ausente o inválido",
        content = @Content(
                mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ProblemDetail.class)
        )
)
@ApiResponse(
        responseCode = "500",
        description = "Error interno",
        content = @Content(
                mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ProblemDetail.class)
        )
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
    @ApiResponse(
            responseCode = "201",
            description = "Conductor registrado",
            headers = @Header(name = "Location", description = "URI del conductor creado")
    )
    @ApiResponse(
            responseCode = "400",
            description = "Cuerpo o campos inválidos",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)
            )
    )
    @ApiResponse(
            responseCode = "409",
            description = "Número de licencia duplicado",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)
            )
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
    @ApiResponse(responseCode = "200", description = "Conductores activos, lista vacía si no hay")
    @GetMapping
    public ResponseEntity<List<DriverResponse>> findAllActive() {

        return ResponseEntity.ok(driverService.findAllActive());
    }

    @Operation(
            summary = "Consultar conductor por ID",
            description = "Devuelve un conductor activo o inactivo por su UUID"
    )
    @ApiResponse(responseCode = "200", description = "Conductor encontrado")
    @ApiResponse(
            responseCode = "400",
            description = "UUID mal formado",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)
            )
    )
    @ApiResponse(
            responseCode = "404",
            description = "El conductor no existe",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)
            )
    )
    @GetMapping("/{id}")
    public ResponseEntity<DriverResponse> findById(
            @PathVariable UUID id
    ) {

        return ResponseEntity.ok(driverService.findById(id));
    }
}
