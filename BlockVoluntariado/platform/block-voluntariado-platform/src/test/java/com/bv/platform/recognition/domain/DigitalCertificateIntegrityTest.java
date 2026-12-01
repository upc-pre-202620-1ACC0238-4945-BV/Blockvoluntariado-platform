package com.bv.platform.recognition.domain;

import com.bv.platform.recognition.domain.model.aggregates.DigitalCertificate;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class DigitalCertificateIntegrityTest {

    private static final String SECRET = "TestServerSecretKeyForHmacVerification2026";

    @Test
    void shouldVerifyValidSha256AndHmacSignature() {
        var cert = new DigitalCertificate(10L, 20L, 6, SECRET);

        assertNotNull(cert.getVerificationHash());
        assertEquals(64, cert.getVerificationHash().length());
        assertNotNull(cert.getIssuerSignature());
        assertEquals(64, cert.getIssuerSignature().length());
        assertTrue(cert.verifyIntegrity(SECRET));
    }

    @Test
    void shouldDetectTamperedHoursOrWrongSigningSecret() {
        var cert = new DigitalCertificate(10L, 20L, 6, SECRET);
        assertFalse(cert.verifyIntegrity("DifferentForgedSecret"));

        var tampered = new DigitalCertificate(
                cert.getId(),
                cert.getVolunteerId(),
                cert.getConvocatoriaId(),
                cert.getVerificationHash(),
                cert.getIssuerSignature(),
                99, // altered hours without valid signature
                cert.getPdfDownloadUrl(),
                cert.getIssuedAt()
        );
        assertFalse(tampered.verifyIntegrity(SECRET));
    }

    @Test
    void shouldRejectHashOnlyCertificateWithoutValidIssuerSignature() {
        var hashOnly = new DigitalCertificate(
                1L,
                10L,
                20L,
                "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
                null,
                4,
                "/api/v1/certificados/test/download.pdf",
                LocalDateTime.now()
        );
        assertFalse(hashOnly.verifyIntegrity(SECRET));
    }
}
