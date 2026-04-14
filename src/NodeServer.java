import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;

public class NodeServer {
    public static void main(String[] args) {
        try {
            if (args.length != 3) {
                System.out.println("nodeserver <myHost> <port> <id>");
                return;
            }
            String myHost = args[0];
            if (myHost == null || myHost.isBlank()) {
                System.out.println("missing host");
                return;
            }
            if (args[1] == null || args[1].isBlank()) {
                System.out.println("missing port");
                return;
            }
            if (args[2] == null || args[2].isBlank()) {
                System.out.println("missing id");
                return;
            }
            int port = Integer.parseInt(args[1]);
            int id = Integer.parseInt(args[2]);
            System.setProperty("java.rmi.server.hostname", myHost);
            Registry registry;
            try {
                registry = LocateRegistry.createRegistry(port);
            } catch (Exception e) {
                registry = LocateRegistry.getRegistry(myHost, port);
                registry.list();
            }
            NodeImpl node = new NodeImpl(id, myHost, port);
            NodeItf stub = (NodeItf) UnicastRemoteObject.exportObject(node, 0);
            registry.rebind("Node" + id, stub);
            System.out.println("node " + id + " ready");
        } catch (Exception e) {
            System.out.println("server error " + e.getMessage());
        }
    }
}
