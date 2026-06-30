package server;

import java.rmi.Remote;
import java.rmi.RemoteException;

public interface IClientNode extends Remote {

    void receiveMessage(String sender, String text, String time) throws RemoteException;
}
