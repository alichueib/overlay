import java.io.Serializable;

public class Message implements Serializable {
    private static final long serialVersionUID = 1L;
    public String direction;
    public String content;
    public int sourceVirtualId;
    public int currentVirtualId;
    public int physicalDestinationId;
    public boolean hasStartedRing;

    public Message(String direction, String content, int sourceVirtualId, int currentVirtualId,
                   int physicalDestinationId, boolean hasStartedRing) {
        this.direction = direction;
        this.content = content;
        this.sourceVirtualId = sourceVirtualId;
        this.currentVirtualId = currentVirtualId;
        this.physicalDestinationId = physicalDestinationId;
        this.hasStartedRing = hasStartedRing;
    }

    @Override
    public String toString() {
        return "Message{"
                + "currentVirtualId=" + currentVirtualId
                + ", physicalDestinationId=" + physicalDestinationId
                + ", direction='" + direction + '\''
                + "}";
    }
}
