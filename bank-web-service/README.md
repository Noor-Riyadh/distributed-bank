# Bank Web Service

![Java 8](https://img.shields.io/badge/Java-8-orange)
![NetBeans Ant](https://img.shields.io/badge/NetBeans-Ant-blue)
![GlassFish 4.1.2](https://img.shields.io/badge/GlassFish-4.1.2-teal)

SOAP (JAX-WS) web service of the bank project. It keeps no balances: it sends each
operation to the `bank-tcp` server as a teller (`HELLO web`, then one `REQ`
message) and returns the one reply unchanged. Part of
[Distributed Bank](../README.md).

```
browser  ->  bank-web-client (index.jsp)  --SOAP-->  bank-web-service  --TCP :8000-->  bank-tcp server
```

## Features

- Five operations: balance, deposit, withdraw, transfer and history
- The reply of the TCP server is returned unchanged
- Retries with the same request id when the TCP server cannot be reached
- Keeps no balances of its own

## Requirements

- NetBeans
- GlassFish 4.1.2, registered in NetBeans, running on **JDK 1.8** (newer JDKs do not work with it)
- A NetBeans Java platform named **JDK_1.8** (*Tools > Java Platforms*)
- Ports 8000 and 8080 free

## How to run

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

## Retry

If the TCP server cannot be reached, or the connection drops before the reply,
the service tries three more times, half a second apart, with the same request
unchanged. Because the server stores replies by requestId, a request that was
already run is not run again. After the last try the reply is
`ERR server unavailable`.

## Limitations

- Everything runs on one computer (`localhost`).
- One TCP connection per try; the server log shows the teller name `web`.
- The page takes request ids from `webPackage.RequestIds`, which never gives the
  same number twice.
- The accounts table uses `BALANCE` requests for 1001, 1002 and 1003, so each page
  load adds three lines to the server log.
- Reloading the page after a form sends the same request id again: the server
  logs `DUPLICATE` and nothing is executed twice.
- Going back to an old page and submitting its form again also reuses its id: the
  earlier reply is shown and nothing is executed. Use *Refresh balances* for a new
  page.
- With the TCP server off, a page takes about 11 seconds because of the retries.
- No timeout is set on the socket: if the TCP server accepts but never answers,
  the web request waits.
- No login or security; this is a course exercise.

## Screenshots

The page of the deployed service.

![The page of the deployed service.](docs/screenshots/service-page.png)

## Techniques used and where they come from

Non-UI code only. File paths are in the course lab folder (not part of this
repository).

| Technique | Lab file |
|---|---|
| `@WebService`, `@WebMethod`, `@WebParam` | `serverWeb/.../serverPackage/calService.java` |
| Web service reference, generated stubs, `Service`, `get...Port()` | `clientWeb` |
| JSP scriptlet, `<%@page %>`, `out.println`, `try` / `catch (Exception)` | `clientWeb/.../index.jsp` |
| `Socket`, `getInputStream`, `getOutputStream`, `close` | `lab1/client.java`, `lab3` |
| `DataInputStream`, `DataOutputStream`, `flush` | `lab1`, `lab3` |
| `writeUTF`, `readUTF` | `app22`, `lab3` |
| `finally`, `throws` | `lab3/server.java`, `RMI6` |
| `Logger.getLogger(...).log(Level.SEVERE, ...)` | `lab1`, `app22`, `Udp` |
| Private helper method | `RMI6` |
| `Thread.sleep`, `InterruptedException`, `Thread.currentThread().interrupt()` | `lab3/server.java` |
| `static` fields and methods, `synchronized` methods | `lab3/server.java`, `RMI6/TopicManagerImpl.java` |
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
| Ant target in `bank-web-client/build.xml` (`exec` of `wsimport`) | Build setting, not program code |
| HTML / CSS | User interface |
