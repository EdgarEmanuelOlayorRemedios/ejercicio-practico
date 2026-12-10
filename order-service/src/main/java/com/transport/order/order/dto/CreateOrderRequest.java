package com.transport.order.order.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateOrderRequest(
        @NotNull(message = "El origen es obligatorio")
        @Pattern(regexp = NOT_BLANK, message = "El origen es obligatorio")
        @Size(max = 255, message = "El origen no debe superar los 255 caracteres")
        String origin,

        @NotNull(message = "El destino es obligatorio")
        @Pattern(regexp = NOT_BLANK, message = "El destino es obligatorio")
        @Size(max = 255, message = "El destino no debe superar los 255 caracteres")
        String destination
) {
    private static final String NOT_BLANK = "(?Us)\\s*+\\S.*";
}
