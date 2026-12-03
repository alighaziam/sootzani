# A&A implementation assessment

## Repository facts observed

- The repository is an existing Maven multi-module Java application: `trusted-taxpayers-core`, `trusted-taxpayers-beans`, `trusted-taxpayers-model`, `trusted-taxpayers-biz`, and `trusted-taxpayers-rs`.
- The current build targets Java 17 and Spring Boot 3.4.5. This implementation preserves those versions rather than changing the platform.
- The application already depends on Spring MVC, Spring Security, Thymeleaf, JPA, and Flyway. No separate React/Angular application or existing A&A templates were found in the repository tree.
- The configured primary database is Oracle. Existing Flyway migrations and the local `USERS` table belong to the existing application domain.
- The API security configuration is currently stateless and uses a custom JWT filter. The OAuth2 client registration was declared in YAML, but the client starter was missing and the registration did not point to the declared provider.
- The existing local `USERS` table stores a password hash and includes a seeded admin row. It is not treated as the identity source for A&A. The new A&A user listing reads WSO2 SCIM 2.0 and does not fall back to local users.
- No WSO2 Identity Server version, API Manager version, tenant configuration, or confirmed role-claim mapping was found in the checked repository files.
- No screenshot assets were found under `docs/design/aa/`. The supplied Figma URL could not be opened from this environment.

## Decisions for the first vertical slice

1. Keep the existing Java 17 / Spring Boot 3.4.5 / Maven architecture.
2. Add the A&A browser console inside `trusted-taxpayers-rs` using the already-present Thymeleaf dependency. Do not create a parallel application.
3. Keep the existing stateless JWT API filter chain separate. A dedicated browser chain handles `/aa/**` with OIDC login and session security; CSRF remains enabled for browser requests.
4. Use the existing OAuth2 client registration ID `tsp-client` for the OIDC login and the resulting access token for SCIM calls.
5. Treat WSO2 as the source of truth for identities. The SCIM adapter uses the SCIM 2.0 Users endpoint, maps zero-based UI pages to one-based `startIndex = page * size + 1`, passes `count = size`, and uses SCIM `totalResults` rather than inferring totals from one page.
6. Do not use the local `USERS` repository as a fallback. Missing SCIM configuration, rejected tokens, and WSO2 outages are shown as service errors, not empty user lists.
7. Map common OIDC role claims (`groups`, `roles`, and `http://wso2.org/claims/role`) into authorities. The deployed WSO2 claim and the administrator group still need to be confirmed and mapped to `ADMIN`.
8. The initial UI uses a clean light administrative layout with RTL direction, right-side navigation, table/card views, search, active-state filtering, server pagination, and a user details view. These are implementation assumptions, not claims about unreadable Figma fields.

## First slice delivered on branch `a&a`

- Separate OIDC browser security chain and OAuth2 client dependency.
- SCIM 2.0 adapter with configurable base URL and connect/read timeouts.
- User list and detail MVC routes backed by WSO2 SCIM.
- RTL Thymeleaf templates and responsive CSS.
- Explicit error state when SCIM is not configured or unavailable.

## Known integration gates

- Set `OAUTH2_ISSUER_URI`, `OAUTH2_CLIENT_ID`, and `OAUTH2_CLIENT_SECRET` for the installed WSO2 deployment.
- Set `AA_WSO2_SCIM_BASE_URL` to the actual SCIM 2.0 base URL, commonly ending in `/scim2`.
- Ensure the OAuth client is permitted to call SCIM Users and that the granted access token contains the exact required scopes for the installed WSO2 version.
- Configure the WSO2 role/group claim so the administrator group is emitted as `ADMIN` (or update the mapper to the exact deployment claim). Until that is confirmed, the UI intentionally denies access rather than granting it to every authenticated user.
- The current implementation has not been tested against a live WSO2 tenant. No successful live login or SCIM call is claimed.
- API Gateway management is deliberately not included in this first slice. No API Manager base URL, version, management endpoint, or scope is configured in the repository.

## Next implementation order

1. Verify compilation and tests for the first slice; add adapter and security tests.
2. Confirm WSO2 version, issuer, SCIM scopes, role claim, and administrator mapping.
3. Complete user detail attributes and supported administrative actions (invite and password change only through documented WSO2 flows).
4. Implement invitation and access-request workflows with local business data and audit history only after their domain rules are confirmed.
5. Implement the API Manager read-only catalog separately after its version and management API permissions are known.
