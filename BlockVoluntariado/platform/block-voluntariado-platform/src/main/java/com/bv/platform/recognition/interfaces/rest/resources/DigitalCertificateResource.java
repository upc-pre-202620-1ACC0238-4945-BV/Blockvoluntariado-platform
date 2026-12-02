package com.bv.platform.recognition.interfaces.rest.resources;

import java.time.LocalDateTime;

public record DigitalCertificateResource(
        Long id,
        Long volunteerId,
        Long convocatoriaId,
        Long organizationId,
        String verificationHash,
        String issuerSignature,
        boolean integrityVerified,
        String verificationMethod,
        int accreditedHours,
        String pdfDownloadUrl,
        LocalDateTime issuedAt,
        String convocatoriaTitle,
        String organizationName,
        String volunteerName,
        String district,
        String addressLine,
        String startDate,
        String endDate,
        String startTime,
        String endTime
) {
    public DigitalCertificateResource(
            Long id,
            Long volunteerId,
            Long convocatoriaId,
            String verificationHash,
            String issuerSignature,
            boolean integrityVerified,
            String verificationMethod,
            int accreditedHours,
            String pdfDownloadUrl,
            LocalDateTime issuedAt
    ) {
        this(id, volunteerId, convocatoriaId, null, verificationHash, issuerSignature, integrityVerified,
                verificationMethod, accreditedHours, pdfDownloadUrl, issuedAt,
                null, null, null, null, null, null, null, null, null);
    }

    public DigitalCertificateResource(
            Long id,
            Long volunteerId,
            Long convocatoriaId,
            String verificationHash,
            String issuerSignature,
            boolean integrityVerified,
            String verificationMethod,
            int accreditedHours,
            String pdfDownloadUrl,
            LocalDateTime issuedAt,
            String convocatoriaTitle,
            String organizationName,
            String volunteerName,
            String district,
            String addressLine,
            String startDate,
            String endDate,
            String startTime,
            String endTime
    ) {
        this(id, volunteerId, convocatoriaId, null, verificationHash, issuerSignature, integrityVerified,
                verificationMethod, accreditedHours, pdfDownloadUrl, issuedAt,
                convocatoriaTitle, organizationName, volunteerName, district, addressLine,
                startDate, endDate, startTime, endTime);
    }
}
