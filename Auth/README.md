# Authentication and authorization examples

| Example | What it demonstrates |
| --- | --- |
| [JWT](JWT/) · [jlink](JWT/JLink/) | Protect REST endpoints and enforce roles from a signed token |
| [JWTWithPropertyFile](JWTWithPropertyFile/README.md) · [jlink](JWTWithPropertyFile/JLink/) | Authenticate with JWT and load roles from a property file |
| [PropertyFile](PropertyFile/) · [jlink](PropertyFile/JLink/) | Authenticate users and look up roles from a properties file |
| [ABAC](ABAC/) · [jlink](ABAC/JLink/) | Apply attribute-based authorization policies |
| [Htdigest](Htdigest/) · [jlink](Htdigest/JLink/) | Authenticate using an htdigest file |
| [Htpasswd](Htpasswd/) · [jlink](Htpasswd/JLink/) | Authenticate using an htpasswd file |
| [LDAP](LDAP/) · [jlink](LDAP/JLink/) | Authenticate against an LDAP server |
| [OAuth2](OAuth2/) · [jlink](OAuth2/JLink/) | Configure an OAuth2 provider |
| [OTP](OTP/) · [jlink](OTP/JLink/) | Configure one-time password authentication |

Each example uses the provider configuration in its `package-info.java`. The JWT demos use `EXAMPLE_JWT_SECRET`. LDAP and OAuth2 require a configured identity service.

The OTP example accepts a Base32 test secret through `EXAMPLE_OTP_SECRET`.
Generate a current six-digit TOTP from the secret using a 30-second period.
Send it as `X-OTP-Code` to `GET /api/secure/dashboard`. A missing or invalid
code returns HTTP 401.

See also [MicroProfile JWT claim injection](../JWT/README.md).
