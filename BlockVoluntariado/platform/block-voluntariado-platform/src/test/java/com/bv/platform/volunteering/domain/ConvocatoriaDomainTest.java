package com.bv.platform.volunteering.domain;

import com.bv.platform.volunteering.domain.model.aggregates.Convocatoria;
import com.bv.platform.volunteering.domain.model.valueobjects.EstadoConvocatoria;
import com.bv.platform.volunteering.domain.model.valueobjects.Horario;
import com.bv.platform.volunteering.domain.model.valueobjects.Ubicacion;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class ConvocatoriaDomainTest {

    @Test
    void shouldRejectScheduleWhenEndDatePrecedesStartDate() {
        LocalDate start = LocalDate.now().plusDays(10);
        LocalDate end = LocalDate.now().plusDays(5);

        assertThrows(IllegalArgumentException.class, () ->
                Horario.of(start, end, "08:00", "12:00"));
    }

    @Test
    void shouldPublishOccupyVacanciesAndCloseWhenFull() {
        var convocatoria = new Convocatoria(
                1L,
                "Beach Cleanup",
                "Coastal conservation activity",
                "Environment",
                2,
                Horario.of(LocalDate.now().plusDays(3), LocalDate.now().plusDays(3), "09:00", "12:00"),
                Ubicacion.of("Chorrillos", "Playa Agua Dulce", -12.1642, -77.0246)
        );

        assertEquals(EstadoConvocatoria.BORRADOR, convocatoria.getStatus());
        convocatoria.publish();
        assertEquals(EstadoConvocatoria.PUBLICADA, convocatoria.getStatus());
        assertTrue(convocatoria.hasAvailableVacancies());

        assertTrue(convocatoria.incrementOccupiedVacancies());
        assertEquals(1, convocatoria.getRemainingVacancies());
        assertEquals(EstadoConvocatoria.PUBLICADA, convocatoria.getStatus());

        assertTrue(convocatoria.incrementOccupiedVacancies());
        assertEquals(0, convocatoria.getRemainingVacancies());
        assertEquals(EstadoConvocatoria.CERRADA, convocatoria.getStatus());
        assertFalse(convocatoria.incrementOccupiedVacancies());
    }

    @Test
    void shouldReopenWhenVacancyReleasedBelowCapacity() {
        var convocatoria = new Convocatoria(
                1L,
                "School Mentoring",
                "Math tutoring",
                "Education",
                1,
                Horario.of(LocalDate.now().plusDays(4), LocalDate.now().plusDays(4), "15:00", "17:00"),
                Ubicacion.of("Miraflores", "Av. Larco 400", -12.1211, -77.0297)
        );
        convocatoria.publish();
        convocatoria.incrementOccupiedVacancies();
        assertEquals(EstadoConvocatoria.CERRADA, convocatoria.getStatus());

        convocatoria.decrementOccupiedVacancies();
        assertEquals(EstadoConvocatoria.PUBLICADA, convocatoria.getStatus());
        assertEquals(1, convocatoria.getRemainingVacancies());
    }

    @Test
    void shouldPreventEditingOrRepublishingClosedConvocatoria() {
        var convocatoria = new Convocatoria(
                1L,
                "Food Drive",
                "Package food kits",
                "Community",
                5,
                Horario.of(LocalDate.now().plusDays(2), LocalDate.now().plusDays(2), "08:00", "12:00"),
                Ubicacion.of("Barranco", "Plaza Municipal", -12.1492, -77.0218)
        );
        convocatoria.close();

        assertThrows(IllegalStateException.class, convocatoria::publish);
        assertThrows(IllegalStateException.class, () ->
                convocatoria.update("New Title", "Desc", "Community", 5, convocatoria.getHorario(), convocatoria.getUbicacion()));
    }

    @Test
    void shouldCalculateSingleDayAndMultiDayScheduleHours() {
        LocalDate start = LocalDate.of(2026, 12, 10);
        LocalDate sameDay = LocalDate.of(2026, 12, 10);
        LocalDate thirdDay = LocalDate.of(2026, 12, 12);

        assertEquals(3, Horario.of(start, sameDay, "09:00", "12:00").calculateDurationHours());
        assertEquals(12, Horario.of(start, thirdDay, "09:00", "13:00").calculateDurationHours());
        assertEquals(1, Horario.of(start, sameDay, "10:00", "10:20").calculateDurationHours());
    }
}
