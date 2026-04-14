import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

public interface NodeItf extends Remote {
    void receive(Message m) throws RemoteException;
    void myLeft(NodeItf left) throws RemoteException;
    void myRight(NodeItf right) throws RemoteException;
    void updateLeft(NodeItf newLeft) throws RemoteException;
    void updateRight(NodeItf newRight) throws RemoteException;
    NodeItf getLeft() throws RemoteException;
    NodeItf getRight() throws RemoteException;
    void setNodeHosts(List<String> nodeHosts) throws RemoteException;
    void setPhysicalNeighbors(List<Integer> neighborIds) throws RemoteException;
    List<Integer> getPhysicalNeighbors() throws RemoteException;
    int getId() throws RemoteException;
}
