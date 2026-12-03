package ir.tax.trustedtaxpayers.application.config;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.impl.DefaultClaims;
import ir.tax.trustedtaxpayers.application.security.JwtService;
import ir.tax.trustedtaxpayers.externalService.config.TaxpayerSystemConfigProperties;
import ir.tax.trustedtaxpayers.interfaces.rest.AaPanelController;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.authority.mapping.GrantedAuthoritiesMapper;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUserAuthority;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;

@WebMvcTest(controllers = AaOidcSecurityFlowTest.SecurityProbeController.class,
        excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = ApplicationConfig.class))
@ActiveProfiles("aa-oidc-test")
@Import({AaOidcSecurityFlowTest.SecurityProbeController.class, AaPanelController.class, AaWebSecurityConfig.class, OAuth2ResourceServerConfig.class, MethodSecurityConfig.class, AaOidcSecurityFlowTest.MetricsTestConfiguration.class})
class AaOidcSecurityFlowTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private GrantedAuthoritiesMapper aaAuthoritiesMapper;

    @MockBean
    private JwtService jwtService;

    // Isolate the OIDC/security slice from the application's external taxpayer service.
    @MockBean
    private TaxpayerSystemConfigProperties taxpayerSystemConfigProperties;

    @Test
    void unauthenticatedBrowserPageStartsOidcAuthorization() throws Exception {
        mockMvc.perform(get("/aa/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/oauth2/authorization/tsp-client"));
    }

    @Test
    void authenticatedBrowserPageForwardsToAngularIndex() throws Exception {
        mockMvc.perform(get("/aa/").with(oidcLogin()))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/aa/index.html"));
    }

    @Test
    void unauthenticatedBffRequestStartsOidcAuthorization() throws Exception {
        mockMvc.perform(get("/aa/api/users/security-probe"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/oauth2/authorization/tsp-client"));
    }

    @Test
    void oidcFailurePageCanBeShownWithoutAnAuthenticatedSession() throws Exception {
        mockMvc.perform(get("/aa/error.html"))
                .andExpect(status().isOk());
    }

    @Test
    void apiWithoutBearerTokenIsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/users/security-probe"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void apiDoesNotAcceptAnOidcBrowserSessionWithoutBearerToken() throws Exception {
        MockHttpSession session = oidcAdminSession();
        mockMvc.perform(get("/api/users/security-probe").session(session))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void apiRejectsNonAdminBearerTokenWithForbidden() throws Exception {
        when(jwtService.parse("user-token")).thenReturn(claims("USER"));
        MvcResult result = mockMvc.perform(get("/api/users/security-probe")
                        .header("Authorization", "Bearer user-token"))
                .andExpect(status().isForbidden())
                .andReturn();
        assertProbeHandler(result, "protectedApiResource");
    }

    @Test
    void apiAcceptsAdminBearerTokenWithoutUsingBrowserSession() throws Exception {
        when(jwtService.parse("admin-token")).thenReturn(claims("ADMIN"));
        MvcResult result = mockMvc.perform(get("/api/users/security-probe")
                        .header("Authorization", "Bearer admin-token"))
                .andExpect(status().isOk())
                .andExpect(content().string("api-ok"))
                .andReturn();
        assertProbeHandler(result, "protectedApiResource");
    }

    @Test
    void authenticatedNonAdminOidcSessionIsForbiddenOnBff() throws Exception {
        MvcResult result = mockMvc.perform(get("/aa/api/users/security-probe")
                        .with(oidcLogin().authorities(new SimpleGrantedAuthority("USER"))))
                .andExpect(status().isForbidden())
                .andReturn();
        assertProbeHandler(result, "protectedBffResource");
    }

    @Test
    void adminOidcSessionCanAccessBff() throws Exception {
        MvcResult result = mockMvc.perform(get("/aa/api/users/security-probe")
                        .with(oidcLogin().authorities(new SimpleGrantedAuthority("ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(content().string("bff-ok"))
                .andReturn();
        assertProbeHandler(result, "protectedBffResource");
    }

    @Test
    void existingOidcSessionIsReusedByBffAcrossRequests() throws Exception {
        MvcResult result = mockMvc.perform(get("/aa/api/users/security-probe").session(oidcAdminSession()))
                .andExpect(status().isOk())
                .andExpect(content().string("bff-ok"))
                .andReturn();
        assertProbeHandler(result, "protectedBffResource");
    }

    @Test
    void bffPostRequiresCsrfTokenForOidcSession() throws Exception {
        mockMvc.perform(post("/aa/api/users/security-probe")
                        .with(oidcLogin().authorities(new SimpleGrantedAuthority("ADMIN"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void bffPostAcceptsValidCsrfCookieAndHeader() throws Exception {
        MvcResult result = mockMvc.perform(post("/aa/api/users/security-probe")
                        .with(oidcLogin().authorities(new SimpleGrantedAuthority("ADMIN")))
                        .cookie(new Cookie("XSRF-TOKEN", "test-csrf-token"))
                        .header("X-XSRF-TOKEN", "test-csrf-token"))
                .andExpect(status().isOk())
                .andExpect(content().string("bff-ok"))
                .andReturn();
        assertProbeHandler(result, "protectedBffWrite");
    }

    @Test
    void bffPostRejectsInvalidCsrfTokenForAdminSession() throws Exception {
        mockMvc.perform(post("/aa/api/users/security-probe")
                        .with(oidcLogin().authorities(new SimpleGrantedAuthority("ADMIN")))
                        .cookie(new Cookie("XSRF-TOKEN", "expected-csrf-token"))
                        .header("X-XSRF-TOKEN", "different-csrf-token"))
                .andExpect(status().isForbidden());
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

    private void assertProbeHandler(MvcResult result, String expectedMethod) {
        assertThat(result.getHandler()).isInstanceOf(HandlerMethod.class);
        HandlerMethod handler = (HandlerMethod) result.getHandler();
        assertThat(handler.getBeanType()).isEqualTo(SecurityProbeController.class);
        assertThat(handler.getMethod().getName()).isEqualTo(expectedMethod);
    }

    private MockHttpSession oidcAdminSession() {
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
        return session;
    }

    private Claims claims(String role) {
        DefaultClaims claims = new DefaultClaims();
        claims.setSubject("aa-security-test");
        claims.put("roles", List.of(role));
        return claims;
    }

    @TestConfiguration
    static class MetricsTestConfiguration {
        @Bean
        @Primary
        MeterRegistry meterRegistry() {
            return new SimpleMeterRegistry();
        }

    }

    @RestController
    public static class SecurityProbeController {
        @GetMapping("/api/users/security-probe")
        @PreAuthorize("hasAuthority('ADMIN')")
        public String protectedApiResource() {
            return "api-ok";
        }

        @GetMapping("/aa/api/users/security-probe")
        @PreAuthorize("hasAuthority('ADMIN')")
        public String protectedBffResource() {
            return "bff-ok";
        }

        @PostMapping("/aa/api/users/security-probe")
        @PreAuthorize("hasAuthority('ADMIN')")
        public String protectedBffWrite() {
            return "bff-ok";
        }
    }
}
