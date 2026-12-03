package ir.tax.trustedtaxpayers.application.config;

import ir.tax.trustedtaxpayers.application.security.JwtService;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.authority.mapping.GrantedAuthoritiesMapper;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.oauth2.core.oidc.user.OidcUserAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AaOidcSecurityFlowTest.SecurityProbeController.class)
@ActiveProfiles("aa-oidc-test")
@Import({AaWebSecurityConfig.class, OAuth2ResourceServerConfig.class, MethodSecurityConfig.class, AaOidcSecurityFlowTest.MetricsTestConfiguration.class})
class AaOidcSecurityFlowTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private GrantedAuthoritiesMapper aaAuthoritiesMapper;

    @MockBean
    private JwtService jwtService;

    @Test
    void unauthenticatedBrowserRequestStartsOidcAuthorization() throws Exception {
        mockMvc.perform(get("/aa/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/oauth2/authorization/tsp-client"));
    }

    @Test
    void oidcFailurePageCanBeShownWithoutAnAuthenticatedSession() throws Exception {
        mockMvc.perform(get("/aa/error.html"))
                .andExpect(status().isOk());
    }

    @Test
    void apiRequestWithoutSessionOrBearerTokenIsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/users/security-probe"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void authenticatedNonAdminSessionIsForbidden() throws Exception {
        mockMvc.perform(get("/api/users/security-probe")
                        .with(oidcLogin().authorities(new SimpleGrantedAuthority("USER"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminOidcSessionCanAccessProtectedApi() throws Exception {
        mockMvc.perform(get("/api/users/security-probe")
                        .with(oidcLogin().authorities(new SimpleGrantedAuthority("ADMIN"))))
                .andExpect(status().isOk());
    }

    @Test
    void apiAcceptsAnExistingOidcSessionAcrossRequests() throws Exception {
        Instant issuedAt = Instant.now();
        OidcIdToken idToken = new OidcIdToken(
                "mock-session-id-token",
                issuedAt,
                issuedAt.plusSeconds(300),
                Map.of("sub", "aa-session-user"));
        DefaultOidcUser principal = new DefaultOidcUser(
                List.of(new SimpleGrantedAuthority("ADMIN")), idToken);
        OAuth2AuthenticationToken authentication = new OAuth2AuthenticationToken(
                principal, principal.getAuthorities(), "tsp-client");
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);

        mockMvc.perform(get("/api/users/security-probe").session(session))
                .andExpect(status().isOk());
    }

    @Test
    void sessionBasedPostRequiresCsrfToken() throws Exception {
        mockMvc.perform(post("/api/users/security-probe")
                        .with(oidcLogin().authorities(new SimpleGrantedAuthority("ADMIN"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void sessionBasedPostAcceptsCookieCsrfToken() throws Exception {
        mockMvc.perform(post("/api/users/security-probe")
                        .with(oidcLogin().authorities(new SimpleGrantedAuthority("ADMIN")))
                        .cookie(new Cookie("XSRF-TOKEN", "test-csrf-token"))
                        .header("X-XSRF-TOKEN", "test-csrf-token"))
                .andExpect(status().isOk());
    }

    @Test
    void configuredOidcRoleClaimMapsAdminAuthority() {
        Instant issuedAt = Instant.now();
        OidcIdToken idToken = new OidcIdToken(
                "mock-id-token",
                issuedAt,
                issuedAt.plusSeconds(300),
                Map.of("sub", "aa-test-user", "roles", List.of("ADMIN")));

        Collection<? extends GrantedAuthority> mapped =
                aaAuthoritiesMapper.mapAuthorities(List.of(new OidcUserAuthority(idToken)));

        assertThat(mapped).extracting(GrantedAuthority::getAuthority).contains("ADMIN");
    }

    @TestConfiguration
    static class MetricsTestConfiguration {
        @Bean
        @Primary
        MeterRegistry meterRegistry() {
            return new SimpleMeterRegistry();
        }

        @Bean
        @Primary
        RestTemplateBuilder restTemplateBuilder() {
            return new RestTemplateBuilder();
        }
    }

    @RestController
    static class SecurityProbeController {
        @GetMapping("/api/users/security-probe")
        @PreAuthorize("hasAuthority('ADMIN')")
        String protectedResource() {
            return "ok";
        }

        @PostMapping("/api/users/security-probe")
        @PreAuthorize("hasAuthority('ADMIN')")
        String protectedWrite() {
            return "ok";
        }
    }
}
