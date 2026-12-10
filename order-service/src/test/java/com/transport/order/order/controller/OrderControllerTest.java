package com.transport.order.order.controller;

import com.transport.order.order.dto.CreateOrderRequest;
import com.transport.order.order.dto.OrderFilter;
import com.transport.order.order.dto.OrderResponse;
import com.transport.order.order.dto.PageResponse;
import com.transport.order.order.dto.UpdateOrderStatusRequest;
import com.transport.order.order.exception.InvalidOrderTransitionException;
import com.transport.order.order.exception.InvalidSearchCriteriaException;
import com.transport.order.order.exception.OrderNotFoundException;
import com.transport.order.order.model.OrderStatus;
import com.transport.order.order.service.OrderService;
import com.transport.order.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OrderController.class)
@Import(SecurityConfig.class)
class OrderControllerTest {

    private static final String BASE_URL = "/api/v1/orders";
    private static final Instant NOW =
            Instant.parse("2026-12-10T10:00:00Z");

    private final UUID id = UUID.randomUUID();

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OrderService orderService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void shouldReturnUnauthorizedWithoutToken() throws Exception {

        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTHENTICATION_ERROR"));

        verifyNoInteractions(orderService);
    }

    @Test
    void shouldCreateOrder() throws Exception {

        when(orderService.create(
                new CreateOrderRequest("Ciudad de México", "Puebla")
        )).thenReturn(response(OrderStatus.CREATED));

        mockMvc.perform(authenticatedPost("""
                        {"origin":"Ciudad de México","destination":"Puebla"}
                        """))
                .andExpect(status().isCreated())
                .andExpect(header().string(
                        "Location", "http://localhost" + BASE_URL + "/" + id
                ))
                .andExpect(jsonPath("$.status").value("CREATED"))
                .andExpect(jsonPath("$.createdAt")
                        .value("2026-12-10T10:00:00Z"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "\\u2003"})
    void shouldRejectBlankOrigin(String origin) throws Exception {

        mockMvc.perform(authenticatedPost(
                        "{\"origin\":\"" + origin + "\",\"destination\":\"Puebla\"}"
                ))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].field").value("origin"));

        verifyNoInteractions(orderService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"{", "{\"status\":\"UNKNOWN\"}"})
    void shouldRejectUnreadableStatusBody(String body) throws Exception {

        mockMvc.perform(authenticatedPatch(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST_BODY"));

        verifyNoInteractions(orderService);
    }

    @Test
    void shouldFindOrderById() throws Exception {

        when(orderService.findById(id))
                .thenReturn(response(OrderStatus.CREATED));

        mockMvc.perform(get(BASE_URL + "/{id}", id).with(jwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()));
    }

    @Test
    void shouldReturnNotFound() throws Exception {

        when(orderService.findById(id))
                .thenThrow(new OrderNotFoundException(id));

        mockMvc.perform(get(BASE_URL + "/{id}", id).with(jwt()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON
                ))
                .andExpect(jsonPath("$.code").value("ORDER_NOT_FOUND"))
                .andExpect(jsonPath("$.instance").value(BASE_URL + "/" + id));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/not-a-uuid",
            "?status=UNKNOWN",
            "?createdFrom=yesterday",
            "?page=first"
    })
    void shouldRejectMalformedParameters(String suffix) throws Exception {

        mockMvc.perform(get(BASE_URL + suffix).with(jwt()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"));

        verifyNoInteractions(orderService);
    }

    @Test
    void shouldSearchWithDefaultPagination() throws Exception {

        when(orderService.search(
                new OrderFilter(null, null, null, null, null),
                0, 20, "createdAt,desc"
        )).thenReturn(page());

        mockMvc.perform(get(BASE_URL).with(jwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(id.toString()))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void shouldBindSearchParameters() throws Exception {

        when(orderService.search(
                new OrderFilter(
                        OrderStatus.CREATED, "mex", "pue",
                        NOW, NOW.plusSeconds(60)
                ),
                1, 5, "origin,asc"
        )).thenReturn(page());

        mockMvc.perform(get(BASE_URL)
                        .param("status", "CREATED")
                        .param("origin", "mex")
                        .param("destination", "pue")
                        .param("createdFrom", "2026-12-10T10:00:00Z")
                        .param("createdTo", "2026-12-10T10:01:00Z")
                        .param("page", "1")
                        .param("size", "5")
                        .param("sort", "origin,asc")
                        .with(jwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void shouldRejectInvalidSearchCriteria() throws Exception {

        when(orderService.search(any(), any(Integer.class), any(Integer.class), any()))
                .thenThrow(new InvalidSearchCriteriaException("inválido"));

        mockMvc.perform(get(BASE_URL).param("size", "101").with(jwt()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_SEARCH_CRITERIA"));
    }

    @Test
    void shouldChangeStatus() throws Exception {

        when(orderService.changeStatus(
                id, new UpdateOrderStatusRequest(OrderStatus.CANCELLED)
        )).thenReturn(response(OrderStatus.CANCELLED));

        mockMvc.perform(authenticatedPatch("{\"status\":\"CANCELLED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    void shouldReturnConflictOnForbiddenTransition() throws Exception {

        when(orderService.changeStatus(any(), any()))
                .thenThrow(new InvalidOrderTransitionException("no permitida"));

        mockMvc.perform(authenticatedPatch("{\"status\":\"DELIVERED\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_ORDER_TRANSITION"));
    }

    @Test
    void shouldHideUnexpectedErrorDetails() throws Exception {

        when(orderService.findById(id))
                .thenThrow(new IllegalStateException("secret"));

        mockMvc.perform(get(BASE_URL + "/{id}", id).with(jwt()))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.detail").value(
                        "Ocurrió un error interno al procesar la petición"
                ));
    }

    private MockHttpServletRequestBuilder authenticatedPost(String body) {
        return post(BASE_URL)
                .with(jwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body);
    }

    private MockHttpServletRequestBuilder authenticatedPatch(String body) {
        return patch(BASE_URL + "/{id}/status", id)
                .with(jwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body);
    }

    private PageResponse<OrderResponse> page() {
        return new PageResponse<>(
                List.of(response(OrderStatus.CREATED)), 0, 20, 1, 1
        );
    }

    private OrderResponse response(OrderStatus orderStatus) {
        return new OrderResponse(
                id, orderStatus, "Ciudad de México", "Puebla", NOW, NOW
        );
    }
}
