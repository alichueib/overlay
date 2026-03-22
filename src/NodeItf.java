import java.rmi.Remote;
import java.rmi.RemoteException;

public interface NodeItf extends Remote {
    void receive(Message m) throws RemoteException;
    void myLeft(NodeItf left) throws RemoteException;
    void myRight(NodeItf right) throws RemoteException;
    int getId() throws RemoteException;
}