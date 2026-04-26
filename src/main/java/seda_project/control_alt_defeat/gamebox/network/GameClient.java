package seda_project.control_alt_defeat.gamebox.network;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

public class GameClient implements NetworkManager {
    private static final Logger logger = LoggerFactory.getLogger(GameClient.class);
    
    private final String host;
    private final int port;
    private NetworkListener listener;
    
    private Socket socket;
    private ObjectOutputStream out;
    private ObjectInputStream in;
    private Thread clientThread;
    
    private boolean isRunning = false;
    private boolean isConnected = false;

    public GameClient(String host, int port) {
        this.host = host;
        this.port = port;
    }

    @Override
    public void setListener(NetworkListener listener) {
        this.listener = listener;
    }

    @Override
    public boolean isServer() {
        return false;
    }

    @Override
    public boolean isConnected() {
        return isConnected;
    }

    @Override
    public void start() {
        isRunning = true;
        clientThread = new Thread(() -> {
            try {
                logger.info("Connecting to server at " + host + ":" + port);
                socket = new Socket(host, port);
                
                out = new ObjectOutputStream(socket.getOutputStream());
                in = new ObjectInputStream(socket.getInputStream());
                
                isConnected = true;
                if (listener != null) {
                    listener.onConnected();
                }
                
                while (isRunning) {
                    try {
                        Object obj = in.readObject();
                        if (obj instanceof NetworkMessage && listener != null) {
                            listener.onMessageReceived((NetworkMessage) obj);
                        }
                    } catch (ClassNotFoundException e) {
                        logger.error("Unknown object received", e);
                    }
                }
            } catch (IOException e) {
                if (isRunning) {
                    logger.error("Client network error", e);
                    handleDisconnect();
                }
            }
        });
        clientThread.start();
    }

    @Override
    public void stop() {
        isRunning = false;
        isConnected = false;
        try {
            if (out != null) out.close();
            if (in != null) in.close();
            if (socket != null) socket.close();
        } catch (IOException e) {
            logger.error("Error closing client", e);
        }
    }

    @Override
    public void sendMessage(NetworkMessage message) {
        if (isConnected && out != null) {
            try {
                out.writeObject(message);
                out.flush();
                out.reset(); // Avoid memory leaks with repeated objects
            } catch (IOException e) {
                logger.error("Failed to send message", e);
                handleDisconnect();
            }
        }
    }
    
    private void handleDisconnect() {
        isConnected = false;
        if (listener != null) {
            listener.onDisconnected();
        }
    }
}
