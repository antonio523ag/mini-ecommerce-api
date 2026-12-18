package org.elis.ecommerce.dto.auth;

import org.elis.ecommerce.entity.Role;

public record UserResponse(
        Long id,
        String username,
        String email,
        Role role
) {
}
