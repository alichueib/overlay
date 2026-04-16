import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;
import java.util.Map;

public interface NodeItf extends Remote {
    void receive(Message m) throws RemoteException;
    void addVirtualNode(int virtualId) throws RemoteException;
    void configureVirtualNeighbors(int virtualId, int leftVirtualId, int rightVirtualId) throws RemoteException;
    void setVirtualToPhysical(Map<Integer, Integer> virtualToPhysical) throws RemoteException;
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
