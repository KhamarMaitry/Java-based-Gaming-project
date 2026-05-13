package seda_project.control_alt_defeat.gamebox.tetris.network;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.util.function.Consumer;

public class NetworkDiscovery {
    private static final int DISCOVERY_PORT = 8888;
    private boolean isBroadcasting = false;
    private boolean isListening = false;
    private DatagramSocket broadcastSocket;
    private DatagramSocket listenSocket;

    public static class HostInfo {
        public String hostName;
        public String ipAddress;
        public int tcpPort;
        @Override
        public String toString() { return hostName + " (" + ipAddress + ")"; }
    }

    public void startBroadcasting(String hostName, int tcpPort) {
        if (isBroadcasting) return;
        isBroadcasting = true;
        new Thread(() -> {
            try {
                broadcastSocket = new DatagramSocket();
                broadcastSocket.setBroadcast(true);
                String message = "TETRIS_HOST:" + hostName + ":" + tcpPort;
                byte[] buffer = message.getBytes();
                while (isBroadcasting) {
                    try {
                        DatagramPacket packet = new DatagramPacket(buffer, buffer.length, InetAddress.getByName("255.255.255.255"), DISCOVERY_PORT);
                        broadcastSocket.send(packet);
                    } catch (Exception e) {}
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
                    DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                    listenSocket.receive(packet);
                    String message = new String(packet.getData(), 0, packet.getLength());
                    if (message.startsWith("TETRIS_HOST:")) {
                        String[] parts = message.split(":");
                        if (parts.length == 3) {
                            HostInfo info = new HostInfo();
                            info.hostName = parts[1];
                            info.tcpPort = Integer.parseInt(parts[2].trim());
                            info.ipAddress = packet.getAddress().getHostAddress();
                            onHostFound.accept(info);
                        }
                    }
                }
            } catch (Exception e) {
                // Socket closed or error
            }
        }).start();
    }

    public void stopListening() {
        isListening = false;
        if (listenSocket != null && !listenSocket.isClosed()) listenSocket.close();
    }
}
