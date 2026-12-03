package ir.tax.trustedtaxpayers.application.config;

import ir.tax.trustedtaxpayers.application.security.JwtAuthFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.authority.mapping.GrantedAuthoritiesMapper;
import org.springframework.security.oauth2.client.oidc.web.logout.OidcClientInitiatedLogoutSuccessHandler;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.core.oidc.user.OidcUserAuthority;
import org.springframework.security.oauth2.core.user.OAuth2UserAuthority;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.util.matcher.RequestMatcher;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

@Configuration
@Profile({"aa-oidc", "aa-oidc-test"})
public class AaWebSecurityConfig {

    private static final Set<String> SAFE_METHODS = Set.of("GET", "HEAD", "TRACE", "OPTIONS");

    @Bean
    @Order(1)
    public SecurityFilterChain aaBrowserSecurityFilterChain(
            HttpSecurity http,
            ClientRegistrationRepository registrations,
            GrantedAuthoritiesMapper aaAuthoritiesMapper) throws Exception {

        OidcClientInitiatedLogoutSuccessHandler logoutHandler =
                new OidcClientInitiatedLogoutSuccessHandler(registrations);
        logoutHandler.setPostLogoutRedirectUri("{baseUrl}/aa/?loggedOut");

        http.securityMatcher("/aa/**", "/oauth2/**", "/login/oauth2/**", "/logout")
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/aa/error.html").permitAll()
                        .anyRequest().authenticated())
                .oauth2Login(oauth2 -> oauth2
                        .failureUrl("/aa/error.html")
                        .userInfoEndpoint(
                        userInfo -> userInfo.userAuthoritiesMapper(aaAuthoritiesMapper)))
                .logout(logout -> logout.logoutSuccessHandler(logoutHandler))
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
                .csrf(csrf -> csrf
                        .csrfTokenRepository(csrfTokenRepository())
                        .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()));

        return http.build();
    }

    @Bean
    @Order(2)
    public SecurityFilterChain aaApiSecurityFilterChain(
            HttpSecurity http,
            JwtAuthFilter jwtAuthFilter) throws Exception {

        http.securityMatcher("/api/users/**", "/api/v1/users/**", "/api/aa/**")
                .authorizeHttpRequests(authorize -> authorize.anyRequest().authenticated())
                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
                .csrf(csrf -> csrf
                        .csrfTokenRepository(csrfTokenRepository())
                        .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler())
                        .requireCsrfProtectionMatcher(aaCsrfMatcher()))
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public GrantedAuthoritiesMapper aaAuthoritiesMapper(
            @Value("${security.aa.roles-claim:roles}") String rolesClaim) {
        return authorities -> {
            Set<GrantedAuthority> mapped = new LinkedHashSet<>(authorities);
            for (GrantedAuthority authority : authorities) {
                if (authority instanceof OidcUserAuthority oidcAuthority) {
                    addAdminAuthority(mapped, oidcAuthority.getIdToken().getClaims().get(rolesClaim));
                    if (oidcAuthority.getUserInfo() != null) {
                        addAdminAuthority(mapped, oidcAuthority.getUserInfo().getClaims().get(rolesClaim));
                    }
                } else if (authority instanceof OAuth2UserAuthority oauth2Authority) {
                    addAdminAuthority(mapped, oauth2Authority.getAttributes().get(rolesClaim));
                }
            }
            return mapped;
        };
    }

    private static void addAdminAuthority(Set<GrantedAuthority> authorities, Object rawRoles) {
        if (rawRoles instanceof Collection<?> roles) {
            roles.forEach(role -> addRoleValue(authorities, role));
            return;
        }
        addRoleValue(authorities, rawRoles);
    }

    private static void addRoleValue(Set<GrantedAuthority> authorities, Object rawRole) {
        if (rawRole == null) {
            return;
        }
        if (rawRole instanceof Collection<?> roles) {
            roles.forEach(role -> addRoleValue(authorities, role));
            return;
        }
        if (rawRole instanceof String roleText) {
            for (String role : roleText.split("[,\\s]+")) {
                addAdminRole(authorities, role);
            }
            return;
        }
        addAdminRole(authorities, String.valueOf(rawRole));
    }

    private static void addAdminRole(Set<GrantedAuthority> authorities, String rawRole) {
        String role = rawRole == null ? "" : rawRole.trim();
        if ("ADMIN".equalsIgnoreCase(role) || "ROLE_ADMIN".equalsIgnoreCase(role)) {
            authorities.add(new SimpleGrantedAuthority("ADMIN"));
        }
    }

    private static CookieCsrfTokenRepository csrfTokenRepository() {
        CookieCsrfTokenRepository repository = CookieCsrfTokenRepository.withHttpOnlyFalse();
        repository.setCookiePath("/");
        return repository;
    }

    private static RequestMatcher aaCsrfMatcher() {
        return request -> {
            if (SAFE_METHODS.contains(request.getMethod())) {
                return false;
            }
            String authorization = request.getHeader("Authorization");
            return authorization == null || !authorization.startsWith("Bearer ");
        };
    }
}
