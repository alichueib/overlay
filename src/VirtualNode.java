public class VirtualNode {
    private final int virtualId;
    private int leftVirtualId;
    private int rightVirtualId;

    public VirtualNode(int virtualId) {
        this.virtualId = virtualId;
        this.leftVirtualId = -1;
        this.rightVirtualId = -1;
    }

    public int getVirtualId() {
        return virtualId;
    }

    public void setLeftVirtualId(int id) {
        this.leftVirtualId = id;
    }

    public void setRightVirtualId(int id) {
        this.rightVirtualId = id;
    }

    public int getLeftVirtualId() {
        return leftVirtualId;
    }

    public int getRightVirtualId() {
        return rightVirtualId;
    }

    public int getNextVirtualId(String direction) {
        if ("RIGHT".equals(direction)) {
            return rightVirtualId;
        }
        if ("LEFT".equals(direction)) {
            return leftVirtualId;
        }
        throw new IllegalArgumentException("invalid direction: " + direction);
    }
}
