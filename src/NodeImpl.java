import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class NodeImpl implements NodeItf {
    private int id;
    private NodeItf left;
    private NodeItf right;
    private Map<Integer, VirtualNode> virtualNodes;
    private Map<Integer, Integer> virtualToPhysical;
    private List<String> nodeHosts;
    private List<Integer> physicalNeighbors;
    private Graph graph;
    private String host;
    private int port;

    public NodeImpl(int id, String host, int port) {
        this.id = id;
        this.host = host;
        this.port = port;
        this.virtualNodes = new HashMap<>();
        this.virtualToPhysical = new HashMap<>();
        this.nodeHosts = new ArrayList<>();
        this.physicalNeighbors = new ArrayList<>();
        this.graph = new Graph();
    }
    public int getId() throws RemoteException {
        return id;
    }
    public void addVirtualNode(int virtualId) {
        virtualNodes.computeIfAbsent(virtualId, key -> {
            System.out.println("Node " + id + " now hosts virtual node " + key);
            return new VirtualNode(key);
        });
    }
    public void configureVirtualNeighbors(int virtualId, int leftVirtualId, int rightVirtualId) {
        VirtualNode virtualNode = virtualNodes.get(virtualId);
        if (virtualNode == null) {
            System.out.println("node " + id + " missing virtual node " + virtualId
                    + " for neighbor configuration");
            return;
        }
        virtualNode.setLeftVirtualId(leftVirtualId);
        virtualNode.setRightVirtualId(rightVirtualId);
        System.out.println("node " + id + " configured virtual node " + virtualId
                + " | LEFT = " + leftVirtualId + " | RIGHT = " + rightVirtualId);
    }
    public VirtualNode getVirtualNode(int virtualId) {
        return virtualNodes.get(virtualId);
    }
    public boolean hasVirtualNode(int virtualId) {
        return virtualNodes.containsKey(virtualId);
    }
    public void setVirtualToPhysical(Map<Integer, Integer> virtualToPhysical) {
        this.virtualToPhysical = new HashMap<>(virtualToPhysical);
    }
    public void myLeft(NodeItf left) throws RemoteException {
        this.left = left;
    }
    public void myRight(NodeItf right) throws RemoteException {
        this.right = right;
    }
    public void updateLeft(NodeItf newLeft) throws RemoteException {
        String previousLeft = neighborLabel(left);
        if (newLeft == null) {
            System.out.println("node " + id + " warning updating left neighbor with null");
        }
        this.left = newLeft;
        System.out.println("node " + id + " left neighbor " + previousLeft
                + " to " + neighborLabel(this.left));
    }
    public void updateRight(NodeItf newRight) throws RemoteException {
        String previousRight = neighborLabel(right);
        if (newRight == null) {
            System.out.println("node " + id + " warning updating right neighbor with null");
        }
        this.right = newRight;
        System.out.println("node " + id + " right neighbor " + previousRight
                + " to " + neighborLabel(this.right));
    }
    public NodeItf getLeft() throws RemoteException {
        return left;
    }
    public NodeItf getRight() throws RemoteException {
        return right;
    }
    public void setNodeHosts(List<String> nodeHosts) throws RemoteException {
        this.nodeHosts = new ArrayList<>(nodeHosts);
    }
    public void setPhysicalNeighbors(List<Integer> neighborIds) throws RemoteException {
        this.physicalNeighbors = new ArrayList<>(neighborIds);
        System.out.println("node " + id + " physical neighbors " + physicalNeighbors);
    }
    public List<Integer> getPhysicalNeighbors() throws RemoteException {
        return new ArrayList<>(physicalNeighbors);
    }
    public void receive(Message m) throws RemoteException {
        System.out.println("node " + id + " received " + m);

        if (hasPendingPhysicalRoute(m) && id != m.physicalDestinationId) {
            forwardToNextHop(m);
            return;
        }

        if (m.physicalDestinationId == id) {
            System.out.println("node " + id + " reached physical destination");
            clearRoutingState(m);
        }

        VirtualNode vn = virtualNodes.get(m.currentVirtualId);
        if (vn == null) {
            System.out.println("node " + id + " missing virtual node " + m.currentVirtualId);
            return;
        }

        if (vn.getVirtualId() == m.sourceVirtualId && m.hasStartedRing) {
            System.out.println("node " + id + " message completed ring");
            return;
        }

        if (vn.getVirtualId() == m.sourceVirtualId && !m.hasStartedRing) {
            m.hasStartedRing = true;
        }

        int nextVirtualId = vn.getNextVirtualId(m.direction);
        Integer ownerPhysicalId = virtualToPhysical.get(nextVirtualId);
        if (ownerPhysicalId == null) {
            System.out.println("node " + id + " missing physical owner for virtual node " + nextVirtualId);
            return;
        }

        m.currentVirtualId = nextVirtualId;

        if (ownerPhysicalId == id) {
            receive(m);
            return;
        }

        m.physicalDestinationId = ownerPhysicalId;
        forwardToNextHop(m);
    }

    private void forwardToNextHop(Message m) throws RemoteException {
        if (!hasPendingPhysicalRoute(m)) {
            System.out.println("node " + id + " missing routing destination");
            return;
        }

        int nextNodeId = getNextHop(m.physicalDestinationId);
        if (nextNodeId == -1) {
            System.out.println("node " + id + " could not compute next hop to node " + m.physicalDestinationId);
            return;
        }
        if (nextNodeId == id) {
            System.out.println("node " + id + " next hop is current node");
            return;
        }
        if (!physicalNeighbors.contains(nextNodeId)) {
            System.out.println("node " + id + " next hop node " + nextNodeId
                    + " is not reachable");
            return;
        }

        System.out.println("forward to " + nextNodeId);

        try {
            String nextHost = getNodeHost(nextNodeId);
            Registry registry = LocateRegistry.getRegistry(nextHost, port);
            Object remote = registry.lookup("Node" + nextNodeId);
            if (!(remote instanceof NodeItf)) {
                System.out.println("node " + id + " invalid remote node " + nextNodeId);
                return;
            }
            NodeItf nextNode = (NodeItf) remote;
            nextNode.receive(m);
        } catch (Exception e) {
            System.out.println("node " + id + " failed to reach node " + nextNodeId);
        }
    }

    private String validatePath(List<Integer> path, int sourceId, int destinationId) {
        if (path == null || path.isEmpty()) {
            return "path is missing";
        }
        if (path.get(0) != sourceId) {
            return "path does not start at source node " + sourceId;
        }
        if (path.get(path.size() - 1) != destinationId) {
            return "path does not end at destination node " + destinationId;
        }
        for (int i = 0; i < path.size() - 1; i++) {
            int currentNode = path.get(i);
            int nextNode = path.get(i + 1);
            List<Integer> neighbors = graph.getNeighbors(currentNode);
            if (!neighbors.contains(nextNode)) {
                return "invalid edge between node " + currentNode + " and node " + nextNode;
            }
        }
        return null;
    }

    public int getNextHop(int destinationId) {
        List<Integer> path = graph.shortestPath(id, destinationId);
        if (path == null || path.size() < 2) {
            return -1;
        }
        String pathError = validatePath(path, id, destinationId);
        if (pathError != null) {
            return -1;
        }
        return path.get(1);
    }

    private void clearRoutingState(Message m) {
        m.physicalDestinationId = -1;
    }

    private boolean hasPendingPhysicalRoute(Message m) {
        return m.physicalDestinationId != -1;
    }

    private String neighborLabel(NodeItf neighbor) throws RemoteException {
        if (neighbor == null) {
            return "null";
        }
        return "node " + neighbor.getId();
    }

    private String getNodeHost(int nodeId) throws RemoteException {
        if (nodeId < 0 || nodeId >= nodeHosts.size()) {
            throw new RemoteException("missing host for node " + nodeId);
        }
        return nodeHosts.get(nodeId);
    }
}
