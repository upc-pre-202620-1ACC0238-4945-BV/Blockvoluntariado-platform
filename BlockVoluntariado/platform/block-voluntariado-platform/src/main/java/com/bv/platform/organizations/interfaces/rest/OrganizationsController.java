package com.bv.platform.organizations.interfaces.rest;

import com.bv.platform.iam.interfaces.acl.IamContextFacade;
import com.bv.platform.organizations.application.services.OrganizationProfileService;
import com.bv.platform.organizations.domain.model.aggregates.OrganizationProfile;
import com.bv.platform.organizations.interfaces.rest.resources.OrganizationProfileResource;
import com.bv.platform.organizations.interfaces.rest.resources.UpdateOrganizationProfileResource;
import com.bv.platform.shared.interfaces.rest.transform.ResponseEntityAssembler;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(value = "/api/v1/organizations", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Organization Management", description = "Gestión de perfil de organizaciones / ONG")
@SecurityRequirement(name = "bearerAuth")
public class OrganizationsController {

    private final OrganizationProfileService organizationProfileService;
    private final IamContextFacade iamContextFacade;

    public OrganizationsController(OrganizationProfileService organizationProfileService,
                                   IamContextFacade iamContextFacade) {
        this.organizationProfileService = organizationProfileService;
        this.iamContextFacade = iamContextFacade;
    }

    @GetMapping("/me")
    @Operation(summary = "Obtener mi perfil de organización", description = "Recupera o inicializa el perfil de la ONG autenticada en sesión.")
    public ResponseEntity<OrganizationProfileResource> getMyProfile(Authentication authentication) {
        if (authentication == null || authentication.getName() == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        Long userId = iamContextFacade.fetchUserIdByUsername(authentication.getName());
        if (userId == null || userId == 0L) {
            return ResponseEntity.notFound().build();
        }
        var profile = organizationProfileService.getOrInitialize(userId, authentication.getName());
        return ResponseEntity.ok(toResource(profile, authentication.getName()));
    }

    @PutMapping("/me")
    @Operation(summary = "Actualizar mi perfil de organización", description = "Actualiza los datos públicos de la ONG autenticada.")
    public ResponseEntity<?> updateMyProfile(Authentication authentication,
                                             @Valid @RequestBody UpdateOrganizationProfileResource resource) {
        if (authentication == null || authentication.getName() == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        Long userId = iamContextFacade.fetchUserIdByUsername(authentication.getName());
        if (userId == null || userId == 0L) {
            return ResponseEntity.notFound().build();
        }
        var result = organizationProfileService.updateProfile(
                userId,
                authentication.getName(),
                resource.organizationName(),
                resource.ruc(),
                resource.phoneNumber(),
                resource.district(),
                resource.address(),
                resource.description(),
                resource.website()
        );
        return ResponseEntityAssembler.toResponseEntityFromResult(
                result,
                p -> toResource(p, authentication.getName()),
                HttpStatus.OK
        );
    }

    @GetMapping("/{userId}/profile")
    @Operation(summary = "Obtener perfil de organización por User ID", description = "Consulta el perfil de una organización dado su ID de usuario.")
    public ResponseEntity<OrganizationProfileResource> getProfileByUserId(@PathVariable Long userId) {
        String email = iamContextFacade.fetchUsernameByUserId(userId);
        if (email == null || email.isBlank()) {
            return ResponseEntity.notFound().build();
        }
        var profile = organizationProfileService.getOrInitialize(userId, email);
        return ResponseEntity.ok(toResource(profile, email));
    }

    @PutMapping("/{userId}/profile")
    @Operation(summary = "Actualizar perfil de organización por User ID", description = "Actualiza el perfil de una organización dado su ID de usuario.")
    public ResponseEntity<?> updateProfileByUserId(@PathVariable Long userId,
                                                   @Valid @RequestBody UpdateOrganizationProfileResource resource,
                                                   Authentication authentication) {
        if (authentication == null || authentication.getName() == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        Long authUserId = iamContextFacade.fetchUserIdByUsername(authentication.getName());
        if (authUserId != null && authUserId > 0L && !authUserId.equals(userId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        String email = iamContextFacade.fetchUsernameByUserId(userId);
        if (email == null || email.isBlank()) {
            email = authentication.getName();
        }
        String finalEmail = email;
        var result = organizationProfileService.updateProfile(
                userId,
                finalEmail,
                resource.organizationName(),
                resource.ruc(),
                resource.phoneNumber(),
                resource.district(),
                resource.address(),
                resource.description(),
                resource.website()
        );
        return ResponseEntityAssembler.toResponseEntityFromResult(
                result,
                p -> toResource(p, finalEmail),
                HttpStatus.OK
        );
    }

    private static OrganizationProfileResource toResource(OrganizationProfile p, String email) {
        return new OrganizationProfileResource(
                p.getId(),
                p.getUserId(),
                email != null ? email : "",
                p.getOrganizationName(),
                p.getRuc(),
                p.getPhoneNumber(),
                p.getDistrict(),
                p.getAddress(),
                p.getDescription(),
                p.getWebsite()
        );
    }
}
