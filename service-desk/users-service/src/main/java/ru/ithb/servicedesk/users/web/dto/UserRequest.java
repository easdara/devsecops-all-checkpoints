package ru.ithb.servicedesk.users.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ru.ithb.servicedesk.users.domain.Role;

public record UserRequest(
        @NotBlank @Size(max = 64) String username,
        @NotBlank @Size(max = 128) String fullName,
        @NotBlank @Email @Size(max = 128) String email,
        @NotNull Role role
) {
}
