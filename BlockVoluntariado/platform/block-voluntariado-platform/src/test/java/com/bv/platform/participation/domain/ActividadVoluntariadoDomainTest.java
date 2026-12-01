package com.bv.platform.participation.domain;

import com.bv.platform.participation.domain.model.aggregates.ActividadVoluntariado;
import com.bv.platform.participation.domain.model.valueobjects.EstadoActividad;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class ActividadVoluntariadoDomainTest {

    @Test
    void shouldManageActivityLifecycleAndUpdateAttendance() {
        var actividad = new ActividadVoluntariado(5L, "Urban Reforestation", LocalDate.now());
        actividad.setId(1L);

        assertEquals(EstadoActividad.PLANIFICADA, actividad.getStatus());
        actividad.start();
        assertEquals(EstadoActividad.EN_CURSO, actividad.getStatus());

        actividad.recordOrUpdateAttendance(11L, 3L, true, 4, "Punctual arrival");
        assertEquals(1, actividad.getAsistencias().size());
        assertEquals(4, actividad.getAsistencias().getFirst().getCertifiedHours());

        actividad.recordOrUpdateAttendance(11L, 3L, true, 5, "Extended shift");
        assertEquals(1, actividad.getAsistencias().size());
        assertEquals(5, actividad.getAsistencias().getFirst().getCertifiedHours());

        actividad.complete();
        assertTrue(actividad.isCompleted());
        assertThrows(IllegalStateException.class, actividad::start);
        assertThrows(IllegalStateException.class, actividad::cancel);
    }
}
