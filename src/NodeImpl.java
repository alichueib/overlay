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
                + " | CurrentIndex: " + m.currentIndex
                + " | Path: " + m.path
                + " | StartedRing: " + m.hasStartedRing);

        if (hasPendingPhysicalRoute(m)) {
            if (!isPathDestination(m)) {
                routeUsingPath(m);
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
            return;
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
            System.out.println("[Node " + id + "] ERROR: " + pathError
                    + " | Path: " + path + ". Message dropped.");
            return;
        }

        System.out.println("[Node " + id + "] Creating routed message"
                + " | Source: " + m.sourceId
                + " | Destination: " + neighborId
                + " | Direction: " + directionLabel);
        System.out.println("[Node " + id + "] Computed path to Node " + neighborId + " | Path: " + path);

        m.destinationId = neighborId;
        m.path = new ArrayList<>(path);
        m.currentIndex = 0;

        System.out.println("[Node " + id + "] Routing " + directionLabel + " via physical path | Path: " + path);
        routeUsingPath(m);
    }

    private void routeUsingPath(Message m) throws RemoteException {
        if (m.path == null || m.path.isEmpty()) {
            System.out.println("[Node " + id + "] ERROR: Missing routing path. Message dropped.");
            return;
        }

        // Each node only forwards to the next hop in the precomputed path.
        int pathIndex = resolveCurrentIndex(m);
        if (pathIndex < 0) {
            System.out.println("[Node " + id + "] ERROR: Invalid currentIndex for this node. Message dropped."
                    + " | Path: " + m.path);
            return;
        }

        int nextIndex = pathIndex + 1;
        if (nextIndex >= m.path.size()) {
            System.out.println("[Node " + id + "] ERROR: No next hop in path. Message dropped."
                    + " | Path: " + m.path);
            return;
        }

        int nextNodeId = m.path.get(nextIndex);
        if (nextNodeId == id) {
            System.out.println("[Node " + id + "] ERROR: Next hop points to the current node. Message dropped."
                    + " | Path: " + m.path);
            return;
        }
        if (!physicalNeighbors.contains(nextNodeId)) {
            System.out.println("[Node " + id + "] ERROR: Next hop Node " + nextNodeId
                    + " is not reachable from this node. Message dropped."
                    + " | Path: " + m.path);
            return;
        }
        m.currentIndex = nextIndex;
        System.out.println("[Node " + id + "] Forwarding to Node " + nextNodeId
                + " | Path: " + m.path);

        try {
            Registry registry = LocateRegistry.getRegistry();
            NodeItf nextNode = (NodeItf) registry.lookup("Node" + nextNodeId);
            nextNode.receive(m);
        } catch (Exception e) {
            System.out.println("[Node " + id + "] ERROR: Failed to reach Node " + nextNodeId
                    + ". Message dropped. | Path: " + m.path);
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
                + " | Path: " + m.path);
        clearRoutingState(m);
        System.out.println("[Node " + id + "] Virtual ring propagation resumes."
                + " | Direction: " + m.direction);
    }

    private boolean isPathDestination(Message m) {
        return id == m.destinationId
                && !m.path.isEmpty()
                && m.path.get(m.path.size() - 1) == id;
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

    private void clearRoutingState(Message m) {
        m.destinationId = -1;
        m.path = new ArrayList<>();
        m.currentIndex = 0;
    }

    private boolean hasPendingPhysicalRoute(Message m) {
        return m.path != null && !m.path.isEmpty();
    }

    private boolean shouldTerminateAtSource(Message m) {
        return !hasPendingPhysicalRoute(m) && id == m.sourceId && m.hasStartedRing;
    }

    private int resolveCurrentIndex(Message m) {
        if (m.currentIndex < 0 || m.currentIndex >= m.path.size()) {
            System.out.println("[Node " + id + "] ERROR: currentIndex out of bounds: " + m.currentIndex
                    + " | Path: " + m.path);
            return -1;
        }
        if (m.path.get(m.currentIndex) != id) {
            System.out.println("[Node " + id + "] ERROR: Path/index mismatch."
                    + " Expected current node at index " + m.currentIndex
                    + " but found Node " + m.path.get(m.currentIndex)
                    + " | Path: " + m.path);
            return -1;
        }
        return m.currentIndex;
    }
}
