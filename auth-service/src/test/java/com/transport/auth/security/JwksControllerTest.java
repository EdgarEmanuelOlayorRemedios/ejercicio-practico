package com.transport.auth.security;

import com.nimbusds.jose.jwk.RSAKey;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(JwksController.class)
@Import({SecurityConfig.class, RsaKeyConfig.class})
class JwksControllerTest {

    private static final String URL = "/.well-known/jwks.json";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RSAKey rsaKey;

    @Test
    void shouldPublishPublicKeyWithoutToken() throws Exception {

        mockMvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.keys.length()").value(1))
                .andExpect(jsonPath("$.keys[0].kty").value("RSA"))
                .andExpect(jsonPath("$.keys[0].kid").value(rsaKey.getKeyID()))
                .andExpect(jsonPath("$.keys[0].alg").value("RS256"))
                .andExpect(jsonPath("$.keys[0].use").value("sig"))
                .andExpect(jsonPath("$.keys[0].n").value(rsaKey.getModulus().toString()))
                .andExpect(jsonPath("$.keys[0].e").value(rsaKey.getPublicExponent().toString()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"d", "p", "q", "dp", "dq", "qi"})
    void shouldNotExposePrivateParameters(String parameter) throws Exception {

        mockMvc.perform(get(URL))
                .andExpect(jsonPath("$.keys[0]." + parameter).doesNotExist());
    }

    @Test
    void shouldDenyOtherRoutes() throws Exception {

        mockMvc.perform(get("/other"))
                .andExpect(status().isForbidden());
    }
}
