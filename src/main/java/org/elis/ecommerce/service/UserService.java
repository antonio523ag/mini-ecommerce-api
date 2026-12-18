package org.elis.ecommerce.service;

import lombok.RequiredArgsConstructor;
import org.elis.ecommerce.entity.Cart;
import org.elis.ecommerce.entity.Role;
import org.elis.ecommerce.entity.User;
import org.elis.ecommerce.exception.DuplicateResourceException;
import org.elis.ecommerce.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    /** Registra un nuovo CUSTOMER con password BCrypt e carrello vuoto associato. */
    public User registerCustomer(String username, String email, String rawPassword) {
        if (userRepository.existsByUsername(username)) {
            throw new DuplicateResourceException("Username " + username + " gia' in uso");
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("Email " + email + " gia' registrata");
        }
        User user = User.builder()
                .username(username)
                .email(email.toLowerCase())
                .password(passwordEncoder.encode(rawPassword))
                .role(Role.ROLE_CUSTOMER)
                .build();
        user.assignCart(new Cart());
        return userRepository.save(user);
    }
}
