import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class NodeClient {
    private static final int DEFAULT_VIRTUAL_NODE_COUNT = 10;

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

            List<NodeItf> nodesById = new ArrayList<>();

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
                NodeItf node = (NodeItf) remote;
                nodesById.add(node);
            }

            Graph graph = new Graph();
            for (int i = 0; i < nodeCount; i++) {
                NodeItf current = nodesById.get(i);
                current.setNodeHosts(nodeHosts);
                current.setPhysicalNeighbors(graph.getNeighbors(i));
            }

            Map<Integer, Integer> virtualToPhysical = buildVirtualToPhysical(nodeCount, DEFAULT_VIRTUAL_NODE_COUNT);
            printVirtualPlacement(virtualToPhysical);

            for (NodeItf node : nodesById) {
                node.setVirtualToPhysical(virtualToPhysical);
            }

            for (Map.Entry<Integer, Integer> entry : virtualToPhysical.entrySet()) {
                int virtualId = entry.getKey();
                int physicalId = entry.getValue();
                nodesById.get(physicalId).addVirtualNode(virtualId);
            }

            List<Integer> virtualRing = new ArrayList<>(virtualToPhysical.keySet());
            Collections.shuffle(virtualRing);

            for (int i = 0; i < virtualRing.size(); i++) {
                int virtualId = virtualRing.get(i);
                int rightVirtualId = virtualRing.get((i + 1) % virtualRing.size());
                int leftVirtualId = virtualRing.get((i - 1 + virtualRing.size()) % virtualRing.size());
                int ownerPhysicalId = virtualToPhysical.get(virtualId);
                nodesById.get(ownerPhysicalId).configureVirtualNeighbors(virtualId, leftVirtualId, rightVirtualId);
            }

            System.out.println("=== FINAL VIRTUAL RING ===");
            printVirtualRing(virtualRing, virtualToPhysical);

            int sourceVirtualId = 0;
            Integer sourcePhysicalId = virtualToPhysical.get(sourceVirtualId);
            if (sourcePhysicalId == null) {
                System.out.println("missing physical owner for source virtual node " + sourceVirtualId);
                return;
            }

            Message testMessage = new Message(direction, "test", sourceVirtualId, sourceVirtualId, -1, false);

            nodesById.get(sourcePhysicalId).receive(testMessage);
        } catch (Exception e) {
            System.out.println("client error " + e.getMessage());
        }
    }

    private static Map<Integer, Integer> buildVirtualToPhysical(int physicalNodeCount, int virtualNodeCount) {
        Map<Integer, Integer> virtualToPhysical = new HashMap<>();
        for (int virtualId = 0; virtualId < virtualNodeCount; virtualId++) {
            virtualToPhysical.put(virtualId, virtualId % physicalNodeCount);
        }
        return virtualToPhysical;
    }

    private static void printVirtualPlacement(Map<Integer, Integer> virtualToPhysical) {
        System.out.println("=== VIRTUAL TO PHYSICAL MAPPING ===");
        List<Integer> virtualIds = new ArrayList<>(virtualToPhysical.keySet());
        Collections.sort(virtualIds);
        for (int virtualId : virtualIds) {
            System.out.println("Virtual " + virtualId + " -> Physical " + virtualToPhysical.get(virtualId));
        }
    }

    private static void printVirtualRing(List<Integer> virtualRing, Map<Integer, Integer> virtualToPhysical) {
        for (int i = 0; i < virtualRing.size(); i++) {
            int virtualId = virtualRing.get(i);
            int rightVirtualId = virtualRing.get((i + 1) % virtualRing.size());
            int leftVirtualId = virtualRing.get((i - 1 + virtualRing.size()) % virtualRing.size());
            System.out.println("Virtual " + virtualId
                    + " (Physical " + virtualToPhysical.get(virtualId) + ")"
                    + " | LEFT = " + leftVirtualId
                    + " | RIGHT = " + rightVirtualId);
        }
    }
}
