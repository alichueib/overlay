import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;

public class NodeServer {
    public static void main(String[] args) {
        if (args.length < 4) {
            System.out.println("Usage: NodeServer <myHost> <registryHost> <port> <id>");
            return;
        }

        String myHost = args[0];
        String registryHost = args[1];
        int port;
        int id;

        try {
            port = Integer.parseInt(args[2]);
            id = Integer.parseInt(args[3]);
        } catch (NumberFormatException e) {
            System.out.println("Usage: NodeServer <myHost> <registryHost> <port> <id>");
            return;
        }

        try {
            if (myHost.isEmpty() || registryHost.isEmpty()) {
                System.out.println("Usage: NodeServer <myHost> <registryHost> <port> <id>");
                return;
            }

            System.setProperty("java.rmi.server.hostname", myHost);
            System.out.println("[Node " + id + "] Running on host: " + myHost
                    + ", connected to registry: " + registryHost + ":" + port);

            NodeImpl node = new NodeImpl(id);
            NodeItf stub = (NodeItf) UnicastRemoteObject.exportObject(node, 0);
            Registry registry = LocateRegistry.getRegistry(registryHost, port);
            registry.rebind("Node" + id, stub);
            System.out.println("[Node " + id + "] Registered in RMI registry");
            System.out.println("Node " + id + ": I am ready");
        } catch (Exception e) {
            System.err.println("Server error: " + e);
            e.printStackTrace();
        }
    }
}
