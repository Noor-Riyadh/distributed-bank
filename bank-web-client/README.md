# Bank Web Client

The web page of the bank project (`web/index.jsp`). It calls `bank-web-service`
through generated JAX-WS stubs.

## Features

- A table with the balances of accounts 1001, 1002 and 1003
- Forms for balance, deposit, withdraw, transfer and history, all end to end
- Replies in green (`OK`), red (`ERR`) or amber (warnings), with the raw reply shown
- Layout that adapts to narrow screens

## How to run

1. Start the `bank-tcp` server (port 8000).
2. Start GlassFish 4.1.2 on JDK 1.8.
3. Deploy `bank-web-service`.
4. *Run* this project: <http://localhost:8080/bank-web-client/>

The setup details are in the [bank-web-service README](../bank-web-service/README.md).

`build.xml` overrides the stub generation step so that it uses `wsimport` from the
**JDK_1.8** platform. The generated step fails when NetBeans runs on JDK 24.

## Trying it

| Steps | What to see |
|---|---|
| Fill in **Transfer** and send | Green reply with the source balance; the table changes |
| **Show history** | The changes of that account |
| Reload the page after a deposit and confirm resending | Same reply, no second deposit, `DUPLICATE` in the server log |
| Stop the TCP server and send anything | After a few seconds: amber *Bank server unavailable* |

## Request ids

`webPackage.RequestIds` gives every page its own ids. The technique table for the
web code is in the [bank-web-service README](../bank-web-service/README.md).

## Screenshots

The page with the accounts table and the five forms.

![The page with the accounts table and the five forms.](docs/screenshots/web-accounts.png)

A successful deposit.

![A successful deposit.](docs/screenshots/web-deposit-ok.png)

A refused withdrawal.

![A refused withdrawal.](docs/screenshots/web-error-insufficient-funds.png)

A transfer from 1001 to 1002.

![A transfer from 1001 to 1002.](docs/screenshots/web-transfer-ok.png)

The history of account 1001.

![The history of account 1001.](docs/screenshots/web-history.png)

Warning when the TCP server is off.

![Warning when the TCP server is off.](docs/screenshots/web-warning-server-unavailable.png)
