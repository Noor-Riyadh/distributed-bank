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
- All-or-nothing transfers with both accounts locked in a fixed order
- History of the latest changes of each account
- Replies stored by request id, so a repeated request changes nothing
- Tellers and the web service reconnect or retry with the same request id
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

## Concurrency design

- One thread per connection.
- One lock per account; a transfer takes two, lower account number first.
- One lock per request id: a duplicate waits for the original and then reads its
  stored reply.

More in the [bank-tcp README](bank-tcp/README.md#design).

## Tests

In `bank-tcp`, right-click `test/bank/ServerCoreTest.java` > *Run File*. Ports
8765 to 8772 must be free. It covers simultaneous withdrawals and transfers,
history, the project sheet's example, repeated ids, dropped connections and
several tellers at once, and ends with `ALL TESTS PASSED`. The
[test table](bank-tcp/README.md#tests) lists each check.

The web page is checked by hand: see the
[web client README](bank-web-client/README.md#trying-it).

## Techniques

Each part lists the course lab its techniques come from:
[TCP](bank-tcp/README.md#techniques-used-and-where-they-come-from),
[web](bank-web-service/README.md#techniques-used-and-where-they-come-from).
