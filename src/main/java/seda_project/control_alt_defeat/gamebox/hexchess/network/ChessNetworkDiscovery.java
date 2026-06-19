package seda_project.control_alt_defeat.gamebox.hexchess.network;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.util.function.Consumer;

public class ChessNetworkDiscovery {

    private static final int DISCOVERY_PORT   = 8889;
    private static final String CHESS_PREFIX  = "CHESS_HOST:";

    private boolean isBroadcasting = false;
    private boolean isListening    = false;
    private DatagramSocket broadcastSocket;
    private DatagramSocket listenSocket;

    public static class HostInfo {
        public String hostName;
        public String ipAddress;
        public int    tcpPort;

        @Override
        public String toString() {
            return hostName + " (" + ipAddress + ")";
        }
    }

    public void startBroadcasting(String hostName, int tcpPort) {
        if (isBroadcasting) return;
        isBroadcasting = true;
        new Thread(() -> {
            try {
                broadcastSocket = new DatagramSocket();
                broadcastSocket.setBroadcast(true);
                String message = CHESS_PREFIX + hostName + ":" + tcpPort;
                byte[] buffer  = message.getBytes();
                while (isBroadcasting) {
                    try {
                        DatagramPacket pkt = new DatagramPacket(
                                buffer, buffer.length,
                                InetAddress.getByName("255.255.255.255"),
                                DISCOVERY_PORT);
                        broadcastSocket.send(pkt);
                    } catch (Exception ignored) {}
                    Thread.sleep(1500);
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    public void stopBroadcasting() {
        isBroadcasting = false;
        if (broadcastSocket != null && !broadcastSocket.isClosed()) broadcastSocket.close();
    }

    public void startListening(Consumer<HostInfo> onHostFound) {
        if (isListening) return;
        isListening = true;
        new Thread(() -> {
            try {
                listenSocket = new DatagramSocket(DISCOVERY_PORT);
                byte[] buffer = new byte[1024];
                while (isListening) {
                    DatagramPacket pkt = new DatagramPacket(buffer, buffer.length);
                    listenSocket.receive(pkt);
                    String message = new String(pkt.getData(), 0, pkt.getLength());
                    if (message.startsWith(CHESS_PREFIX)) {
                        String[] parts = message.split(":");
                        if (parts.length == 3) {
                            HostInfo info    = new HostInfo();
                            info.hostName    = parts[1];
                            info.tcpPort     = Integer.parseInt(parts[2].trim());
                            info.ipAddress   = pkt.getAddress().getHostAddress();
                            onHostFound.accept(info);
                        }
                    }
                }
            } catch (Exception ignored) {}
        }).start();
    }

    public void stopListening() {
        isListening = false;
        if (listenSocket != null && !listenSocket.isClosed()) listenSocket.close();
    }
}
