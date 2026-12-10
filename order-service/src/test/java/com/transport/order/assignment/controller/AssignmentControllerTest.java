package com.transport.order.assignment.controller;

import com.transport.order.assignment.dto.AssignmentDetailsResponse;
import com.transport.order.assignment.dto.AssignmentResponse;
import com.transport.order.assignment.dto.CreateAssignmentRequest;
import com.transport.order.assignment.exception.AssignmentAlreadyExistsException;
import com.transport.order.assignment.exception.AssignmentNotFoundException;
import com.transport.order.assignment.exception.DriverInactiveException;
import com.transport.order.assignment.exception.DriverNotFoundException;
import com.transport.order.assignment.exception.OrderNotAssignableException;
import com.transport.order.assignment.service.AssignmentService;
import com.transport.order.client.exception.DriverServiceInvalidResponseException;
import com.transport.order.client.exception.DriverServiceTimeoutException;
import com.transport.order.client.exception.DriverServiceUnavailableException;
import com.transport.order.order.exception.OrderNotFoundException;
import com.transport.order.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AssignmentController.class)
@Import(SecurityConfig.class)
class AssignmentControllerTest {

    private static final String URL = "/api/v1/orders/{id}/assignment";
    private static final UUID ORDER_ID = UUID.fromString("f11c0e22-8cab-4dac-8af0-b7fd6ebd12e1");
    private static final UUID DRIVER_ID = UUID.fromString("a1b2c3d4-0000-4000-8000-000000000001");
    private static final String BODY = "{\"driverId\":\"a1b2c3d4-0000-4000-8000-000000000001\"}";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AssignmentService assignmentService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void shouldReturnUnauthorizedWithoutToken() throws Exception {

        mockMvc.perform(post(URL, ORDER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTHENTICATION_ERROR"));

        verifyNoInteractions(assignmentService);
    }

    @Test
    void shouldCreateAssignment() throws Exception {

        when(assignmentService.assign(ORDER_ID, new CreateAssignmentRequest(DRIVER_ID)))
                .thenReturn(response());

        mockMvc.perform(authenticatedPost(BODY))
                .andExpect(status().isCreated())
                .andExpect(header().string(
                        "Location",
                        "http://localhost/api/v1/orders/" + ORDER_ID + "/assignment"
                ))
                .andExpect(jsonPath("$.driverId").value(DRIVER_ID.toString()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"driverId\":\"abc\"}", ""})
    void shouldRejectInvalidBody(String body) throws Exception {

        mockMvc.perform(authenticatedPost(body))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(assignmentService);
    }

    @ParameterizedTest
    @MethodSource("failures")
    void shouldMapFailureToProblemDetail(
            RuntimeException failure,
            int expectedStatus,
            String expectedCode
    ) throws Exception {

        when(assignmentService.assign(any(), any())).thenThrow(failure);

        mockMvc.perform(authenticatedPost(BODY))
                .andExpect(status().is(expectedStatus))
                .andExpect(jsonPath("$.code").value(expectedCode));
    }

    @Test
    void shouldFindAssignment() throws Exception {

        when(assignmentService.findByOrderId(ORDER_ID)).thenReturn(new AssignmentDetailsResponse(
                UUID.randomUUID(), ORDER_ID, DRIVER_ID, Instant.parse("2026-12-10T10:00:00Z"), List.of()
        ));

        mockMvc.perform(get(URL, ORDER_ID).with(jwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderId").value(ORDER_ID.toString()))
                .andExpect(jsonPath("$.attachments").isEmpty());
    }

    @Test
    void shouldReturnNotFoundWhenOrderHasNoAssignment() throws Exception {

        when(assignmentService.findByOrderId(ORDER_ID))
                .thenThrow(new AssignmentNotFoundException(ORDER_ID));

        mockMvc.perform(get(URL, ORDER_ID).with(jwt()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ASSIGNMENT_NOT_FOUND"));
    }

    private static Stream<Arguments> failures() {
        return Stream.of(
                Arguments.of(new OrderNotFoundException(ORDER_ID), 404, "ORDER_NOT_FOUND"),
                Arguments.of(new DriverNotFoundException(DRIVER_ID), 404, "DRIVER_NOT_FOUND"),
                Arguments.of(new OrderNotAssignableException(ORDER_ID), 409, "ORDER_NOT_ASSIGNABLE"),
                Arguments.of(new AssignmentAlreadyExistsException(ORDER_ID), 409, "ASSIGNMENT_ALREADY_EXISTS"),
                Arguments.of(new DriverInactiveException(DRIVER_ID), 409, "DRIVER_INACTIVE"),
                Arguments.of(new DriverServiceInvalidResponseException(), 502, "DRIVER_SERVICE_INVALID_RESPONSE"),
                Arguments.of(new DriverServiceUnavailableException(), 503, "DRIVER_SERVICE_UNAVAILABLE"),
                Arguments.of(new DriverServiceTimeoutException(), 504, "DRIVER_SERVICE_TIMEOUT")
        );
    }

    private MockHttpServletRequestBuilder authenticatedPost(String body) {
        return post(URL, ORDER_ID)
                .with(jwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body);
    }

    private AssignmentResponse response() {
        return new AssignmentResponse(
                UUID.randomUUID(), ORDER_ID, DRIVER_ID, Instant.parse("2026-12-10T10:00:00Z")
        );
    }
}
