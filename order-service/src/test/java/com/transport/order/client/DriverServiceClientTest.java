package com.transport.order.client;

import com.transport.order.client.dto.DriverResponse;
import com.transport.order.client.exception.DriverServiceInvalidResponseException;
import com.transport.order.client.exception.DriverServiceTimeoutException;
import com.transport.order.client.exception.DriverServiceUnavailableException;
import com.transport.order.common.config.DriverClientConfig;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class DriverServiceClientTest {

    private static final String BASE_URL = "http://driver-service:8082";
    private static final UUID DRIVER_ID = UUID.fromString("a1b2c3d4-0000-4000-8000-000000000001");
    private static final String DRIVER_URL = BASE_URL + "/api/v1/drivers/" + DRIVER_ID;
    private static final String TOKEN = "token-de-prueba";
    private static final String DRIVER_JSON = """
            {"id":"a1b2c3d4-0000-4000-8000-000000000001","name":"Juan Pérez","licenseNumber":"LIC-2026-0001","active":true}
            """;

    private MockRestServiceServer server;
    private DriverServiceClient driverServiceClient;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder()
                .baseUrl(BASE_URL)
                .requestInterceptor(new BearerTokenRelayInterceptor());
        server = MockRestServiceServer.bindTo(builder).build();
        DriverClient driverClient = new DriverClientConfig().driverClient(builder.build());
        driverServiceClient = new DriverServiceClient(driverClient);
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldReturnActiveDriverAndRelayCallerBearerToken() {
        authenticateWith(TOKEN);
        server.expect(requestTo(DRIVER_URL))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer " + TOKEN))
                .andRespond(withSuccess(DRIVER_JSON, MediaType.APPLICATION_JSON));

        Optional<DriverResponse> driver = driverServiceClient.findById(DRIVER_ID);

        assertThat(driver).isPresent();
        assertThat(driver.get().id()).isEqualTo(DRIVER_ID);
        assertThat(driver.get().active()).isTrue();
        server.verify();
    }

    @Test
    void shouldReturnEmptyWhenRemoteDriverDoesNotExist() {
        authenticateWith(TOKEN);
        server.expect(requestTo(DRIVER_URL))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        Optional<DriverResponse> driver = driverServiceClient.findById(DRIVER_ID);

        assertThat(driver).isEmpty();
    }

    @Test
    void shouldReportInvalidResponseWhenRemoteFailsWithServerError() {
        authenticateWith(TOKEN);
        server.expect(requestTo(DRIVER_URL))
                .andRespond(withServerError());

        assertThatThrownBy(() -> driverServiceClient.findById(DRIVER_ID))
                .isInstanceOf(DriverServiceInvalidResponseException.class);
    }

    @Test
    void shouldReportInvalidResponseWhenRemoteRejectsToken() {
        authenticateWith(TOKEN);
        server.expect(requestTo(DRIVER_URL))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED));

        assertThatThrownBy(() -> driverServiceClient.findById(DRIVER_ID))
                .isInstanceOf(DriverServiceInvalidResponseException.class);
    }

    @Test
    void shouldReportInvalidResponseWhenActiveFlagIsMissing() {
        authenticateWith(TOKEN);
        server.expect(requestTo(DRIVER_URL))
                .andRespond(withSuccess("""
                        {"id":"a1b2c3d4-0000-4000-8000-000000000001","name":"Juan Pérez","licenseNumber":"LIC-2026-0001"}
                        """, MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> driverServiceClient.findById(DRIVER_ID))
                .isInstanceOf(DriverServiceInvalidResponseException.class);
    }

    @Test
    void shouldReportInvalidResponseWhenRemoteIdDoesNotMatchRequestedId() {
        authenticateWith(TOKEN);
        server.expect(requestTo(DRIVER_URL))
                .andRespond(withSuccess("""
                        {"id":"ffffffff-0000-4000-8000-000000000009","name":"Ana","licenseNumber":"LIC-9","active":true}
                        """, MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> driverServiceClient.findById(DRIVER_ID))
                .isInstanceOf(DriverServiceInvalidResponseException.class);
    }

    @Test
    void shouldReportUnavailableWhenRemoteConnectionIsRefused() {
        authenticateWith(TOKEN);
        server.expect(requestTo(DRIVER_URL))
                .andRespond(withException(new ConnectException("Connection refused")));

        assertThatThrownBy(() -> driverServiceClient.findById(DRIVER_ID))
                .isInstanceOf(DriverServiceUnavailableException.class);
    }

    @Test
    void shouldReportTimeoutWhenRemoteDoesNotRespondInTime() {
        authenticateWith(TOKEN);
        server.expect(requestTo(DRIVER_URL))
                .andRespond(withException(new SocketTimeoutException("Read timed out")));

        assertThatThrownBy(() -> driverServiceClient.findById(DRIVER_ID))
                .isInstanceOf(DriverServiceTimeoutException.class);
    }

    private void authenticateWith(String tokenValue) {
        Jwt jwt = Jwt.withTokenValue(tokenValue)
                .header("alg", "RS256")
                .claim("sub", "demo")
                .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
    }
}
