package com.bv.platform.applications.domain.model.commands;

public record CreatePostulacionCommand(
        Long convocatoriaId,
        Long volunteerId,
        String motivationMessage
) {
    public CreatePostulacionCommand(Long convocatoriaId, Long volunteerId) {
        this(convocatoriaId, volunteerId, null);
    }
}
