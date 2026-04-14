import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

public class NodeClient {
    public static void main(String[] args) {
        try {
            if (args.length < 4) {
                System.out.println("Usage: NodeClient <registryHost> <port> <id> <direction>");
                return;
            }

            String registryHost = args[0];
            int port = Integer.parseInt(args[1]);
            int id = Integer.parseInt(args[2]);
            String direction = args[3];

            Registry registry = LocateRegistry.getRegistry(registryHost, port);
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
            Message m = new Message(direction, "Hello in the ring", id);
            n1.receive(m);
        } catch (Exception e) {
            System.err.println("Client error: " + e);
            e.printStackTrace();
        }
    }
}
