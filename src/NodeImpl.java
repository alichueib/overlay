import java.rmi.RemoteException;

public class NodeImpl implements NodeItf {
    private int id;
    private NodeItf left;
    private NodeItf right;

    public NodeImpl(int id) {
        this.id = id;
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
    public void receive(Message m) throws RemoteException {
        System.out.println("Node " + id + " received: " + m.content);
        if (m.sourceId == id) {
            System.out.println("Message returned to source. STOP.");
            return;
        }
        if (m.direction.equals("RIGHT")) {
            System.out.println("Node " + id + " forwards RIGHT");
            right.receive(m);
        } else if (m.direction.equals("LEFT")) {
            System.out.println("Node " + id + " forwards LEFT");
            left.receive(m);
        }
    }
}