Using keycloak as an Oauth2 server saves the hassle of creating a custom login and registration system.

Here’s the detailed flow:

---

### 🔑 1. Login & Token Issuance

* User logs in via **Keycloak login page** (or your custom UI hitting Keycloak’s endpoints).
* Keycloak issues an **ID Token** (identity claims like username, email) and an **Access Token** (authorities/roles + scopes).

---

### 🔑 2. Frontend → Backend Calls

* Every request from frontend includes:

```http
Authorization: Bearer <access_token>
```

---

### 🔑 3. Token Validation in Your Services

* Your API Gateway or microservice uses **Keycloak’s public keys (JWK Set)** to validate the JWT signature (no round-trip needed to Keycloak for each request).
* If valid, the token is **trusted**.

---

### 🔑 4. Identity Extraction

From the **Access Token claims**, services can extract:

* **`sub`** → unique user ID (stable across realm, recommended as primary key).
* **`preferred_username`** → username (e.g., `suhas`).
* **`realm_access.roles`** → realm-level roles.
* **`resource_access[client-id].roles`** → client-specific roles.
* **other claims** (email, first\_name, etc., depending on your Keycloak mapper config).

So for example, your product-service might see a token like:

```json
{
  "sub": "28f6c87e-84b2-4d7a-9310-09f8331d3c7b",
  "preferred_username": "suhas",
  "realm_access": {
    "roles": ["offline_access", "customer"]
  },
  "resource_access": {
    "product-client": {
      "roles": ["manager"]
    }
  }
}
```

Now:

* Identity → `sub` or `preferred_username`
* Authorization → check if `roles` contains `manager`, `customer`, etc.

---

### 🔑 5. Using Identity Across Microservices

* You don’t need to call Keycloak again.
* Each service independently validates the JWT and knows **who the user is** + **what they can do**.
* If you need extra domain info (like “shipping address” for `suhas`), you’d fetch it from your own DB keyed by `sub`.

---

👉 So yes — exactly as you said: **the token itself carries the user’s identity + roles**, your service just validates it and makes decisions accordingly.

---

Do you want me to show you how to configure your **Spring Boot resource server** to automatically decode the JWT and map roles → `@PreAuthorize("hasRole('manager')")` without manually parsing the token?

## list of apis

Nice — I’ll give you a single, **practical step-by-step** recipe you can copy & paste. It covers:

* Keycloak UI setup (realm / client / role / client setting you need)
* Using the **Admin REST API** to create a user and assign the **client role** `product-customer` to that user (this is the reliable way to do server-side registration)
* How to **request a token** for the new user (so your frontend/Postman/Bruno can use it)
* Bruno/Postman examples (what to put in each field) + quick troubleshooting tips

I assume Keycloak is at `http://localhost:8080` and your realm name is exactly `spring-security-rest-api`. Replace host/ports, admin password, client secret, usernames, etc. with your values.

---

## A — Keycloak UI: minimal things to create first

1. **Open Keycloak Admin Console**

    * Go to `http://localhost:8080/` → sign in with your admin user.

2. **Create / select realm**

    * If the realm doesn’t exist: Top-left realm drop-down → **Add realm** → Name: `spring-security-rest-api` → Save.
    * If it already exists, select it.

3. **Create client `product-client`**

    * Left menu → **Clients** → **Create**:

        * **Client ID** = `product-client`
        * **Root URL** = (optional, e.g. `http://localhost:3000` for your frontend)
        * Save.
    * After saved, in **Settings**:

        * **Access Type**: `confidential` (recommended for server-to-server flows) *or* `public` (if frontend-only). I’ll use **confidential** in examples below.
        * **Direct Access Grants Enabled** → **ON** (required to use the password grant for testing).
        * **Service Accounts Enabled** → (not required for this flow).
        * Click **Save**.

4. **(Client) Create role `product-customer`**

    * Left menu → **Clients** → click `product-client` → **Roles** → **Add Role**.
    * Role name: `product-customer` → Save.

> Note: We used a **client role**, so it will appear in the JWT under `resource_access.product-client.roles`.

---

## B — Obtain an admin token (required for calling Keycloak Admin API)

You will use an admin account (the one you used to login into admin console). Two common ways: using `admin-cli` client with the **master** realm, or using a service account. The easiest for testing:

**cURL** (replace `ADMIN_USERNAME` and `ADMIN_PASSWORD`):

```bash
curl -s -X POST "http://localhost:8080/realms/master/protocol/openid-connect/token" \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "client_id=admin-cli" \
  -d "grant_type=password" \
  -d "username=ADMIN_USERNAME" \
  -d "password=ADMIN_PASSWORD"
```

Response example (JSON). Copy `access_token` from the response — call it `ADMIN_TOKEN`.

---

## C — Create the user via Admin API (server-side registration)

**1) Create user**

```bash
curl -s -X POST "http://localhost:8080/admin/realms/spring-security-rest-api/users" \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "username": "alice",
    "enabled": true,
    "email": "alice@example.com",
    "emailVerified": true,
    "credentials": [
      {
        "type": "password",
        "value": "P@ssw0rd!",
        "temporary": false
      }
    ]
  }'
```

* If success you get HTTP **201 Created** (no body).
* If you get 409, user exists.

**2) Get the created userId (needed for role mapping)**

```bash
curl -s -X GET "http://localhost:8080/admin/realms/spring-security-rest-api/users?username=alice" \
  -H "Authorization: Bearer $ADMIN_TOKEN"
```

Take the `id` from the returned JSON (e.g. `userId = "0a1b2c3d-..."`).

---

## D — Find the client UUID and role representation

**1) Get client UUID (client internal id)**

```bash
curl -s -X GET "http://localhost:8080/admin/realms/spring-security-rest-api/clients?clientId=product-client" \
  -H "Authorization: Bearer $ADMIN_TOKEN"
```

The response is an array; pick `id` (UUID). Call it `CLIENT_UUID`.

**2) Get the role representation (id + name)**

```bash
curl -s -X GET "http://localhost:8080/admin/realms/spring-security-rest-api/clients/$CLIENT_UUID/roles/product-customer" \
  -H "Authorization: Bearer $ADMIN_TOKEN"
```

The response is a JSON object like:

```json
{
  "id": "role-uuid",
  "name": "product-customer",
  ...
}
```

Save that role object — you'll POST it to assign.

---

## E — Assign the client role to the user

```bash
curl -s -X POST "http://localhost:8080/admin/realms/spring-security-rest-api/users/$USER_ID/role-mappings/clients/$CLIENT_UUID" \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '[ { "id": "role-uuid", "name": "product-customer" } ]'
```

* If success: HTTP 204 No Content.
* Now the user `alice` has the client role `product-customer` for `product-client`.

---

## F — Test: obtain an access token for the new user (simulate frontend/Postman/Bruno)

You enabled **Direct Access Grants** for the client earlier. Use this ROPC (password) flow to quickly test:

**If your client is `confidential`** (has secret):

1. Get the client secret: Keycloak Admin Console → Clients → product-client → **Credentials** tab → copy `Secret`.

2. Token request (curl):

```bash
curl -s -X POST "http://localhost:8080/realms/spring-security-rest-api/protocol/openid-connect/token" \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=password" \
  -d "client_id=product-client" \
  -d "client_secret=CLIENT_SECRET_HERE" \
  -d "username=alice" \
  -d "password=P@ssw0rd!"
```

**If your client is `public`** (no secret required):

```bash
curl -s -X POST "http://localhost:8080/realms/spring-security-rest-api/protocol/openid-connect/token" \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=password" \
  -d "client_id=product-client" \
  -d "username=alice" \
  -d "password=P@ssw0rd!"
```

Expected response: JSON with `access_token`. Copy it.

**Decode the token** (jwt.io or `jq` quick decode) and check `resource_access.product-client.roles` contains `"product-customer"`.

---

## G — Bruno / Postman steps (UI-friendly)

### Bruno (generic UI steps — Bruno apps differ; follow the same fields)

1. **New Request** → Method: `POST`
2. **URL**:
   `http://localhost:8080/realms/spring-security-rest-api/protocol/openid-connect/token`
3. **Headers**:

    * `Content-Type: application/x-www-form-urlencoded`
4. **Body / Form fields**:

    * `grant_type` = `password`
    * `client_id` = `product-client`
    * `client_secret` = `<if confidential>`
    * `username` = `alice`
    * `password` = `P@ssw0rd!`
5. **Send** → Response will include `access_token`.

### Postman

* New tab → Authorization tab → Type = `OAuth 2.0` → Configure token endpoint as above and click **Get New Access Token**, or use raw POST in Body as x-www-form-urlencoded with fields above.

### Bruno for Admin API calls (create user, assign role)

* For the admin calls (create user / assign role), repeat with:

    * URL: `http://localhost:8080/admin/realms/spring-security-rest-api/users`
    * Method: `POST`
    * Header: `Authorization: Bearer <ADMIN_TOKEN>`, `Content-Type: application/json`
    * Body: raw JSON (user creation payload shown earlier)
* After create, do GET requests for IDs (same pattern), and POST role mapping as shown above with `Authorization` header.

---

## H — Troubleshooting / gotchas

* **Account is not fully set up** → check that when creating user you set `"temporary": false` for credentials, and `enabled: true`, `emailVerified: true` (if realm requires it). If you used the admin console to set password, ensure Temporary is OFF.
* **No `resource_access` roles in token**:

    * Make sure you actually created **client roles** (Clients → product-client → Roles) and assigned them via client role mapping.
    * Ensure the token requester is asking token for the same client (`product-client`) or `Full Scope Allowed` is enabled if using a different client that should receive roles.
* **Direct Access Grants not enabled** → enable in client settings to use password grant for testing.
* **Admin token fails** → ensure you use `master` realm token endpoint and correct admin credentials, or use a service account with appropriate role to call admin API.
* **CORS / Browser testing** → when you later invoke from a browser, you’ll typically use **Authorization Code flow** (not password grant). ROPC is only for testing / server to server.

---

## I — Summary (short checklist you can copy/paste)

1. Keycloak Admin UI:

    * Create realm `spring-security-rest-api`
    * Create client `product-client` → set `Direct Access Grants` = ON
    * Under Clients → product-client → Roles → add `product-customer`
2. Admin token:

    * POST `.../realms/master/protocol/openid-connect/token` with `client_id=admin-cli` + admin credentials → get `ADMIN_TOKEN`
3. Create user:

    * POST `.../admin/realms/spring-security-rest-api/users` with JSON body, `Authorization: Bearer ADMIN_TOKEN`
4. Get userId:

    * GET `.../admin/realms/spring-security-rest-api/users?username=...`
5. Get client UUID and role:

    * GET `.../admin/realms/spring-security-rest-api/clients?clientId=product-client`
    * GET `.../clients/CLIENT_UUID/roles/product-customer`
6. Assign role:

    * POST `.../users/USER_ID/role-mappings/clients/CLIENT_UUID` with the role JSON (array)
7. Test token for new user:

    * POST `.../realms/spring-security-rest-api/protocol/openid-connect/token` (password grant) → receive access\_token → inspect `resource_access.product-client.roles`

---
