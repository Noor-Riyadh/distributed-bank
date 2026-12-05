package bank.server;

/**
 * What is known about one requestId. The object itself is the lock for that id:
 * the thread that runs the request holds it until the reply is stored, so a
 * duplicate waits here and then reads the reply.
 */
public class ReplyEntry {

    // null until the request has been run; use only inside synchronized (entry)
    String reply = null;

    private long id;

    ReplyEntry(long id) {
        this.id = id;
    }

    long getId() {
        return id;
    }
}
