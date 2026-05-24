package com.build.ecom.server;

import com.build.ecom.common.dto.Request;
import com.build.ecom.common.dto.Response;
import com.build.ecom.server.handler.RequestRouter;
import com.build.ecom.server.network.ClientConnectionManager;
import com.build.ecom.server.network.ClientSession;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.Socket;
import java.util.UUID;

/**
 * Xử lý một client kết nối trong một thread riêng.
 * Đọc request JSON từ socket, dispatch qua RequestRouter, gửi response về.
 */
public class ClientHandler implements Runnable {

    private final Socket socket;
    private final String clientId;
    private ClientSession session;
    private final ObjectMapper mapper = new ObjectMapper();
    private final RequestRouter router = new RequestRouter();

    public ClientHandler(Socket socket) {
        this.socket = socket;
        this.clientId = UUID.randomUUID().toString().substring(0, 8);
    }

    @Override
    public void run() {
        try {
            // Tạo session
            session = new ClientSession(clientId, socket);
            ClientConnectionManager.getInstance().registerSession(clientId, session);

            // BufferedReader để đọc JSON từng dòng
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(socket.getInputStream()));

            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) continue;

                Request request = null;
                try {
                    // Parse request
                    request = mapper.readValue(line, Request.class);

                    // Route và xử lý
                    Response response = router.route(request, session);

                    // Copy requestId từ Request sang Response để client định tuyến đúng
                    response.setRequestId(request.getRequestId());

                    // Gửi response
                    String responseJson = mapper.writeValueAsString(response);
                    session.send(responseJson);

                } catch (Exception e) {
                    System.err.println("[CLIENT " + clientId + "] Parse error: " + e.getMessage());
                    Response errResp = Response.error("Invalid request: " + e.getMessage());
                    errResp.setRequestId(request != null ? request.getRequestId() : null);
                    session.send(mapper.writeValueAsString(errResp));
                }
            }

        } catch (Exception e) {
            if (socket.isConnected() && !socket.isClosed()) {
                System.err.println("[CLIENT " + clientId + "] Connection error: " + e.getMessage());
            }
        } finally {
            // Cleanup khi client ngắt kết nối
            System.out.println("[SERVER] Client disconnected: " + clientId);
            ClientConnectionManager.getInstance().removeSession(clientId);
            if (session != null) session.close();
        }
    }
}