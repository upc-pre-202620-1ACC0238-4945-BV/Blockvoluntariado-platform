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
        if (entity == null) return null;
        return new DigitalCertificateResource(
                entity.getId(),
                entity.getVolunteerId(),
                entity.getConvocatoriaId(),
                entity.getVerificationHash(),
                entity.getIssuerSignature(),
                integrityVerified,
                DigitalCertificate.VERIFICATION_METHOD,
                entity.getAccreditedHours(),
                entity.getPdfDownloadUrl(),
                entity.getIssuedAt()
        );
    }
}
