import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;

public class NodeServer {
    public static void main(String[] args) {
        try {
            if (args.length < 1) {
                System.out.println("Please provide a node ID as an argument.");
                return;
            }
            int id = Integer.parseInt(args[0]);
            NodeImpl node = new NodeImpl(id);
            NodeItf stub = (NodeItf) UnicastRemoteObject.exportObject(node, 0);
            Registry registry = LocateRegistry.getRegistry();
            registry.rebind("Node" + id, stub);
            System.out.println("Node " + id + ": I am ready");
        } catch (Exception e) {
            System.err.println("Server error: " + e);
            e.printStackTrace();
        }
    }
}