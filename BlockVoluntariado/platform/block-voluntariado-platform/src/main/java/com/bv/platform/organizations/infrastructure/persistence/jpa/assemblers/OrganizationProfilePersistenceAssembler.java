package com.bv.platform.organizations.infrastructure.persistence.jpa.assemblers;

import com.bv.platform.organizations.domain.model.aggregates.OrganizationProfile;
import com.bv.platform.organizations.infrastructure.persistence.jpa.entities.OrganizationProfilePersistenceEntity;

public final class OrganizationProfilePersistenceAssembler {

    private OrganizationProfilePersistenceAssembler() {
    }

    public static OrganizationProfile toDomainFromPersistence(OrganizationProfilePersistenceEntity entity) {
        if (entity == null) return null;
        return new OrganizationProfile(
                entity.getId(),
                entity.getUserId(),
                entity.getOrganizationName(),
                entity.getRuc(),
                entity.getPhoneNumber(),
                entity.getDistrict(),
                entity.getAddress(),
                entity.getDescription(),
                entity.getWebsite()
        );
    }

    public static OrganizationProfilePersistenceEntity toPersistenceFromDomain(OrganizationProfile domain) {
        if (domain == null) return null;
        var entity = new OrganizationProfilePersistenceEntity();
        if (domain.getId() != null) {
            entity.setId(domain.getId());
        }
        entity.setUserId(domain.getUserId());
        entity.setOrganizationName(domain.getOrganizationName());
        entity.setRuc(domain.getRuc());
        entity.setPhoneNumber(domain.getPhoneNumber());
        entity.setDistrict(domain.getDistrict());
        entity.setAddress(domain.getAddress());
        entity.setDescription(domain.getDescription());
        entity.setWebsite(domain.getWebsite());
        return entity;
    }
}
