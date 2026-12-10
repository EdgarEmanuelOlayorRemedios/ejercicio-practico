package com.transport.order.client;

import com.transport.order.client.dto.DriverResponse;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

import java.util.UUID;

@HttpExchange("/api/v1/drivers")
public interface DriverClient {

    @GetExchange("/{id}")
    DriverResponse findById(@PathVariable("id") UUID id);
}
