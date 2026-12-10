package com.transport.order.assignment.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record CreateAssignmentRequest(
        @NotNull(message = "El conductor es obligatorio")
        UUID driverId
) {
}
