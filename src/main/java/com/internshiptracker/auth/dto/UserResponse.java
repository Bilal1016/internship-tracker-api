package com.internshiptracker.auth.dto;

import com.internshiptracker.security.UserPrincipal;
import com.internshiptracker.user.User;

public record UserResponse(Long id, String email, String fullName) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getFullName());
    }

    public static UserResponse from(UserPrincipal principal) {
        return new UserResponse(principal.getId(), principal.getUsername(), principal.getFullName());
    }
}
