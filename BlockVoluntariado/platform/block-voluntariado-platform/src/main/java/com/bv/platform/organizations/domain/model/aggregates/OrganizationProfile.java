package com.bv.platform.organizations.domain.model.aggregates;

import com.bv.platform.shared.domain.model.aggregates.AbstractDomainAggregateRoot;
import lombok.Getter;
import lombok.Setter;

@Getter
public class OrganizationProfile extends AbstractDomainAggregateRoot<OrganizationProfile> {

    @Setter
    private Long id;
    private Long userId;
    private String organizationName;
    private String ruc;
    private String phoneNumber;
    private String district;
    private String address;
    private String description;
    private String website;

    public OrganizationProfile() {
    }

    public OrganizationProfile(Long id, Long userId, String organizationName, String ruc,
                               String phoneNumber, String district, String address,
                               String description, String website) {
        this.id = id;
        this.userId = userId;
        this.organizationName = organizationName;
        this.ruc = ruc;
        this.phoneNumber = phoneNumber;
        this.district = district;
        this.address = address;
        this.description = description;
        this.website = website;
    }

    public static OrganizationProfile defaultForUser(Long userId, String emailOrUsername) {
        String baseName = "Organización #" + userId;
        if (emailOrUsername != null && !emailOrUsername.isBlank()) {
            String prefix = emailOrUsername.contains("@")
                    ? emailOrUsername.substring(0, emailOrUsername.indexOf('@'))
                    : emailOrUsername;
            if (!prefix.isBlank()) {
                baseName = prefix.substring(0, 1).toUpperCase() + prefix.substring(1);
            }
        }
        return new OrganizationProfile(
                null,
                userId,
                baseName,
                "",
                "",
                "Lima",
                "",
                "",
                ""
        );
    }

    public void updateProfile(String organizationName, String ruc, String phoneNumber,
                              String district, String address, String description, String website) {
        if (organizationName != null && !organizationName.isBlank()) {
            this.organizationName = organizationName.trim();
        }
        this.ruc = ruc != null ? ruc.trim() : "";
        this.phoneNumber = phoneNumber != null ? phoneNumber.trim() : "";
        this.district = district != null ? district.trim() : "";
        this.address = address != null ? address.trim() : "";
        this.description = description != null ? description.trim() : "";
        this.website = website != null ? website.trim() : "";
    }
}
