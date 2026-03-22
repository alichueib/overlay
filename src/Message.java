import java.io.Serializable;

public class Message implements Serializable {
    public String direction;   // "LEFT" or "RIGHT"
    public String content;
    public int sourceId;
    public Message(String direction, String content, int sourceId) {
        this.direction = direction;
        this.content = content;
        this.sourceId = sourceId;
    }
}