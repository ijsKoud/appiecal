# Tokens for service-to-service calls

The sync service, the idp refresh CronJob and the sync trigger CronJob call routes marked *service*. Those need a token with both scopes:

- `klrnbk:appiecal`
- `goauthentik.io/service-account`

**Request the scope `scope` as well.** For a service account Authentik then adds `goauthentik.io/service-account` to the token's `scope` claim. A request for `klrnbk:appiecal` alone succeeds but the token lacks it, and every *service* route answers `403`. Asking for `goauthentik.io/service-account` by name does not work: Authentik ignores it.

```bash
curl -s -d grant_type=client_credentials \
  --data-urlencode "scope=klrnbk:appiecal scope" \
  -d client_id="$M2M_CLIENT_ID" -d client_secret="$M2M_CLIENT_SECRET" "$OIDC_TOKEN_URL"
```

The token's `scope` claim is then `scope klrnbk:appiecal goauthentik.io/service-account` (checked on the cluster).

Where it is set: `scope` in the CronJob scripts (homelab-gitops, `apps/appiecal/{idp,sync}`) and `spring.security.oauth2.client.registration.appiecal.scope` in `apps/sync/src/main/resources/application.yaml`. A test pins the sync one.

## Setting it up in Authentik

1. The client id and secret are the OAuth2 provider's. Enable the `client_credentials` grant on the provider.
2. The first request creates the account `ak-<provider name>-client_credentials`. It must pass the application's policy bindings, or the request fails with `invalid_grant`. Bind it by name (an expression policy on `request.user.username`), not by group membership.
3. All services accept the same `OIDC_AUDIENCE`: sync's token is forwarded through schedule to idp.

## Checking a token

Decode the payload (not the signature) and read `scope`. In a pod with the secret, `base64 -d` of the middle part of the token is enough. Do not paste whole tokens anywhere. Expect `klrnbk:appiecal` and `goauthentik.io/service-account`; `aud` is the provider's client id.

Also check once that an ordinary user's token never contains `goauthentik.io/service-account`, even when it asks for `scope`, since that is what keeps *service* routes away from users.

## Secret keys

| Phase app / folder | Keys |
|---|---|
| `appiecal-sync` `/` | `OIDC_ISSUER_URI`, `OIDC_AUDIENCE`, `OIDC_TOKEN_URL`, `M2M_CLIENT_ID`, `M2M_CLIENT_SECRET` |
| `appiecal-idp` `/cron`, `appiecal-sync` `/cron` | `OIDC_TOKEN_URL`, `M2M_CLIENT_ID`, `M2M_CLIENT_SECRET` |

The sync Deployment maps `OIDC_TOKEN_URL` onto the `OIDC_TOKEN_URI` env that the service reads.
