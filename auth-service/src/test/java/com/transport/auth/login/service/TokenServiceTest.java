package com.transport.auth.login.service;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.jwk.RSAKey;
import com.transport.auth.login.dto.TokenResponse;
import com.transport.auth.security.JwtEncoderConfig;
import com.transport.auth.security.RsaKeyConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TokenServiceTest {

    private static final String ISSUER = "transport-auth";
    private static final String AUDIENCE = "transport-api";
    private static final Duration EXPIRATION = Duration.ofMinutes(15);

    private RSAKey rsaKey;

    @BeforeEach
    void setUp() throws JOSEException {
        rsaKey = new RsaKeyConfig().rsaKey();
    }

    @Test
    void shouldIssueTokenAcceptedByResourceServers() throws JOSEException {

        TokenResponse response = tokenService(Clock.systemUTC(), AUDIENCE).issue("demo");

        Jwt jwt = decoder().decode(response.accessToken());
        assertEquals("Bearer", response.tokenType());
        assertEquals(900, response.expiresIn());
        assertEquals("demo", jwt.getSubject());
        assertEquals(ISSUER, jwt.getClaimAsString("iss"));
        assertEquals(List.of(AUDIENCE), jwt.getAudience());
        assertEquals(rsaKey.getKeyID(), jwt.getHeaders().get("kid"));
        assertEquals("RS256", jwt.getHeaders().get("alg").toString());
        assertEquals(EXPIRATION, Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt()));
    }

    @Test
    void shouldProduceTokenRejectedAfterExpiration() throws JOSEException {

        Clock past = Clock.fixed(Instant.now().minus(Duration.ofHours(1)), ZoneOffset.UTC);
        String token = tokenService(past, AUDIENCE).issue("demo").accessToken();
        JwtDecoder decoder = decoder();

        assertThrows(JwtException.class, () -> decoder.decode(token));
    }

    @Test
    void shouldProduceTokenRejectedForAnotherAudience() throws JOSEException {

        String token = tokenService(Clock.systemUTC(), "other-api").issue("demo").accessToken();
        JwtDecoder decoder = decoder();

        assertThrows(JwtException.class, () -> decoder.decode(token));
    }

    private TokenService tokenService(Clock clock, String audience) {
        return new TokenService(
                new JwtEncoderConfig().jwtEncoder(rsaKey), clock, ISSUER, audience, EXPIRATION
        );
    }

    private JwtDecoder decoder() throws JOSEException {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withPublicKey(rsaKey.toRSAPublicKey()).build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(ISSUER),
                new JwtClaimValidator<List<String>>("aud", audiences -> audiences.contains(AUDIENCE))
        ));
        return decoder;
    }
}
