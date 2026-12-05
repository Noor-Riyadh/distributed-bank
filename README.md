# Distributed Bank

Bank project for CS418 / CSC423 Parallel & Distributed Processing, Fall 2026.
A TCP server keeps the account balances; desktop tellers and a web page send it
requests.

## Parts

| Folder | What it is |
|---|---|
| [bank-tcp](bank-tcp/README.md) | Multi-threaded TCP server, Swing and console tellers, tests |
| [bank-web-service](bank-web-service/README.md) | JAX-WS web service that forwards each operation to the TCP server |
| [bank-web-client](bank-web-client/README.md) | JSP web page that calls the web service |

Each folder is its own NetBeans (Ant) project.

## Architecture

```
Swing / console tellers  ----------------------------------TCP :8000--->  bank-tcp server
browser  ->  bank-web-client  --SOAP-->  bank-web-service  --TCP :8000--->  (accounts, log)
```

Only the TCP server holds balances. The web service is one more teller, named
`web` in the server log.

## Protocol

Messages are sent with `writeUTF` and read with `readUTF`.

```
REQ <id> BALANCE <account>
REQ <id> DEPOSIT <account> <amount>
REQ <id> WITHDRAW <account> <amount>
REQ <id> TRANSFER <from> <to> <amount>
REQ <id> HISTORY <account> <count>
```

Every request gets one reply: `OK <value>` or `ERR <reason>`. Details are in the
[bank-tcp README](bank-tcp/README.md#protocol).

## Features

- One thread per teller connection
- Balance, deposit and withdraw, with balances that never go negative
- One log line per request, on screen and in `transactions.log`
- Desktop (Swing), console and web ways to send requests

## How to run

Needs NetBeans, GlassFish 4.1.2 registered in NetBeans and running on **JDK 1.8**,
and a NetBeans Java platform named **JDK_1.8**. The TCP part alone needs only
Java 8 or newer.

1. **TCP server:** open `bank-tcp`, *Run Project* (F6), press **Start**.
2. **GlassFish:** *Services* tab > *Servers* > the GlassFish 4.1.2 server > *Start*.
3. **Web service:** open `bank-web-service`, right-click > *Deploy*.
   <http://localhost:8080/bank-web-service/bankService?wsdl>
4. **Web client:** open `bank-web-client`, right-click > *Run*.
   <http://localhost:8080/bank-web-client/>

For desktop tellers only step 1 is needed, then run
`bank-tcp/src/bank/client/ui/TellerFrame.java`.

## Tests

In `bank-tcp`, right-click `test/bank/ServerCoreTest.java` > *Run File*. Port 8765
must be free. It ends with `ALL TESTS PASSED`.

## Status

TRANSFER, HISTORY, the reply cache and reconnect in the TCP server (2.B, 2.C,
3.A, 3.B) are still marked as TODO stubs and will be implemented next. TRANSFER
and HISTORY reply `ERR not implemented yet`. The web service retry is also a stub.
