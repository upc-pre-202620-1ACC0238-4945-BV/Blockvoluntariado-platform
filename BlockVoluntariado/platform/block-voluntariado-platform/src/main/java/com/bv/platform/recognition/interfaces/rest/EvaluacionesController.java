package com.bv.platform.recognition.interfaces.rest;

import com.bv.platform.applications.interfaces.acl.ApplicationsContextFacade;
import com.bv.platform.iam.interfaces.acl.IamContextFacade;
import com.bv.platform.notifications.domain.model.valueobjects.NotificationType;
import com.bv.platform.notifications.interfaces.acl.NotificationsContextFacade;
import com.bv.platform.organizations.interfaces.acl.OrganizationsContextFacade;
import com.bv.platform.recognition.application.commandservices.EvaluacionCommandService;
import com.bv.platform.recognition.application.queryservices.EvaluacionQueryService;
import com.bv.platform.recognition.domain.model.aggregates.Evaluacion;
import com.bv.platform.recognition.domain.model.queries.GetEvaluacionesByTargetIdQuery;
import com.bv.platform.recognition.domain.model.valueobjects.TipoEvaluador;
import com.bv.platform.recognition.interfaces.rest.resources.CreateEvaluacionResource;
import com.bv.platform.recognition.interfaces.rest.resources.EvaluacionResource;
import com.bv.platform.recognition.interfaces.rest.resources.ParticipantRatingSummaryResource;
import com.bv.platform.recognition.interfaces.rest.transform.CreateEvaluacionCommandFromResourceAssembler;
import com.bv.platform.recognition.interfaces.rest.transform.EvaluacionResourceFromEntityAssembler;
import com.bv.platform.shared.interfaces.rest.transform.ResponseEntityAssembler;
import com.bv.platform.volunteers.interfaces.acl.VolunteersContextFacade;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(value = "/api/v1/evaluaciones", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Reviews and Feedback", description = "Evaluación bidireccional entre organizaciones sociales y voluntarios")
@SecurityRequirement(name = "bearerAuth")
public class EvaluacionesController {

    private final EvaluacionCommandService commandService;
    private final EvaluacionQueryService queryService;
    private final IamContextFacade iamContextFacade;
    private final VolunteersContextFacade volunteersContextFacade;
    private final OrganizationsContextFacade organizationsContextFacade;
    private final ApplicationsContextFacade applicationsContextFacade;
    private final NotificationsContextFacade notificationsContextFacade;

    public EvaluacionesController(EvaluacionCommandService commandService,
                                  EvaluacionQueryService queryService,
                                  IamContextFacade iamContextFacade,
                                  VolunteersContextFacade volunteersContextFacade,
                                  OrganizationsContextFacade organizationsContextFacade,
                                  ApplicationsContextFacade applicationsContextFacade,
                                  NotificationsContextFacade notificationsContextFacade) {
        this.commandService = commandService;
        this.queryService = queryService;
        this.iamContextFacade = iamContextFacade;
        this.volunteersContextFacade = volunteersContextFacade;
        this.organizationsContextFacade = organizationsContextFacade;
        this.applicationsContextFacade = applicationsContextFacade;
        this.notificationsContextFacade = notificationsContextFacade;
    }

    private EvaluacionResource toEnrichedResource(Evaluacion entity) {
        String name = null;
        String username = null;
        if (entity.getTipoEvaluador() == TipoEvaluador.VOLUNTARIO) {
            name = volunteersContextFacade.getVolunteerFullName(entity.getEvaluadorId());
            Long userId = volunteersContextFacade.getVolunteerUserId(entity.getEvaluadorId());
            if ((name == null || name.isBlank()) && entity.getEvaluadorId() != null) {
                name = volunteersContextFacade.getVolunteerFullNameByUserId(entity.getEvaluadorId());
                if (userId == null || userId <= 0) {
                    userId = entity.getEvaluadorId();
                }
            }
            if (userId != null && userId > 0) {
                username = iamContextFacade.fetchUsernameByUserId(userId);
            }
        } else if (entity.getTipoEvaluador() == TipoEvaluador.ONG) {
            name = organizationsContextFacade.getOrganizationName(entity.getEvaluadorId());
            username = iamContextFacade.fetchUsernameByUserId(entity.getEvaluadorId());
        }
        return EvaluacionResourceFromEntityAssembler.toResourceFromEntity(
                entity,
                (name != null && !name.isBlank()) ? name : null,
                (username != null && !username.isBlank()) ? username : null
        );
    }

    @PostMapping("/voluntarios/{volunteerId}")
    @Operation(summary = "ONG evalúa a voluntario", description = "La organización social califica de 1 a 5 estrellas el desempeño y compromiso del voluntario.")
    public ResponseEntity<?> reviewVolunteer(@PathVariable Long volunteerId,
                                             @Valid @RequestBody CreateEvaluacionResource resource,
                                             Authentication authentication) {
        Long orgId = null;
        if (resource.evaluadorId() != null && resource.evaluadorId() > 0) {
            orgId = resource.evaluadorId();
        } else if (authentication != null && authentication.isAuthenticated()) {
            orgId = iamContextFacade.fetchUserIdByUsername(authentication.getName());
        }

        var command = CreateEvaluacionCommandFromResourceAssembler.toCommandFromResource(
                orgId,
                volunteerId,
                TipoEvaluador.ONG,
                resource
        );
        var result = commandService.handle(command);
        result.toOptional().ifPresent(ev -> {
            try {
                Long studentUserId = volunteersContextFacade.getVolunteerUserId(volunteerId);
                if (studentUserId != null && studentUserId > 0) {
                    String orgName = organizationsContextFacade.getOrganizationName(ev.getEvaluadorId());
                    String comment = (ev.getFeedback() != null && !ev.getFeedback().isBlank())
                            ? " · \"" + ev.getFeedback() + "\""
                            : "";
                    notificationsContextFacade.sendNotification(
                            studentUserId,
                            "Nueva calificación recibida (" + ev.getScore() + "★)",
                            orgName + " evaluó tu desempeño con " + ev.getScore() + "/5 estrellas" + comment,
                            NotificationType.SISTEMA
                    );
                }
            } catch (Exception ignored) {
            }
        });
        return ResponseEntityAssembler.toResponseEntityFromResult(
                result,
                this::toEnrichedResource,
                HttpStatus.CREATED
        );
    }

    @PostMapping("/ong/{ongId}")
    @Operation(summary = "Voluntario evalúa a la ONG", description = "El estudiante califica de 1 a 5 estrellas y redacta una reseña sobre la organización anfitriona.")
    public ResponseEntity<?> reviewOrganization(@PathVariable Long ongId,
                                                @Valid @RequestBody CreateEvaluacionResource resource,
                                                Authentication authentication) {
        Long volunteerId = null;
        if (resource.evaluadorId() != null && resource.evaluadorId() > 0) {
            if (volunteersContextFacade.existsVolunteer(resource.evaluadorId())) {
                volunteerId = resource.evaluadorId();
            } else {
                volunteerId = volunteersContextFacade.getVolunteerIdByUserId(resource.evaluadorId());
            }
        }
        if ((volunteerId == null || volunteerId <= 0) && authentication != null && authentication.isAuthenticated()) {
            var userId = iamContextFacade.fetchUserIdByUsername(authentication.getName());
            if (userId != null && userId > 0) {
                volunteerId = volunteersContextFacade.getVolunteerIdByUserId(userId);
            }
        }

        var command = CreateEvaluacionCommandFromResourceAssembler.toCommandFromResource(
                volunteerId,
                ongId,
                TipoEvaluador.VOLUNTARIO,
                resource
        );
        var result = commandService.handle(command);
        result.toOptional().ifPresent(ev -> {
            try {
                String studentName = volunteersContextFacade.getVolunteerFullName(ev.getEvaluadorId());
                if (studentName == null || studentName.isBlank()) {
                    studentName = volunteersContextFacade.getVolunteerFullNameByUserId(ev.getEvaluadorId());
                }
                if (studentName == null || studentName.isBlank()) {
                    studentName = "Un voluntario";
                }
                String comment = (ev.getFeedback() != null && !ev.getFeedback().isBlank())
                        ? " · \"" + ev.getFeedback() + "\""
                        : "";
                notificationsContextFacade.sendNotification(
                        ongId,
                        "Nueva calificación de voluntario (" + ev.getScore() + "★)",
                        studentName + " te evaluó con " + ev.getScore() + "/5 estrellas" + comment,
                        NotificationType.SISTEMA
                );
            } catch (Exception ignored) {
            }
        });
        return ResponseEntityAssembler.toResponseEntityFromResult(
                result,
                this::toEnrichedResource,
                HttpStatus.CREATED
        );
    }

    @GetMapping("/target/{targetId}")
    @Operation(summary = "Consultar evaluaciones recibidas", description = "Lista todas las evaluaciones y comentarios recibidos por un voluntario o por una organización.")
    public ResponseEntity<List<EvaluacionResource>> getReviewsByTarget(@PathVariable Long targetId) {
        var query = new GetEvaluacionesByTargetIdQuery(targetId);
        var reviews = queryService.handle(query);
        var resources = reviews.stream()
                .sorted((a, b) -> Long.compare(
                        b.getId() != null ? b.getId() : 0L,
                        a.getId() != null ? a.getId() : 0L
                ))
                .map(this::toEnrichedResource)
                .toList();
        return ResponseEntity.ok(resources);
    }

    @GetMapping("/convocatoria/{convocatoriaId}/participantes")
    @Operation(summary = "Participantes y calificaciones de un voluntariado", description = "Lista los participantes aceptados en una convocatoria junto con su usuario y calificaciones recibidas de organizaciones.")
    public ResponseEntity<List<ParticipantRatingSummaryResource>> getParticipantRatingsByConvocatoria(
            @PathVariable Long convocatoriaId) {
        var accepted = applicationsContextFacade.fetchAcceptedPostulacionesByConvocatoriaId(convocatoriaId);
        var summaries = accepted.stream().map(app -> {
            Long volId = app.getVolunteerId();
            String volName = volunteersContextFacade.getVolunteerFullName(volId);
            if (volName == null || volName.isBlank()) {
                volName = "Voluntario #" + volId;
            }
            Long userId = volunteersContextFacade.getVolunteerUserId(volId);
            String username = (userId != null && userId > 0)
                    ? iamContextFacade.fetchUsernameByUserId(userId)
                    : null;
            var volReviews = queryService.handle(new GetEvaluacionesByTargetIdQuery(volId)).stream()
                    .filter(r -> r.getTipoEvaluador() == TipoEvaluador.ONG)
                    .sorted((a, b) -> Long.compare(
                            b.getId() != null ? b.getId() : 0L,
                            a.getId() != null ? a.getId() : 0L
                    ))
                    .map(this::toEnrichedResource)
                    .toList();
            double avg = volReviews.isEmpty()
                    ? 0.0
                    : volReviews.stream().mapToInt(EvaluacionResource::score).average().orElse(0.0);
            return new ParticipantRatingSummaryResource(
                    volId,
                    volName,
                    (username != null && !username.isBlank()) ? username : null,
                    Math.round(avg * 10.0) / 10.0,
                    volReviews.size(),
                    volReviews
            );
        }).toList();
        return ResponseEntity.ok(summaries);
    }
}
