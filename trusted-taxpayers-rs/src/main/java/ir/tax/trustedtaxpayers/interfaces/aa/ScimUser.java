package ir.tax.trustedtaxpayers.interfaces.aa;

import java.util.List;

public record ScimUser(
        String id,
        String username,
        String displayName,
        String givenName,
        String familyName,
        String email,
        boolean active,
        List<String> groups
) {
    public ScimUser {
        groups = groups == null ? List.of() : List.copyOf(groups);
    }
}
