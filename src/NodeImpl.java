import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.List;

public class NodeImpl implements NodeItf {
    private int id;
    // left/right define the logical overlay ring.
    private NodeItf left;
    private NodeItf right;
    // physicalNeighbors define the real network links for hop-by-hop routing.
    private List<Integer> physicalNeighbors;
    private Graph graph;

    public NodeImpl(int id) {
        this.id = id;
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
            System.out.println("[Node " + id + "] Warning: updating LEFT neighbor with null");
        }
        this.left = newLeft;
        System.out.println("[Node " + id + "] LEFT neighbor: " + previousLeft
                + " -> " + neighborLabel(this.left));
    }
    public void updateRight(NodeItf newRight) throws RemoteException {
        String previousRight = neighborLabel(right);
        if (newRight == null) {
            System.out.println("[Node " + id + "] Warning: updating RIGHT neighbor with null");
        }
        this.right = newRight;
        System.out.println("[Node " + id + "] RIGHT neighbor: " + previousRight
                + " -> " + neighborLabel(this.right));
    }
    public NodeItf getLeft() throws RemoteException {
        return left;
    }
    public NodeItf getRight() throws RemoteException {
        return right;
    }
    public void setPhysicalNeighbors(List<Integer> neighborIds) throws RemoteException {
        this.physicalNeighbors = new ArrayList<>(neighborIds);
        System.out.println("[Node " + id + "] Physical neighbors initialized: " + physicalNeighbors);
    }
    public List<Integer> getPhysicalNeighbors() throws RemoteException {
        return new ArrayList<>(physicalNeighbors);
    }
    public void receive(Message m) throws RemoteException {
        System.out.println("[Node " + id + "] Received message: \"" + m.content + "\""
                + " | Source: " + m.sourceId
                + " | Destination: " + m.destinationId
                + " | Direction: " + m.direction
                + " | StartedRing: " + m.hasStartedRing);

        if (hasPendingPhysicalRoute(m)) {
            if (id != m.destinationId) {
                forwardToNextHop(m);
                return;
            }
            processPhysicalDestination(m);
        }

        if (shouldTerminateAtSource(m)) {
            System.out.println("[Node " + id + "] Message returned to source after ring traversal. TERMINATE.");
            return;
        }

        if (shouldRouteMessage(m)) {
            routeMessage(m);
        }
    }

    private void sendRight(Message m) throws RemoteException {
        // Move to the next node in the virtual ring, but travel through the physical graph.
        routeToVirtualNeighbor(m, right, "RIGHT");
    }

    private void sendLeft(Message m) throws RemoteException {
        // Same idea as sendRight, but toward the left virtual neighbor.
        routeToVirtualNeighbor(m, left, "LEFT");
    }

    private void routeToVirtualNeighbor(Message m, NodeItf virtualNeighbor, String directionLabel) throws RemoteException {
        if (virtualNeighbor == null) {
            throw new RemoteException("Virtual neighbor " + directionLabel + " is not initialized for node " + id);
        }

        int neighborId = virtualNeighbor.getId();
        // Compute the physical route to the next virtual-ring neighbor.
        List<Integer> path = graph.shortestPath(id, neighborId);
        if (path == null || path.isEmpty()) {
            System.out.println("[Node " + id + "] ERROR: No physical path found to Node " + neighborId + ". Message dropped.");
            return;
        }
        String pathError = validatePath(path, id, neighborId);
        if (pathError != null) {
            System.out.println("[Node " + id + "] ERROR: " + pathError + ". Message dropped.");
            return;
        }

        System.out.println("[Node " + id + "] Creating routed message"
                + " | Source: " + m.sourceId
                + " | Destination: " + neighborId
                + " | Direction: " + directionLabel);

        m.destinationId = neighborId;

        System.out.println("[Node " + id + "] Routing " + directionLabel
                + " toward destination " + neighborId);
        forwardToNextHop(m);
    }

    private void forwardToNextHop(Message m) throws RemoteException {
        if (!hasPendingPhysicalRoute(m)) {
            System.out.println("[Node " + id + "] ERROR: Missing routing destination. Message dropped.");
            return;
        }

        int nextNodeId = getNextHop(m.destinationId);
        if (nextNodeId == -1) {
            System.out.println("[Node " + id + "] ERROR: Could not compute next hop to Node " + m.destinationId
                    + ". Message dropped.");
            return;
        }
        if (nextNodeId == id) {
            System.out.println("[Node " + id + "] ERROR: Next hop points to the current node. Message dropped.");
            return;
        }
        if (!physicalNeighbors.contains(nextNodeId)) {
            System.out.println("[Node " + id + "] ERROR: Next hop Node " + nextNodeId
                    + " is not reachable from this node. Message dropped.");
            return;
        }

        System.out.println("[Node " + id + "] Forwarding to Node " + nextNodeId
                + " (next hop toward destination " + m.destinationId + ")");

        try {
            Registry registry = LocateRegistry.getRegistry();
            NodeItf nextNode = (NodeItf) registry.lookup("Node" + nextNodeId);
            nextNode.receive(m);
        } catch (Exception e) {
            System.out.println("[Node " + id + "] ERROR: Failed to reach Node " + nextNodeId
                    + ". Message dropped.");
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
            System.out.println("[Node " + id + "] Source starts virtual ring propagation."
                    + " | Direction: " + m.direction);
        }

        if (m.direction.equals("RIGHT")) {
            sendRight(m);
        } else if (m.direction.equals("LEFT")) {
            sendLeft(m);
        }
    }

    private void processPhysicalDestination(Message m) {
        // A physical hop is done here; the virtual ring message can keep going.
        System.out.println("[Node " + id + "] Physical-routing destination reached."
                + " | Destination: " + m.destinationId);
        clearRoutingState(m);
        System.out.println("[Node " + id + "] Virtual ring propagation resumes."
                + " | Direction: " + m.direction);
    }

    private String validatePath(List<Integer> path, int sourceId, int destinationId) {
        if (path == null || path.isEmpty()) {
            return "Path is missing";
        }
        if (path.get(0) != sourceId) {
            return "Path does not start at source node " + sourceId;
        }
        if (path.get(path.size() - 1) != destinationId) {
            return "Path does not end at destination node " + destinationId;
        }
        for (int i = 0; i < path.size() - 1; i++) {
            int currentNode = path.get(i);
            int nextNode = path.get(i + 1);
            List<Integer> neighbors = graph.getNeighbors(currentNode);
            if (!neighbors.contains(nextNode)) {
                return "Invalid edge between Node " + currentNode + " and Node " + nextNode;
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
        return "Node " + neighbor.getId();
    }
}
