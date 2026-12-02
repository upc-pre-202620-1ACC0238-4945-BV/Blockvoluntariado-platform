package com.bv.platform.recognition.interfaces.rest.resources;

import java.util.List;

public record ParticipantRatingSummaryResource(
        Long volunteerId,
        String volunteerName,
        String volunteerUsername,
        double averageScore,
        int totalReviews,
        List<EvaluacionResource> reviews
) {}
