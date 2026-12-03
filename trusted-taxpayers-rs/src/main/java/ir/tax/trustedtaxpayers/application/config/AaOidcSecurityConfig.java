package ir.tax.trustedtaxpayers.application.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.oidc.user.OidcUserAuthority;
import org.springframework.security.core.authority.mapping.GrantedAuthoritiesMapper;
import org.springframework.security.web.SecurityFilterChain;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Browser security for the A&A console. API authentication remains in the
 * stateless JWT filter chain; this chain uses an OIDC session and keeps CSRF enabled.
 */
@Configuration
public class AaOidcSecurityConfig {

    @Bean
    @Order(1)
    SecurityFilterChain aaBrowserSecurity(HttpSecurity http) throws Exception {
        return http
                .securityMatcher("/aa/**", "/oauth2/**", "/login/**", "/logout")
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/oauth2/**", "/login/**").permitAll()
                        .requestMatchers("/aa/**").hasAuthority("ADMIN")
                        .anyRequest().authenticated())
                .oauth2Login(oauth2 -> oauth2
                        .userInfoEndpoint(userInfo -> userInfo.userAuthoritiesMapper(aaAuthoritiesMapper())))
                .logout(logout -> logout.logoutSuccessUrl("/aa/users?loggedOut"))
                .build();
    }

    /**
     * WSO2 deployments commonly expose roles through groups or roles claims.
     * The deployment must map its actual administrator group to ADMIN.
     */
    static GrantedAuthoritiesMapper aaAuthoritiesMapper() {
        return authorities -> {
            Set<GrantedAuthority> mapped = new LinkedHashSet<>(authorities);
            for (GrantedAuthority authority : authorities) {
                if (authority instanceof OidcUserAuthority oidcAuthority) {
                    Map<String, Object> claims = oidcAuthority.getIdToken().getClaims();
                    addRoleClaims(mapped, claims);
                    if (oidcAuthority.getUserInfo() != null) {
                        addRoleClaims(mapped, oidcAuthority.getUserInfo().getClaims());
                    }
                }
            }
            return mapped;
        };
    }

    private static void addRoleClaims(Set<GrantedAuthority> target, Map<String, Object> claims) {
        addAuthorities(target, claims.get("groups"));
        addAuthorities(target, claims.get("roles"));
        addAuthorities(target, claims.get("http://wso2.org/claims/role"));
    }

    private static void addAuthorities(Set<GrantedAuthority> target, Object claim) {
        if (claim instanceof Collection<?> values) {
            values.forEach(value -> addAuthority(target, value));
        } else if (claim instanceof String value) {
            for (String role : value.split("[, ]+")) {
                addAuthority(target, role);
            }
        }
    }

    private static void addAuthority(Set<GrantedAuthority> target, Object value) {
        if (value == null) {
            return;
        }
        String role = value.toString().trim();
        if (role.startsWith("/")) {
            role = role.substring(role.lastIndexOf('/') + 1);
        }
        if (!role.isBlank()) {
            target.add(new SimpleGrantedAuthority(role.toUpperCase(Locale.ROOT)));
        }
    }
}
