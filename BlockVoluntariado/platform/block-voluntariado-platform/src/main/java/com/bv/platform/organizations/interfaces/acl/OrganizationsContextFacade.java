package com.bv.platform.organizations.interfaces.acl;

import com.bv.platform.iam.interfaces.acl.IamContextFacade;
import com.bv.platform.organizations.application.services.OrganizationProfileService;
import org.springframework.stereotype.Component;

@Component
public class OrganizationsContextFacade {

    private final OrganizationProfileService service;
    private final IamContextFacade iamContextFacade;

    public OrganizationsContextFacade(OrganizationProfileService service, IamContextFacade iamContextFacade) {
        this.service = service;
        this.iamContextFacade = iamContextFacade;
    }

    public void initializeDefaultProfile(Long userId, String emailOrUsername) {
        if (userId != null && userId > 0) {
            service.getOrInitialize(userId, emailOrUsername);
        }
    }

    public String getOrganizationName(Long userId) {
        if (userId == null || userId <= 0) {
            return "Organización Aliada";
        }
        return service.findByUserId(userId)
                .map(p -> p.getOrganizationName())
                .filter(name -> name != null && !name.isBlank())
                .orElseGet(() -> {
                    String username = iamContextFacade.fetchUsernameByUserId(userId);
                    if (username != null && !username.isBlank()) {
                        String prefix = username.contains("@")
                                ? username.substring(0, username.indexOf('@'))
                                : username;
                        if (!prefix.isBlank()) {
                            return prefix.substring(0, 1).toUpperCase() + prefix.substring(1);
                        }
                    }
                    return "Organización #" + userId;
                });
    }
}
