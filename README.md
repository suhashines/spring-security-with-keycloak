# Spring Security with keycloak

keycloak is an enterprise level application to manage oauth2, openID connect and SSO (Single-Sign-On). 

## Spring-Security

required dependencies-
1. oauth2 resource server
2. spring security

## Difference between Spring MVC and Spring Webflux

---

## 🌍 Imagine a Restaurant

### 🍽️ Spring MVC (Servlet model)

* Works like a **traditional restaurant**:

  * Each customer gets a **waiter**.
  * The waiter takes your order, goes to the kitchen, and **waits** until the food is ready.
  * While waiting, the waiter can’t serve anyone else.

* In tech terms:

  * Each HTTP request is tied to a **thread**.
  * If the thread is waiting for a slow database call or API response, it’s just stuck.
  * To handle many requests, you need **many threads** → more memory, more CPU.

👉 Example: If you have 200 customers, you need 200 waiters.

---

### ⚡ Spring WebFlux (Reactive model)

* Works like a **fast-food restaurant**:

  * Customers order at the counter.
  * The cashier takes the order and immediately moves on to the next customer.
  * When the food is ready, the kitchen staff **notifies** the customer.
  * The cashier never gets stuck waiting.

* In tech terms:

  * Each request is handled by a **small pool of threads** (maybe just a few).
  * If a database call or API request takes time, the thread is freed to handle other requests.
  * When the result is ready, it’s **pushed back** to the waiting customer.

👉 Example: 200 customers can be served by maybe 10 cashiers, because no one waits idly.

---

## ⚖️ Why the Difference in Threads?

* **Spring MVC**:

  * **Blocking model** → one request = one thread until the response is complete.
  * If many requests are waiting for slow operations (e.g., database, API), you run out of threads.

* **Spring WebFlux**:

  * **Non-blocking model** → a thread doesn’t get stuck waiting.
  * A few threads can handle **thousands of requests** by reacting when results are ready.

---

## 🧩 When to Use Which?

* **Spring MVC**

  * Simple, well-known, stable.
  * Best if you mostly do CPU work or call databases/APIs that are **not reactive**.
  * Easier to learn.

* **Spring WebFlux**

  * Best if you expect **lots of concurrent users** and you want to scale efficiently.
  * Great when working with **reactive databases/APIs**.
  * But more complex to develop/debug.

---

👉 So:

* MVC needs more threads because each one **blocks** until the job is done.
* WebFlux reuses fewer threads because it **reacts** when things are ready, without blocking.

---

## Delegated Authorization with Oauth2ResourceServer

When you use OAuth2 Resource Server, your backend doesn’t handle login directly. Instead:

Users authenticate via an Authorization Server (like Keycloak, Okta, Auth0).

That server issues an access token (often JWT).

Your backend (the Resource Server) validates the token on each request before allowing access.

[Read About csrf here](csrf.md)

## Authorization Flow
[Read it here](authorization-flow.md)


## Account not fully setup error in keycloak

if you are using password credentials for grant type make sure the followings-

1. password is not temporary
2. check realm settings -> login -> see if email is needed
3. if you want to use email turn on the email verified option in user settings, turn off other options like update profile, update password etc.
4. check realm settings and see which fields are required and make sure you have those fields in user details. Or you can turn off those required fields.




