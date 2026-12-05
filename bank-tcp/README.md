# Bank Branch Requests (TCP)

Project Part 1, CS418 / CSC423 Parallel & Distributed Processing, Fall 2026.

Tellers connect over TCP to a server that keeps the balances of all accounts.

## Authors

| Name | Student ID | Parts |
|---|---|---|
| Noor Riyadh | TODO: ID | Tasks 1.A, 1.B, 2.A, 4.A, protocol, console teller, Swing UI |
| TODO: name | TODO: ID | Tasks 2.B, 2.C, 3.A, 3.B and their tests |

## Status

| Task | What | Status |
|---|---|---|
| 1.A | One thread per connection | Done |
| 1.B | Exactly one reply per request | Done |
| 2.A | BALANCE, DEPOSIT, WITHDRAW; never negative | Done |
| 2.B | TRANSFER | **Stub**: replies `ERR not implemented yet` |
| 2.C | HISTORY | **Stub**: replies `ERR not implemented yet` |
| 3.A | Reply stored by requestId | **Stub**: nothing is stored |
| 3.B | Reconnect and resend | **Stub** |
| 4.A | One line per request on screen and in `transactions.log` | Done (the `DUPLICATE` prefix appears once 3.A is done) |

> Until 3.A is implemented, a repeated requestId is **executed again**: a resent
> DEPOSIT adds the money twice.

## How to run

Needs Java 8 or newer and NetBeans (Ant project).

**In NetBeans**

1. *File > Open Project* and choose the `bank-tcp` folder.
2. Start the server: *Run Project* (F6). It opens the server window. Press **Start**.
3. Start a teller: right-click `src/bank/client/ui/TellerFrame.java` > *Run File*.
   Press **Connect**. Run it again for more tellers.

**Console versions** (right-click > *Run File*): `bank/server/server.java` and
`bank/client/client.java`. Run only one server at a time on port 8000.

**Without NetBeans** (PowerShell, inside `bank-tcp`):

```powershell
javac -d build/classes (Get-ChildItem -Recurse src -Filter *.java).FullName
```

```powershell
java -cp build/classes bank.server.ui.ServerFrame
```

```powershell
java -cp build/classes bank.client.ui.TellerFrame
```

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
For BALANCE, DEPOSIT and WITHDRAW the value is the (new) balance.

| Reason | When |
|---|---|
| `bad request` | The message does not match the formats above |
| `invalid amount` | Amount is not a positive whole number, or is too large |
| `unknown account` | No such account |
| `insufficient funds` | Withdrawal larger than the balance |
| `not implemented yet` | TRANSFER and HISTORY for now |

Optionally, the first message may be `HELLO <name>` (one word). It gets no reply
and sets the teller name used in the log. Without it the server names the
connection `teller-N`, and a reconnect gets a new number.

The requestId is **global**: it is shared by all tellers.

## Log format

```
[10:01:20] teller-1 | 103 | WITHDRAW | 1001 | 900 | ERR insufficient funds
```

Columns: time, teller, id, command, account (`from>to` for a transfer), amount
(count for HISTORY), result. A `-` means the value is missing or unreadable.
`transactions.log` is written in the folder the server is started from.

## Design

| Class | Job |
|---|---|
| `bank.common.RequestParser`, `Request` | Read and check a message |
| `bank.server.server` | Accept loop, list of connected tellers |
| `bank.server.clientHandler` | One thread per teller: read, handle, log, reply |
| `bank.server.Bank`, `Account` | Accounts and operations |
| `bank.server.ReplyCache` | Replies by requestId (stub) |
| `bank.server.TransactionLogger` | Screen and file log |
| `bank.client.TellerConnection` | Teller side of the connection |
| `bank.client.client` | Console teller |
| `bank.*.ui`, `bank.ui.Theme` | Swing windows, kept apart from network code |

- **Never negative:** `withdraw` is `synchronized`, so checking the balance and
  changing it cannot be interrupted by another thread on the same account.
- **One reply:** each handler thread reads one message, sends one reply, then
  reads the next.
- **Log:** `log` is `synchronized`, so lines are never mixed. When several tellers
  use one account at the same moment, the lines may be written in a slightly
  different order from the one in which the balance changed.
- **UI:** network calls run in separate threads; screen updates go through
  `SwingUtilities.invokeLater`.

## For the teammate

Search for `TODO (TEAMMATE`. The comments explain each step.

| Task | Where |
|---|---|
| 2.B TRANSFER | `Bank.transfer` |
| 2.C HISTORY | `Bank.history`, `Account` |
| 3.A Reply cache | `ReplyCache` (the handler already calls it) |
| 3.B Reconnect | `TellerConnection.reconnectAndResend` (both tellers already call it) |

Also to do:

- Add tests for these four tasks, and update the two `not implemented yet` checks
  in `ServerCoreTest`.
- Both teller windows start at request id 101. Once ids are stored, give each
  teller window its own range (type a different starting id), otherwise the
  second teller receives the first teller's stored reply.

## Tests

Right-click `test/bank/ServerCoreTest.java` > *Run File* (Shift+F6). Port 8765
must be free. It checks:

- 50 simultaneous withdrawals of 100 from 1000: exactly 10 succeed, balance 0
- one reply and one log line for each request
- bad input gives `ERR` and the connection stays open
- `HELLO` is optional

It ends with `ALL TESTS PASSED`.

## Screenshots

TODO: add `docs/screenshots/server.png`

TODO: add `docs/screenshots/teller.png`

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
| `synchronized (list) { }` block | `lab3/server.java` |
| `synchronized` methods | `RMI6/TopicManagerImpl.java` |
| Remove a client in `finally` | `lab3/server.java` |
| `ArrayList` `add`, `remove` | `lab3/server.java`, `RMI6/TopicManagerImpl.java` |
| `ArrayList` `get`, `size`, indexed `for` loop | `RMI6/TopicManagerImpl.java` |
| `String.equals` | `RMI6/TopicManagerImpl.java` |
| Array `.length` | `Udp/client.java` |
| `interface`, `implements`, `@Override` | `RMI6/Subscriber.java`, `SubscriberImpl.java` |
| `private` fields, constructors using `this.` | `app22/server.java`, `RMI6` |
| `static` methods | `lab3/server.java` (`Broadcast`) |
| `Scanner.nextLine` | `app22/client.java`, `lab3/client.java` |
| `System.out.println` | all labs |
| `Logger.getLogger(...).log(Level.SEVERE, ...)`, `getName` | `lab1`, `app22`, `Udp` |
| `try` / `catch` (`IOException`, `Exception`), `getMessage` | `lab1`, `lab3` |
| `throws` | `rmi2/BookInter.java`, `RMI6` |
| `while`, `break` | `lab1` |

### NOT FROM LABS

| Item | Why it is used |
|---|---|
| `String.split` | Break a message into words (`RequestParser`, server window, teller window, test) |
| `Long.parseLong` and the `long` type | Ids, accounts, amounts, counts, port |
| `boolean` type, `else`, `continue` | Basic Java keywords that the lab code happens not to use |
| `Thread.join` | Test only: wait for the 50 withdrawal threads |

### Allowed exceptions

| Item | Use |
|---|---|
| `FileWriter`, `PrintWriter` | Append to `transactions.log` |
| `SimpleDateFormat`, `Date` | The `[HH:mm:ss]` prefix |
| Swing / AWT | `bank.server.ui`, `bank.client.ui`, `bank.ui` |
