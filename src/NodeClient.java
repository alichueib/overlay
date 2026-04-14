import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.ArrayList;
import java.util.List;

public class NodeClient {
    public static void main(String[] args) {
        try {
            if (args.length != 4) {
                System.out.println("nodeclient <host> <port> <nodecount> <direction>");
                return;
            }

            String host = args[0];
            int port = Integer.parseInt(args[1]);
            int nodeCount = Integer.parseInt(args[2]);
            String direction = args[3].toUpperCase();

            if (nodeCount < 2) {
                System.out.println("node count must be at least 2");
                return;
            }

            if (!direction.equals("LEFT") && !direction.equals("RIGHT")) {
                System.out.println("direction must be left or right");
                return;
            }

            Registry registry = LocateRegistry.getRegistry(host, port);
            List<NodeItf> nodes = new ArrayList<>();

            for (int i = 0; i < nodeCount; i++) {
                Object remote = registry.lookup("Node" + i);
                if (!(remote instanceof NodeItf)) {
                    System.out.println("invalid remote node " + i);
                    return;
                }
                nodes.add((NodeItf) remote);
            }

            Graph graph = new Graph();

            for (int i = 0; i < nodeCount; i++) {
                NodeItf current = nodes.get(i);
                NodeItf left = nodes.get((i - 1 + nodeCount) % nodeCount);
                NodeItf right = nodes.get((i + 1) % nodeCount);
                current.myLeft(left);
                current.myRight(right);
                current.setPhysicalNeighbors(graph.getNeighbors(i));
            }

            Message testMessage = new Message(direction, "test", 0, -1, false);

            nodes.get(0).receive(testMessage);
        } catch (Exception e) {
            System.out.println("client error " + e.getMessage());
        }
    }
}
