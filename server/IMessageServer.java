package server;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;
import java.util.Map;

public interface IMessageServer extends Remote {

    void registerClient(String clientName) throws RemoteException;

    List<Map<String, String>> login(String clientName, IClientNode clientStub) throws RemoteException;

    void logout(String clientName) throws RemoteException;

    Object[] getStatus(String contactName) throws RemoteException;

    void sendOfflineMessage(String sender, String target, String text, String time) throws RemoteException;
}
