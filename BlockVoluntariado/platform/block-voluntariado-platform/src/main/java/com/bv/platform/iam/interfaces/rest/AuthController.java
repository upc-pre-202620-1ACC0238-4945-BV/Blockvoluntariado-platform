package com.bv.platform.iam.interfaces.rest;

import com.bv.platform.iam.application.commandservices.UserCommandService;
import com.bv.platform.iam.domain.model.commands.PasswordRecoveryCommand;
import com.bv.platform.iam.domain.model.commands.SignInCommand;
import com.bv.platform.iam.domain.model.commands.SignUpCommand;
import com.bv.platform.iam.domain.model.entities.Role;
import com.bv.platform.iam.domain.model.valueobjects.Roles;
import com.bv.platform.iam.interfaces.rest.resources.PasswordRecoveryResource;
import com.bv.platform.iam.interfaces.rest.resources.SignInResource;
import com.bv.platform.iam.interfaces.rest.resources.SignUpResource;
import com.bv.platform.iam.interfaces.rest.transform.AuthenticatedUserResourceFromEntityAssembler;
import com.bv.platform.iam.interfaces.rest.transform.UserResourceFromEntityAssembler;
import com.bv.platform.organizations.interfaces.acl.OrganizationsContextFacade;
import com.bv.platform.shared.interfaces.rest.resources.MessageResource;
import com.bv.platform.shared.interfaces.rest.transform.ResponseEntityAssembler;
import com.bv.platform.volunteers.application.commandservices.VolunteerCommandService;
import com.bv.platform.volunteers.domain.model.commands.CreateVolunteerProfileCommand;
import com.bv.platform.volunteers.interfaces.acl.VolunteersContextFacade;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Authentication and authorization controller with endpoints specified in BlockVoluntariado bounded context.
 */
@RestController
@RequestMapping(value = "/api/v1/auth", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Authentication", description = "Authentication, registration, and password recovery endpoints")
public class AuthController {

    private final UserCommandService userCommandService;
    private final VolunteersContextFacade volunteersContextFacade;
    private final VolunteerCommandService volunteerCommandService;
    private final OrganizationsContextFacade organizationsContextFacade;

    public AuthController(UserCommandService userCommandService,
                          VolunteersContextFacade volunteersContextFacade,
                          VolunteerCommandService volunteerCommandService,
                          OrganizationsContextFacade organizationsContextFacade) {
        this.userCommandService = userCommandService;
        this.volunteersContextFacade = volunteersContextFacade;
        this.volunteerCommandService = volunteerCommandService;
        this.organizationsContextFacade = organizationsContextFacade;
    }

    @PostMapping("/register/student")
    @Operation(summary = "Register new student", description = "Registers a University Student account and initializes a default volunteer profile.")
    public ResponseEntity<?> registerStudent(@Valid @RequestBody SignUpResource resource) {
        var command = new SignUpCommand(resource.email(), resource.password(), List.of(new Role(Roles.ROLE_STUDENT)));
        var result = userCommandService.handle(command);
        result.toOptional().ifPresent(user -> {
            if (volunteersContextFacade.getVolunteerIdByUserId(user.getId()) == null) {
                var prefix = user.getUsername().contains("@")
                        ? user.getUsername().substring(0, user.getUsername().indexOf('@'))
                        : user.getUsername();
                var cleanName = prefix.isBlank() ? "Student" : prefix.substring(0, 1).toUpperCase() + prefix.substring(1);
                var dni = String.format("9%07d", user.getId() % 10_000_000L);
                var code = "U" + String.format("%09d", 202600000L + user.getId());
                volunteerCommandService.handle(new CreateVolunteerProfileCommand(
                        user.getId(),
                        cleanName,
                        "Volunteer",
                        dni,
                        "UPC",
                        code,
                        "+51 900000000"
                ));
            }
        });
        return ResponseEntityAssembler.toResponseEntityFromResult(result, UserResourceFromEntityAssembler::toResourceFromEntity, HttpStatus.CREATED);
    }

    @PostMapping("/register/ong")
    @Operation(summary = "Register new NGO / Organization", description = "Registers an NGO Representative account.")
    public ResponseEntity<?> registerOrganization(@Valid @RequestBody SignUpResource resource) {
        var command = new SignUpCommand(resource.email(), resource.password(), List.of(new Role(Roles.ROLE_ORGANIZATION)));
        var result = userCommandService.handle(command);
        result.toOptional().ifPresent(user ->
                organizationsContextFacade.initializeDefaultProfile(user.getId(), user.getUsername())
        );
        return ResponseEntityAssembler.toResponseEntityFromResult(result, UserResourceFromEntityAssembler::toResourceFromEntity, HttpStatus.CREATED);
    }

    @PostMapping("/login")
    @Operation(summary = "Sign in", description = "Authenticates a user and returns a JWT Bearer token with role and volunteerId metadata.")
    public ResponseEntity<?> login(@Valid @RequestBody SignInResource resource) {
        var command = new SignInCommand(resource.username(), resource.password());
        var result = userCommandService.handle(command);
        return ResponseEntityAssembler.toResponseEntityFromResult(
                result,
                pair -> {
                    var user = pair.getFirst();
                    var volunteerId = volunteersContextFacade.getVolunteerIdByUserId(user.getId());
                    return AuthenticatedUserResourceFromEntityAssembler.toResourceFromEntity(user, pair.getSecond(), volunteerId);
                },
                HttpStatus.OK
        );
    }

    @PostMapping("/password-recovery")
    @Operation(summary = "Password recovery", description = "Initiates the password recovery flow for the specified email address.")
    public ResponseEntity<?> passwordRecovery(@Valid @RequestBody PasswordRecoveryResource resource) {
        var command = new PasswordRecoveryCommand(resource.email());
        var result = userCommandService.handle(command);
        return ResponseEntityAssembler.toResponseEntityFromResult(result, MessageResource::new, HttpStatus.OK);
    }
}
