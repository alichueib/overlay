import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.List;

public class NodeImpl implements NodeItf {
    private int id;
    private NodeItf left;
    private NodeItf right;
    private List<String> nodeHosts;
    private List<Integer> physicalNeighbors;
    private Graph graph;
    private String host;
    private int port;

    public NodeImpl(int id, String host, int port) {
        this.id = id;
        this.host = host;
        this.port = port;
        this.nodeHosts = new ArrayList<>();
        this.physicalNeighbors = new ArrayList<>();
        this.graph = new Graph();
    }
    public int getId() throws RemoteException {
        return id;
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
        System.out.println("node " + id + " received");

        if (hasPendingPhysicalRoute(m)) {
            if (id != m.destinationId) {
                forwardToNextHop(m);
                return;
            }
            processPhysicalDestination(m);
        }

        if (shouldTerminateAtSource(m)) {
            System.out.println("node " + id + " message returned to source");
            return;
        }

        if (shouldRouteMessage(m)) {
            routeMessage(m);
        }
    }

    private void sendRight(Message m) throws RemoteException {
        routeToVirtualNeighbor(m, right, "RIGHT");
    }

    private void sendLeft(Message m) throws RemoteException {
        routeToVirtualNeighbor(m, left, "LEFT");
    }

    private void routeToVirtualNeighbor(Message m, NodeItf virtualNeighbor, String directionLabel) throws RemoteException {
        if (virtualNeighbor == null) {
            throw new RemoteException("virtual neighbor " + directionLabel.toLowerCase() + " is not initialized for node " + id);
        }

        int neighborId = virtualNeighbor.getId();
        List<Integer> path = graph.shortestPath(id, neighborId);
        if (path == null || path.isEmpty()) {
            System.out.println("node " + id + " no physical path to node " + neighborId);
            return;
        }
        String pathError = validatePath(path, id, neighborId);
        if (pathError != null) {
            System.out.println("node " + id + " " + pathError.toLowerCase());
            return;
        }

        m.destinationId = neighborId;

        System.out.println("node " + id + " routing " + directionLabel.toLowerCase()
                + " to node " + neighborId);
        forwardToNextHop(m);
    }

    private void forwardToNextHop(Message m) throws RemoteException {
        if (!hasPendingPhysicalRoute(m)) {
            System.out.println("node " + id + " missing routing destination");
            return;
        }

        int nextNodeId = getNextHop(m.destinationId);
        if (nextNodeId == -1) {
            System.out.println("node " + id + " could not compute next hop to node " + m.destinationId);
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

    private boolean shouldRouteMessage(Message m) {
        if (hasPendingPhysicalRoute(m)) {
            return false;
        }
        if (id == m.sourceId) {
            return !m.hasStartedRing;
        }
        return true;
    }

    private void routeMessage(Message m) throws RemoteException {
        if (id == m.sourceId && !m.hasStartedRing) {
            m.hasStartedRing = true;
            System.out.println("node " + id + " source starts " + m.direction.toLowerCase());
        }

        if (m.direction.equals("RIGHT")) {
            sendRight(m);
        } else if (m.direction.equals("LEFT")) {
            sendLeft(m);
        }
    }

    private void processPhysicalDestination(Message m) {
        System.out.println("node " + id + " reached node " + m.destinationId);
        clearRoutingState(m);
        System.out.println("node " + id + " resumes " + m.direction.toLowerCase());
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
        m.destinationId = -1;
    }

    private boolean hasPendingPhysicalRoute(Message m) {
        return m.destinationId != -1;
    }

    private boolean shouldTerminateAtSource(Message m) {
        return !hasPendingPhysicalRoute(m) && id == m.sourceId && m.hasStartedRing;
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
