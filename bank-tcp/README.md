# Bank Server, Tellers and Head Office Monitor

![Java 8](https://img.shields.io/badge/Java-8-orange)
![NetBeans Ant](https://img.shields.io/badge/NetBeans-Ant-blue)

Tellers connect over TCP to a multi-threaded server that keeps the balances of all
accounts. The head office watches the same server through RMI. Part of
[Distributed Bank](../README.md).

## Features

| Task | What |
|---|---|
| 1.A | One thread per connection |
| 1.B | Exactly one reply per request |
| 2.A | BALANCE, DEPOSIT, WITHDRAW; a balance never goes negative |
| 2.B | TRANSFER, all or nothing |
| 2.C | HISTORY of the last changes of an account |
| 3.A | Replies stored by requestId; a repeated id changes nothing |
| 3.B | A teller that loses the connection reconnects and sends the same request again |
| 4.A | One line per request on screen and in `transactions.log` |

Part 2, head office monitor:

| Task | What |
|---|---|
| 1.A | The server binds a `Monitor` object as `bank` in the RMI registry |
| 1.B | The monitor calls the three queries; nothing polls |
| 1.C | The monitor can be closed and restarted while the server runs |
| 2.A | Alert after more than 3 large withdrawals of one account within an hour |
| 2.B | Listeners are called without the account lock; failing ones are removed |
| 2.C | The monitor shows each alert as it arrives |
| 3.A | Every log line is also kept in a shared list for the monitor |
| Bonus | SOAP web service of the monitor, using the JDK only |

## How to run

Needs JDK 1.8 and NetBeans (Ant project).

**In NetBeans**

1. *File > Open Project* and choose the `bank-tcp` folder.
2. Start the server program: *Run Project* (F6). It opens the server window.
   Press **Start**.
3. Start a monitor: right-click `src/bank/monitor/ui/MonitorFrame.java` >
   *Run File*. Press **Connect**.
4. Start a teller: right-click `src/bank/client/ui/TellerFrame.java` > *Run File*.
   Press **Connect**. Run it again for more tellers.

**Console versions** (right-click > *Run File*): `bank/server/server.java` and
`bank/client/client.java`. Run only one server at a time on port 8000.

**Without NetBeans** (PowerShell, inside `bank-tcp`):

```powershell
javac -encoding UTF-8 -d build/classes (Get-ChildItem -Recurse src -Filter *.java | Where-Object FullName -notmatch '\\web\\').FullName
```

```powershell
java -cp build/classes bank.server.ui.ServerFrame
```

```powershell
java -cp build/classes bank.client.ui.TellerFrame
```

```powershell
java -cp build/classes bank.monitor.ui.MonitorFrame
```

For the web page, see [Getting started](../README.md#getting-started) in the repository README.

## Trying each feature

Start the server window and one teller window.

| Feature | Steps | What to see |
|---|---|---|
| Transfer | Operation `TRANSFER`, **Send** | `OK <source balance>`; both rows change in the accounts table |
| History | Operation `HISTORY`, **Send** | The changes of that account, oldest first |
| Duplicate | After any request press **Resend last request** | Same reply, amber `DUPLICATE` line, no balance change |
| Dropped connection | Operation `DEPOSIT`, **Simulate dropped connection** | Teller shows *Reconnecting*, then the reply; server logs the request and then a `DUPLICATE` line; money added once |
| Server away | Press **Stop** on the server, send from the teller, press **Start** within a few seconds | Teller reconnects and gets the reply |
| Giving up | Press **Stop** and leave the server off, then send | After five tries: `ERR could not reconnect` |

In the console teller, `resend` repeats the last request and
`drop REQ <id> ...` sends a request and cuts the connection.

## Head office monitor

Start the server program first. It serves the tellers and binds the monitor
object.

1. Right-click `src/bank/monitor/ui/MonitorFrame.java` > *Run File* and press
   **Connect**.
2. Or run the console monitor `src/bank/monitor/monitorClient.java`:

```
> getTopAccounts(2)
1001 700.0
1002 450.0
> ALERT: account 1001 - 4 large withdrawals within 1 hour
```

Console commands: `getBalance <account>`, `getRecentTransactions <count>`,
`getTopAccounts <n>` (brackets are optional), `unregister`, `register`, `quit`.

The server writes, on screen and in `transactions.log`:

```
[10:20:00] ALERT account 1001: 4 large withdrawals within 1 hour
```

### Optional web service

It offers `getBalance`, `getRecentTransactions` and `getTopAccounts` over SOAP
at <http://localhost:8080/bankMonitor?wsdl>. It is one more RMI client, so the
server does not depend on it.

It needs **JDK 1.8**: JAX-WS (`javax.xml.ws.Endpoint`) is not part of newer
JDKs. For that reason `bank/web` is left out of the normal build.

- **NetBeans:** right-click `build.xml` > *Run Target* > *Other Targets* >
  `web-service` (needs a Java platform named `JDK_1.8`).
- **PowerShell**, inside `bank-tcp`:

```powershell
New-Item -ItemType Directory -Force build/web-service
```

```powershell
& "C:\Program Files\Java\jdk1.8.0\bin\javac" -encoding UTF-8 -d build/web-service (Get-ChildItem -Recurse src -Filter *.java).FullName
```

```powershell
& "C:\Program Files\Java\jdk1.8.0\bin\java" -cp build/web-service bank.web.MonitorWebService
```

GlassFish uses port 8080 too, so stop it first, or give another port as the first
argument (for example `8099`).

## Settings

All in `src/bank/common/Settings.java`. These are defaults and can be changed.

| Setting | Default |
|---|---|
| RMI registry port | 1099 |
| Name in the registry | `bank` |
| Large withdrawal | 500 or more |
| Alert | more than 3 within 1 hour |
| Web service port | 8080 |

Command-line arguments, all optional:

| Program | Arguments |
|---|---|
| `bank.server.ui.ServerFrame`, `bank.server.server` | RMI port, threshold |
| `bank.monitor.ui.MonitorFrame`, `bank.monitor.monitorClient` | host, RMI port |
| `bank.web.MonitorWebService` | web port, RMI host, RMI port |

In NetBeans: *Project Properties* > *Run* > *Arguments*.

## RMI design

| Part | Job |
|---|---|
| `bank.rmi.Monitor`, `AlertListener` | The two remote interfaces |
| `bank.rmi.MonitorImpl` | The object bound as `bank`, on the same `Bank` as the tellers |
| `bank.rmi.MonitorStarter` | `createRegistry` and `rebind` |
| `bank.server.AlertCenter` | Registered listeners, calls them |
| `bank.server.TransactionList` | The log lines for `getRecentTransactions` |
| `bank.monitor` | Console monitor, callback object, connection |
| `bank.monitor.ui` | Monitor window |

**Callback flow**

1. The monitor looks up `bank`, creates an `AlertListenerImpl` and passes it to
   `registerAlert`.
2. A teller's large withdrawal is executed and counted while the account lock is
   held.
3. After the account lock and the reply lock are released, the server writes the
   ALERT line and calls `alert()` on a copy of the listener list, one short
   thread per listener. The teller's reply does not wait for any monitor.
4. A listener whose call throws is removed. A monitor that was killed is dropped
   this way at the next alert.

`getTopAccounts` reads all balances while holding all account locks, taken in the
same order as a transfer, so money in the middle of a transfer is not counted
twice.

## Assumptions

- No settings sheet gave a port or threshold: RMI port 1099 and threshold 500 are
  assumed and should be confirmed with the teaching assistant.
- Only successful `WITHDRAW` requests count. Transfers, refused requests and
  repeated ids do not.
- "More than 3" means 4 or more; each further large withdrawal in the same hour
  alerts again.
- "Within 1 hour" means the 60 minutes ending with the new withdrawal; exactly 60
  minutes old still counts.
- `getRecentTransactions` returns request lines, duplicates and errors included,
  oldest first. ALERT lines are not request lines and are not in it.
- `getTopAccounts` orders equal balances by account number. A count of 0 or less
  gives an empty list.
- An unknown account gives a `RemoteException` with `unknown account`.
- **Stop** in the server window stops serving tellers; the monitor keeps working
  until the program is closed.
- Alerts are not stored for monitors that connect later.

## Accounts

Set in `Bank.java`; they reset when the server program is closed.

| Account | Starting balance |
|---|---|
| 1001 | 1000 |
| 1002 | 500 |
| 1003 | 2000 |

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

Every `REQ` message gets exactly one reply: `OK <value>` or `ERR <reason>`.

| Command | Value after `OK` |
|---|---|
| BALANCE, DEPOSIT, WITHDRAW | The (new) balance |
| TRANSFER | The new balance of the source account |
| HISTORY | The entries, or `no transactions` |

A history entry is `id:type:change:balance`, where the type is `DEPOSIT`,
`WITHDRAW`, `TRANSFER_OUT` or `TRANSFER_IN`:

```
OK 101:DEPOSIT:+500:1500; 102:TRANSFER_OUT:-300:1200
```

Only successful money changes are listed. At most 100 entries are returned, also
when a larger count is asked for.

| Reason | When |
|---|---|
| `bad request` | The message does not match the formats above, or the history count is not positive |
| `invalid amount` | Amount is not a positive whole number, or is too large |
| `unknown account` | No such account |
| `same account` | Transfer from an account to itself |
| `insufficient funds` | Withdrawal or transfer larger than the balance |

Optionally, the first message may be `HELLO <name>` (one word without `|`). It
gets no reply and sets the teller name used in the log. Without it the server
names the connection `teller-N`, and a reconnect gets a new number. The teller
window therefore starts with a name filled in.

**Request ids** are global: shared by all tellers. A repeated id returns the
stored reply, even if the command is different, and nothing is executed. Each
teller window starts counting from its own number, taken from the clock.

`ERR could not reconnect` is produced by the teller itself, not by the server.

## Log format

```
[10:01:15] teller-1 | 102 | TRANSFER | 1001>1002 | 300 | OK 700
[10:01:17] teller-1 | 102 | TRANSFER | 1001>1002 | 300 | DUPLICATE, OK 700
[10:01:20] teller-1 | 103 | WITHDRAW | 1001 | 900 | ERR insufficient funds
```

Columns: time, teller, id, command, account (`from>to` for a transfer), amount
(count for HISTORY), result. A `-` means the value is missing or unreadable.
`transactions.log` is written in the folder the server is started from. If a line
cannot be written there, the server says so on screen.

## Design

| Class | Job |
|---|---|
| `bank.common.RequestParser`, `Request` | Read and check a message |
| `bank.common.RequestIds` | First request id of a teller |
| `bank.server.server` | Accept loop, list of connected tellers |
| `bank.server.clientHandler` | One thread per teller: read, handle, log, reply |
| `bank.server.Bank`, `Account` | Accounts, operations, history |
| `bank.server.ReplyCache`, `ReplyEntry` | Replies by requestId |
| `bank.server.TransactionLogger` | Screen and file log |
| `bank.client.TellerConnection`, `ConnectionState` | Teller side of the connection, reconnect |
| `bank.client.client` | Console teller |
| `bank.*.ui`, `bank.ui.Theme` | Swing windows, kept apart from network code |

### Concurrency

- **Thread per connection:** each `clientHandler` reads one message, sends one
  reply, then reads the next.
- **Per-account locking:** the balance and history of an account are touched only
  while its lock is held, so a check and the change that follows cannot be
  interrupted, and history and balance always agree.
- **Transfer:** takes both account locks, always the lower account number first,
  so transfers in opposite directions cannot deadlock. Everything is checked
  before either balance changes.
- **Reply cache:** a synchronized lookup gives each id one `ReplyEntry`. The
  handler holds that entry's lock while it runs the request and stores the reply.
  A duplicate arriving at the same moment waits on the same lock, then finds the
  reply. Requests with different ids do not wait for each other here.
- **Lock order:** reply entry, then accounts, then (after the accounts are
  released) the logger. No thread takes them the other way round.
- **Reconnect:** up to five tries, one second apart, sending the same line. The
  connection flags are in synchronized methods, so **Disconnect** stops the tries.
- **Log:** `log` is `synchronized`, so lines are never mixed. When several tellers
  use one account at the same moment, the lines may be written in a slightly
  different order from the one in which the balance changed.
- **UI:** network calls run in separate threads; screen updates go through
  `SwingUtilities.invokeLater`.

### Limits

- Balances, history and stored replies are kept in memory. Closing the server
  program loses them, so a request resent after that runs again. Stopping and
  starting the server in the same window keeps them.
- Every stored reply is kept, and looked up one by one.
- A teller notices a lost connection when it next sends something.
- A monitor notices a restarted server program only at its next call, and must
  connect again to receive alerts.
- Alerts of withdrawals made at the same moment may arrive in a different order.
- RMI hands out the computer's network address. If the network changes while the
  programs run, restart them.
- The list of log lines is kept in memory and keeps growing.
- The monitor was tried on one computer only.

## Tests

| Test class | Checks |
|---|---|
| `ServerCoreTest` | 100 |
| `MonitorTest` | 43 |
| `WindowSizeTest` | 6 |

**Verification:** the project was built and run in NetBeans 25 with GlassFish
4.1.2 for the web part (JDK 1.8), and the three test classes pass on JDK 1.8.

### Server tests

Right-click `test/bank/ServerCoreTest.java` > *Run File* (Shift+F6). Ports 8765
to 8772 must be free. It takes about half a minute and ends with
`ALL TESTS PASSED`.

| Test | Checks |
|---|---|
| Withdrawals | 50 threads withdraw 100 from 1000: exactly 10 succeed, balance 0 |
| Replies and input | One reply and one log line per request; bad input gives `ERR` and the connection stays open; names |
| Transfers | Failed transfers change nothing; 10000 transfers in both directions from 20 threads finish in time and keep the total |
| History | Format, order, count limit, errors |
| Project example | The replies and the three log lines of the project sheet |
| Repeated ids | 30 threads send one id at once: executed once; stored `ERR` replies; same id with another command |
| Dropped connection | Closed before the reply, resent: money moved once, name kept; giving up; Disconnect while retrying |
| Several tellers | 8 tellers, 160 requests, each gets its own reply and one log line |

### Monitor tests

Right-click `test/bank/MonitorTest.java` > *Run File*. It uses TCP ports 8773 to
8778 and RMI port 8790.

| Test | Checks |
|---|---|
| Queries | The three calls over RMI, order and format, the project sheet's top accounts, unknown account |
| Alerts | 3 large withdrawals: none; the 4th: one per monitor; small, refused, transferred and repeated ones do not count; unregister |
| One-hour window | Older withdrawals drop out (the clock is moved forward) |
| Callbacks | `alert()` reads and changes the same account without deadlock |
| Failing listeners | The broken one is removed, the others still get alerts; a restarted monitor sees current data |
| Concurrency | 50 large withdrawals at once: 47 alerts, each count once |

### Window size test

Right-click `test/bank/WindowSizeTest.java` > *Run File*. It checks that the
teller, server and monitor windows go back to their smallest size. On a scaled
screen (for example 125%) Windows lets a window be dragged smaller than Java's
minimum, so the windows restore it when the dragging stops.

## Screenshots

### Part 1: server window

Running, with the accounts table and the live log.

![Running, with the accounts table and the live log.](docs/screenshots/server-running.png)

A refused request is shown in red.

![A refused request is shown in red.](docs/screenshots/server-error.png)

A repeated request id: amber DUPLICATE line, balances unchanged.

![A repeated request id: amber DUPLICATE line, balances unchanged.](docs/screenshots/server-duplicate.png)

### Part 1: teller window

Connected, with a BALANCE reply.

![Connected, with a BALANCE reply.](docs/screenshots/teller-balance.png)

A deposit and a withdrawal.

![A deposit and a withdrawal.](docs/screenshots/teller-deposit-withdraw.png)

A withdrawal larger than the balance.

![A withdrawal larger than the balance.](docs/screenshots/teller-insufficient-funds.png)

A transfer; the reply is the source balance.

![A transfer; the reply is the source balance.](docs/screenshots/teller-transfer-ok.png)

The history of account 1001.

![The history of account 1001.](docs/screenshots/teller-history.png)

Resending the last request returns the same reply.

![Resending the last request returns the same reply.](docs/screenshots/teller-resend.png)

After a dropped connection the teller reconnects.

![After a dropped connection the teller reconnects.](docs/screenshots/teller-reconnecting.png)

The same request is sent again and the reply arrives.

![The same request is sent again and the reply arrives.](docs/screenshots/teller-reconnected.png)

### Part 2: head office monitor

The three queries over RMI.

![The three queries over RMI.](docs/screenshots/monitor-queries.png)

An alert arrives by callback.

![An alert arrives by callback.](docs/screenshots/monitor-alert.png)

The ALERT line in the server window.

![The ALERT line in the server window.](docs/screenshots/server-alert.png)

Console monitor output, with the example of the project sheet.

![Console monitor output.](docs/screenshots/monitor-console.png)

The WSDL of the optional web service (run on port 8099).

![The WSDL of the optional web service.](docs/screenshots/monitor-service-wsdl.png)

Its answers to the three calls, shown as text (run on port 8099).

![SOAP answers of the optional web service.](docs/screenshots/monitor-service-answers.png)

## Techniques used and where they come from

Applies to the non-UI code. File paths are in the course lab folder (not part of
this repository).

| Technique | Lab file |
|---|---|
| `ServerSocket`, `accept` in a `while (true)` loop | `app22/server.java`, `lab3/server.java` |
| `Socket`, `getInputStream`, `getOutputStream`, `close` | `lab1/client.java`, `lab3` |
| Port 8000 on `localhost` | `lab1`, `app22`, `lab3` |
| `DataInputStream`, `DataOutputStream`, `flush` | `lab1`, `lab3` |
| `writeUTF`, `readUTF` | `app22`, `lab3` |
| Class that `extends Thread`, `run`, `start` | `app22/server.java`, `lab3/server.java` |
| `synchronized (object) { }` blocks | `lab3/server.java` |
| `synchronized` methods | `RMI6/TopicManagerImpl.java` |
| `Thread.sleep`, `InterruptedException`, `Thread.currentThread().interrupt()` | `lab3/server.java` |
| `finally` | `lab3/server.java` |
| `ArrayList` `add`, `remove` | `lab3/server.java`, `RMI6/TopicManagerImpl.java` |
| `ArrayList` `get`, `size`, indexed `for` loop | `RMI6/TopicManagerImpl.java` |
| `String.equals` | `RMI6/TopicManagerImpl.java` |
| Array `.length` | `Udp/client.java` |
| `interface`, `implements`, `@Override` | `RMI6/Subscriber.java`, `SubscriberImpl.java` |
| `private` fields, constructors using `this.` | `app22/server.java`, `RMI6` |
| `static` fields and methods | `lab3/server.java` |
| `Scanner.nextLine` | `app22/client.java`, `lab3/client.java` |
| `System.out.println` | all labs |
| `Logger.getLogger(...).log(Level.SEVERE, ...)`, `getName` | `lab1`, `app22`, `Udp` |
| `try` / `catch` (`IOException`, `Exception`), `getMessage` | `lab1`, `lab3` |
| `throws` | `rmi2/BookInter.java`, `RMI6` |
| `while`, `break` | `lab1` |
| `Remote` interfaces with `throws RemoteException` | `rmi` (lab 5), `rmi2`, `RMI6` |
| Class that `extends UnicastRemoteObject` | `rmi/calculImp.java`, `rmi2/bookImp.java`, `RMI6` |
| `LocateRegistry.createRegistry`, `rebind` | `rmi/server.java`, `rmi2/server.java` |
| `LocateRegistry.getRegistry`, `lookup` | `rmi/client.java`, `rmi2/client.java` |
| Callback interface and object, subscribe and unsubscribe | `RMI6/Subscriber.java`, `SubscriberImpl.java` |
| Listener list, `equals`, remove from the end, `try` around a callback | `RMI6/TopicManagerImpl.java` |
| `@WebService`, `@WebMethod`, `@WebParam` | `serverWeb` |

### NOT FROM LABS

| Item | Why it is used |
|---|---|
| `String.split` | Break a message into words; check teller names |
| `Long.parseLong` and the `long` type | Ids, accounts, amounts, counts, port |
| `System.currentTimeMillis` | First request id of a teller; timing in the test |
| `boolean` type, `else`, `continue`, `final` constants | Basic Java the lab code happens not to use |
| `System.exit` | Ends the console monitor and the monitor tests, which RMI would keep running |
| `javax.xml.ws.Endpoint` | Serve the optional web service without GlassFish |
| `java.util.List` | Return type in the method signatures of the project sheet |
| `excludes` setting and `web-service` target | Build settings, not program code |
| `Thread.join`, also with a time limit | Test only |

### Allowed exceptions

| Item | Use |
|---|---|
| `FileWriter`, `PrintWriter` (with `checkError`) | Append to `transactions.log` and notice failures |
| `SimpleDateFormat`, `Date` | The `[HH:mm:ss]` prefix |
| Swing / AWT | `bank.server.ui`, `bank.client.ui`, `bank.ui` |
