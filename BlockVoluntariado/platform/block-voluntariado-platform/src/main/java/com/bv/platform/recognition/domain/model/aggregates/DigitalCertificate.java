package com.bv.platform.recognition.domain.model.aggregates;

import com.bv.platform.shared.domain.model.aggregates.AbstractDomainAggregateRoot;
import lombok.Getter;
import lombok.Setter;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

@Getter
public class DigitalCertificate extends AbstractDomainAggregateRoot<DigitalCertificate> {

    public static final String VERIFICATION_METHOD = "SHA-256 + Server HMAC-SHA256";

    @Setter
    private Long id;
    private Long volunteerId;
    private Long convocatoriaId;
    private String verificationHash;
    private String issuerSignature;
    private int accreditedHours;
    private String pdfDownloadUrl;
    private LocalDateTime issuedAt;

    public DigitalCertificate() {
        this.issuedAt = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
    }

    public DigitalCertificate(Long id, Long volunteerId, Long convocatoriaId,
                              String verificationHash, String issuerSignature,
                              int accreditedHours, String pdfDownloadUrl, LocalDateTime issuedAt) {
        this.id = id;
        this.volunteerId = volunteerId;
        this.convocatoriaId = convocatoriaId;
        this.verificationHash = verificationHash;
        this.issuerSignature = issuerSignature;
        this.accreditedHours = accreditedHours;
        this.pdfDownloadUrl = pdfDownloadUrl;
        this.issuedAt = (issuedAt != null ? issuedAt : LocalDateTime.now()).truncatedTo(ChronoUnit.SECONDS);
    }

    public DigitalCertificate(Long id, Long volunteerId, Long convocatoriaId,
                              String verificationHash, int accreditedHours,
                              String pdfDownloadUrl, LocalDateTime issuedAt) {
        this(id, volunteerId, convocatoriaId, verificationHash, null, accreditedHours, pdfDownloadUrl, issuedAt);
    }

    public DigitalCertificate(Long volunteerId, Long convocatoriaId, int accreditedHours) {
        this(volunteerId, convocatoriaId, accreditedHours, null);
    }

    public DigitalCertificate(Long volunteerId, Long convocatoriaId, int accreditedHours, String hmacSecret) {
        this.volunteerId = volunteerId;
        this.convocatoriaId = convocatoriaId;
        this.accreditedHours = accreditedHours;
        this.issuedAt = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        this.verificationHash = generateHash(volunteerId, convocatoriaId, accreditedHours, this.issuedAt);
        if (hmacSecret != null && !hmacSecret.isBlank()) {
            this.issuerSignature = computeHmacSignature(
                    canonicalPayload(volunteerId, convocatoriaId, accreditedHours, this.issuedAt),
                    hmacSecret
            );
        }
        this.pdfDownloadUrl = "/api/v1/certificados/" + this.verificationHash + "/download.pdf";
    }

    public boolean verifyIntegrity(String hmacSecret) {
        if (this.verificationHash == null || this.issuedAt == null || this.volunteerId == null || this.convocatoriaId == null) {
            return false;
        }
        String expectedHash = generateHash(this.volunteerId, this.convocatoriaId, this.accreditedHours, this.issuedAt.truncatedTo(ChronoUnit.SECONDS));
        boolean hashMatches = MessageDigest.isEqual(
                expectedHash.getBytes(StandardCharsets.UTF_8),
                this.verificationHash.getBytes(StandardCharsets.UTF_8)
        );
        if (!hashMatches) {
            return false;
        }
        if (this.issuerSignature == null || this.issuerSignature.isBlank() || hmacSecret == null || hmacSecret.isBlank()) {
            return false;
        }
        String expectedSignature = computeHmacSignature(
                canonicalPayload(this.volunteerId, this.convocatoriaId, this.accreditedHours, this.issuedAt.truncatedTo(ChronoUnit.SECONDS)),
                hmacSecret
        );
        return MessageDigest.isEqual(
                expectedSignature.getBytes(StandardCharsets.UTF_8),
                this.issuerSignature.getBytes(StandardCharsets.UTF_8)
        );
    }

    public static String canonicalPayload(Long volunteerId, Long convocatoriaId, int hours, LocalDateTime issuedAt) {
        return "BV-" + volunteerId + "-" + convocatoriaId + "-" + hours + "-" + issuedAt.truncatedTo(ChronoUnit.SECONDS);
    }

    private static String generateHash(Long volunteerId, Long convocatoriaId, int hours, LocalDateTime issuedAt) {
        try {
            var raw = canonicalPayload(volunteerId, convocatoriaId, hours, issuedAt);
            var digest = MessageDigest.getInstance("SHA-256");
            var hashBytes = digest.digest(raw.getBytes(StandardCharsets.UTF_8));
            return bytesToHex(hashBytes);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("Error computing SHA-256 digest for certificate", e);
        }
    }

    public static String computeHmacSignature(String payload, String secret) {
        try {
            var mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return bytesToHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new RuntimeException("Error computing HMAC-SHA256 signature for certificate", e);
        }
    }

    private static String bytesToHex(byte[] bytes) {
        var sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
