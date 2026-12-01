package com.bv.platform.applications.interfaces.rest.resources;

public record CreatePostulacionResource(
        Long volunteerId,
        String motivationMessage
) {
    public CreatePostulacionResource(Long volunteerId) {
        this(volunteerId, null);
    }
}
