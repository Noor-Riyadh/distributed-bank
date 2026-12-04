package bank.common;

/**
 * One parsed request line. The fields that could not be read stay "-"
 * so that the log line can always be written.
 */
public class Request {

    // Text used in the log line
    public String idText = "-";
    public String command = "-";
    public String target = "-";
    public String amountText = "-";

    // Values used by the server
    public boolean hasId = false;
    public long id;
    public long account;
    public long toAccount;
    public long amount;
    public long count;

    // null when the request is valid, otherwise the ERR reason
    public String error = null;
}
