package com.transport.driver.controller;

import com.transport.driver.dto.CreateDriverRequest;
import com.transport.driver.dto.DriverResponse;
import com.transport.driver.service.DriverService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/drivers")
public class DriverController {

    private final DriverService driverService;

    public DriverController(DriverService driverService) {
        this.driverService = driverService;
    }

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

    @GetMapping
    public ResponseEntity<List<DriverResponse>> findAllActive() {

        return ResponseEntity.ok(driverService.findAllActive());
    }

    @GetMapping("/{id}")
    public ResponseEntity<DriverResponse> findById(
            @PathVariable UUID id
    ) {

        return ResponseEntity.ok(driverService.findById(id));
    }
}
