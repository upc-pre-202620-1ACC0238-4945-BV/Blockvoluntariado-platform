package com.bv.platform.applications.domain;

import com.bv.platform.applications.domain.model.aggregates.Postulacion;
import com.bv.platform.applications.domain.model.valueobjects.EstadoPostulacion;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PostulacionDomainTest {

    @Test
    void shouldStartPendingAndTransitionToAccepted() {
        var postulacion = new Postulacion(10L, 5L, "Quiero aportar en educación");
        assertTrue(postulacion.isPending());
        assertEquals(EstadoPostulacion.PENDIENTE, postulacion.getStatus());
        assertEquals("Quiero aportar en educación", postulacion.getMotivationMessage());

        postulacion.accept();
        assertTrue(postulacion.isAccepted());
        assertEquals(EstadoPostulacion.ACEPTADA, postulacion.getStatus());
    }

    @Test
    void shouldPreventAcceptingRejectedOrCancelledApplication() {
        var rejected = new Postulacion(10L, 5L);
        rejected.reject("Schedule mismatch");
        assertEquals(EstadoPostulacion.RECHAZADA, rejected.getStatus());
        assertEquals("Schedule mismatch", rejected.getRejectionReason());
        assertThrows(IllegalStateException.class, rejected::accept);

        var cancelled = new Postulacion(10L, 6L);
        cancelled.cancel();
        assertEquals(EstadoPostulacion.CANCELADA, cancelled.getStatus());
        assertThrows(IllegalStateException.class, cancelled::accept);
        assertThrows(IllegalStateException.class, () -> cancelled.reject("Late"));
    }

    @Test
    void shouldPreventCancellingAlreadyRejectedApplication() {
        var postulacion = new Postulacion(10L, 7L);
        postulacion.reject("Spots filled");

        assertThrows(IllegalStateException.class, postulacion::cancel);
    }
}
