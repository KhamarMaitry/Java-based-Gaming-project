package seda_project.control_alt_defeat.gamebox.network;

public interface NetworkManager {
    void start();
    void stop();
    void sendMessage(NetworkMessage message);
    void setListener(NetworkListener listener);
    boolean isServer();
    boolean isConnected();
}
