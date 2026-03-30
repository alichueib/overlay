import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class Message implements Serializable {
    public String direction;   // "LEFT" or "RIGHT"
    public String content;
    public int sourceId;
    public int destinationId;
    public List<Integer> path;
    public int currentIndex;
    public boolean hasStartedRing;

    public Message(String direction, String content, int sourceId) {
        this(direction, content, sourceId, -1, List.of(), 0, false);
    }

    public Message(String direction, String content, int sourceId, int destinationId,
                   List<Integer> path, int currentIndex, boolean hasStartedRing) {
        this.direction = direction;
        this.content = content;
        this.sourceId = sourceId;
        this.destinationId = destinationId;
        this.path = new ArrayList<>(path);
        this.currentIndex = currentIndex;
        this.hasStartedRing = hasStartedRing;
    }
}
