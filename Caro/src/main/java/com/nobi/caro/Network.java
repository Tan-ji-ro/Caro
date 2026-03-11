/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nobi.caro;

/**
 *
 * @author Admin
 */
import java.io.*;
import java.net.*;
import javax.swing.SwingUtilities;

public class Network {

    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;
    private final NetworkListener listener;
    private boolean running = false;

    public interface NetworkListener {

        void onMoveReceived(int index);

        void onResetReceived();

        void onConnectionStatus(String status);
    }

    public Network(NetworkListener listener) {
        this.listener = listener;
    }

    // Server start
    public void startServer(int port) {
        new Thread(() -> {
            try (ServerSocket serverSocket = new ServerSocket(port)) {
                listener.onConnectionStatus("Đang chờ đối thủ kết nối...");
                socket = serverSocket.accept();
                initStreams();
                listener.onConnectionStatus("Đã kết nối! Bạn đi trước (X)");
            } catch (IOException e) {
                listener.onConnectionStatus("Lỗi mở phòng: " + e.getMessage());
            }
        }).start();
    }

    // Server connection
    public void connect(String ip, int port) {
        new Thread(() -> {
            try {
                socket = new Socket(ip, port);
                initStreams();
                listener.onConnectionStatus("Đã kết nối! Đợi đối thủ đi...");
            } catch (IOException e) {
                listener.onConnectionStatus("Kết nối thất bại!");
            }
        }).start();
    }

    // Input stream initiation
    private void initStreams() throws IOException {
        out = new PrintWriter(socket.getOutputStream(), true);
        in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        running = true;
        startListening();
    }

    // Move listener
    private void startListening() {
        new Thread(() -> {
            try {
                String input;
                while (running && (input = in.readLine()) != null) {
                    final String data = input;
                    // Đảm bảo cập nhật giao diện trên luồng UI (Event Dispatch Thread)
                    SwingUtilities.invokeLater(() -> {
                        if (data.startsWith("MOVE:")) {
                            listener.onMoveReceived(Integer.parseInt(data.substring(5)));
                        } else if (data.equals("RESET")) {
                            listener.onResetReceived();
                        }
                    });
                }
            } catch (IOException e) {
                SwingUtilities.invokeLater(() -> listener.onConnectionStatus("Mất kết nối!"));
            }
        }).start();
    }

    // Network functions
    public void sendMove(int index) {
        if (out != null) {
            out.println("MOVE:" + index);
        }
    }

    public void sendReset() {
        if (out != null) {
            out.println("RESET");
        }
    }

    public void stop() {
        running = false;
        try {
            if (socket != null) {
                socket.close();
            }
            if (out != null) {
                out.close();
            }
            if (in != null) {
                in.close();
            }
        } catch (IOException e) {
            System.out.println(e);
        }
    }
}
