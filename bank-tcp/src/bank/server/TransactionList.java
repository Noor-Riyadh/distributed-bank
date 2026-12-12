package bank.server;

import java.util.ArrayList;

/**
 * The shared list of log lines, oldest first (Part 2, Task 3.A). The logger
 * fills it and the monitor reads it.
 */
public class TransactionList {

    private ArrayList<String> lines = new ArrayList<>();

    public synchronized void add(String line) {
        lines.add(line);
    }

    /** A copy of the last "count" lines, oldest first. */
    public synchronized ArrayList<String> last(long count) {
        ArrayList<String> copy = new ArrayList<>();
        long start = lines.size() - count;
        for (int i = 0; i < lines.size(); i++) {
            if (i >= start) {
                copy.add(lines.get(i));
            }
        }
        return copy;
    }
}
