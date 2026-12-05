package webPackage;

/**
 * Request ids for the web page. They must never repeat, otherwise the bank
 * server answers with the reply it stored for the earlier request.
 */
public class RequestIds {

    private static long last = 0;

    /**
     * Returns a new number; the page may use it and the nine that follow.
     * synchronized: two pages loading together get different numbers.
     */
    public static synchronized long next() {
        long base = System.currentTimeMillis() * 10;
        if (base < last + 10) {
            base = last + 10;
        }
        last = base;
        return base;
    }
}
