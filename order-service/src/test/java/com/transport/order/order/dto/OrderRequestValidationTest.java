package com.transport.order.order.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderRequestValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    @Test
    void shouldAcceptValidCreateRequest() {

        CreateOrderRequest request =
                new CreateOrderRequest("Ciudad de México", "Puebla");

        assertTrue(validator.validate(request).isEmpty());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void shouldRejectMissingOrigin(String origin) {

        CreateOrderRequest request =
                new CreateOrderRequest(origin, "Puebla");

        assertEquals(Set.of("origin"), invalidFields(request));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void shouldRejectMissingDestination(String destination) {

        CreateOrderRequest request =
                new CreateOrderRequest("Ciudad de México", destination);

        assertEquals(Set.of("destination"), invalidFields(request));
    }

    @Test
    void shouldAcceptLocationsWithMaximumLength() {

        String location = "a".repeat(255);

        CreateOrderRequest request =
                new CreateOrderRequest(location, location);

        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    void shouldRejectLocationsExceedingMaximumLength() {

        String location = "a".repeat(256);

        CreateOrderRequest request =
                new CreateOrderRequest(location, location);

        assertEquals(
                Set.of("origin", "destination"),
                invalidFields(request)
        );
    }

    @Test
    void shouldRejectMissingStatus() {

        UpdateOrderStatusRequest request =
                new UpdateOrderStatusRequest(null);

        assertEquals(Set.of("status"), invalidFields(request));
    }

    private <T> Set<String> invalidFields(T request) {

        return validator.validate(request)
                .stream()
                .map(violation -> violation.getPropertyPath().toString())
                .collect(Collectors.toSet());
    }
}
