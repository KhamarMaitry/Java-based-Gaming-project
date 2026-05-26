package seda_project.control_alt_defeat.gamebox.tetris.network;

import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.ServerSocket;
import java.net.Socket;

public class TetrisNetworkManager {
    private ServerSocket serverSocket;
    private Socket socket;
    private ObjectOutputStream out;
    private ObjectInputStream in;
    private boolean isHost;
    private Thread listenThread;
    public java.util.function.Consumer<Object> onMessageReceived;
    public java.util.function.Consumer<String> onDisconnect;

    public int startHosting() throws Exception {
        serverSocket = new ServerSocket(0);
        return serverSocket.getLocalPort();
    }

    public void waitForConnection() throws Exception {
        socket = serverSocket.accept();
        isHost = true;
        setupStreams();
    }

    public void joinGame(String ip, int port) throws Exception {
        socket = new Socket(ip, port);
        isHost = false;
        setupStreams();
    }

    private void setupStreams() throws Exception {
        out = new ObjectOutputStream(socket.getOutputStream());
        out.flush(); // Prevent deadlock
        in = new ObjectInputStream(socket.getInputStream());
        listenThread = new Thread(() -> {
            try {
                while (true) {
                    Object msg = in.readObject();
                    if (onMessageReceived != null) {
                        javafx.application.Platform.runLater(() -> onMessageReceived.accept(msg));
                    }
                }
            } catch (Exception e) {
                if (onDisconnect != null) {
                    javafx.application.Platform.runLater(() -> onDisconnect.accept(e.getMessage()));
                }
            }
        });
        listenThread.setDaemon(true);
        listenThread.start();
    }

    public void send(Object msg) {
        if (out == null) return;
        try {
            out.writeObject(msg);
            out.flush();
            out.reset();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    public void close() {
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (Exception e) {}
        try {
            if (socket != null) socket.close();
        } catch (Exception e) {}
    }


}
