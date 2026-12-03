package ir.tax.trustedtaxpayers.application.config;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.OidcUserAuthority;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertTrue;

class AaOidcSecurityConfigTest {

    @Test
    void mapsWso2GroupsClaimToAuthorities() {
        OidcIdToken token = new OidcIdToken(
                "test-token",
                Instant.now(),
                Instant.now().plusSeconds(300),
                Map.of("sub", "test-user", "groups", List.of("/tenant/ADMIN", "/tenant/USER"))
        );

        Set<GrantedAuthority> mapped = AaOidcSecurityConfig.aaAuthoritiesMapper()
                .mapAuthorities(Set.of(new OidcUserAuthority("OIDC_USER", token)));

        assertTrue(mapped.stream().anyMatch(authority -> "ADMIN".equals(authority.getAuthority())));
        assertTrue(mapped.stream().anyMatch(authority -> "USER".equals(authority.getAuthority())));
    }

    @Test
    void doesNotInventAdminAuthorityWhenClaimIsMissing() {
        OidcIdToken token = new OidcIdToken(
                "test-token",
                Instant.now(),
                Instant.now().plusSeconds(300),
                Map.of("sub", "test-user")
        );

        Set<GrantedAuthority> mapped = AaOidcSecurityConfig.aaAuthoritiesMapper()
                .mapAuthorities(Set.of(new OidcUserAuthority("OIDC_USER", token)));

        assertTrue(mapped.stream().noneMatch(authority -> "ADMIN".equals(authority.getAuthority())));
    }
}
