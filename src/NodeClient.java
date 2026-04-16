import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class NodeClient {
    private static final long RING_SHUFFLE_SEED = 42L;

    public static void main(String[] args) {
        try {
            if (args.length < 3) {
                System.out.println("nodeclient <port> <direction> <host0> <host1> <host2> ...");
                return;
            }

            int port = Integer.parseInt(args[0]);
            String direction = args[1].toUpperCase();
            int nodeCount = args.length - 2;
            List<String> nodeHosts = new ArrayList<>();

            if (nodeCount < 2) {
                System.out.println("node count must be at least 2");
                return;
            }

            if (!direction.equals("LEFT") && !direction.equals("RIGHT")) {
                System.out.println("direction must be left or right");
                return;
            }

            List<NodeItf> nodes = new ArrayList<>();

            for (int i = 0; i < nodeCount; i++) {
                String host = args[i + 2];
                if (host == null || host.isBlank()) {
                    System.out.println("missing host");
                    return;
                }
                nodeHosts.add(host);
                Registry registry = LocateRegistry.getRegistry(host, port);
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
                current.setNodeHosts(nodeHosts);
                current.setPhysicalNeighbors(graph.getNeighbors(i));
            }

            List<NodeItf> shuffledNodes = new ArrayList<>(nodes);
            Collections.shuffle(shuffledNodes, new Random(RING_SHUFFLE_SEED));

            for (int i = 0; i < nodeCount; i++) {
                NodeItf current = shuffledNodes.get(i);
                NodeItf left = shuffledNodes.get((i - 1 + nodeCount) % nodeCount);
                NodeItf right = shuffledNodes.get((i + 1) % nodeCount);
                current.updateLeft(left);
                current.updateRight(right);
            }

            System.out.println("virtual ring seed " + RING_SHUFFLE_SEED);
            printVirtualRing(nodes);

            Message testMessage = new Message(direction, "test", 0, -1, false);

            nodes.get(0).receive(testMessage);
        } catch (Exception e) {
            System.out.println("client error " + e.getMessage());
        }
    }

    private static void printVirtualRing(List<NodeItf> nodes) throws Exception {
        for (NodeItf node : nodes) {
            System.out.println("node " + node.getId()
                    + " | LEFT = " + node.getLeft().getId()
                    + " | RIGHT = " + node.getRight().getId());
        }
    }
}
