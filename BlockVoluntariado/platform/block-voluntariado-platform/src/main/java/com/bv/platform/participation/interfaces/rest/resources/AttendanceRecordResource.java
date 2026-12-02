package com.bv.platform.participation.interfaces.rest.resources;

import java.time.LocalDateTime;

public record AttendanceRecordResource(
        Long id,
        Long actividadId,
        Long postulacionId,
        Long volunteerId,
        boolean isPresent,
        int certifiedHours,
        LocalDateTime checkInTime,
        String supervisorNotes,
        String volunteerName,
        String volunteerUsername
) {
    public AttendanceRecordResource(
            Long id,
            Long actividadId,
            Long postulacionId,
            Long volunteerId,
            boolean isPresent,
            int certifiedHours,
            LocalDateTime checkInTime,
            String supervisorNotes
    ) {
        this(id, actividadId, postulacionId, volunteerId, isPresent, certifiedHours, checkInTime, supervisorNotes, null, null);
    }
}
