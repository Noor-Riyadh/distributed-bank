package bank.common;

/**
 * Request ids are global, so each teller program starts from its own number.
 */
public class RequestIds {

    /**
     * Based on the current time, with room for 1000 requests before the range
     * of a program started one millisecond later.
     */
    public static long firstId() {
        return System.currentTimeMillis() * 1000;
    }
}
