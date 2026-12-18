package org.elis.ecommerce.entity;

/**
 * Ruoli applicativi. Il nome dell'enum coincide con l'authority di Spring Security
 * (prefisso ROLE_ incluso), quindi in SecurityConfig si usa hasRole("ADMIN") / hasRole("CUSTOMER").
 */
public enum Role {
    ROLE_ADMIN,
    ROLE_CUSTOMER
}
