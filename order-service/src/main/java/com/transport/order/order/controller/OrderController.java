package com.transport.order.order.controller;

import com.transport.order.order.dto.CreateOrderRequest;
import com.transport.order.order.dto.OrderFilter;
import com.transport.order.order.dto.OrderResponse;
import com.transport.order.order.dto.PageResponse;
import com.transport.order.order.dto.UpdateOrderStatusRequest;
import com.transport.order.order.model.OrderStatus;
import com.transport.order.order.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.time.Instant;
import java.util.UUID;

@Tag(
        name = "Órdenes",
        description = "Operaciones para la gestión de órdenes de transporte"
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
@RequestMapping("/api/v1/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @Operation(
            summary = "Registrar orden",
            description = "Registra una orden de transporte en estado CREATED"
    )
    @ApiResponse(
            responseCode = "201",
            description = "Orden registrada",
            headers = @Header(
                    name = "Location",
                    description = "URI de la orden creada"
            )
    )
    @ApiResponse(
            responseCode = "400",
            description = "Cuerpo o campos inválidos",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)
            )
    )
    @PostMapping
    public ResponseEntity<OrderResponse> create(
            @Valid @RequestBody CreateOrderRequest request
    ) {

        OrderResponse response = orderService.create(request);

        URI location = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(response.id())
                .toUri();

        return ResponseEntity.created(location).body(response);
    }

    @Operation(
            summary = "Consultar orden por ID",
            description = "Devuelve una orden por su UUID"
    )
    @ApiResponse(responseCode = "200", description = "Orden encontrada")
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
            description = "La orden no existe",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)
            )
    )
    @GetMapping("/{id}")
    public ResponseEntity<OrderResponse> findById(
            @PathVariable UUID id
    ) {

        return ResponseEntity.ok(orderService.findById(id));
    }

    @Operation(
            summary = "Buscar órdenes",
            description = "Devuelve una página de órdenes que cumplen todos los filtros indicados"
    )
    @ApiResponse(responseCode = "200", description = "Página de órdenes")
    @ApiResponse(
            responseCode = "400",
            description = "Parámetros o criterios de búsqueda inválidos",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)
            )
    )
    @GetMapping
    public ResponseEntity<PageResponse<OrderResponse>> search(
            @Parameter(description = "Estado exacto")
            @RequestParam(required = false) OrderStatus status,
            @Parameter(description = "Texto contenido en el origen, sin distinguir mayúsculas")
            @RequestParam(required = false) String origin,
            @Parameter(description = "Texto contenido en el destino, sin distinguir mayúsculas")
            @RequestParam(required = false) String destination,
            @Parameter(description = "Fecha de creación mínima, inclusiva, en formato ISO-8601")
            @RequestParam(required = false) Instant createdFrom,
            @Parameter(description = "Fecha de creación máxima, exclusiva, en formato ISO-8601")
            @RequestParam(required = false) Instant createdTo,
            @Parameter(description = "Número de página, desde 0")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Elementos por página, entre 1 y 100")
            @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "campo,dirección. Campos: createdAt, updatedAt, status, origin, destination. Dirección: asc o desc")
            @RequestParam(defaultValue = "createdAt,desc") String sort
    ) {

        OrderFilter filter = new OrderFilter(
                status, origin, destination, createdFrom, createdTo
        );

        return ResponseEntity.ok(
                orderService.search(filter, page, size, sort)
        );
    }

    @Operation(
            summary = "Cambiar estado",
            description = "Aplica una transición válida. Repetir el estado actual no modifica la orden"
    )
    @ApiResponse(responseCode = "200", description = "Estado actualizado o sin cambios")
    @ApiResponse(
            responseCode = "400",
            description = "UUID, cuerpo o estado inválidos",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)
            )
    )
    @ApiResponse(
            responseCode = "404",
            description = "La orden no existe",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)
            )
    )
    @ApiResponse(
            responseCode = "409",
            description = "Transición no permitida",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)
            )
    )
    @PatchMapping("/{id}/status")
    public ResponseEntity<OrderResponse> changeStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateOrderStatusRequest request
    ) {

        return ResponseEntity.ok(orderService.changeStatus(id, request));
    }
}
