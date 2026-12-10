package com.transport.order.client;

import com.transport.order.client.dto.DriverResponse;
import com.transport.order.client.exception.DriverServiceInvalidResponseException;
import com.transport.order.client.exception.DriverServiceTimeoutException;
import com.transport.order.client.exception.DriverServiceUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.net.SocketTimeoutException;
import java.util.Optional;
import java.util.UUID;

@Component
public class DriverServiceClient {

    private static final Logger log = LoggerFactory.getLogger(DriverServiceClient.class);

    private final DriverClient driverClient;

    public DriverServiceClient(DriverClient driverClient) {
        this.driverClient = driverClient;
    }

    public Optional<DriverResponse> findById(UUID driverId) {
        DriverResponse driver;

        try {
            driver = driverClient.findById(driverId);
        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode().value() == HttpStatus.NOT_FOUND.value()) {
                return Optional.empty();
            }
            logFailure(driverId, "remote_status_" + exception.getStatusCode().value());
            throw new DriverServiceInvalidResponseException();
        } catch (ResourceAccessException exception) {
            if (exception.getCause() instanceof SocketTimeoutException) {
                logFailure(driverId, "timeout");
                throw new DriverServiceTimeoutException();
            }
            logFailure(driverId, "unreachable");
            throw new DriverServiceUnavailableException();
        } catch (RestClientException exception) {
            logFailure(driverId, "unreadable_body");
            throw new DriverServiceInvalidResponseException();
        }

        if (isInvalid(driverId, driver)) {
            logFailure(driverId, "invalid_body");
            throw new DriverServiceInvalidResponseException();
        }

        return Optional.of(driver);
    }

    private boolean isInvalid(UUID driverId, DriverResponse driver) {
        return driver == null
                || !driverId.equals(driver.id())
                || driver.name() == null
                || driver.licenseNumber() == null
                || driver.active() == null;
    }

    private void logFailure(UUID driverId, String reason) {
        log.atWarn()
                .addKeyValue("event", "driver.lookup.failed")
                .addKeyValue("driverId", driverId)
                .addKeyValue("reason", reason)
                .log("Consulta a driver-service fallida");
    }
}
