# 7. OAuth2 with Keycloak, tokens checked at the gateway and in every service

Status: accepted

## Decision

Keycloak is the identity provider. The gateway validates the JWT and every service validates it again (resource server). Roles: AP_CLERK, BUYER, ADMIN, and SERVICE for service accounts. Service-to-service calls use the client credentials flow (invoice-matching calling x3-connector); the token is obtained outside any HTTP request, from Kafka listener threads, so the client manager is the one built for that.

A buyer may only decide on invoices of their own orders: the `buyer_code` claim (a user attribute in Keycloak, the buyer code of Sage X3) must equal the buyer of the order.

Tokens carry one issuer whether they were asked for from a browser (`localhost:8180`) or from a container (`keycloak:8180`): Keycloak runs with a fixed hostname, services fetch the keys from the internal address and still check the public issuer.

## Consequences

A service reached without the gateway (internal network, misconfiguration) still refuses anonymous calls. The realm is exported in the repository so the whole setup starts with one command; its users, passwords and client secret are demo values.

Not done yet: audience checks on tokens, and replacing the password grant used by the demo script with the authorization code flow of a real front end.
