package bank.server;

import java.util.ArrayList;

/**
 * Remembers every requestId and its reply (Task 3.A). Ids are global: they are
 * shared by all tellers.
 */
public class ReplyCache {

    private ArrayList<ReplyEntry> entries = new ArrayList<>();

    /**
     * Returns the entry of this id, creating it the first time. Looking up and
     * adding happen in one synchronized block, so two tellers that send the
     * same id at the same moment always get the same object.
     */
    public ReplyEntry entry(long id) {
        synchronized (entries) {
            for (int i = 0; i < entries.size(); i++) {
                if (entries.get(i).getId() == id) {
                    return entries.get(i);
                }
            }
            ReplyEntry entry = new ReplyEntry(id);
            entries.add(entry);
            return entry;
        }
    }
}
