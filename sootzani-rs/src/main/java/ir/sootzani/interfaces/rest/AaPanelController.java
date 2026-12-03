package ir.tax.trustedtaxpayers.interfaces.rest;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Serves the Angular A&A application entry point behind the existing OIDC browser security chain.
 */
@Controller
@Profile({"aa-oidc", "aa-oidc-test"})
public class AaPanelController {

    @GetMapping("/aa/")
    public String index() {
        return "forward:/aa/index.html";
    }
}
