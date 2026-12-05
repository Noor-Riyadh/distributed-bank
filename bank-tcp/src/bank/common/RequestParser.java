package bank.common;

/**
 * Turns a message into a Request.
 *
 *   REQ id BALANCE account
 *   REQ id DEPOSIT account amount
 *   REQ id WITHDRAW account amount
 *   REQ id TRANSFER from to amount
 *   REQ id HISTORY account count
 *
 * Words are separated by exactly one space.
 */
public class RequestParser {

    public static Request parse(String line) {
        Request r = new Request();
        String[] words = line.split(" ");

        if (words.length < 3 || !words[0].equals("REQ")) {
            r.error = "bad request";
            return r;
        }

        try {
            r.id = Long.parseLong(words[1]);
            r.idText = "" + r.id;
            r.hasId = true;
        } catch (Exception ex) {
            r.error = "bad request";
            return r;
        }

        String command = words[2];
        int expected;
        if (command.equals("BALANCE")) {
            expected = 4;
        } else if (command.equals("DEPOSIT") || command.equals("WITHDRAW")
                || command.equals("HISTORY")) {
            expected = 5;
        } else if (command.equals("TRANSFER")) {
            expected = 6;
        } else {
            r.error = "bad request";
            return r;
        }
        r.command = command;

        if (words.length != expected) {
            r.error = "bad request";
            return r;
        }

        try {
            r.account = Long.parseLong(words[3]);
            r.target = "" + r.account;
            if (command.equals("TRANSFER")) {
                r.toAccount = Long.parseLong(words[4]);
                r.target = r.account + ">" + r.toAccount;
            }
        } catch (Exception ex) {
            r.error = "bad request";
            return r;
        }

        if (command.equals("HISTORY")) {
            try {
                r.count = Long.parseLong(words[4]);
                r.amountText = "" + r.count;
            } catch (Exception ex) {
                r.error = "bad request";
                return r;
            }
            if (r.count <= 0) {
                r.error = "bad request";
            }
        } else if (!command.equals("BALANCE")) {
            try {
                r.amount = Long.parseLong(words[expected - 1]);
                r.amountText = "" + r.amount;
            } catch (Exception ex) {
                r.error = "invalid amount";
                return r;
            }
            if (r.amount <= 0) {
                r.error = "invalid amount";
            }
        }
        return r;
    }

    /**
     * Returns the teller name if the message is "HELLO name", otherwise null.
     * See isValidName for the allowed names.
     */
    public static String helloName(String line) {
        String[] words = line.split(" ");
        if (words.length != 2 || !words[0].equals("HELLO")) {
            return null;
        }
        if (!isValidName(words[1])) {
            return null;
        }
        return words[1];
    }

    /** One word without "|", which separates the columns of the log. */
    public static boolean isValidName(String name) {
        // split takes a pattern, in which a plain | has to be written as \\|
        return !name.equals("") && isUnchanged(name, " ") && isUnchanged(name, "\\|")
                && isUnchanged(name, "\n") && isUnchanged(name, "\r");
    }

    private static boolean isUnchanged(String text, String separator) {
        String[] parts = text.split(separator);
        return parts.length == 1 && parts[0].equals(text);
    }
}
