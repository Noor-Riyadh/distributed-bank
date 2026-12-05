# Bank Web Service (web part)

Bank project web part, CS418 / CSC423 Parallel & Distributed Processing, Fall 2026.

Two NetBeans web applications that sit in front of the TCP server in `bank-tcp`:

```
browser  ->  bank-web-client (index.jsp)  --SOAP-->  bank-web-service  --TCP :8000-->  bank-tcp server
```

The web service keeps no balances. It sends each operation to the TCP server as a
teller (`HELLO web`, then one `REQ` message) and returns the one reply unchanged.

## Authors

| Name | Student ID | Parts |
|---|---|---|
| Noor Riyadh | TODO: ID | Web service, web client, UI |
| TODO: name | TODO: ID | Web retry (Task 3.B), TCP tasks 2.B, 2.C, 3.A, 3.B |

## Needs

- NetBeans with the three folders `bank-tcp`, `bank-web-service`, `bank-web-client`
- GlassFish 4.1.2, registered in NetBeans, running on **JDK 1.8** (newer JDKs do not work with it)
- A NetBeans Java platform named **JDK_1.8** (*Tools > Java Platforms*)
- Ports 8000 and 8080 free

## How to run (in this order)

1. **TCP server:** open `bank-tcp`, *Run Project* (F6), press **Start**.
2. **GlassFish:** *Services* tab > *Servers* > the GlassFish 4.1.2 server > *Start*.
3. **Service:** open `bank-web-service`, right-click the project > *Deploy*.
   Check <http://localhost:8080/bank-web-service/bankService?wsdl>.
4. **Client:** open `bank-web-client`, right-click the project > *Run*.
   It opens <http://localhost:8080/bank-web-client/>.

The service must be deployed before the client is used. If NetBeans reports a
server problem on first opening, right-click the project > *Resolve Missing
Server Problem* and choose your GlassFish 4.1.2 server.

If the service operations are changed: deploy the service, then in the client
right-click *Web Service References > bankService > Refresh*.

## Operations

| Operation | Parameters (all `long`) | TCP message |
|---|---|---|
| `balance` | id, account | `REQ id BALANCE account` |
| `deposit` | id, account, amount | `REQ id DEPOSIT account amount` |
| `withdraw` | id, account, amount | `REQ id WITHDRAW account amount` |
| `transfer` | id, fromAccount, toAccount, amount | `REQ id TRANSFER from to amount` |
| `history` | id, account, count | `REQ id HISTORY account count` |

Every operation returns a `String`: `OK <value>` or `ERR <reason>`. If the TCP
server cannot be reached it returns `ERR server unavailable`.

The page shows green for `OK`, red for `ERR`, and amber for warnings (not
implemented yet, server or service unavailable, input that is not a whole number).

## Assumptions and limits

- Everything runs on one computer (`localhost`).
- One TCP connection per operation; the server log shows the teller name `web`.
- The page makes a request id from `System.currentTimeMillis()`.
- The accounts table uses three `BALANCE` requests (1001, 1002, 1003), so each
  page load adds three lines to the server log.
- Reloading the page after a form resends the same request id. **Until Task 3.A is
  done, the operation runs again** (a reloaded deposit adds the money twice).
- No timeout is set on the socket: if the TCP server accepts but never answers,
  the web request waits.
- No login or security; this is a course exercise.
- `bank-web-client/build.xml` overrides the stub generation step so that it uses
  `wsimport` from JDK_1.8. The generated step fails when NetBeans runs on JDK 24.

## Left for the teammate

| Item | Where |
|---|---|
| 3.B Web retry / resend | `retry` in `src/java/serverPackage/bankService.java` (`TODO (TEAMMATE`) |
| 2.B, 2.C, 3.A, 3.B | `bank-tcp` (see its README) |

`TRANSFER` and `HISTORY` show `ERR not implemented yet` until the TCP side is
done; the web part needs no change for them.

Do 3.A before the web retry, otherwise a retry can run a request twice.

## Screenshots

TODO: add `docs/screenshots/web.png`

## Techniques used and where they come from

Non-UI code only. File paths are in the course lab folder.

| Technique | Lab file |
|---|---|
| `@WebService`, `@WebMethod`, `@WebParam` | `serverWeb/.../serverPackage/calService.java` |
| Web service reference, generated stubs, `Service`, `get...Port()` | `clientWeb` |
| JSP scriptlet, `<%@page %>`, `out.println`, `try` / `catch (Exception)` | `clientWeb/.../index.jsp` |
| `Socket`, `getInputStream`, `getOutputStream`, `close` | `lab1/client.java`, `lab3` |
| `DataInputStream`, `DataOutputStream`, `flush` | `lab1`, `lab3` |
| `writeUTF`, `readUTF` | `app22`, `lab3` |
| `finally` | `lab3/server.java` |
| `Logger.getLogger(...).log(Level.SEVERE, ...)` | `lab1`, `app22`, `Udp` |
| Private helper method | `RMI6` |
| `String.equals`, indexed `for` loop | `RMI6/TopicManagerImpl.java` |
| Array `.length` | `Udp/client.java` |

### NOT FROM LABS

| Item | Why it is used |
|---|---|
| `request.getParameter` | Read the values the user typed |
| `Long.parseLong`, the `long` type and `long` web parameters | Ids, accounts, amounts, counts |
| `String.split` | Read the status and balance from a reply |
| `System.currentTimeMillis` | New request ids |
| `boolean`, `else`, `null` checks, array literal `{...}` | Basic Java the lab code happens not to use |
| Ant target in `build.xml` (`exec` of `wsimport`) | Build setting, not program code |
| HTML / CSS | User interface |
