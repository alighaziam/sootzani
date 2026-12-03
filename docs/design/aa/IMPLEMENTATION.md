# A&A implementation notes

## Repository observations
- The repository is an existing multi-module Maven Java application, not an empty project.
- The backend module is `trusted-taxpayers-rs`; it already includes Spring Boot Web, Spring Security, OAuth2 resource-server/client, Thymeleaf, validation, Flyway and Oracle database dependencies.
- The existing `UserController` exposes:
  - `POST /api/users/search?page=&size=&sortBy=&asc=` with a JSON array of filter criteria.
  - `GET /api/users/{id}` for user details.
  - The user DTO currently contains `id`, `username`, `email`, `status` and `active`.
- The existing user search controller is protected by `hasAuthority('ADMIN')`. This implementation reuses that server-side authorization boundary and does not weaken it.
- The repository root has no `README.md` at the inspected revision. The root Maven POM aggregates the existing modules. The application configuration points to Oracle and existing OAuth2 issuer/JWK settings; it is not a clean PostgreSQL/Spring Boot starter.
- No A&A screenshots were present in the inspected repository paths. The supplied Figma URL is the only visual reference in the task; the implementation uses a conservative administrative RTL layout rather than claiming pixel-perfect fidelity.

## Implemented in this increment
- Static RTL A&A user-list screen at `/aa/` (resource path `/aa/index.html`).
- Table/card presentation toggle; search, status filter, page size, paging controls and detail view.
- URL state for page, size, query, status, view and sorting; browser back/forward reloads the state.
- Loading, empty, service-error, 401 and 403 messages.
- Uses existing user search and detail APIs; no new identity store or password handling was introduced.

## Important limitations / follow-up
- The existing search contract accepts a list of criteria and the implementation only sends a username LIKE criterion for free-text search. It does not claim an OR search across username and email. Confirm the filter converter's supported keys/operators before expanding this.
- Search pagination relies on the existing API's `items/total/page/size` response contract. If the deployed endpoint returns a different shape, the client displays a service-contract error rather than silently treating it as an empty list.
- The page uses same-origin requests and does not store access tokens. Whether browser session login, OAuth2 login redirect, CSRF token delivery and static-resource authorization are configured for this route must be verified in the deployed security configuration. No WSO2 connection was attempted, and no real WSO2 integration is claimed.
- Invite workflows, organization/business registration, access requests/approval, password self-service and API Gateway management are not implemented in this first vertical slice.
- No database schema, migration, seed data, WSO2 settings or production environment was changed.
- The UI loads Vazirmatn from Google Fonts with local system fallbacks; production deployments with restricted external access should serve the font locally.

## Manual verification
1. Start the existing application using its documented environment and database prerequisites.
2. Sign in using the currently configured authentication flow with an account that has the existing `ADMIN` authority.
3. Open `/aa/`.
4. Verify the browser network request to `POST /api/users/search`, table/card toggle, filters, page navigation, URL restoration after refresh/back/forward, and `GET /api/users/{id}`.
5. Verify unauthenticated and non-admin sessions receive the expected 401/403 behavior from the existing security layer.

Automated build and integration tests were not run in this GitHub-only editing session; do not interpret this documentation as a passing test report.
