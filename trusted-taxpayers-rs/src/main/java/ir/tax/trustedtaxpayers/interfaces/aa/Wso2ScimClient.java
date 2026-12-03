package ir.tax.trustedtaxpayers.interfaces.aa;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Small SCIM 2.0 adapter. It deliberately does not fall back to local USERS:
 * an unavailable or misconfigured identity provider is surfaced as an error.
 */
@Component
public class Wso2ScimClient {
    private final RestClient restClient;
    private final String baseUrl;

    public Wso2ScimClient(
            @Value("${aa.wso2.scim-base-url:}") String baseUrl,
            @Value("${aa.wso2.connect-timeout:3s}") Duration connectTimeout,
            @Value("${aa.wso2.read-timeout:8s}") Duration readTimeout) {
        this.baseUrl = baseUrl == null ? "" : baseUrl.trim().replaceAll("/+$", "");
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(connectTimeout);
        requestFactory.setReadTimeout(readTimeout);
        RestClient.Builder builder = RestClient.builder().requestFactory(requestFactory);
        if (!this.baseUrl.isBlank()) {
            builder.baseUrl(this.baseUrl);
        }
        this.restClient = builder.build();
    }

    public ScimUserPage searchUsers(String accessToken, int page, int size, String search, String status, String sortBy, String sortOrder) {
        requireConfigured();
        int safePage = Math.max(0, page);
        int safeSize = Math.min(100, Math.max(1, size));
        int startIndex = safePage * safeSize + 1;
        String filter = buildFilter(search, status);
        String safeSortBy = allowedSortField(sortBy);
        String safeSortOrder = "descending".equalsIgnoreCase(sortOrder) ? "descending" : "ascending";

        JsonNode response = restClient.get()
                .uri(uriBuilder -> {
                    var builder = uriBuilder.path(basePath() + "/Users")
                            .queryParam("startIndex", startIndex)
                            .queryParam("count", safeSize)
                            .queryParam("sortBy", safeSortBy)
                            .queryParam("sortOrder", safeSortOrder);
                    if (!filter.isBlank()) {
                        builder.queryParam("filter", filter);
                    }
                    return builder.build();
                })
                .headers(headers -> headers.setBearerAuth(accessToken))
                .retrieve()
                .body(JsonNode.class);

        if (response == null) {
            throw new IllegalStateException("WSO2 SCIM returned an empty response.");
        }
        List<ScimUser> users = new ArrayList<>();
        JsonNode resources = response.path("Resources");
        if (resources.isArray()) {
            resources.forEach(resource -> users.add(toUser(resource)));
        }
        return new ScimUserPage(users, response.path("startIndex").asInt(startIndex),
                response.path("itemsPerPage").asInt(safeSize),
                response.hasNonNull("totalResults") ? response.path("totalResults").asLong() : null);
    }

    public ScimUser getUser(String accessToken, String id) {
        requireConfigured();
        JsonNode response = restClient.get()
                .uri(basePath() + "/Users/{id}", id)
                .headers(headers -> headers.setBearerAuth(accessToken))
                .retrieve()
                .body(JsonNode.class);
        if (response == null || response.isMissingNode()) {
            throw new IllegalStateException("WSO2 SCIM returned an empty user response.");
        }
        return toUser(response);
    }

    private String basePath() {
        return baseUrl.endsWith("/scim2") ? "" : "/scim2";
    }

    private void requireConfigured() {
        if (baseUrl.isBlank()) {
            throw new IllegalStateException("Configure AA_WSO2_SCIM_BASE_URL with the WSO2 SCIM 2.0 base URL.");
        }
    }

    private String allowedSortField(String requested) {
        return switch (requested == null ? "userName" : requested) {
            case "displayName", "emails.value", "active" -> requested;
            default -> "userName";
        };
    }

    private String buildFilter(String search, String status) {
        List<String> terms = new ArrayList<>();
        if (search != null && !search.isBlank()) {
            String safe = search.trim().replace("\\", "\\\\").replace("\"", "\\\"");
            terms.add("userName co \"" + safe + "\"");
        }
        if ("active".equalsIgnoreCase(status)) {
            terms.add("active eq true");
        } else if ("inactive".equalsIgnoreCase(status)) {
            terms.add("active eq false");
        }
        return String.join(" and ", terms);
    }

    private ScimUser toUser(JsonNode node) {
        JsonNode name = node.path("name");
        JsonNode emails = node.path("emails");
        String email = emails.isArray() && !emails.isEmpty() ? emails.get(0).path("value").asText(null) : null;
        List<String> groups = new ArrayList<>();
        JsonNode groupNodes = node.path("groups");
        if (groupNodes.isArray()) {
            groupNodes.forEach(group -> {
                String display = group.path("display").asText("");
                if (!display.isBlank()) {
                    groups.add(display);
                }
            });
        }
        String given = name.path("givenName").asText(null);
        String family = name.path("familyName").asText(null);
        return new ScimUser(
                node.path("id").asText(""),
                node.path("userName").asText(""),
                node.path("displayName").asText(null),
                given,
                family,
                email,
                node.hasNonNull("active") ? node.path("active").asBoolean() : null,
                groups
        );
    }
}
