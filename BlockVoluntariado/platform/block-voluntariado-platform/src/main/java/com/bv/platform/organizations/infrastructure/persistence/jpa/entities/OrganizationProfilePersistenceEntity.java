package com.bv.platform.organizations.infrastructure.persistence.jpa.entities;

import com.bv.platform.shared.infrastructure.persistence.jpa.entities.AuditableAbstractPersistenceEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "organization_profiles")
@Getter
@Setter
@NoArgsConstructor
public class OrganizationProfilePersistenceEntity extends AuditableAbstractPersistenceEntity {

    @Column(name = "user_id", nullable = false, unique = true)
    private Long userId;

    @Column(name = "organization_name", nullable = false, length = 150)
    private String organizationName;

    @Column(name = "ruc", length = 20)
    private String ruc;

    @Column(name = "phone_number", length = 30)
    private String phoneNumber;

    @Column(name = "district", length = 100)
    private String district;

    @Column(name = "address", length = 255)
    private String address;

    @Column(name = "description", length = 1000)
    private String description;

    @Column(name = "website", length = 255)
    private String website;
}
