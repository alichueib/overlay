import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Graph {
    // This is the physical network: it says which nodes can really talk directly.
    private final Map<Integer, List<Integer>> adjacencyList;

    public Graph() {
        adjacencyList = new HashMap<>();
        initialize();
    }

    private void initialize() {
        addUndirectedEdge(0, 1);
        addUndirectedEdge(0, 2);
        addUndirectedEdge(1, 3);
        addUndirectedEdge(2, 3);
        addUndirectedEdge(2, 4);
        addUndirectedEdge(3, 4);
    }

    private void addUndirectedEdge(int a, int b) {
        adjacencyList.computeIfAbsent(a, key -> new ArrayList<>()).add(b);
        adjacencyList.computeIfAbsent(b, key -> new ArrayList<>()).add(a);
    }

    public List<Integer> getNeighbors(int nodeId) {
        return new ArrayList<>(adjacencyList.getOrDefault(nodeId, List.of()));
    }

    public List<Integer> shortestPath(int src, int dst) {
        // We use BFS because the physical graph is unweighted.
        if (src == dst && adjacencyList.containsKey(src)) {
            return new ArrayList<>(List.of(src));
        }
        if (!adjacencyList.containsKey(src) || !adjacencyList.containsKey(dst)) {
            return new ArrayList<>();
        }

        Deque<Integer> queue = new ArrayDeque<>();
        Map<Integer, Integer> parent = new HashMap<>();

        queue.add(src);
        parent.put(src, null);

        while (!queue.isEmpty()) {
            int current = queue.remove();
            if (current == dst) {
                return buildPath(parent, dst);
            }
            for (int neighbor : adjacencyList.getOrDefault(current, List.of())) {
                if (!parent.containsKey(neighbor)) {
                    parent.put(neighbor, current);
                    queue.add(neighbor);
                }
            }
        }

        return new ArrayList<>();
    }

    private List<Integer> buildPath(Map<Integer, Integer> parent, int dst) {
        List<Integer> path = new ArrayList<>();
        Integer current = dst;

        while (current != null) {
            path.add(current);
            current = parent.get(current);
        }

        Collections.reverse(path);
        return path;
    }
}
