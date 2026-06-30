package client;

import server.IClientNode;
import server.IMessageServer;

import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public class ChatNetworkClient {

    private final String myName;
    private final String serverIp;
    private final Consumer<Object[]> onMessageReceived; 

    private IMessageServer serverStub;        
    private IClientNode    myClientStub;      
    private boolean        myOnline = true;

    public ChatNetworkClient(String myName, String serverIp, Consumer<Object[]> onMessageReceived) {
        this.myName = myName;
        this.serverIp = serverIp;
        this.onMessageReceived = onMessageReceived;
    }

    public List<Map<String, String>> connect() throws Exception {

        Registry registry = LocateRegistry.getRegistry(serverIp, 1099);
        serverStub = (IMessageServer) registry.lookup("MessageServer");

        ClientNodeImpl nodeImpl = new ClientNodeImpl();
        myClientStub = (IClientNode) UnicastRemoteObject.exportObject(nodeImpl, 0);

        serverStub.registerClient(myName);

        return serverStub.login(myName, myClientStub);
    }

    public Object[] sendMessage(String targetName, String text) throws Exception {
        if (!myOnline) {
            throw new Exception("Você está offline. Mude seu status para 'Online' para enviar mensagens.");
        }

        String now = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
        boolean pending = true;

        Object[] statusResult = serverStub.getStatus(targetName);
        boolean isOnline = Boolean.TRUE.equals(statusResult[0]);

        if (isOnline && statusResult[1] instanceof IClientNode) {

            try {
                IClientNode contactStub = (IClientNode) statusResult[1];
                contactStub.receiveMessage(myName, text, now);
                pending = false;
            } catch (Exception e) {

                serverStub.sendOfflineMessage(myName, targetName, text, now);
            }
        } else {

            serverStub.sendOfflineMessage(myName, targetName, text, now);
        }

        return new Object[]{now, pending};
    }

    public List<Map<String, String>> toggleStatus(boolean onlineState) throws Exception {
        myOnline = onlineState;
        if (myOnline) {
            return serverStub.login(myName, myClientStub);
        } else {
            serverStub.logout(myName);
            return java.util.Collections.emptyList();
        }
    }

    public Object[] getStatus(String name) throws Exception {
        return serverStub.getStatus(name);
    }

    public List<Map<String, String>> ensureLogin() throws Exception {
        if (myOnline) {
            Object[] s = serverStub.getStatus(myName);
            if (!Boolean.TRUE.equals(s[0])) {
                System.out.println("[DEBUG] Re-registrando '" + myName + "' no servidor...");
                return serverStub.login(myName, myClientStub);
            }
        }
        return null;
    }

    public boolean isMyOnline() {
        return myOnline;
    }

    private class ClientNodeImpl implements IClientNode {
        @Override
        public void receiveMessage(String sender, String text, String time) throws RemoteException {

            onMessageReceived.accept(new Object[]{sender, text, time});
        }
    }
}
