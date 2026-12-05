<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%
    // The submitted form (if any) runs first, so the accounts table below
    // already shows the new balances.
    String operation = request.getParameter("operation");
    String reply = null;
    String warning = null;

    if (operation != null) {
        long id = 0;
        long account = 0;
        long toAccount = 0;
        long number = 0;
        boolean valid = true;
        try {
            id = Long.parseLong(request.getParameter("id"));
            account = Long.parseLong(request.getParameter("account"));
            if (operation.equals("deposit")) {
                number = Long.parseLong(request.getParameter("amount"));
            }
            if (operation.equals("withdraw")) {
                number = Long.parseLong(request.getParameter("amount"));
            }
            if (operation.equals("transfer")) {
                toAccount = Long.parseLong(request.getParameter("toAccount"));
                number = Long.parseLong(request.getParameter("amount"));
            }
            if (operation.equals("history")) {
                number = Long.parseLong(request.getParameter("count"));
            }
        } catch (Exception ex) {
            valid = false;
            warning = "Please enter whole numbers in every field.";
        }

        if (valid) {
            try {
                serverpackage.BankService_Service service = new serverpackage.BankService_Service();
                serverpackage.BankService port = service.getBankServicePort();
                if (operation.equals("balance")) {
                    reply = port.balance(id, account);
                }
                if (operation.equals("deposit")) {
                    reply = port.deposit(id, account, number);
                }
                if (operation.equals("withdraw")) {
                    reply = port.withdraw(id, account, number);
                }
                if (operation.equals("transfer")) {
                    reply = port.transfer(id, account, toAccount, number);
                }
                if (operation.equals("history")) {
                    reply = port.history(id, account, number);
                }
            } catch (Exception ex) {
                warning = "The web service is unavailable. Check that GlassFish is running and bank-web-service is deployed.";
            }
        }
    }

    // New request ids for this page. Reloading a submitted form sends the same
    // id again, and the server returns the stored reply instead of running it.
    long base = webPackage.RequestIds.next();
%>
<!DOCTYPE html>
<html lang="en">
    <head>
        <meta http-equiv="Content-Type" content="text/html; charset=UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1.0">
        <title>Bank Branch</title>
        <link rel="stylesheet" href="style.css">
    </head>
    <body>
        <header>
            <div class="bar">
                <h1>Bank Branch</h1>
                <p>Web teller &middot; every request goes through the bank web service to the TCP server</p>
            </div>
        </header>

        <main>
            <%
                if (warning != null) {
                    out.println("<section class=\"result warn\"><strong>" + warning + "</strong></section>");
                }
                if (reply != null) {
                    String kind = "err";
                    String title = "Request refused";
                    if (reply.split(" ")[0].equals("OK")) {
                        kind = "ok";
                        title = "Request completed";
                    }
                    if (reply.equals("ERR server unavailable")) {
                        kind = "warn";
                        title = "Bank server unavailable";
                    }
                    out.println("<section class=\"result " + kind + "\"><strong>" + title + "</strong>"
                            + "<pre>" + reply + "</pre></section>");
                }
            %>

            <section class="card">
                <h2>Accounts</h2>
                <table>
                    <thead>
                        <tr><th>Account</th><th>Balance</th></tr>
                    </thead>
                    <tbody>
                        <%
                            long[] accounts = {1001, 1002, 1003};
                            try {
                                serverpackage.BankService_Service service = new serverpackage.BankService_Service();
                                serverpackage.BankService port = service.getBankServicePort();
                                String answer = "";
                                // the form above has just found the server off
                                if (reply != null && reply.equals("ERR server unavailable")) {
                                    answer = reply;
                                }
                                for (int i = 0; i < accounts.length; i++) {
                                    // do not wait three times for a server that is off
                                    if (!answer.equals("ERR server unavailable")) {
                                        answer = port.balance(base + 6 + i, accounts[i]);
                                    }
                                    if (answer.split(" ")[0].equals("OK")) {
                                        out.println("<tr><td>" + accounts[i] + "</td><td class=\"money\">"
                                                + answer.split(" ")[1] + "</td></tr>");
                                    } else {
                                        out.println("<tr><td>" + accounts[i] + "</td><td><span class=\"tag\">"
                                                + answer + "</span></td></tr>");
                                    }
                                }
                            } catch (Exception ex) {
                                out.println("<tr><td colspan=\"2\"><span class=\"tag\">Web service unavailable</span></td></tr>");
                            }
                        %>
                    </tbody>
                </table>
                <p class="refresh"><a href="index.jsp">Refresh balances</a></p>
            </section>

            <div class="grid">
                <form class="card" method="post" action="index.jsp">
                    <h2>Balance</h2>
                    <input type="hidden" name="operation" value="balance">
                    <% out.println("<input type=\"hidden\" name=\"id\" value=\"" + (base + 1) + "\">"); %>
                    <label>Account <input type="number" name="account" placeholder="1001" required></label>
                    <button type="submit">Show balance</button>
                </form>

                <form class="card" method="post" action="index.jsp">
                    <h2>Deposit</h2>
                    <input type="hidden" name="operation" value="deposit">
                    <% out.println("<input type=\"hidden\" name=\"id\" value=\"" + (base + 2) + "\">"); %>
                    <label>Account <input type="number" name="account" placeholder="1001" required></label>
                    <label>Amount <input type="number" name="amount" placeholder="100" required></label>
                    <button type="submit">Deposit</button>
                </form>

                <form class="card" method="post" action="index.jsp">
                    <h2>Withdraw</h2>
                    <input type="hidden" name="operation" value="withdraw">
                    <% out.println("<input type=\"hidden\" name=\"id\" value=\"" + (base + 3) + "\">"); %>
                    <label>Account <input type="number" name="account" placeholder="1001" required></label>
                    <label>Amount <input type="number" name="amount" placeholder="100" required></label>
                    <button type="submit">Withdraw</button>
                </form>

                <form class="card" method="post" action="index.jsp">
                    <h2>Transfer</h2>
                    <input type="hidden" name="operation" value="transfer">
                    <% out.println("<input type=\"hidden\" name=\"id\" value=\"" + (base + 4) + "\">"); %>
                    <label>From account <input type="number" name="account" placeholder="1001" required></label>
                    <label>To account <input type="number" name="toAccount" placeholder="1002" required></label>
                    <label>Amount <input type="number" name="amount" placeholder="100" required></label>
                    <button type="submit">Transfer</button>
                </form>

                <form class="card" method="post" action="index.jsp">
                    <h2>History</h2>
                    <input type="hidden" name="operation" value="history">
                    <% out.println("<input type=\"hidden\" name=\"id\" value=\"" + (base + 5) + "\">"); %>
                    <label>Account <input type="number" name="account" placeholder="1001" required></label>
                    <label>Entries <input type="number" name="count" placeholder="5" required></label>
                    <button type="submit">Show history</button>
                </form>
            </div>
        </main>
    </body>
</html>
