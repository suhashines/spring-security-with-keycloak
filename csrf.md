# Cross-Site-Request-Forgery

- Suppose you're logged in to `Bank.com` and they sent a cookie to your browser for subsequent requests
- in a separate tab you visited `attacker.com` who knows the request structure for the money transfer form of the bank
- when you load the site, the attacker sends a request like this,
- [x] POST: `Bank.com/transfer`
```json
{
    "to":{{attackerId}},
    "amount":10000
}
```
- browser sees that a request to `Bank.com` needs to be sent
- it attaches the cookie received earlier from `Bank.com`
- Bank thinks it's a legitimate user
- performs the transaction