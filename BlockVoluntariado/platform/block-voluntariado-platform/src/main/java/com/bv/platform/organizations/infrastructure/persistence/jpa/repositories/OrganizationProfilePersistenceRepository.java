package com.bv.platform.organizations.infrastructure.persistence.jpa.repositories;

import com.bv.platform.organizations.infrastructure.persistence.jpa.entities.OrganizationProfilePersistenceEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface OrganizationProfilePersistenceRepository extends JpaRepository<OrganizationProfilePersistenceEntity, Long> {
    Optional<OrganizationProfilePersistenceEntity> findByUserId(Long userId);
    boolean existsByUserId(Long userId);
}
