package com.bv.platform.recognition.interfaces.rest.transform;

import com.bv.platform.recognition.domain.model.aggregates.DigitalCertificate;
import com.bv.platform.recognition.interfaces.rest.resources.DigitalCertificateResource;

public final class DigitalCertificateResourceFromEntityAssembler {

    private DigitalCertificateResourceFromEntityAssembler() {
    }

    public static DigitalCertificateResource toResourceFromEntity(DigitalCertificate entity) {
        return toResourceFromEntity(entity, entity != null && entity.getIssuerSignature() != null);
    }

    public static DigitalCertificateResource toResourceFromEntity(DigitalCertificate entity, String hmacSecret) {
        if (entity == null) return null;
        return toResourceFromEntity(entity, entity.verifyIntegrity(hmacSecret));
    }

    public static DigitalCertificateResource toResourceFromEntity(DigitalCertificate entity, boolean integrityVerified) {
        return toResourceFromEntity(entity, integrityVerified, null, null, null, null, null, null, null, null, null);
    }

    public static DigitalCertificateResource toResourceFromEntity(
            DigitalCertificate entity,
            boolean integrityVerified,
            Long organizationId,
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
        if (entity == null) return null;
        return new DigitalCertificateResource(
                entity.getId(),
                entity.getVolunteerId(),
                entity.getConvocatoriaId(),
                organizationId,
                entity.getVerificationHash(),
                entity.getIssuerSignature(),
                integrityVerified,
                DigitalCertificate.VERIFICATION_METHOD,
                entity.getAccreditedHours(),
                entity.getPdfDownloadUrl(),
                entity.getIssuedAt(),
                convocatoriaTitle,
                organizationName,
                volunteerName,
                district,
                addressLine,
                startDate,
                endDate,
                startTime,
                endTime
        );
    }

    public static DigitalCertificateResource toResourceFromEntity(
            DigitalCertificate entity,
            boolean integrityVerified,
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
        return toResourceFromEntity(entity, integrityVerified, null, convocatoriaTitle, organizationName,
                volunteerName, district, addressLine, startDate, endDate, startTime, endTime);
    }
}
