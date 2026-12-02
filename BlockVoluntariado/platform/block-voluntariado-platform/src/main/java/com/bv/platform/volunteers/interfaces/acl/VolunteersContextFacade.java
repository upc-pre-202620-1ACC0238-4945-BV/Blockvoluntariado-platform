package com.bv.platform.volunteers.interfaces.acl;

import com.bv.platform.volunteers.application.commandservices.VolunteerCommandService;
import com.bv.platform.volunteers.application.queryservices.VolunteerQueryService;
import com.bv.platform.volunteers.domain.model.queries.GetVolunteerProfileByIdQuery;
import com.bv.platform.volunteers.domain.model.queries.GetVolunteerProfileByUserIdQuery;
import com.bv.platform.volunteers.domain.repositories.VolunteerProfileRepository;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class VolunteersContextFacade {

    private final VolunteerQueryService queryService;
    private final VolunteerCommandService commandService;
    private final VolunteerProfileRepository profileRepository;

    public VolunteersContextFacade(VolunteerQueryService queryService,
                                   VolunteerCommandService commandService,
                                   VolunteerProfileRepository profileRepository) {
        this.queryService = queryService;
        this.commandService = commandService;
        this.profileRepository = profileRepository;
    }

    public boolean existsVolunteer(Long volunteerId) {
        return queryService.handle(new GetVolunteerProfileByIdQuery(volunteerId)).isPresent();
    }

    public Long getVolunteerIdByUserId(Long userId) {
        return queryService.handle(new GetVolunteerProfileByUserIdQuery(userId))
                .map(profile -> profile.getId())
                .orElse(null);
    }

    public void addAccumulatedHours(Long volunteerId, int hours) {
        commandService.addAccumulatedHours(volunteerId, hours);
    }

    public String getVolunteerFullName(Long volunteerId) {
        if (volunteerId == null) return null;
        return queryService.handle(new GetVolunteerProfileByIdQuery(volunteerId))
                .map(profile -> profile.getName() != null ? profile.getName().getFullName() : null)
                .orElse(null);
    }

    public String getVolunteerFullNameByUserId(Long userId) {
        if (userId == null) return null;
        return queryService.handle(new GetVolunteerProfileByUserIdQuery(userId))
                .map(profile -> profile.getName() != null ? profile.getName().getFullName() : null)
                .orElse(null);
    }

    public Long getVolunteerUserId(Long volunteerId) {
        if (volunteerId == null) return null;
        return queryService.handle(new GetVolunteerProfileByIdQuery(volunteerId))
                .map(profile -> profile.getUserId())
                .orElse(null);
    }

    public List<Long> getVolunteerUserIdsByCause(String causeType) {
        if (causeType == null || causeType.isBlank()) return List.of();
        String needle = causeType.trim().toLowerCase();
        return profileRepository.findAll().stream()
                .filter(p -> p.getPreferences() != null && p.getPreferences().causes() != null &&
                        p.getPreferences().causes().stream().anyMatch(c ->
                                c != null && (c.trim().equalsIgnoreCase(needle) ||
                                        c.trim().toLowerCase().contains(needle) ||
                                        needle.contains(c.trim().toLowerCase()))))
                .map(p -> p.getUserId())
                .filter(id -> id != null && id > 0)
                .distinct()
                .toList();
    }
}
