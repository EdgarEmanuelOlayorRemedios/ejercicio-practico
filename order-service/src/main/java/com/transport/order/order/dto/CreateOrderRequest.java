package com.transport.order.order.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateOrderRequest(
        @NotBlank(message = "El origen es obligatorio")
        @Size(max = 255, message = "El origen no debe superar los 255 caracteres")
        String origin,

        @NotBlank(message = "El destino es obligatorio")
        @Size(max = 255, message = "El destino no debe superar los 255 caracteres")
        String destination
) {
}
