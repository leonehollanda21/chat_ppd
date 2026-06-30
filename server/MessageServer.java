package server;

import com.rabbitmq.client.*;

import java.io.IOException;
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeoutException;

public class MessageServer extends UnicastRemoteObject implements IMessageServer {

    private static final String RABBITMQ_HOST = "127.0.0.1";

    private final Map<String, IClientNode> onlineUsers = new ConcurrentHashMap<>();

    public MessageServer() throws RemoteException {
        super();
    }

    private Connection getRabbitConnection() throws IOException, TimeoutException {
        ConnectionFactory factory = new ConnectionFactory();
        factory.setHost(RABBITMQ_HOST);
        return factory.newConnection();
    }

    @Override
    public void registerClient(String clientName) throws RemoteException {
        String queueName = clientName.toLowerCase();
        try (Connection conn = getRabbitConnection();
             Channel channel = conn.createChannel()) {

            channel.queueDeclare(queueName, true, false, false, null);
            System.out.println("[RabbitMQ] Fila verificada/criada para: " + queueName);

        } catch (IOException | TimeoutException e) {
            System.err.println("[ERRO] Falha ao registrar cliente '" + clientName + "': " + e.getMessage());
            throw new RemoteException("Erro de conexão com o RabbitMQ no servidor: " + e.getMessage());
        }
    }

    @Override
    public List<Map<String, String>> login(String clientName, IClientNode clientStub) throws RemoteException {
        String key = clientName.toLowerCase();
        onlineUsers.put(key, clientStub);
        System.out.println("[" + clientName + "] entrou. Stub RMI registrado.");

        List<Map<String, String>> messages = new ArrayList<>();
        String queueName = key;

        try (Connection conn = getRabbitConnection();
             Channel channel = conn.createChannel()) {

            channel.queueDeclare(queueName, true, false, false, null);

            while (true) {
                GetResponse response = channel.basicGet(queueName, true);
                if (response == null) break;

                String body = new String(response.getBody(), "UTF-8");
                Map<String, String> msg = parseJsonToMap(body);
                messages.add(msg);
            }

        } catch (IOException | TimeoutException e) {
            System.err.println("[ERRO] Falha no login/recuperação de mensagens de " + clientName + ": " + e.getMessage());
            throw new RemoteException("Erro ao recuperar mensagens offline do RabbitMQ: " + e.getMessage());
        }

        if (!messages.isEmpty()) {
            System.out.println("Entregando " + messages.size() + " mensagens offline para " + clientName);
        }
        return messages;
    }

    @Override
    public void logout(String clientName) throws RemoteException {
        String key = clientName.toLowerCase();
        if (onlineUsers.remove(key) != null) {
            System.out.println("[" + clientName + "] saiu.");
        }
    }

    @Override
    public Object[] getStatus(String contactName) throws RemoteException {
        String key = contactName.toLowerCase();
        IClientNode stub = onlineUsers.get(key);
        if (stub != null) {
            return new Object[]{Boolean.TRUE, stub};
        }
        return new Object[]{Boolean.FALSE, null};
    }

    @Override
    public void sendOfflineMessage(String sender, String target, String text, String time) throws RemoteException {
        String queueName = target.toLowerCase();

        String json = "{\"sender\":\"" + escapeJson(sender) + "\","
                    + "\"text\":\"" + escapeJson(text) + "\","
                    + "\"time\":\"" + escapeJson(time) + "\","
                    + "\"pending\":false}";

        try (Connection conn = getRabbitConnection();
             Channel channel = conn.createChannel()) {

            channel.queueDeclare(queueName, true, false, false, null);

            AMQP.BasicProperties props = new AMQP.BasicProperties.Builder()
                    .deliveryMode(2)
                    .build();

            channel.basicPublish("", queueName, props, json.getBytes("UTF-8"));
            System.out.println("Mensagem offline de " + sender + " guardada para " + target);

        } catch (IOException | TimeoutException e) {
            System.err.println("[ERRO] Falha ao enviar mensagem offline de " + sender + " para " + target + ": " + e.getMessage());
            throw new RemoteException("Erro ao salvar mensagem offline no RabbitMQ: " + e.getMessage());
        }
    }

    private Map<String, String> parseJsonToMap(String json) {
        Map<String, String> map = new LinkedHashMap<>();
        json = json.trim();
        if (json.startsWith("{")) json = json.substring(1);
        if (json.endsWith("}")) json = json.substring(0, json.length() - 1);

        int i = 0;
        while (i < json.length()) {
            while (i < json.length() && json.charAt(i) != '"') i++;
            if (i >= json.length()) break;
            i++;

            int keyStart = i;
            while (i < json.length() && json.charAt(i) != '"') i++;
            String key = json.substring(keyStart, i);
            i++;

            while (i < json.length() && json.charAt(i) != ':') i++;
            i++;

            while (i < json.length() && json.charAt(i) == ' ') i++;

            String value;
            if (i < json.length() && json.charAt(i) == '"') {
                i++;
                int valStart = i;
                while (i < json.length() && json.charAt(i) != '"') {
                    if (json.charAt(i) == '\\') i++;
                    i++;
                }
                value = json.substring(valStart, i).replace("\\\"", "\"").replace("\\\\", "\\");
                i++;
            } else {
                int valStart = i;
                while (i < json.length() && json.charAt(i) != ',' && json.charAt(i) != '}') i++;
                value = json.substring(valStart, i).trim();
            }

            map.put(key, value);
            while (i < json.length() && json.charAt(i) != '"' && json.charAt(i) != '}') i++;
        }
        return map;
    }

    private String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
