package ir.tax.trustedtaxpayers.interfaces.aa;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.annotation.RegisteredOAuth2AuthorizedClient;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.client.RestClientException;

@Controller
@PreAuthorize("hasAuthority('ADMIN')")
public class AaUsersController {
    private final Wso2ScimClient scimClient;

    public AaUsersController(Wso2ScimClient scimClient) {
        this.scimClient = scimClient;
    }

    @GetMapping("/aa")
    public String home() {
        return "redirect:/aa/users";
    }

    @GetMapping("/aa/users")
    public String users(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "") String status,
            @RequestParam(defaultValue = "table") String view,
            @RequestParam(defaultValue = "userName") String sortBy,
            @RequestParam(defaultValue = "ascending") String sortOrder,
            @RegisteredOAuth2AuthorizedClient("tsp-client") OAuth2AuthorizedClient client,
            @AuthenticationPrincipal OidcUser principal,
            Model model) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(100, Math.max(5, size));
        String safeView = "cards".equalsIgnoreCase(view) ? "cards" : "table";
        model.addAttribute("pageTitle", "مدیریت کاربران");
        model.addAttribute("activeNav", "users");
        model.addAttribute("usersView", safeView);
        model.addAttribute("search", q);
        model.addAttribute("status", status);
        model.addAttribute("page", safePage);
        model.addAttribute("size", safeSize);
        model.addAttribute("sortBy", sortBy);
        model.addAttribute("sortOrder", sortOrder);
        model.addAttribute("principalName", principal == null ? "" : principal.getFullName());
        try {
            ScimUserPage result = scimClient.searchUsers(
                    client.getAccessToken().getTokenValue(), safePage, safeSize, q, status, sortBy, sortOrder);
            model.addAttribute("users", result.users());
            boolean totalKnown = result.totalResults() != null;
            long total = totalKnown ? result.totalResults() : 0L;
            int totalPages = totalKnown ? Math.max(1, (int) Math.ceil((double) total / safeSize)) : -1;
            model.addAttribute("totalKnown", totalKnown);
            model.addAttribute("total", total);
            model.addAttribute("totalPages", totalPages);
            model.addAttribute("firstResult", result.users().isEmpty() ? 0 : result.startIndex());
            model.addAttribute("lastResult", result.users().isEmpty() ? 0 : result.startIndex() + result.users().size() - 1);
            model.addAttribute("hasNext", totalKnown ? safePage + 1 < totalPages : result.users().size() == safeSize);
        } catch (IllegalStateException | RestClientException ex) {
            model.addAttribute("serviceError", "ارتباط با سرویس هویت برقرار نشد. تنظیمات WSO2 و دسترسی SCIM را بررسی کنید.");
            model.addAttribute("serviceErrorDetail", ex.getClass().getSimpleName());
            model.addAttribute("users", java.util.List.of());
            model.addAttribute("totalKnown", false);
            model.addAttribute("total", 0);
            model.addAttribute("totalPages", -1);
            model.addAttribute("hasNext", false);
            model.addAttribute("firstResult", 0);
            model.addAttribute("lastResult", 0);
        }
        return "aa/users";
    }

    @GetMapping("/aa/users/{id}")
    public String userDetails(
            @PathVariable String id,
            @RegisteredOAuth2AuthorizedClient("tsp-client") OAuth2AuthorizedClient client,
            @AuthenticationPrincipal OidcUser principal,
            Model model) {
        model.addAttribute("pageTitle", "جزئیات کاربر");
        model.addAttribute("activeNav", "users");
        model.addAttribute("principalName", principal == null ? "" : principal.getFullName());
        try {
            model.addAttribute("user", scimClient.getUser(client.getAccessToken().getTokenValue(), id));
        } catch (IllegalStateException | RestClientException ex) {
            model.addAttribute("serviceError", "دریافت جزئیات از WSO2 ناموفق بود؛ خطا با نبودن کاربر یکسان نیست.");
            model.addAttribute("serviceErrorDetail", ex.getMessage());
        }
        return "aa/user-detail";
    }
}
