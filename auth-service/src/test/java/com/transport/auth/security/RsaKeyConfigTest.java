package com.transport.auth.security;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.KeyUse;
import com.nimbusds.jose.jwk.RSAKey;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RsaKeyConfigTest {

    private final RsaKeyConfig config = new RsaKeyConfig();

    @Test
    void shouldGeneratePrivateSigningKeyForRs256() throws JOSEException {

        RSAKey key = config.rsaKey();

        assertEquals(2048, key.size());
        assertEquals(JWSAlgorithm.RS256, key.getAlgorithm());
        assertEquals(KeyUse.SIGNATURE, key.getKeyUse());
        assertTrue(key.isPrivate());
    }

    @Test
    void shouldAssignDifferentKeyIdToEachKey() throws JOSEException {

        assertNotEquals(config.rsaKey().getKeyID(), config.rsaKey().getKeyID());
    }
}
