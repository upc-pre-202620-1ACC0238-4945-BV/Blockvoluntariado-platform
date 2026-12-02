package com.bv.platform.organizations.application.services;

import com.bv.platform.organizations.domain.model.aggregates.OrganizationProfile;
import com.bv.platform.shared.application.result.ApplicationError;
import com.bv.platform.shared.application.result.Result;

import java.util.Optional;

public interface OrganizationProfileService {
    OrganizationProfile getOrInitialize(Long userId, String emailOrUsername);
    Optional<OrganizationProfile> findByUserId(Long userId);
    Result<OrganizationProfile, ApplicationError> updateProfile(
            Long userId,
            String emailOrUsername,
            String organizationName,
            String ruc,
            String phoneNumber,
            String district,
            String address,
            String description,
            String website
    );
}
