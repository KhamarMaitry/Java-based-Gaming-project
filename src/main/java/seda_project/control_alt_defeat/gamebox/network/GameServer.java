package seda_project.control_alt_defeat.gamebox.network;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.ServerSocket;
import java.net.Socket;

public class GameServer implements NetworkManager {
    private static final Logger logger = LoggerFactory.getLogger(GameServer.class);
    
    private final int port;
    private NetworkListener listener;
    
    private ServerSocket serverSocket;
    private Socket clientSocket;
    private ObjectOutputStream out;
    private ObjectInputStream in;
    private Thread serverThread;
    
    private boolean isRunning = false;
    private boolean isConnected = false;

    public GameServer(int port) {
        this.port = port;
    }

    @Override
    public void setListener(NetworkListener listener) {
        this.listener = listener;
    }

    @Override
    public boolean isServer() {
        return true;
    }

    @Override
    public boolean isConnected() {
        return isConnected;
    }

    @Override
    public void start() {
        isRunning = true;
        serverThread = new Thread(() -> {
            try {
                serverSocket = new ServerSocket(port);
                logger.info("Server started on port " + port + ". Waiting for client...");
                
                clientSocket = serverSocket.accept();
                logger.info("Client connected: " + clientSocket.getInetAddress());
                
                out = new ObjectOutputStream(clientSocket.getOutputStream());
                in = new ObjectInputStream(clientSocket.getInputStream());
                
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
                    logger.error("Server network error", e);
                    handleDisconnect();
                }
            }
        });
        serverThread.start();
    }

    @Override
    public void stop() {
        isRunning = false;
        isConnected = false;
        try {
            if (out != null) out.close();
            if (in != null) in.close();
            if (clientSocket != null) clientSocket.close();
            if (serverSocket != null) serverSocket.close();
        } catch (IOException e) {
            logger.error("Error closing server", e);
        }
    }

    @Override
    public void sendMessage(NetworkMessage message) {
        if (isConnected && out != null) {
            try {
                out.writeObject(message);
                out.flush();
                out.reset(); // Avoid memory leaks with repeated GameState sends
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
