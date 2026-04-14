import java.io.Serializable;

public class Message implements Serializable {
    private static final long serialVersionUID = 1L;
    public String direction;   // "LEFT" or "RIGHT"
    public String content;
    public int sourceId;
    public int destinationId;
    public boolean hasStartedRing;

    public Message(String direction, String content, int sourceId) {
        this(direction, content, sourceId, -1, false);
    }

    public Message(String direction, String content, int sourceId, int destinationId, boolean hasStartedRing) {
        this.direction = direction;
        this.content = content;
        this.sourceId = sourceId;
        this.destinationId = destinationId;
        this.hasStartedRing = hasStartedRing;
    }
}
