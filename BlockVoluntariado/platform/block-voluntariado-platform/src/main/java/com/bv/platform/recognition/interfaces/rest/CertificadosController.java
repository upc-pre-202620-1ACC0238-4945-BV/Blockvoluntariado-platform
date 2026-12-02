package com.bv.platform.recognition.interfaces.rest;

import com.bv.platform.organizations.interfaces.acl.OrganizationsContextFacade;
import com.bv.platform.recognition.application.commandservices.CertificateCommandService;
import com.bv.platform.recognition.application.queryservices.CertificateQueryService;
import com.bv.platform.recognition.application.queryservices.GamificationQueryService;
import com.bv.platform.recognition.domain.model.aggregates.DigitalCertificate;
import com.bv.platform.recognition.domain.model.commands.IssueCertificateCommand;
import com.bv.platform.recognition.domain.model.queries.GetCertificateByHashQuery;
import com.bv.platform.recognition.domain.model.queries.GetCertificatesByVolunteerIdQuery;
import com.bv.platform.recognition.interfaces.rest.resources.DigitalCertificateResource;
import com.bv.platform.recognition.interfaces.rest.resources.GamificationProfileResource;
import com.bv.platform.recognition.interfaces.rest.resources.IssueCertificateResource;
import com.bv.platform.recognition.interfaces.rest.resources.VolunteerHistoryItemResource;
import com.bv.platform.recognition.interfaces.rest.transform.DigitalCertificateResourceFromEntityAssembler;
import com.bv.platform.shared.interfaces.rest.transform.ResponseEntityAssembler;
import com.bv.platform.volunteering.interfaces.acl.VolunteeringContextFacade;
import com.bv.platform.volunteers.interfaces.acl.VolunteersContextFacade;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Recognition and Certificates", description = "Digital certificates verified via server registry, SHA-256 payload digest, and HMAC-SHA256 issuer signature, plus gamification and CV history")
public class CertificadosController {

    private final CertificateCommandService certificateCommandService;
    private final CertificateQueryService certificateQueryService;
    private final GamificationQueryService gamificationQueryService;
    private final VolunteeringContextFacade volunteeringContextFacade;
    private final OrganizationsContextFacade organizationsContextFacade;
    private final VolunteersContextFacade volunteersContextFacade;
    private final String certificateHmacSecret;

    public CertificadosController(CertificateCommandService certificateCommandService,
                                  CertificateQueryService certificateQueryService,
                                  GamificationQueryService gamificationQueryService,
                                  VolunteeringContextFacade volunteeringContextFacade,
                                  OrganizationsContextFacade organizationsContextFacade,
                                  VolunteersContextFacade volunteersContextFacade,
                                  @Value("${recognition.certificate.hmac-secret:BlockVoluntariadoCertificateHmacSecretKey2026Upc}") String certificateHmacSecret) {
        this.certificateCommandService = certificateCommandService;
        this.certificateQueryService = certificateQueryService;
        this.gamificationQueryService = gamificationQueryService;
        this.volunteeringContextFacade = volunteeringContextFacade;
        this.organizationsContextFacade = organizationsContextFacade;
        this.volunteersContextFacade = volunteersContextFacade;
        this.certificateHmacSecret = certificateHmacSecret;
    }

    private DigitalCertificateResource toResource(DigitalCertificate cert) {
        var convOpt = volunteeringContextFacade.fetchConvocatoriaById(cert.getConvocatoriaId());
        String title = convOpt.map(c -> c.getTitle())
                .orElse("Convocatoria #" + cert.getConvocatoriaId());
        Long orgId = convOpt.map(c -> c.getOrganizationId()).orElse(null);
        String orgName = organizationsContextFacade.getOrganizationName(orgId);
        String volunteerName = volunteersContextFacade.getVolunteerFullName(cert.getVolunteerId());
        String district = convOpt.map(c -> c.getUbicacion() != null ? c.getUbicacion().district() : null).orElse(null);
        String addressLine = convOpt.map(c -> c.getUbicacion() != null ? c.getUbicacion().addressLine() : null).orElse(null);
        String startDate = convOpt.map(c -> c.getHorario() != null && c.getHorario().startDate() != null ? c.getHorario().startDate().toString() : null).orElse(null);
        String endDate = convOpt.map(c -> c.getHorario() != null && c.getHorario().endDate() != null ? c.getHorario().endDate().toString() : null).orElse(null);
        String startTime = convOpt.map(c -> c.getHorario() != null ? c.getHorario().startTime() : null).orElse(null);
        String endTime = convOpt.map(c -> c.getHorario() != null ? c.getHorario().endTime() : null).orElse(null);

        return DigitalCertificateResourceFromEntityAssembler.toResourceFromEntity(
                cert,
                cert.verifyIntegrity(certificateHmacSecret),
                orgId,
                title,
                orgName,
                volunteerName,
                district,
                addressLine,
                startDate,
                endDate,
                startTime,
                endTime
        );
    }

    @PostMapping("/api/v1/volunteers/{volunteerId}/certificados")
    @Operation(summary = "Issue digital certificate", description = "Issues a digital certificate with a canonical SHA-256 payload digest and a server-side HMAC-SHA256 issuer signature.")
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<?> issueCertificate(@PathVariable Long volunteerId,
                                              @Valid @RequestBody IssueCertificateResource resource) {
        var command = new IssueCertificateCommand(
                volunteerId,
                resource.convocatoriaId(),
                resource.accreditedHours()
        );
        var result = certificateCommandService.handle(command);
        return ResponseEntityAssembler.toResponseEntityFromResult(
                result,
                this::toResource,
                HttpStatus.CREATED
        );
    }

    @GetMapping("/api/v1/volunteers/{volunteerId}/certificados")
    @Operation(summary = "List volunteer certificates", description = "Retrieves all digital certificates issued to a university student.")
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<List<DigitalCertificateResource>> getCertificatesByVolunteer(@PathVariable Long volunteerId) {
        var query = new GetCertificatesByVolunteerIdQuery(volunteerId);
        var certs = certificateQueryService.handle(query);
        var resources = certs.stream()
                .map(this::toResource)
                .toList();
        return ResponseEntity.ok(resources);
    }

    @GetMapping("/api/v1/certificados/verificar/{verificationHash}")
    @Operation(summary = "Public certificate verification", description = "Verifies a digital certificate against the server registry by checking both its SHA-256 payload digest and HMAC-SHA256 issuer signature.")
    public ResponseEntity<DigitalCertificateResource> verifyCertificate(@PathVariable String verificationHash) {
        var query = new GetCertificateByHashQuery(verificationHash);
        var cert = certificateQueryService.handle(query);
        return cert
                .map(this::toResource)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/api/v1/volunteers/{volunteerId}/logros")
    @Operation(summary = "Consultar logros y gamificación", description = "Consulta las horas acumuladas validadas, nivel alcanzado e insignias ganadas por el voluntario.")
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<GamificationProfileResource> getGamificationProfile(@PathVariable Long volunteerId) {
        var profile = gamificationQueryService.getGamificationProfile(volunteerId);
        return ResponseEntity.ok(profile);
    }

    @GetMapping("/api/v1/volunteers/{volunteerId}/historial")
    @Operation(summary = "Historial verificado para CV", description = "Genera el reporte histórico estructurado de actividades concluidas para adjuntar al CV o portafolio.")
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<List<VolunteerHistoryItemResource>> getVolunteerHistory(@PathVariable Long volunteerId) {
        var history = gamificationQueryService.getVolunteerHistory(volunteerId);
        return ResponseEntity.ok(history);
    }
}
