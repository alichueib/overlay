import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

public class NodeClient {
    public static void main(String[] args) {
        try {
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

            System.out.println("\n=== Demo 1: RIGHT routing over the physical graph ===");
            System.out.println("Virtual ring step starts at Node 1 and moves RIGHT toward its virtual neighbor.");
            System.out.println("Expected physical traversal includes intermediate nodes before the message continues in the ring.\n");
            Message rightDemo = new Message("RIGHT", "Demo RIGHT over physical graph", 1);
            n1.receive(rightDemo);

            System.out.println("\n=== Demo 2: LEFT routing over the physical graph ===");
            System.out.println("Virtual ring step starts at Node 2 and moves LEFT toward its virtual neighbor.");
            System.out.println("Expected physical traversal includes intermediate nodes before the message returns to the source.\n");
            Message leftDemo = new Message("LEFT", "Demo LEFT over physical graph", 2);
            n2.receive(leftDemo);
        } catch (Exception e) {
            System.err.println("Client error: " + e);
            e.printStackTrace();
        }
    }
}
