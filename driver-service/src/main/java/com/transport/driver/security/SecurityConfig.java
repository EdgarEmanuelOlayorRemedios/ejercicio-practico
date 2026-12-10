package com.transport.driver.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            ObjectMapper objectMapper
    ) throws Exception {

        AuthenticationEntryPoint entryPoint =
                authenticationEntryPoint(objectMapper);

        AccessDeniedHandler deniedHandler =
                accessDeniedHandler(objectMapper);

        return http
                .csrf(AbstractHttpConfigurer::disable)

                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/actuator/health",
                                "/swagger-ui.html",
                                "/swagger-ui/**",
                                "/v3/api-docs",
                                "/v3/api-docs/**"
                        ).permitAll()
                        .anyRequest().authenticated()
                )

                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(deniedHandler)
                )

                .oauth2ResourceServer(oauth -> oauth
                        .jwt(Customizer.withDefaults())
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(deniedHandler)
                )

                .build();
    }

    private AuthenticationEntryPoint authenticationEntryPoint(
            ObjectMapper objectMapper
    ) {

        BearerTokenAuthenticationEntryPoint delegate =
                new BearerTokenAuthenticationEntryPoint();

        return (request, response, exception) -> {

            delegate.commence(request, response, exception);

            writeProblem(
                    response,
                    objectMapper,
                    "Error de autenticación",
                    "Se requiere un token de acceso válido",
                    "AUTHENTICATION_ERROR",
                    request.getRequestURI()
            );
        };
    }

    private AccessDeniedHandler accessDeniedHandler(
            ObjectMapper objectMapper
    ) {

        BearerTokenAccessDeniedHandler delegate =
                new BearerTokenAccessDeniedHandler();

        return (request, response, exception) -> {

            delegate.handle(request, response, exception);

            writeProblem(
                    response,
                    objectMapper,
                    "Acceso denegado",
                    "No tienes permisos para realizar esta operación",
                    "ACCESS_DENIED",
                    request.getRequestURI()
            );
        };
    }

    private void writeProblem(
            HttpServletResponse response,
            ObjectMapper objectMapper,
            String title,
            String detail,
            String code,
            String path
    ) throws IOException {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.valueOf(response.getStatus()),
                detail
        );

        problem.setTitle(title);
        problem.setInstance(URI.create(path));
        problem.setProperty("code", code);

        response.setContentType(
                MediaType.APPLICATION_PROBLEM_JSON_VALUE
        );

        response.setCharacterEncoding(
                StandardCharsets.UTF_8.name()
        );

        objectMapper.writeValue(
                response.getOutputStream(),
                problem
        );
    }
}
