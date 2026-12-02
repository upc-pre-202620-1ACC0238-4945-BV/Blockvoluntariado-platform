package com.bv.platform.organizations.infrastructure.persistence.jpa.adapters;

import com.bv.platform.organizations.domain.model.aggregates.OrganizationProfile;
import com.bv.platform.organizations.domain.repositories.OrganizationProfileRepository;
import com.bv.platform.organizations.infrastructure.persistence.jpa.assemblers.OrganizationProfilePersistenceAssembler;
import com.bv.platform.organizations.infrastructure.persistence.jpa.repositories.OrganizationProfilePersistenceRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class OrganizationProfileRepositoryImpl implements OrganizationProfileRepository {

    private final OrganizationProfilePersistenceRepository persistenceRepository;

    public OrganizationProfileRepositoryImpl(OrganizationProfilePersistenceRepository persistenceRepository) {
        this.persistenceRepository = persistenceRepository;
    }

    @Override
    public Optional<OrganizationProfile> findByUserId(Long userId) {
        return persistenceRepository.findByUserId(userId)
                .map(OrganizationProfilePersistenceAssembler::toDomainFromPersistence);
    }

    @Override
    public boolean existsByUserId(Long userId) {
        return persistenceRepository.existsByUserId(userId);
    }

    @Override
    public OrganizationProfile save(OrganizationProfile profile) {
        var entity = OrganizationProfilePersistenceAssembler.toPersistenceFromDomain(profile);
        var saved = persistenceRepository.save(entity);
        return OrganizationProfilePersistenceAssembler.toDomainFromPersistence(saved);
    }
}
