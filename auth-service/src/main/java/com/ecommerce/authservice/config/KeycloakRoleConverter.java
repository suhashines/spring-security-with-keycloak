package com.ecommerce.authservice.config;// KeycloakRealmRoleConverter.java
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.*;

public class KeycloakRoleConverter implements Converter<Jwt, Collection<GrantedAuthority>> {

    private final String clientId; // e.g. "product-client"

    public KeycloakRoleConverter(String clientId) {
        this.clientId = clientId;
    }

    @Override
    public Collection<GrantedAuthority> convert(Jwt jwt) {
        Set<GrantedAuthority> authorities = new HashSet<>();

        // 1) realm roles
        Map<String, Object> realmAccess = jwt.getClaim("realm_access");
        if (realmAccess != null && realmAccess.containsKey("roles")) {
            Object rolesObj = realmAccess.get("roles");
            if (rolesObj instanceof Collection) {
                ((Collection<?>) rolesObj).forEach(r ->
                        authorities.add(new SimpleGrantedAuthority("ROLE_" + r.toString()))
                );
            }
        }

        // 2) client roles under resource_access.{clientId}.roles
        Map<String, Object> resourceAccess = jwt.getClaim("resource_access");
        if (resourceAccess != null && resourceAccess.containsKey(clientId)) {
            Object clientMapObj = resourceAccess.get(clientId);
            if (clientMapObj instanceof Map<?, ?> clientMap) {
                Object roles = clientMap.get("roles");
                if (roles instanceof Collection) {
                    ((Collection<?>) roles).forEach(r ->
                            authorities.add(new SimpleGrantedAuthority("ROLE_" + r.toString()))
                    );
                }
            }
        }

        // optional: include 'scope' as authorities if you want
        return authorities;
    }
}
