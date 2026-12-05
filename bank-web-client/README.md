# Bank Web Client

The web page of the bank project (`web/index.jsp`). It calls `bank-web-service`
through generated JAX-WS stubs.

## Features

- A table with the balances of accounts 1001, 1002 and 1003
- Forms for balance, deposit, withdraw, transfer and history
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

## Status

TRANSFER and HISTORY show `ERR not implemented yet` until the TCP server parts
are written. TRANSFER, HISTORY, the reply cache and reconnect (2.B, 2.C, 3.A,
3.B) are still marked as TODO stubs and will be implemented next.

## Screenshots

Images go in `docs/screenshots/`.
