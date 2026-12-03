package ir.sootzani.interfaces.rest;

import ir.sootzani.application.security.JwtService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MobileCompatSmokeTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private RequestMappingHandlerMapping requestMappingHandlerMapping;

    private String authorization(String... roles) {
        String token = jwtService.generate("mobile-test-user", 60_000L,
                Map.of("roles", List.of(roles)));
        return "Bearer " + token;
    }

    @Test
    @DisplayName("Settings read requires administrator authority")
    void settingsReadRequiresAdmin() throws Exception {
        mockMvc.perform(get("/mobile-compat/api/settings")
                        .header(HttpHeaders.AUTHORIZATION, authorization("USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Settings write requires administrator authority")
    void settingsWriteRequiresAdmin() throws Exception {
        mockMvc.perform(post("/mobile-compat/api/settings")
                        .header(HttpHeaders.AUTHORIZATION, authorization("USER"))
                        .contentType("application/json")
                        .content("{\"key\":\"feature.flag\",\"value\":\"true\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Role assignment requires administrator authority")
    void roleAssignmentRequiresAdmin() throws Exception {
        mockMvc.perform(post("/mobile-compat/api/user-roles/assign")
                        .header(HttpHeaders.AUTHORIZATION, authorization("USER"))
                        .contentType("application/json")
                        .content("{\"user_id\":\"00000000-0000-0000-0000-000000000001\",\"role\":\"ADMIN\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Roles list remains available to authenticated users")
    void rolesListOk() throws Exception {
        mockMvc.perform(get("/mobile-compat/api/user-roles/roles")
                        .header(HttpHeaders.AUTHORIZATION, authorization("ADMIN", "USER")))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Outbox list rejects unauthenticated requests")
    void outboxUnauthorized() throws Exception {
        mockMvc.perform(get("/mobile-compat/api/outbox/messages"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Taxpayer, invoice, subscription, template and TSP routes are not registered")
    void legacyTaxRoutesAreNotRegistered() {
        Set<String> mappings = requestMappingHandlerMapping.getHandlerMethods().keySet().stream()
                .flatMap(info -> info.getPatternValues().stream())
                .map(String::toLowerCase)
                .collect(java.util.stream.Collectors.toSet());

        assertThat(mappings).noneMatch(path ->
                path.contains("taxpayer")
                        || path.contains("invoice")
                        || path.contains("draft")
                        || path.contains("subscription")
                        || path.contains("/tsp")
                        || path.contains("template")
                        || path.startsWith("/api/enums")
                        || path.startsWith("/api/import")
                        || path.startsWith("/external")
                        || path.startsWith("/api/user/dashboard")
                        || path.startsWith("/api/admin/services")
                        || path.startsWith("/api/services")
                        || path.startsWith("/api/service"));
    }
}
