package com.bv.platform.organizations.interfaces.rest.resources;

import jakarta.validation.constraints.NotBlank;

public record UpdateOrganizationProfileResource(
        @NotBlank(message = "El nombre de la organización es obligatorio.")
        String organizationName,
        String ruc,
        String phoneNumber,
        String district,
        String address,
        String description,
        String website
) {}
