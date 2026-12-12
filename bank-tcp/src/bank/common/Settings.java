package bank.common;

/**
 * The settings of the project in one place. The programs also accept some of
 * them as command-line arguments.
 */
public class Settings {

    /** Port of the RMI registry in which the server binds the monitor. */
    public static final long RMI_PORT = 1099;

    /** Name of the monitor object in the registry. */
    public static final String RMI_NAME = "bank";

    /** A withdrawal of this amount or more is a large withdrawal. */
    public static final long LARGE_WITHDRAWAL = 500;

    /** More large withdrawals than this within the window raise an alert. */
    public static final long LARGE_ALLOWED = 3;

    /** The window of an alert: one hour, in milliseconds. */
    public static final long ALERT_WINDOW = 60 * 60 * 1000;

    /** Port of the optional web service. */
    public static final long WEB_PORT = 8080;

    /** The argument number "index" as a positive number, otherwise "normal". */
    public static long argument(String[] args, int index, long normal) {
        if (args.length <= index) {
            return normal;
        }
        try {
            long value = Long.parseLong(args[index]);
            if (value > 0) {
                return value;
            }
        } catch (Exception ex) {
            System.out.println("Not a number: " + args[index]);
        }
        return normal;
    }
}
