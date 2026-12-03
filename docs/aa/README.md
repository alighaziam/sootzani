# A&A local setup

The first A&A slice is an OIDC-protected Thymeleaf console that reads users from WSO2 SCIM 2.0.

## Required environment

| Variable | Purpose |
| --- | --- |
| `OAUTH2_ISSUER_URI` | Issuer URI of the installed WSO2 Identity Server |
| `OAUTH2_CLIENT_ID` | OIDC confidential client ID |
| `OAUTH2_CLIENT_SECRET` | OIDC client secret (never commit this value) |
| `OAUTH2_SCOPES` | OIDC scopes requested by the client, including the WSO2 SCIM read scope required by the installed version |
| `AA_WSO2_SCIM_BASE_URL` | SCIM 2.0 base URL, e.g. `https://identity.example.org/scim2` |
| `OAUTH2_JWK_SET_URI` | JWK endpoint used by the existing API JWT resource-server configuration |

The OIDC client must be configured with the callback URL:

```
{application-base-url}/login/oauth2/code/tsp-client
```

The client must be authorized for the SCIM Users read operations supported by the installed WSO2 version. Map the administrator group into an OIDC `groups`, `roles`, or `http://wso2.org/claims/role` claim whose value is `ADMIN`.

## Run

Use the repository's existing Java 17 Maven build:

```bash
mvn --batch-mode --no-transfer-progress -pl trusted-taxpayers-rs -am test
```

Then start the application with the same database and environment variables required by the existing application. Open `/aa/users`; unauthenticated users are redirected through OIDC login.

## Important

- No local demo identities or mock users are inserted.
- No WSO2 credentials or access tokens are stored in the repository.
- The A&A user list does not read the local `USERS` table.
- An empty or invalid SCIM configuration is shown as an integration error, not as an empty result.
- Live WSO2 behavior must be validated against the actual installed version and scopes before production use.
