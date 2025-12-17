public class HostMain {
    public static void main(String[] args) {
        if (args.length < 4) {
            System.out.println("Usage: java Main <hostId> <virtualIp> <neighborIP> <neighborPort>");
            System.out.println("Example: java Main Host1 192.168.1.1 192.168.1.2 8080");
            return;
        }

        String hostId = args[0];
        String virtualIp = args[1];
        String sourceMac = args[2];
        String destinationMac = args[3];
        String neighborIP = args[4];
        int neighborPort;

        try {
            neighborPort = Integer.parseInt(args[5]);
        } catch (NumberFormatException e) {
            System.out.println("Invalid port number.");
            return;
        }

        VirtualHost host = new VirtualHost(hostId, virtualIp, sourceMac, destinationMac);
        host.setNeighborSwitch(neighborIP, neighborPort);
        host.startListening();

        try {
            host.sendFrame();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    //use parser to find dv based on hops between sending and receiving
}
