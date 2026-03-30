import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

public class NodeClient {
    public static void main(String[] args) {
        try {
            if (args.length < 1) {
                System.out.println("Usage: java NodeClient RIGHT | LEFT");
                return;
            }

            Registry registry = LocateRegistry.getRegistry();
            Graph graph = new Graph();
            NodeItf n0 = (NodeItf) registry.lookup("Node0");
            NodeItf n1 = (NodeItf) registry.lookup("Node1");
            NodeItf n2 = (NodeItf) registry.lookup("Node2");
            NodeItf n3 = (NodeItf) registry.lookup("Node3");
            NodeItf n4 = (NodeItf) registry.lookup("Node4");
            n0.myLeft(n4); n0.myRight(n1);
            n1.myLeft(n0); n1.myRight(n2);
            n2.myLeft(n1); n2.myRight(n3);
            n3.myLeft(n2); n3.myRight(n4);
            n4.myLeft(n3); n4.myRight(n0);
            n0.setPhysicalNeighbors(graph.getNeighbors(0));
            n1.setPhysicalNeighbors(graph.getNeighbors(1));
            n2.setPhysicalNeighbors(graph.getNeighbors(2));
            n3.setPhysicalNeighbors(graph.getNeighbors(3));
            n4.setPhysicalNeighbors(graph.getNeighbors(4));

            System.out.println("=== Dynamic Ring Update ===");
            System.out.println("Before update: Node 2 -> RIGHT = Node 3");
            n2.updateRight(n4);
            System.out.println("After update: Node 2 -> RIGHT = Node 4");
            System.out.println("=== Ring State After Update ===");
            printRingState(n0);
            printRingState(n1);
            printRingState(n2);
            printRingState(n3);
            printRingState(n4);

            Message rightDemo = new Message("RIGHT", "Demo RIGHT over physical graph", 1);
            Message leftDemo = new Message("LEFT", "Demo LEFT over physical graph", 2);

            if ("RIGHT".equals(args[0])) {
                System.out.println("=== RIGHT DEMO ===");
                n1.receive(rightDemo);
            } else if ("LEFT".equals(args[0])) {
                System.out.println("=== LEFT DEMO ===");
                n2.receive(leftDemo);
            } else {
                System.out.println("Usage: java NodeClient RIGHT | LEFT");
            }
        } catch (Exception e) {
            System.err.println("Client error: " + e);
            e.printStackTrace();
        }
    }

    private static void printRingState(NodeItf node) throws Exception {
        NodeItf left = node.getLeft();
        NodeItf right = node.getRight();
        String leftLabel = left == null ? "null" : "Node " + left.getId();
        String rightLabel = right == null ? "null" : "Node " + right.getId();

        System.out.println("Node " + node.getId() + " | LEFT = " + leftLabel + " | RIGHT = " + rightLabel);
        if (left == null || right == null) {
            System.out.println("Warning: Node " + node.getId() + " has a null virtual neighbor");
        }
    }
}
