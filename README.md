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

### Part 1: server and tellers

<img src="bank-tcp/docs/screenshots/server-running.png" width="720" alt="Server window with the accounts table and the live log">

*The server: accounts table and live log.*

<table>
  <tr>
    <td width="50%" valign="top"><img src="bank-tcp/docs/screenshots/teller-transfer-ok.png" width="420" alt="Teller window after a transfer"><br><em>Transfer between two accounts.</em></td>
    <td width="50%" valign="top"><img src="bank-tcp/docs/screenshots/teller-history.png" width="420" alt="Teller window showing history"><br><em>History of one account.</em></td>
  </tr>
  <tr>
    <td width="50%" valign="top"><img src="bank-tcp/docs/screenshots/teller-resend.png" width="420" alt="Teller window after resending a request"><br><em>Duplicate: the resent request gets the same reply.</em></td>
    <td width="50%" valign="top"><img src="bank-tcp/docs/screenshots/server-duplicate.png" width="420" alt="Server log with a DUPLICATE line"><br><em>The server logs it as DUPLICATE and changes nothing.</em></td>
  </tr>
  <tr>
    <td width="50%" valign="top"><img src="bank-tcp/docs/screenshots/teller-reconnecting.png" width="420" alt="Teller window reconnecting"><br><em>Dropped connection: the teller reconnects.</em></td>
    <td width="50%" valign="top"><img src="bank-tcp/docs/screenshots/teller-reconnected.png" width="420" alt="Teller window after reconnecting"><br><em>The same request is resent and answered.</em></td>
  </tr>
</table>

### Part 2: head office monitor

<table>
  <tr>
    <td width="50%" valign="top"><img src="bank-tcp/docs/screenshots/monitor-queries.png" width="420" alt="Monitor window with the results of the three queries"><br><em>The three remote calls.</em></td>
    <td width="50%" valign="top"><img src="bank-tcp/docs/screenshots/monitor-alert.png" width="420" alt="Monitor window with a live alert"><br><em>An alert arrives by callback.</em></td>
  </tr>
  <tr>
    <td width="50%" valign="top"><img src="bank-tcp/docs/screenshots/server-alert.png" width="420" alt="Server window with the ALERT line"><br><em>The ALERT line on the server.</em></td>
    <td width="50%" valign="top"><img src="bank-tcp/docs/screenshots/monitor-console.png" width="420" alt="Console monitor output"><br><em>Console monitor output.</em></td>
  </tr>
  <tr>
    <td width="50%" valign="top"><img src="bank-tcp/docs/screenshots/monitor-service-wsdl.png" width="420" alt="WSDL of the monitor web service"><br><em>Bonus: the WSDL of the monitor web service (run on port 8099).</em></td>
    <td width="50%" valign="top"><img src="bank-tcp/docs/screenshots/monitor-service-answers.png" width="420" alt="SOAP answers of the monitor web service"><br><em>Bonus: its answers to the three calls, shown as text (run on port 8099).</em></td>
  </tr>
</table>

### Web page and web service

<table>
  <tr>
    <td width="50%" valign="top"><img src="bank-web-client/docs/screenshots/web-accounts.png" width="420" alt="Web page with accounts and forms"><br><em>The web page: balances and five forms.</em></td>
    <td width="50%" valign="top"><img src="bank-web-service/docs/screenshots/service-page.png" width="420" alt="Page of the deployed web service"><br><em>The page of the deployed web service.</em></td>
  </tr>
</table>

More screenshots are in the READMEs of the [bank-tcp](bank-tcp/README.md#screenshots)
and [bank-web-client](bank-web-client/README.md#screenshots) projects.

## Features

**Part 1: TCP server and tellers**

- One server thread for each connected teller, one reply for each request
- Balance, deposit and withdraw; a balance never goes negative
- Atomic transfer: both accounts are locked, always in the same order
- History of the latest money changes of each account
- Duplicate-safe: replies are stored by request id, so a repeated request changes nothing
- Tellers reconnect and resend after a dropped connection
- One log line per request, on screen and in `transactions.log`
- Swing windows for the server and the tellers, plus console versions

**Part 2: head office monitor (RMI)**

- Remote `Monitor` object: balance, recent log lines and richest accounts
- Live alerts by RMI callback after more than 3 large withdrawals within an hour
- Monitor window and console monitor; no polling, and they can be restarted any time
- Optional (bonus) SOAP web service of the monitor, built with the JDK only

**Web service extension (GlassFish)**

- SOAP (JAX-WS) web service that forwards operations to the TCP server, with retry
- JSP web page that calls the web service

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

## Head office monitor design

The server program creates the RMI registry on port 1099 and binds a
`MonitorImpl` object as `bank`. It works on the same `Bank` object as the teller
threads, so no data is copied.

**Alert flow**

1. The monitor looks up `bank`, creates an `AlertListener` object and passes it
   to `registerAlert`.
2. A teller's large withdrawal is executed and counted while the account lock is
   held.
3. After the account lock and the reply lock are released, the server writes the
   ALERT line and calls `alert()` on a copy of the listener list, one short
   thread per listener. The teller's reply does not wait for any monitor.
4. A listener whose call fails is removed. A monitor that was killed is dropped
   this way at the next alert.

`getRecentTransactions` reads a shared list that receives every log line.

### Settings

These are defaults, set in `bank-tcp/src/bank/common/Settings.java`. The port and
the threshold can also be given as program arguments, see the
[bank-tcp README](bank-tcp/README.md#settings).

| Setting | Default |
|---|---|
| RMI registry port | 1099 |
| Large withdrawal (threshold) | 500 or more |
| Alert | more than 3 within 1 hour |
| Monitor web service port | 8080 |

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

### Run the desktop programs (Parts 1 and 2)

1. **Server program:** open `bank-tcp`, *Run Project* (F6), press **Start**. Its
   log says the monitor is bound as `bank`.
2. **Monitor:** right-click `src/bank/monitor/ui/MonitorFrame.java` > *Run File*,
   press **Connect**. The console version is `src/bank/monitor/monitorClient.java`.
3. **Tellers:** right-click `src/bank/client/ui/TellerFrame.java` > *Run File*,
   press **Connect**. Run it again for more tellers.

### Run the web part (GlassFish)

1. Keep the server program running.
2. **GlassFish:** *Services* tab > *Servers* > the GlassFish 4.1.2 server > *Start*.
3. **Web service:** open `bank-web-service`, right-click > *Deploy*.
   Check <http://localhost:8080/bank-web-service/bankService?wsdl>.
4. **Web client:** open `bank-web-client`, right-click > *Run*.
   Page: <http://localhost:8080/bank-web-client/>

GlassFish needs port 8080. If another program uses it, for example a Docker
container, stop that program first.

### Run the bonus monitor web service

With the server program running, right-click `bank-tcp/build.xml` > *Run Target* > *Other Targets* >
`web-service`, then open
<http://localhost:8080/bankMonitor?wsdl>.

It listens on port 8080 itself, without GlassFish. GlassFish uses the same port,
so the two cannot run at the same time: stop GlassFish first, or give the service
another port as described in the
[bank-tcp README](bank-tcp/README.md#optional-web-service).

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

In `bank-tcp`, right-click a test class > *Run File*. `ServerCoreTest` uses ports
8765 to 8772, `MonitorTest` ports 8773 to 8778 and 8790.

| Test class | Checks | What it covers |
|---|---|---|
| `test/bank/ServerCoreTest.java` | 100 | Simultaneous withdrawals and transfers in both directions, one reply and one log line per request, bad input, history, the example of the project sheet, repeated ids (also at the same moment), dropped connections, several tellers |
| `test/bank/MonitorTest.java` | 43 | The three queries over a real RMI registry, the alert rule and its one-hour window, callbacks without the account lock, failing listeners, a restarted monitor, 50 large withdrawals at once |
| `test/bank/WindowSizeTest.java` | 6 | The teller, server and monitor windows go back to their smallest size and can still be made larger |

The [test tables](bank-tcp/README.md#tests) list each check. The web page is
checked by hand: see the
[web client README](bank-web-client/README.md#trying-it).

**Verification:** the projects were built and run in NetBeans 25 with GlassFish
4.1.2; the web projects run on JDK 1.8, and the three test classes pass on JDK 1.8.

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

The full lab file list is in the
[TCP](bank-tcp/README.md#techniques-used-and-where-they-come-from) and
[web](bank-web-service/README.md#techniques-used-and-where-they-come-from) READMEs.

### NOT FROM LABS

| Item | Why it is used |
|---|---|
| `String.split` | Break messages and replies into words |
| `Long.parseLong`, the `long` type, `long` web parameters | Ids, accounts, amounts, counts, port |
| `System.currentTimeMillis` | New request ids; timing in the tests |
| `boolean`, `else`, `continue`, `null` checks, array literals, `final` constants | Basic Java the lab code happens not to use |
| `System.exit` | Ends the console monitor and the tests, which RMI would keep running |
| `javax.xml.ws.Endpoint` | Serve the bonus web service without GlassFish |
| `java.util.List` | Return type in the method signatures of the project sheet |
| `RemoteException` with our own message | Report an unknown account to the monitor |
| `request.getParameter` | Read the values typed on the web page |
| `FileWriter`, `PrintWriter` (with `checkError`) | Append to `transactions.log` and notice failures |
| `SimpleDateFormat`, `Date` | The time in each log line |
| `Thread.join`, also with a time limit | Tests only |
| Swing / AWT, HTML / CSS | User interfaces |
| Ant settings and targets (`web-service`, `wsimport`) | Build settings, not program code |

## Assumptions

- No settings sheet gave a port or threshold: RMI port **1099** and threshold
  **500** are assumed and should be confirmed with the teaching assistant.
- Only successful `WITHDRAW` requests count as large withdrawals. Transfers,
  refused requests and repeated ids do not.
- "More than 3" means 4 or more; each further large withdrawal in the same hour
  alerts again.
- "Within 1 hour" means the 60 minutes ending with the new withdrawal; a
  withdrawal exactly 60 minutes old still counts.
- `getRecentTransactions` returns request lines, duplicates and errors included,
  oldest first. ALERT lines are not request lines and are not in it.
- `getTopAccounts` orders equal balances by account number. A count of 0 or less
  gives an empty list.
- An unknown account gives a `RemoteException` with `unknown account`.
- **Stop** in the server window stops serving tellers; the monitor keeps working
  until the program is closed.
- Alerts are not stored for monitors that connect later.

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
- The bonus web service was tried on port 8099; its default port 8080 has not
  been verified.

## Course context

University project for Parallel & Distributed Processing (CS418/CSC423), Fall 2026, Future University in Egypt.
