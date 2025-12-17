import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.io.File;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;

public class Router {
    private static final Map<String, InetSocketAddress> macTable = new HashMap<>();
    static File json = new File("config.json");

    private final List<InetSocketAddress> neighbors = new ArrayList<>();
    static String jsonString;

    static {
        try {
            jsonString = Files.readString(json.toPath());
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private static String sourceIP;
    private static String destIP;
    private static String sourceMac;
    private static String destMac;
    private static int destPort;
    private static String message;
    static JsonParser parser = new JsonParser(jsonString);

    public static void main(String[] args) throws IOException {
        Router router = new Router();
        String name = args[0];
        int port = Integer.parseInt(args[1]);
        System.out.println(router.parser.getIP(name));
        router.findNeighbors(name);
        listen(port, name);
    }

    public static void send(byte[] message, InetSocketAddress neighbor) {
        try (DatagramSocket socket = new DatagramSocket()) {
            DatagramPacket packet = new DatagramPacket(message, message.length, neighbor.getAddress(), neighbor.getPort());
            socket.send(packet);
            System.out.println("Frame sent to " + neighbor);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public static void listen(int port, String switchName) {
        try (DatagramSocket receiverSocket = new DatagramSocket(port)) {
            DatagramPacket receivedPacket = new DatagramPacket(new byte[1024], 1024);
            while (true) {
                receiverSocket.receive(receivedPacket);
                byte[] hostMessage = Arrays.copyOf(
                        receivedPacket.getData(),
                        receivedPacket.getLength()

                );
                InetSocketAddress senderAddress = new InetSocketAddress(receivedPacket.getAddress(), receivedPacket.getPort());
                break;

            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void processFrame(byte[] hostMessage, InetSocketAddress senderAddress) {
        String stringHost = new String(hostMessage, StandardCharsets.UTF_8);
        String[] parts = stringHost.split("\\|");

        sourceIP = parts[0];
        destIP = parts[1];
        sourceMac = parts[2];
        destMac = parts[3];
        message = parts[4];

        macTable.put(sourceMac, senderAddress);
        System.out.println("Source MAC learned: " + sourceMac + " -> " + senderAddress);

        if (macTable.containsKey(destMac)) {
            InetSocketAddress destAddress = macTable.get(destMac);
            send(hostMessage, destAddress);
        }
    }
   
    public void findNeighbors(String switchName) {
        try {
            JsonElement neighborElement = JsonParser.getNodeNeighbor(switchName);

            if (neighborElement.isJsonPrimitive() && neighborElement.getAsJsonPrimitive().isString()) {
                String neighborName = neighborElement.getAsString();
                String ip = parser.getIP(neighborName);
                int port = Integer.parseInt(parser.getPort(neighborName));
                neighbors.add(new InetSocketAddress(ip, port));
            } else if (neighborElement.isJsonArray()) {
                JsonArray neighborArray = neighborElement.getAsJsonArray();
                for (JsonElement element : neighborArray) {
                    String neighborName = element.getAsString();
                    String ip = parser.getIP(neighborName);
                    int port = Integer.parseInt(parser.getPort(neighborName));
                    neighbors.add(new InetSocketAddress(ip, port));
                }
            } else if (neighborElement.isJsonObject()) {
                JsonObject neighborObject = neighborElement.getAsJsonObject();
                for (String key : neighborObject.keySet()) {
                    String neighborName = neighborObject.get(key).getAsString();
                    String ip = parser.getIP(neighborName);
                    int port = Integer.parseInt(parser.getPort(neighborName));
                    neighbors.add(new InetSocketAddress(ip, port));
                }
            } else {
                System.err.println("Error: 'neighbors' is not in a recognizable format");
                return;
            }

            System.out.println("Neighbors for " + switchName + ": " + neighbors);

        } catch (Exception e) {
            System.err.println("Error parsing neighbors: " + e.getMessage());
            e.printStackTrace();
        }
    }


}
