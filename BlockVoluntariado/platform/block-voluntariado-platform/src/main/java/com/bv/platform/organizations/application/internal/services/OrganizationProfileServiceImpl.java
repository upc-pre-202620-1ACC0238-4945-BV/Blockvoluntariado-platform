package com.bv.platform.organizations.application.internal.services;

import com.bv.platform.organizations.application.services.OrganizationProfileService;
import com.bv.platform.organizations.domain.model.aggregates.OrganizationProfile;
import com.bv.platform.organizations.domain.repositories.OrganizationProfileRepository;
import com.bv.platform.shared.application.result.ApplicationError;
import com.bv.platform.shared.application.result.Result;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class OrganizationProfileServiceImpl implements OrganizationProfileService {

    private final OrganizationProfileRepository repository;

    public OrganizationProfileServiceImpl(OrganizationProfileRepository repository) {
        this.repository = repository;
    }

    @Override
    public OrganizationProfile getOrInitialize(Long userId, String emailOrUsername) {
        return repository.findByUserId(userId)
                .orElseGet(() -> repository.save(OrganizationProfile.defaultForUser(userId, emailOrUsername)));
    }

    @Override
    public Optional<OrganizationProfile> findByUserId(Long userId) {
        return repository.findByUserId(userId);
    }

    @Override
    public Result<OrganizationProfile, ApplicationError> updateProfile(
            Long userId,
            String emailOrUsername,
            String organizationName,
            String ruc,
            String phoneNumber,
            String district,
            String address,
            String description,
            String website) {
        if (userId == null || userId <= 0) {
            return Result.failure(ApplicationError.validationError("userId", "El ID de la organización es obligatorio."));
        }
        if (organizationName == null || organizationName.isBlank()) {
            return Result.failure(ApplicationError.validationError("organizationName", "El nombre de la organización es obligatorio."));
        }
        var profile = repository.findByUserId(userId)
                .orElseGet(() -> OrganizationProfile.defaultForUser(userId, emailOrUsername));
        profile.updateProfile(organizationName, ruc, phoneNumber, district, address, description, website);
        return Result.success(repository.save(profile));
    }
}
