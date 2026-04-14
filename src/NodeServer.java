import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;

public class NodeServer {
    public static void main(String[] args) {
        try {
            if (args.length < 2 || args.length > 3) {
                System.out.println("nodeserver <id> <host> <port>");
                return;
            }
            String host = args[0];
            int port = 1099;
            int id;
            if (args.length == 2) {
                id = Integer.parseInt(args[1]);
            } else {
                port = Integer.parseInt(args[1]);
                id = Integer.parseInt(args[2]);
            }
            System.setProperty("java.rmi.server.hostname", host);
            Registry registry;
            try {
                registry = LocateRegistry.createRegistry(port);
            } catch (Exception e) {
                registry = LocateRegistry.getRegistry(host, port);
                registry.list();
            }
            NodeImpl node = new NodeImpl(id, host, port);
            NodeItf stub = (NodeItf) UnicastRemoteObject.exportObject(node, 0);
            registry.rebind("Node" + id, stub);
            System.out.println("node " + id + " ready");
        } catch (Exception e) {
            System.out.println("server error " + e.getMessage());
        }
    }
}
