package com.bv.platform.organizations.domain.repositories;

import com.bv.platform.organizations.domain.model.aggregates.OrganizationProfile;

import java.util.Optional;

public interface OrganizationProfileRepository {
    Optional<OrganizationProfile> findByUserId(Long userId);
    boolean existsByUserId(Long userId);
    OrganizationProfile save(OrganizationProfile profile);
}
