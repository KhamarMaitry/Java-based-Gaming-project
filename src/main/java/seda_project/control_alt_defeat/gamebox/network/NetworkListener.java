package seda_project.control_alt_defeat.gamebox.network;

public interface NetworkListener {
    void onMessageReceived(NetworkMessage message);
    void onConnected();
    void onDisconnected();
}
