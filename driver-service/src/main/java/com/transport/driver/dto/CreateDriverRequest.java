package com.transport.driver.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateDriverRequest(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 150, message = "El nombre no debe superar los 150 caracteres")
        String name,

        @NotBlank(message = "El número de licencia es obligatorio")
        @Size(max = 50, message = "La licencia no debe superar los 50 caracteres")
        String licenseNumber,
        Boolean active
) {
}
