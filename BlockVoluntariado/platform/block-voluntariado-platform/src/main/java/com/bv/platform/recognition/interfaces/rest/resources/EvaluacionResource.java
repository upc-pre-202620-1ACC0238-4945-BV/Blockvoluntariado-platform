package com.bv.platform.recognition.interfaces.rest.resources;

import java.time.LocalDateTime;

public record EvaluacionResource(
        Long id,
        Long evaluadorId,
        Long evaluadoId,
        String tipoEvaluador,
        int score,
        String feedback,
        LocalDateTime fecha,
        String evaluadorName,
        String evaluadorUsername
) {
    public EvaluacionResource(
            Long id,
            Long evaluadorId,
            Long evaluadoId,
            String tipoEvaluador,
            int score,
            String feedback,
            LocalDateTime fecha
    ) {
        this(id, evaluadorId, evaluadoId, tipoEvaluador, score, feedback, fecha, null, null);
    }
}
