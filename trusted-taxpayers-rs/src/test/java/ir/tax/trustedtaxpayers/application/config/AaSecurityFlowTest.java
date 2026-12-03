package ir.tax.trustedtaxpayers.application.config;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.impl.DefaultClaims;
import ir.tax.trustedtaxpayers.application.security.JwtService;
import ir.tax.trustedtaxpayers.externalService.config.TaxpayerSystemConfigProperties;
import ir.tax.trustedtaxpayers.application.service.UserRoleService;
import ir.tax.trustedtaxpayers.model.ports.TaxpayerQueryPort;
import ir.tax.trustedtaxpayers.model.ports.UserQueryPort;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AaSecurityFlowTest.SecurityProbeController.class)
@Import({OAuth2ResourceServerConfig.class, MethodSecurityConfig.class, AaSecurityFlowTest.MetricsTestConfiguration.class})
class AaSecurityFlowTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private JwtService jwtService;

    @MockBean
    private TaxpayerSystemConfigProperties taxpayerSystemConfigProperties;

    @MockBean
    private UserRoleService userRoleService;

    @MockBean
    private TaxpayerQueryPort taxpayerQueryPort;

    @MockBean
    private UserQueryPort userQueryPort;

    @Test
    void unauthenticatedBrowserPageWithoutOidcProfileIsUnauthorized() throws Exception {
        mockMvc.perform(get("/aa/"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void apiWithoutBearerTokenIsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/users/security-probe"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void authenticatedUserWithoutAdminAuthorityIsForbidden() throws Exception {
        when(jwtService.parse("user-token")).thenReturn(claims("USER"));

        mockMvc.perform(get("/api/users/security-probe")
                        .header("Authorization", "Bearer user-token"))
                .andExpect(status().isForbidden());
    }

    @Test
    void authenticatedAdminCanAccessProtectedApi() throws Exception {
        when(jwtService.parse("admin-token")).thenReturn(claims("ADMIN"));

        mockMvc.perform(get("/api/users/security-probe")
                        .header("Authorization", "Bearer admin-token"))
                .andExpect(status().isOk());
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
    }
}
