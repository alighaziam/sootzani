package ir.tax.trustedtaxpayers.interfaces.rest;

import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@Profile({"aa-oidc", "aa-oidc-test"})
public class AaSessionController {

    @GetMapping("/aa/api/csrf")
    public ResponseEntity<Void> csrf(CsrfToken csrfToken) {
        csrfToken.getToken();
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/aa/api/session")
    public Map<String, Boolean> sessionInfo() {
        return Map.of("oidcEnabled", true);
    }
}
