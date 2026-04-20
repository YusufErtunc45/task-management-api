package com.taskmanagement.dto.response;

/** Minimal user projection for nested responses (no email). */
public record UserBriefResponse(
        Long id,
        String username,
        String firstName,
        String lastName
) {
}
