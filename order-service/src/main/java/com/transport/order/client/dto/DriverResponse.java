package com.transport.order.client.dto;

import java.util.UUID;

public record DriverResponse(
        UUID id,
        String name,
        String licenseNumber,
        Boolean active
) {
}
