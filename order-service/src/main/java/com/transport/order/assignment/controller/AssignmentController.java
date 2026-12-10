package com.transport.order.assignment.controller;

import com.transport.order.assignment.dto.AssignmentDetailsResponse;
import com.transport.order.assignment.dto.AssignmentResponse;
import com.transport.order.assignment.dto.CreateAssignmentRequest;
import com.transport.order.assignment.service.AssignmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

@Tag(
        name = "Asignaciones",
        description = "Asignación de conductores a órdenes de transporte"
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
@RequestMapping("/api/v1/orders/{id}/assignment")
public class AssignmentController {

    private final AssignmentService assignmentService;

    public AssignmentController(AssignmentService assignmentService) {
        this.assignmentService = assignmentService;
    }

    @Operation(
            summary = "Asignar conductor",
            description = "Asigna un conductor activo a una orden en estado CREATED"
    )
    @ApiResponse(
            responseCode = "201",
            description = "Conductor asignado",
            headers = @Header(name = "Location", description = "URI de la asignación")
    )
    @ApiResponse(
            responseCode = "400",
            description = "UUID o cuerpo inválidos",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)
            )
    )
    @ApiResponse(
            responseCode = "404",
            description = "La orden o el conductor no existen",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)
            )
    )
    @ApiResponse(
            responseCode = "409",
            description = "Orden no asignable, ya asignada o conductor inactivo",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)
            )
    )
    @ApiResponse(
            responseCode = "502",
            description = "Respuesta inválida del servicio de conductores",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)
            )
    )
    @ApiResponse(
            responseCode = "503",
            description = "Servicio de conductores no disponible",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)
            )
    )
    @ApiResponse(
            responseCode = "504",
            description = "El servicio de conductores no respondió a tiempo",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)
            )
    )
    @PostMapping
    public ResponseEntity<AssignmentResponse> assign(
            @PathVariable UUID id,
            @Valid @RequestBody CreateAssignmentRequest request
    ) {

        AssignmentResponse response = assignmentService.assign(id, request);

        URI location = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .build()
                .toUri();

        return ResponseEntity.created(location).body(response);
    }

    @Operation(
            summary = "Consultar asignación",
            description = "Devuelve la asignación de una orden y los metadatos de sus adjuntos"
    )
    @ApiResponse(responseCode = "200", description = "Asignación encontrada")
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
            description = "La orden o su asignación no existen",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)
            )
    )
    @GetMapping
    public ResponseEntity<AssignmentDetailsResponse> findByOrderId(
            @PathVariable UUID id
    ) {

        return ResponseEntity.ok(assignmentService.findByOrderId(id));
    }
}
