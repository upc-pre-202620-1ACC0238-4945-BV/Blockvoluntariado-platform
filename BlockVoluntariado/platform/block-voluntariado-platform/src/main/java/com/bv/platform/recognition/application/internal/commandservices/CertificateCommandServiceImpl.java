package com.bv.platform.recognition.application.internal.commandservices;

import com.bv.platform.notifications.domain.model.valueobjects.NotificationType;
import com.bv.platform.notifications.interfaces.acl.NotificationsContextFacade;
import com.bv.platform.participation.interfaces.acl.ParticipationContextFacade;
import com.bv.platform.recognition.application.commandservices.CertificateCommandService;
import com.bv.platform.recognition.domain.model.aggregates.DigitalCertificate;
import com.bv.platform.recognition.domain.model.commands.IssueCertificateCommand;
import com.bv.platform.recognition.domain.repositories.DigitalCertificateRepository;
import com.bv.platform.shared.application.result.ApplicationError;
import com.bv.platform.shared.application.result.Result;
import com.bv.platform.volunteering.interfaces.acl.VolunteeringContextFacade;
import com.bv.platform.volunteers.interfaces.acl.VolunteersContextFacade;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class CertificateCommandServiceImpl implements CertificateCommandService {

    private final DigitalCertificateRepository repository;
    private final VolunteersContextFacade volunteersContextFacade;
    private final VolunteeringContextFacade volunteeringContextFacade;
    private final ParticipationContextFacade participationContextFacade;
    private final NotificationsContextFacade notificationsContextFacade;
    private final String certificateHmacSecret;

    public CertificateCommandServiceImpl(DigitalCertificateRepository repository,
                                         VolunteersContextFacade volunteersContextFacade,
                                         VolunteeringContextFacade volunteeringContextFacade,
                                         ParticipationContextFacade participationContextFacade,
                                         NotificationsContextFacade notificationsContextFacade,
                                         @Value("${recognition.certificate.hmac-secret:BlockVoluntariadoCertificateHmacSecretKey2026Upc}") String certificateHmacSecret) {
        this.repository = repository;
        this.volunteersContextFacade = volunteersContextFacade;
        this.volunteeringContextFacade = volunteeringContextFacade;
        this.participationContextFacade = participationContextFacade;
        this.notificationsContextFacade = notificationsContextFacade;
        this.certificateHmacSecret = certificateHmacSecret;
    }

    @Override
    public Result<DigitalCertificate, ApplicationError> handle(IssueCertificateCommand command) {
        if (command.volunteerId() == null) {
            return Result.failure(ApplicationError.validationError("volunteerId", "El ID del voluntario es obligatorio."));
        }
        if (command.convocatoriaId() == null) {
            return Result.failure(ApplicationError.validationError("convocatoriaId", "El ID de la convocatoria es obligatorio."));
        }

        if (!volunteersContextFacade.existsVolunteer(command.volunteerId())) {
            return Result.failure(ApplicationError.notFound("VolunteerProfile", String.valueOf(command.volunteerId())));
        }
        if (!volunteeringContextFacade.existsById(command.convocatoriaId())) {
            return Result.failure(ApplicationError.notFound("Convocatoria", String.valueOf(command.convocatoriaId())));
        }

        if (repository.existsByVolunteerIdAndConvocatoriaId(command.volunteerId(), command.convocatoriaId())) {
            return Result.failure(ApplicationError.conflict("DigitalCertificate", "El certificado para esta convocatoria ya fue emitido previamente."));
        }

        if (!participationContextFacade.hasCompletedParticipation(command.volunteerId(), command.convocatoriaId())) {
            return Result.failure(ApplicationError.businessRuleViolation(
                    "CERTIFICATE_NOT_ELIGIBLE",
                    "Solo se puede emitir el certificado cuando la actividad haya finalizado (COMPLETADA) y el voluntario tenga asistencia marcada."
            ));
        }

        int certifiedHours = participationContextFacade.getCertifiedHours(command.volunteerId(), command.convocatoriaId());
        int scheduledHours = volunteeringContextFacade.getConvocatoriaDurationHours(command.convocatoriaId());
        int hours;
        if (certifiedHours > 0) {
            hours = certifiedHours;
        } else if (scheduledHours > 0) {
            hours = scheduledHours;
        } else if (command.accreditedHours() != null && command.accreditedHours() > 0) {
            hours = command.accreditedHours();
        } else {
            hours = 4;
        }

        var certificate = new DigitalCertificate(command.volunteerId(), command.convocatoriaId(), hours, certificateHmacSecret);
        var saved = repository.save(certificate);
        try {
            Long userId = volunteersContextFacade.getVolunteerUserId(command.volunteerId());
            if (userId != null && userId > 0) {
                String title = volunteeringContextFacade.getConvocatoriaTitle(command.convocatoriaId());
                notificationsContextFacade.sendNotification(
                        userId,
                        "¡Certificado digital emitido!",
                        "Ya está disponible tu diploma por \"" + title + "\" (" + hours + " h).",
                        NotificationType.CERTIFICADO
                );
            }
        } catch (Exception ignored) {
        }
        return Result.success(saved);
    }
}
