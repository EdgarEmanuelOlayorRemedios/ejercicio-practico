package com.transport.order.attachment.controller;

import com.transport.order.attachment.dto.AttachmentResponse;
import com.transport.order.attachment.service.AttachmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@Tag(
        name = "Adjuntos",
        description = "Documentos PDF e imágenes de una asignación"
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
        responseCode = "404",
        description = "La asignación no existe",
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
@RequestMapping("/api/v1/assignments/{id}/attachments")
public class AttachmentController {

    private final AttachmentService attachmentService;

    public AttachmentController(AttachmentService attachmentService) {
        this.attachmentService = attachmentService;
    }

    @Operation(
            summary = "Adjuntar archivo",
            description = "Carga un PDF, PNG o JPG de hasta 10 MB en la parte file"
    )
    @ApiResponse(responseCode = "201", description = "Archivo registrado")
    @ApiResponse(
            responseCode = "400",
            description = "Archivo ausente o vacío",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)
            )
    )
    @ApiResponse(
            responseCode = "409",
            description = "La orden está cancelada",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)
            )
    )
    @ApiResponse(
            responseCode = "413",
            description = "Archivo o petición demasiado grandes",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)
            )
    )
    @ApiResponse(
            responseCode = "415",
            description = "Formato no admitido",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)
            )
    )
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<AttachmentResponse> upload(
            @PathVariable UUID id,
            @RequestPart("file") MultipartFile file
    ) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(attachmentService.upload(id, file));
    }

    @Operation(
            summary = "Consultar adjuntos",
            description = "Devuelve los metadatos de los archivos de una asignación"
    )
    @ApiResponse(responseCode = "200", description = "Lista de adjuntos, vacía si no hay")
    @GetMapping
    public ResponseEntity<List<AttachmentResponse>> findByAssignmentId(
            @PathVariable UUID id
    ) {

        return ResponseEntity.ok(attachmentService.findByAssignmentId(id));
    }
}
