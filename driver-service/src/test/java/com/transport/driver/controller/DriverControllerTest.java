package com.transport.driver.controller;

import com.transport.driver.dto.CreateDriverRequest;
import com.transport.driver.dto.DriverResponse;
import com.transport.driver.exception.DriverNotFoundException;
import com.transport.driver.exception.DuplicateLicenseException;
import com.transport.driver.security.SecurityConfig;
import com.transport.driver.service.DriverService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(DriverController.class)
@Import(SecurityConfig.class)
public class DriverControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DriverService driverService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    private static final String BASE_URL = "/api/v1/drivers";

    @Test
    void shouldReturnUnauthorizedWithoutToken() throws Exception {

        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(
                        "WWW-Authenticate", "Bearer"
                ))
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON
                ))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.code")
                        .value("AUTHENTICATION_ERROR"));

        verifyNoInteractions(driverService);
    }
    @Test
    void shouldRejectInvalidToken() throws Exception {

        when(jwtDecoder.decode("invalid-token"))
                .thenThrow(
                        new org.springframework.security.oauth2.jwt.BadJwtException(
                                "Invalid token"
                        )
                );

        mockMvc.perform(get(BASE_URL)
                        .header(
                                "Authorization",
                                "Bearer invalid-token"
                        ))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code")
                        .value("AUTHENTICATION_ERROR"));

        verifyNoInteractions(driverService);
    }

    @Test
    void shouldCreateDriver() throws Exception {

        UUID id = UUID.randomUUID();

        DriverResponse response = new DriverResponse(
                id, "Julanito de Tal", "LIC-001", true
        );

        when(driverService.create(any(CreateDriverRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post(BASE_URL)
                        .with(jwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "Julanito de Tal",
                                    "licenseNumber": "LIC-001"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string(
                        "Location",
                        "http://localhost" + BASE_URL + "/" + id
                ))
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void shouldRejectInvalidRequest() throws Exception {

        mockMvc.perform(post(BASE_URL)
                        .with(jwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "",
                                    "licenseNumber": ""
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors.length()")
                        .value(2));

        verifyNoInteractions(driverService);
    }

    @Test
    void shouldReturnConflictForDuplicateLicense() throws Exception {

        when(driverService.create(any(CreateDriverRequest.class)))
                .thenThrow(new DuplicateLicenseException());

        mockMvc.perform(post(BASE_URL)
                        .with(jwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "Julanito de Tal",
                                    "licenseNumber": "LIC-001"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value("DUPLICATE_LICENSE"));
    }

    @Test
    void shouldReturnDriverById() throws Exception {

        UUID id = UUID.randomUUID();

        when(driverService.findById(id))
                .thenReturn(new DriverResponse(
                        id, "JJulanito de Tal", "LIC-001", false
                ));

        mockMvc.perform(get(BASE_URL + "/" + id)
                        .with(jwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.active").value(false));
    }

    @Test
    void shouldReturnNotFound() throws Exception {

        UUID id = UUID.randomUUID();

        when(driverService.findById(id))
                .thenThrow(new DriverNotFoundException(id));

        mockMvc.perform(get(BASE_URL + "/" + id)
                        .with(jwt()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code")
                        .value("DRIVER_NOT_FOUND"));
    }

    @Test
    void shouldRejectInvalidUuid() throws Exception {

        mockMvc.perform(get(BASE_URL + "/invalid-id")
                        .with(jwt()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_PARAMETER"));

        verifyNoInteractions(driverService);
    }

    @Test
    void shouldReturnActiveDrivers() throws Exception {

        when(driverService.findAllActive())
                .thenReturn(List.of(
                        new DriverResponse(
                                UUID.randomUUID(),
                                "Julanito de Tal",
                                "LIC-001",
                                true
                        )
                ));

        mockMvc.perform(get(BASE_URL)
                        .with(jwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].active").value(true));
    }
}
