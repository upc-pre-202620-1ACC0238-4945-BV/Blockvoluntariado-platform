package com.bv.platform.organizations.interfaces.rest.resources;

public record OrganizationProfileResource(
        Long id,
        Long userId,
        String email,
        String organizationName,
        String ruc,
        String phoneNumber,
        String district,
        String address,
        String description,
        String website
) {}
