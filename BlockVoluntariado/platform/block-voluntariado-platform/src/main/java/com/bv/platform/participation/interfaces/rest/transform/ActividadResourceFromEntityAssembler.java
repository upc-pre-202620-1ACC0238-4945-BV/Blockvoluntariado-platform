package com.bv.platform.participation.interfaces.rest.transform;

import com.bv.platform.participation.domain.model.aggregates.ActividadVoluntariado;
import com.bv.platform.participation.interfaces.rest.resources.ActividadResource;

import java.util.List;
import java.util.function.Function;

public final class ActividadResourceFromEntityAssembler {

    private ActividadResourceFromEntityAssembler() {
    }

    public static ActividadResource toResourceFromEntity(ActividadVoluntariado entity) {
        return toResourceFromEntity(entity, AttendanceRecordResourceFromEntityAssembler::toResourceFromEntity);
    }

    public static ActividadResource toResourceFromEntity(
            ActividadVoluntariado entity,
            Function<com.bv.platform.participation.domain.model.entities.AttendanceRecord, com.bv.platform.participation.interfaces.rest.resources.AttendanceRecordResource> mapper
    ) {
        if (entity == null) return null;

        var asistencias = entity.getAsistencias() != null
                ? entity.getAsistencias().stream()
                .map(mapper)
                .toList()
                : List.<com.bv.platform.participation.interfaces.rest.resources.AttendanceRecordResource>of();

        return new ActividadResource(
                entity.getId(),
                entity.getConvocatoriaId(),
                entity.getTitulo(),
                entity.getStatus() != null ? entity.getStatus().name() : null,
                entity.getFechaActividad(),
                asistencias
        );
    }
}
