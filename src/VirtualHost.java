import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;
public class VirtualHost {
    private final String hostId;
    private final String virtualIp;
    private InetSocketAddress neighborSwitch;
    private String sourceMac;
    private String destinationMac;

    public VirtualHost(String hostId, String virtualIp, String sourceMac, String destinationMac) {
        this.hostId = hostId;
        this.virtualIp = hostId;
        this.sourceMac = sourceMac;
        this.destinationMac = destinationMac;
    }



    public void setNeighborSwitch(String ip, int port) {
        this.neighborSwitch = new InetSocketAddress(ip, port);
    }

    public void sendFrame() throws Exception {
        Scanner scanner = new Scanner(System.in);

        while (true) {
            // Prompt user for destination virtual IP address
            System.out.print("Enter destination virtual IP (or 'exit' to quit): ");
            String destinationIp = scanner.nextLine().trim();
            if (destinationIp.equalsIgnoreCase("exit")) break;
            //new
            System.out.print("Enter destination MAC address (or 'exit' to quit): ");
            String destinationMac = scanner.nextLine().trim();
            if (destinationMac.equalsIgnoreCase("exit")) break;

            // Prompt the user for the message
            System.out.print("Enter message: ");
            String message = scanner.nextLine().trim();

            // Build and send the frame
            String frame = buildFrame(virtualIp, destinationIp, sourceMac, destinationMac, message);

            try (DatagramSocket socket = new DatagramSocket()) {
                byte[] data = frame.getBytes(StandardCharsets.UTF_8);
                DatagramPacket packet = new DatagramPacket(data, data.length, neighborSwitch.getAddress(), neighborSwitch.getPort());
                socket.send(packet);
                System.out.println("Frame sent to " + neighborSwitch);
            }
        }

        scanner.close();
    }

    public void startListening() {
        new Thread(() -> {
            try (DatagramSocket socket = new DatagramSocket(3008)) {
                byte[] buffer = new byte[1024];

                while (true) {
                    DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                    socket.receive(packet);
                    processFrame(new String(packet.getData(), 0, packet.getLength(), StandardCharsets.UTF_8));
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    //changed
    private String buildFrame(String sourceIp, String destinationIp, String sourceMac, String destinationMac, String payload) {
        return sourceIp + "|" + destinationIp + "|" + sourceMac + "|" + destinationMac + "|" + payload;
    }

    private void processFrame(String frame) {
        String[] parts = frame.split("\\|");
        if (parts.length != 5) {
            System.out.println("Invalid frame received: " + frame);
            return;
        }

        String sourceIp = parts[0];
        String destinationIp = parts[1];
        String sourceMac = parts[2];
        String DestinationMac = parts[3];
        String message = parts[4];

        if (DestinationMac.equals(hostId)) {
            System.out.println("Message received from " + sourceIp + ": " + message);
        } else {
            System.out.println("Frame ignored (not for this host). ");
        }
    }
}
