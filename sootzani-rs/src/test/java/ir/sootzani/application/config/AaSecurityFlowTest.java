package ir.tax.trustedtaxpayers.application.config;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.impl.DefaultClaims;
import ir.tax.trustedtaxpayers.application.security.JwtService;
import ir.tax.trustedtaxpayers.externalService.config.TaxpayerSystemConfigProperties;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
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
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;

@WebMvcTest(controllers = AaSecurityFlowTest.SecurityProbeController.class,
        excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = ApplicationConfig.class))
@Import({AaSecurityFlowTest.SecurityProbeController.class, OAuth2ResourceServerConfig.class, MethodSecurityConfig.class, AaSecurityFlowTest.MetricsTestConfiguration.class})
class AaSecurityFlowTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private JwtService jwtService;

    // ApplicationConfig may be discovered by the application test slice; keep its
    // external-system dependency isolated from these security-boundary tests.
    @MockBean
    private TaxpayerSystemConfigProperties taxpayerSystemConfigProperties;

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

        MvcResult result = mockMvc.perform(get("/api/users/security-probe")
                        .header("Authorization", "Bearer user-token"))
                .andExpect(status().isForbidden())
                .andReturn();
        assertProbeHandler(result, "protectedResource");
    }

    @Test
    void authenticatedAdminCanAccessProtectedApi() throws Exception {
        when(jwtService.parse("admin-token")).thenReturn(claims("ADMIN"));

        MvcResult result = mockMvc.perform(get("/api/users/security-probe")
                        .header("Authorization", "Bearer admin-token"))
                .andExpect(status().isOk())
                .andExpect(content().string("ok"))
                .andReturn();
        assertProbeHandler(result, "protectedResource");
    }

    private void assertProbeHandler(MvcResult result, String expectedMethod) {
        assertThat(result.getHandler()).isInstanceOf(HandlerMethod.class);
        HandlerMethod handler = (HandlerMethod) result.getHandler();
        assertThat(handler.getBeanType()).isEqualTo(SecurityProbeController.class);
        assertThat(handler.getMethod().getName()).isEqualTo(expectedMethod);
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
        public String protectedResource() {
            return "ok";
        }
    }
}
