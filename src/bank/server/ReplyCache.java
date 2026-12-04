package bank.server;

/**
 * Stores each reply by requestId (Task 3.A).
 *
 * TEAMMATE STUB - not implemented yet. Until it is implemented a repeated
 * requestId is executed AGAIN (a resent DEPOSIT adds the money twice).
 *
 * clientHandler already calls the two methods below and writes
 * "DUPLICATE, " in the log when findOrReserve returns a reply, so only this
 * class has to be completed.
 */
public class ReplyCache {

    /**
     * Returns null if this id is new (the caller must then run the request and
     * call save). Returns the stored reply if this id was seen before.
     */
    public String findOrReserve(long id) {
        // TODO (TEAMMATE, Task 3.A):
        //  Keep two parallel ArrayLists, ids and replies (the same technique as
        //  subscribers / subscriberTopics in TopicManagerImpl, RMI6 lab).
        //  Inside a synchronized block (lab3):
        //    - id not in the list: add it with reply null ("still running")
        //      and return null.
        //    - id in the list with a reply: return that reply.
        //  Checking and adding must be in the SAME synchronized block, otherwise
        //  two duplicates arriving together could both execute.
        //  If the id is there but its reply is still null, leave the
        //  synchronized block, Thread.sleep a little (lab3) and check again.
        //  Do not sleep while holding the lock, or save() can never run.
        //  Ids are global (shared by all tellers).
        return null;
    }

    public void save(long id, String reply) {
        // TODO (TEAMMATE, Task 3.A):
        //  In a synchronized block, put "reply" at the same position as "id".
        //  ERR replies are stored too.
    }
}
