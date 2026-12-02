package com.bv.platform.applications.interfaces.rest.resources;

import java.time.LocalDateTime;

public record PostulacionResource(
        Long id,
        Long convocatoriaId,
        Long volunteerId,
        String status,
        String motivationMessage,
        String rejectionReason,
        LocalDateTime appliedAt,
        String convocatoriaTitle,
        String organizationName,
        String volunteerName,
        String volunteerUsername
) {
    public PostulacionResource(
            Long id,
            Long convocatoriaId,
            Long volunteerId,
            String status,
            String motivationMessage,
            String rejectionReason,
            LocalDateTime appliedAt
    ) {
        this(id, convocatoriaId, volunteerId, status, motivationMessage, rejectionReason, appliedAt,
                null, null, null, null);
    }
}
