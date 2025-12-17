import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;
import java.io.File;

public class Switch {
    static String sourceMac = "";
    static String destinationMac = "";
    static String message = "";
    private final List<InetSocketAddress> neighbors = new ArrayList<>();
    private static final Map<String, InetSocketAddress> macTable = new HashMap<>();
    static File json = new File("config.json");
    static String jsonString;
    static byte[] lastMessage = "test".getBytes();

    static {
        try {
            jsonString = Files.readString(json.toPath());
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    static JsonParser parser = new JsonParser(jsonString);


    public Switch() throws IOException {
    }


    public static void main(String[] args) throws IOException {
        Switch main = new Switch();
        String switchName = args[0];
        int port = Integer.parseInt(args[1]);
        System.out.println(main.parser.getIP(switchName));
        main.findNeighbors(switchName);
        while(true){
            listen(port, switchName);
        }
    }

    public static void listen(int port, String switchName){
        try (DatagramSocket receiverSocket = new DatagramSocket(port)) {
            DatagramPacket receivedPacket = new DatagramPacket(new byte[1024], 1024);
            InetSocketAddress senderAddress;
            byte[] hostMessage;
            while (true) {
                receiverSocket.receive(receivedPacket);
                hostMessage = Arrays.copyOf(
                        receivedPacket.getData(),
                        receivedPacket.getLength()
                );
                senderAddress = new InetSocketAddress(receivedPacket.getAddress(), receivedPacket.getPort());
                break;
            }
            if (hostMessage != lastMessage){
                processFrame(hostMessage, senderAddress, switchName);
            }
            lastMessage = Arrays.copyOf(hostMessage, hostMessage.length);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void processFrame(byte[] hostMessage, InetSocketAddress senderAddress, String switchName) {
        String stringHost = new String(hostMessage, StandardCharsets.UTF_8);
        String[] parts = stringHost.split("\\|");

        sourceMac = parts[2];
        destinationMac = parts[3];
        message = parts[4];

        macTable.put(sourceMac, senderAddress);
        System.out.println("Source MAC learned: " + sourceMac + " -> " + senderAddress);

        if (macTable.containsKey(destinationMac)) {
            InetSocketAddress destAddress = macTable.get(destinationMac);
            send(hostMessage, destAddress);
        } else {
            flood(hostMessage, senderAddress, switchName);
        }
    }

    public static void send(byte[] hostMessage, InetSocketAddress neighbor) {
        try (DatagramSocket socket = new DatagramSocket()) {
            DatagramPacket packet = new DatagramPacket(hostMessage, hostMessage.length, neighbor.getAddress(), neighbor.getPort());
            socket.send(packet);
            System.out.println("Frame sent to " + neighbor);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public static void flood(byte[] hostMessage, InetSocketAddress senderAddress, String switchName) {
        System.out.println("Flooding frame: " + new String(hostMessage, StandardCharsets.UTF_8));

        JsonElement neighborElement = JsonParser.getNodeNeighbor(switchName);

        if (neighborElement.isJsonArray()) {
            JsonArray neighbors = neighborElement.getAsJsonArray();
            for (JsonElement neighbor : neighbors) {
                String neighborName = neighbor.getAsString();
                String ip = parser.getIP(neighborName);
                int port = Integer.parseInt(parser.getPort(neighborName));
                InetSocketAddress neighborAdd = new InetSocketAddress(ip, port);

                if (!neighborAdd.equals(senderAddress)) {
                    send(hostMessage, neighborAdd);
                }
            }
        } else if (neighborElement.isJsonPrimitive() && neighborElement.getAsJsonPrimitive().isString()) {
            String neighborName = neighborElement.getAsString();
            String ip = parser.getIP(neighborName);
            int port = Integer.parseInt(parser.getPort(neighborName));
            InetSocketAddress neighborAdd = new InetSocketAddress(ip, port);

            if (!neighborAdd.equals(senderAddress)) {
                send(hostMessage, neighborAdd);
            }
        } else {
            System.err.println("Error: 'neighbors' is neither a JsonArray nor a JsonPrimitive");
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