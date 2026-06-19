package seda_project.control_alt_defeat.gamebox.hexchess.network;

import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.ServerSocket;
import java.net.Socket;

public class ChessNetworkManager {

    private ServerSocket serverSocket;
    private Socket socket;
    private ObjectOutputStream out;
    private ObjectInputStream in;
    private Thread listenThread;

    public java.util.function.Consumer<Object> onMessageReceived;
    public java.util.function.Consumer<String>  onDisconnect;

    public int startHosting() throws Exception {
        serverSocket = new ServerSocket(0); // OS picks a free port
        return serverSocket.getLocalPort();
    }

    public void waitForConnection() throws Exception {
        socket = serverSocket.accept();
        setupStreams();
    }

    public void joinGame(String ip, int port) throws Exception {
        socket = new Socket(ip, port);
        setupStreams();
    }

    private void setupStreams() throws Exception {
        out = new ObjectOutputStream(socket.getOutputStream());
        out.flush();
        in  = new ObjectInputStream(socket.getInputStream());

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
        try { if (serverSocket != null && !serverSocket.isClosed()) serverSocket.close(); } catch (Exception ignored) {}
        try { if (socket    != null && !socket.isClosed())    socket.close();    } catch (Exception ignored) {}
    }
}
