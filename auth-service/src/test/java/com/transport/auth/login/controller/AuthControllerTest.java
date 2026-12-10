package com.transport.auth.login.controller;

import com.transport.auth.login.dto.LoginRequest;
import com.transport.auth.login.dto.TokenResponse;
import com.transport.auth.login.service.LoginService;
import com.transport.auth.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@Import(SecurityConfig.class)
class AuthControllerTest {

    private static final String URL = "/api/v1/auth/login";
    private static final String BODY = "{\"username\":\"demo\",\"password\":\"secret\"}";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private LoginService loginService;

    @Test
    void shouldReturnTokenWithoutPreviousAuthentication() throws Exception {

        when(loginService.login(new LoginRequest("demo", "secret")))
                .thenReturn(new TokenResponse("jwt", "Bearer", 900));

        mockMvc.perform(login(BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("jwt"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(900));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}",
            "{\"username\":\"demo\",\"password\":\" \"}",
            "{\"username\":\"\",\"password\":\"secret\"}",
            "not-json",
            ""
    })
    void shouldRejectInvalidBody(String body) throws Exception {

        mockMvc.perform(login(body))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(loginService);
    }

    @Test
    void shouldRejectUnsupportedContentType() throws Exception {

        mockMvc.perform(post(URL).contentType(MediaType.TEXT_PLAIN).content(BODY))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.code").value("UNSUPPORTED_MEDIA_TYPE"));
    }

    @ParameterizedTest
    @MethodSource("failures")
    void shouldMapFailureToProblemDetail(
            RuntimeException failure,
            int expectedStatus,
            String expectedCode
    ) throws Exception {

        when(loginService.login(any())).thenThrow(failure);

        mockMvc.perform(login(BODY))
                .andExpect(status().is(expectedStatus))
                .andExpect(jsonPath("$.code").value(expectedCode));
    }

    private static Stream<Arguments> failures() {
        return Stream.of(
                Arguments.of(new BadCredentialsException("x"), 401, "AUTHENTICATION_ERROR"),
                Arguments.of(new DisabledException("x"), 401, "AUTHENTICATION_ERROR"),
                Arguments.of(new InternalAuthenticationServiceException("x"), 500, "INTERNAL_ERROR"),
                Arguments.of(new IllegalStateException("x"), 500, "INTERNAL_ERROR")
        );
    }

    private MockHttpServletRequestBuilder login(String body) {
        return post(URL).contentType(MediaType.APPLICATION_JSON).content(body);
    }
}
