# Distributed Bank

![Java 8](https://img.shields.io/badge/Java-8-orange)
![NetBeans Ant](https://img.shields.io/badge/NetBeans-Ant-blue)
![GlassFish 4.1.2](https://img.shields.io/badge/GlassFish-4.1.2-teal)

A small distributed banking system written in Java. A multi-threaded TCP server
keeps the account balances, and tellers send it requests from desktop windows, a
console or a web page. The project demonstrates threads (one per connection),
locking (per account and per request), reliability (stored replies, reconnect and
resend), the client-server model over sockets, remote method calls and callbacks
(a head office monitor over RMI), and SOAP web services.

## Screenshots

### Server window

<img src="bank-tcp/docs/screenshots/server-running.png" width="720" alt="Server window with the accounts table and the live log">

*The server: accounts table and live log.*

### Teller window

<table>
  <tr>
    <td width="50%"><img src="bank-tcp/docs/screenshots/teller-transfer-ok.png" width="420" alt="Teller window after a transfer"><br><em>Transfer between two accounts.</em></td>
    <td width="50%"><img src="bank-tcp/docs/screenshots/teller-history.png" width="420" alt="Teller window showing history"><br><em>History of one account.</em></td>
  </tr>
  <tr>
    <td><img src="bank-tcp/docs/screenshots/teller-resend.png" width="420" alt="Teller window after resending a request"><br><em>Duplicate: the resent request gets the same reply.</em></td>
    <td><img src="bank-tcp/docs/screenshots/server-duplicate.png" width="420" alt="Server log with a DUPLICATE line"><br><em>The server logs it as DUPLICATE and changes nothing.</em></td>
  </tr>
  <tr>
    <td><img src="bank-tcp/docs/screenshots/teller-reconnecting.png" width="420" alt="Teller window reconnecting"><br><em>Dropped connection: the teller reconnects.</em></td>
    <td><img src="bank-tcp/docs/screenshots/teller-reconnected.png" width="420" alt="Teller window after reconnecting"><br><em>The same request is resent and answered.</em></td>
  </tr>
</table>

### Head office monitor

<table>
  <tr>
    <td width="50%" valign="top"><img src="bank-tcp/docs/screenshots/monitor-queries.png" width="420" alt="Monitor window with the results of the three queries"><br><em>The three remote calls.</em></td>
    <td width="50%" valign="top"><img src="bank-tcp/docs/screenshots/monitor-alert.png" width="420" alt="Monitor window with a live alert"><br><em>An alert arrives by callback.</em></td>
  </tr>
  <tr>
    <td valign="top"><img src="bank-tcp/docs/screenshots/server-alert.png" width="420" alt="Server window with the ALERT line"><br><em>The ALERT line on the server.</em></td>
    <td valign="top"><img src="bank-tcp/docs/screenshots/monitor-console.png" width="420" alt="Console monitor output"><br><em>Console monitor output.</em></td>
  </tr>
</table>

### Web page and web service

<table>
  <tr>
    <td width="50%" valign="top"><img src="bank-web-client/docs/screenshots/web-accounts.png" width="420" alt="Web page with accounts and forms"><br><em>The web page: balances and five forms.</em></td>
    <td width="50%" valign="top"><img src="bank-web-service/docs/screenshots/service-page.png" width="420" alt="Page of the deployed web service"><br><em>The page of the deployed web service.</em></td>
  </tr>
</table>

More screenshots are in the READMEs of the three projects.

## Features

- One server thread for each connected teller
- Balance, deposit and withdraw; a balance never goes negative
- Atomic transfer: both accounts are locked, always in the same order
- History of the latest money changes of each account
- Duplicate-safe: replies are stored by request id, so a repeated request changes nothing
- Tellers reconnect and resend after a dropped connection
- One log line per request, on screen and in `transactions.log`
- Swing windows for the server and the tellers, plus console versions
- SOAP (JAX-WS) web service that forwards operations to the TCP server
- JSP web page that calls the web service
- Head office monitor over RMI: balance, recent log lines and richest accounts
- Live alerts by RMI callback after more than 3 large withdrawals within an hour
- Monitor window and console monitor; no polling, and they can be restarted any time
- Optional SOAP web service of the monitor, built with the JDK only

## How it works

Only the TCP server holds balances. Tellers talk to it directly over TCP port
8000. The web page calls the web service, and the web service sends each
operation to the TCP server as one more teller, named `web` in the log.

The server program also creates an RMI registry and binds a `Monitor` object as
`bank`. The monitor looks it up, calls it, and registers its own
`AlertListener` object, which the server calls when there is an alert.

```mermaid
flowchart LR
    T["Teller windows"] -->|"TCP 8000"| S["TCP bank server"]
    C["Console teller"] -->|"TCP 8000"| S
    S --> A[("Accounts in memory")]
    S --> L["transactions.log"]
    B["Web page"] -->|"HTTP"| J["bank-web-client (JSP)"]
    J -->|"SOAP"| W["bank-web-service"]
    W -->|"TCP 8000"| S
    M["Head office monitor"] -->|"RMI 1099: queries, register"| S
    S -.->|"RMI callback: alert()"| M
    X["Monitor web service (optional)"] -->|"RMI"| S
```

## Protocol

Messages are sent with `writeUTF` and read with `readUTF`. Words are separated by
one space.

```
REQ <id> BALANCE <account>
REQ <id> DEPOSIT <account> <amount>
REQ <id> WITHDRAW <account> <amount>
REQ <id> TRANSFER <from> <to> <amount>
REQ <id> HISTORY <account> <count>
```

Every request gets exactly one reply: `OK <value>` or `ERR <reason>`.

Example session on a freshly started server (account 1001 holds 1000):

```
> REQ 101 BALANCE 1001
OK 1000
> REQ 102 TRANSFER 1001 1002 300
OK 700
> REQ 102 TRANSFER 1001 1002 300        (resent)
OK 700
> REQ 103 WITHDRAW 1001 900
ERR insufficient funds
> REQ 104 DEPOSIT 1001 500
OK 1200
> REQ 105 HISTORY 1001 5
OK 102:TRANSFER_OUT:-300:700; 104:DEPOSIT:+500:1200
```

All replies and error reasons are listed in the
[bank-tcp README](bank-tcp/README.md#protocol).

### Monitor methods (RMI)

| Method | On | Returns |
|---|---|---|
| `double getBalance(String account)` | `Monitor` | The balance |
| `List<String> getRecentTransactions(int count)` | `Monitor` | The last log lines, oldest first |
| `List<String> getTopAccounts(int n)` | `Monitor` | `"1001 700.0"`, richest first |
| `void registerAlert(AlertListener l)` | `Monitor` | |
| `void unregisterAlert(AlertListener l)` | `Monitor` | |
| `void alert(String message)` | `AlertListener` | Called by the server |

## Project structure

```
distributed-bank/
├── bank-tcp/           TCP server, tellers, head office monitor (RMI), tests
├── bank-web-service/   JAX-WS web service that forwards to the TCP server
└── bank-web-client/    JSP web page that calls the web service
```

Each folder is its own NetBeans (Ant) project with its own README:
[bank-tcp](bank-tcp/README.md),
[bank-web-service](bank-web-service/README.md),
[bank-web-client](bank-web-client/README.md).

## Getting started

### Requirements

- JDK 1.8
- NetBeans
- For the web part: GlassFish 4.1.2 registered in NetBeans and running on JDK 1.8,
  and a NetBeans Java platform named **JDK_1.8** (*Tools > Java Platforms*)
- Free ports: 8000 and 1099, and 8080 for the web parts

### Run

1. **TCP server:** open `bank-tcp`, *Run Project* (F6), press **Start**.
2. **Teller:** right-click `src/bank/client/ui/TellerFrame.java` > *Run File*,
   press **Connect**. Run it again for more tellers.
3. **GlassFish:** *Services* tab > *Servers* > the GlassFish 4.1.2 server > *Start*.
4. **Web service:** open `bank-web-service`, right-click > *Deploy*.
   Check <http://localhost:8080/bank-web-service/bankService?wsdl>.
5. **Web client:** open `bank-web-client`, right-click > *Run*.
   Page: <http://localhost:8080/bank-web-client/>

The desktop tellers need only steps 1 and 2.

### Head office monitor

1. Start the server as in step 1. Its log says the monitor is bound as `bank`.
2. Right-click `src/bank/monitor/ui/MonitorFrame.java` > *Run File*, press
   **Connect**. The console version is `src/bank/monitor/monitorClient.java`.
3. Optional web service: right-click `build.xml` > *Run Target* > *Other Targets*
   > `web-service`, then open <http://localhost:8080/bankMonitor?wsdl>.

The optional web service and GlassFish both use port 8080, so they cannot run at
the same time. Port and threshold can be changed, see the
[bank-tcp README](bank-tcp/README.md#settings).

### Demo

| Feature | Steps | What to see |
|---|---|---|
| Many tellers | Connect two teller windows | The server shows both; each gets its own replies |
| No negative balance | `WITHDRAW` more than the balance | `ERR insufficient funds`, balance unchanged |
| Transfer | `TRANSFER`, **Send** | `OK <source balance>`; both rows change |
| History | `HISTORY`, **Send** | The changes of that account, oldest first |
| Duplicate | **Resend last request** | Same reply, `DUPLICATE` log line, no balance change |
| Reconnect | `DEPOSIT`, **Simulate dropped connection** | *Reconnecting*, then the reply; money added once |
| Web | Send any form on the web page | Reply shown; server log names the teller `web` |
| Web, server off | Stop the TCP server, send a form | After about 11 seconds: *Bank server unavailable* |
| Monitor queries | Press the three buttons in the monitor | Balance, log lines, richest accounts |
| Alert | Four `WITHDRAW`s of 500 or more from one account | `ALERT` on the monitor and in the server log |
| Restart the monitor | Close it, change a balance, open it again | It sees the current data |

## Concurrency design

- **Thread per connection:** each teller is served by its own thread, one request
  and one reply at a time.
- **Per-account locks:** the balance and history of an account change only while
  its lock is held, so a check and the change that follows cannot be interrupted.
- **Fixed lock order:** a transfer takes both account locks, lower account number
  first, so opposite transfers cannot deadlock.
- **Per-request-id lock:** each id has one entry in the reply cache. The thread
  that runs the request holds that entry's lock; a duplicate waits and then reads
  the stored reply.
- **Alerts:** a large withdrawal is counted while the account lock is held, and
  the listeners are called only after it is released, each in its own thread. A
  listener whose call fails is removed.

More in the [bank-tcp README](bank-tcp/README.md#design).

## Testing

In `bank-tcp`, right-click `test/bank/ServerCoreTest.java` > *Run File*. Ports
8765 to 8772 must be free; it ends with `ALL TESTS PASSED`. It covers:

- simultaneous withdrawals and transfers in both directions
- one reply and one log line per request, and bad input
- history, and the example of the project sheet
- repeated request ids, also sent at the same moment
- dropped connections, and several tellers at once

`test/bank/MonitorTest.java` covers the monitor over a real RMI registry: the
three queries, the alert rule and its one-hour window, callbacks without the
account lock, failing listeners, a restarted monitor and 50 large withdrawals at
once. It uses ports 8773 to 8778 and 8790.

`test/bank/WindowSizeTest.java` checks the smallest size of the three windows.

The [test table](bank-tcp/README.md#tests) lists each check. The web page is
checked by hand: see the
[web client README](bank-web-client/README.md#trying-it).

## Built with course techniques

The non-UI code follows the course labs. File names refer to the lab folder,
which is not part of this repository.

| Technique | Lab |
|---|---|
| `ServerSocket`, `Socket`, port 8000 | `lab1`, `lab3`, `app22` |
| `DataInputStream` / `DataOutputStream`, `writeUTF` / `readUTF` | `lab1`, `lab3`, `app22` |
| `extends Thread`, `run`, `start` | `app22`, `lab3` |
| `synchronized` blocks and methods | `lab3`, `RMI6` |
| `Thread.sleep`, `InterruptedException` | `lab3` |
| `ArrayList`, interfaces | `lab3`, `RMI6` |
| `@WebService`, `@WebMethod`, `@WebParam` | `serverWeb` |
| Web service reference, JSP scriptlets | `clientWeb` |
| `Remote` interfaces, `UnicastRemoteObject` | `rmi` (lab 5), `rmi2`, `RMI6` |
| `createRegistry`, `rebind`, `getRegistry`, `lookup` | `rmi` (lab 5), `rmi2` |
| Callback object and listener list | `RMI6` |

A few items are not from the labs, among them `String.split`, `Long.parseLong`,
the `long` type, `System.currentTimeMillis`, `request.getParameter`, file logging
with `PrintWriter`, time stamps with `SimpleDateFormat`, `System.exit`,
`javax.xml.ws.Endpoint`, and the user interfaces (Swing, HTML/CSS). The full lists are in the
[TCP](bank-tcp/README.md#techniques-used-and-where-they-come-from) and
[web](bank-web-service/README.md#techniques-used-and-where-they-come-from)
READMEs.

## Assumptions

- No settings sheet gave a port or threshold, so RMI port **1099** and threshold
  **500** are assumed.
- Only successful `WITHDRAW` requests count as large withdrawals, not transfers.
- "More than 3" means 4 or more, and every further one alerts again.

The full list is in the [bank-tcp README](bank-tcp/README.md#assumptions).

## Limitations

- Balances, history and stored replies are in memory; closing the server program
  loses them, so a request resent after that runs again.
- Every stored reply is kept, and looked up one by one.
- Three fixed accounts; no way to open or close accounts.
- No login, encryption or other security.
- Set up and tested on one computer (`localhost`).
- A teller notices a lost connection only when it next sends something.
- The web service sets no socket timeout.
- With the TCP server off, the web page takes about 11 seconds to answer.
- A monitor does not notice a restarted server program until its next call, and
  must then connect again to get alerts.
- Alerts raised while no monitor is connected are not sent later.

## Course context

University project for Parallel & Distributed Processing (CS418/CSC423), Fall 2026, Future University in Egypt.
