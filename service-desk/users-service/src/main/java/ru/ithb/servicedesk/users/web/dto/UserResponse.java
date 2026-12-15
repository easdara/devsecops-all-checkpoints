package ru.ithb.servicedesk.users.web.dto;

import ru.ithb.servicedesk.users.domain.Role;
import ru.ithb.servicedesk.users.domain.User;

import java.io.Serializable;
import java.time.Instant;

public record UserResponse(
        Long id,
        String username,
        String fullName,
        String email,
        Role role,
        Instant createdAt
) implements Serializable {

    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                user.getCreatedAt()
        );
    }
}
