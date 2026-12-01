package com.bv.platform.shared.infrastructure.persistence.jpa.seeding;

import com.bv.platform.iam.application.commandservices.RoleCommandService;
import com.bv.platform.iam.application.commandservices.UserCommandService;
import com.bv.platform.iam.domain.model.commands.SeedRolesCommand;
import com.bv.platform.iam.domain.model.commands.SignUpCommand;
import com.bv.platform.iam.domain.model.entities.Role;
import com.bv.platform.iam.domain.model.valueobjects.Roles;
import com.bv.platform.iam.domain.repositories.UserRepository;
import com.bv.platform.participation.application.commandservices.ParticipationCommandService;
import com.bv.platform.participation.domain.model.commands.CreateActividadCommand;
import com.bv.platform.volunteering.application.commandservices.ConvocatoriaCommandService;
import com.bv.platform.volunteering.domain.model.commands.CreateConvocatoriaCommand;
import com.bv.platform.volunteering.domain.model.commands.PublishConvocatoriaCommand;
import com.bv.platform.volunteering.domain.repositories.ConvocatoriaRepository;
import com.bv.platform.volunteers.application.commandservices.VolunteerCommandService;
import com.bv.platform.volunteers.domain.model.commands.CreateVolunteerProfileCommand;
import com.bv.platform.volunteers.domain.model.commands.UpdateVolunteerPreferencesCommand;
import com.bv.platform.volunteers.interfaces.acl.VolunteersContextFacade;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

/**
 * Seeds initial demo users, volunteer profile, and published volunteer opportunities
 * when the database starts empty outside of the automated test profile.
 */
@Component
@Profile("!test")
@Slf4j
public class DemoDataSeeder {

    private final RoleCommandService roleCommandService;
    private final UserCommandService userCommandService;
    private final UserRepository userRepository;
    private final VolunteerCommandService volunteerCommandService;
    private final VolunteersContextFacade volunteersContextFacade;
    private final ConvocatoriaCommandService convocatoriaCommandService;
    private final ConvocatoriaRepository convocatoriaRepository;
    private final ParticipationCommandService participationCommandService;

    public DemoDataSeeder(RoleCommandService roleCommandService,
                          UserCommandService userCommandService,
                          UserRepository userRepository,
                          VolunteerCommandService volunteerCommandService,
                          VolunteersContextFacade volunteersContextFacade,
                          ConvocatoriaCommandService convocatoriaCommandService,
                          ConvocatoriaRepository convocatoriaRepository,
                          ParticipationCommandService participationCommandService) {
        this.roleCommandService = roleCommandService;
        this.userCommandService = userCommandService;
        this.userRepository = userRepository;
        this.volunteerCommandService = volunteerCommandService;
        this.volunteersContextFacade = volunteersContextFacade;
        this.convocatoriaCommandService = convocatoriaCommandService;
        this.convocatoriaRepository = convocatoriaRepository;
        this.participationCommandService = participationCommandService;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Order(2)
    public void seedDemoData() {
        roleCommandService.handle(new SeedRolesCommand());

        var studentUser = userRepository.findByUsername("student@upc.edu.pe").orElseGet(() -> {
            var res = userCommandService.handle(new SignUpCommand(
                    "student@upc.edu.pe",
                    "Student123!",
                    List.of(new Role(Roles.ROLE_STUDENT))
            ));
            return res.toOptional().orElse(null);
        });

        if (studentUser != null && volunteersContextFacade.getVolunteerIdByUserId(studentUser.getId()) == null) {
            var profileRes = volunteerCommandService.handle(new CreateVolunteerProfileCommand(
                    studentUser.getId(),
                    "Sebastian",
                    "Tavara",
                    "72849102",
                    "UPC - Universidad Peruana de Ciencias Aplicadas",
                    "U20241E179",
                    "+51 987654321"
            ));
            profileRes.toOptional().ifPresent(profile ->
                    volunteerCommandService.handle(new UpdateVolunteerPreferencesCommand(
                            profile.getId(),
                            List.of("Environment", "Education", "Technology"),
                            "Saturdays 08:00 - 13:00",
                            "HYBRID"
                    ))
            );
        }

        var ongUser = userRepository.findByUsername("ong@techo.org").orElseGet(() -> {
            var res = userCommandService.handle(new SignUpCommand(
                    "ong@techo.org",
                    "Organization123!",
                    List.of(new Role(Roles.ROLE_ORGANIZATION))
            ));
            return res.toOptional().orElse(null);
        });

        if (convocatoriaRepository.findAll().isEmpty() && ongUser != null) {
            Long orgId = ongUser.getId();
            var seeds = List.of(
                    new CreateConvocatoriaCommand(
                            orgId,
                            "Costa Verde Coastal Cleanup",
                            "Community waste collection and coastal ecosystem awareness along Agua Dulce beach in Chorrillos.",
                            "Environment",
                            30,
                            LocalDate.now().plusDays(5),
                            LocalDate.now().plusDays(5),
                            "08:00",
                            "12:00",
                            "Chorrillos",
                            "Playa Agua Dulce, Costa Verde",
                            -12.1642,
                            -77.0246
                    ),
                    new CreateConvocatoriaCommand(
                            orgId,
                            "Primary School Math & Reading Mentoring",
                            "Support primary school students in San Juan de Lurigancho with homework and reading comprehension.",
                            "Education",
                            15,
                            LocalDate.now().plusDays(7),
                            LocalDate.now().plusDays(7),
                            "15:00",
                            "18:00",
                            "San Juan de Lurigancho",
                            "Av. Proceres de la Independencia 1420",
                            -12.0067,
                            -77.0074
                    ),
                    new CreateConvocatoriaCommand(
                            orgId,
                            "Urban Reforestation in Miraflores",
                            "Plant native coastal shrubs and maintain green park corridors with municipal environmental staff.",
                            "Environment",
                            25,
                            LocalDate.now().plusDays(10),
                            LocalDate.now().plusDays(10),
                            "09:00",
                            "13:00",
                            "Miraflores",
                            "Parque Maria Reiche, Malecon de la Marina",
                            -12.1157,
                            -77.0469
                    ),
                    new CreateConvocatoriaCommand(
                            orgId,
                            "Digital Inclusion Workshop for Seniors",
                            "Teach older adults how to use smartphones, online banking safety, and video calls.",
                            "Technology",
                            12,
                            LocalDate.now().plusDays(12),
                            LocalDate.now().plusDays(12),
                            "10:00",
                            "13:00",
                            "Barranco",
                            "Plaza Municipal de Barranco 105",
                            -12.1492,
                            -77.0218
                    ),
                    new CreateConvocatoriaCommand(
                            orgId,
                            "Community Food Bank Logistics",
                            "Classify and package nutritional kits for vulnerable families in Santiago de Surco.",
                            "Community",
                            20,
                            LocalDate.now().plusDays(14),
                            LocalDate.now().plusDays(14),
                            "08:30",
                            "12:30",
                            "Santiago de Surco",
                            "Av. Caminos del Inca 2450",
                            -12.1375,
                            -76.9852
                    )
            );

            for (int i = 0; i < seeds.size(); i++) {
                final int index = i;
                var created = convocatoriaCommandService.handle(seeds.get(i));
                created.toOptional().ifPresent(conv -> {
                    convocatoriaCommandService.handle(new PublishConvocatoriaCommand(conv.getId()));
                    if (index == 0) {
                        participationCommandService.handle(new CreateActividadCommand(
                                conv.getId(),
                                conv.getTitle(),
                                conv.getHorario().startDate()
                        ));
                    }
                });
            }
            log.info("Seeded {} demo volunteer opportunities with Lima coordinates.", seeds.size());
        }
    }
}
