package server;

import java.net.InetAddress;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

public class ServerMain {

    public static final int RMI_PORT = 1099;
    public static final String SERVICE_NAME = "MessageServer";

    public static void main(String[] args) throws Exception {

        String ip = InetAddress.getLocalHost().getHostAddress();

        System.setProperty("java.rmi.server.hostname", ip);

        Registry registry = LocateRegistry.createRegistry(RMI_PORT);

        MessageServer server = new MessageServer();
        registry.rebind(SERVICE_NAME, server);

        System.out.println("==================================================");
        System.out.println("  Servidor de Mensagens Offline Iniciado (RMI)  ");
        System.out.println("  IP do Servidor : " + ip);
        System.out.println("  Porta RMI      : " + RMI_PORT);
        System.out.println("  Serviço        : " + SERVICE_NAME);
        System.out.println("  Acesso: rmi://" + ip + ":" + RMI_PORT + "/" + SERVICE_NAME);
        System.out.println("==================================================");
        System.out.println("Aguardando conexões... (Ctrl+C para encerrar)");

        Thread.currentThread().join();
    }
}
