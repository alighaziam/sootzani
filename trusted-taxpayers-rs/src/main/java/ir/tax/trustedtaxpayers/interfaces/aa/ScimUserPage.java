package ir.tax.trustedtaxpayers.interfaces.aa;

import java.util.List;

public record ScimUserPage(List<ScimUser> users, int startIndex, int count, Long totalResults) {
    public ScimUserPage {
        users = users == null ? List.of() : List.copyOf(users);
    }

    public int page(int requestedSize) {
        return requestedSize < 1 ? 0 : Math.max(0, (startIndex - 1) / requestedSize);
    }
}
