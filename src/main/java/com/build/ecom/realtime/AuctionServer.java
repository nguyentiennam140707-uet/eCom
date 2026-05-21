package com.build.ecom.realtime;

import com.build.ecom.Services.DatabaseService;
import com.google.gson.Gson;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * TCP socket server for real-time auction updates.
 *
 * <h2>Architecture</h2>
 * <ul>
 *   <li>Listens on port {@value #DEFAULT_PORT} (configurable).</li>
 *   <li>Spawns a {@link ClientHandler} on a cached thread-pool for each
 *       connecting client.</li>
 *   <li>Maintains a thread-safe registry of active handlers using
 *       {@link ConcurrentHashMap} so any handler can trigger a broadcast
 *       that reaches every connected client instantly.</li>
 * </ul>
 *
 * <h2>Quick start</h2>
 * <pre>{@code
 *   // From command line:
 *   java com.build.ecom.realtime.AuctionServer
 *
 *   // Or programmatically:
 *   new Thread(() -> new AuctionServer(8080).start()).start();
 * }</pre>
 */
public class AuctionServer {

    public static final int DEFAULT_PORT = 8080;

    private final int port;
    private final ConcurrentHashMap<String, ClientHandler> clients = new ConcurrentHashMap<>();
    private final ExecutorService threadPool = Executors.newCachedThreadPool();
    private final Gson gson = new Gson();
    private volatile boolean running = true;

    public AuctionServer() {
        this(DEFAULT_PORT);
    }

    public AuctionServer(int port) {
        this.port = port;
    }

    // ── Lifecycle ────────────────────────────────────────────────────────────

    /**
     * Opens the server socket and enters the accept loop.
     * This method blocks the calling thread; run it on a dedicated thread
     * or use {@link #main(String[])} directly.
     */
    public void start() {
        // Initialize the database schema (idempotent)
        DatabaseService.initializeDatabase();

        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("═══════════════════════════════════════════════");
            System.out.println("  🚀 AuctionServer listening on port " + port);
            System.out.println("═══════════════════════════════════════════════");

            while (running) {
                Socket clientSocket = serverSocket.accept();
                ClientHandler handler = new ClientHandler(clientSocket, this);
                threadPool.execute(handler);
            }
        } catch (IOException e) {
            if (running) {
                System.err.println("❌ Server error: " + e.getMessage());
                e.printStackTrace();
            }
        } finally {
            shutdown();
        }
    }

    /**
     * Gracefully shuts down the server and disconnects all clients.
     */
    public void shutdown() {
        running = false;
        threadPool.shutdownNow();
        clients.clear();
        System.out.println("🛑 AuctionServer shut down.");
    }

    // ── Client registry ──────────────────────────────────────────────────────

    /**
     * Called by {@link ClientHandler} when a new connection is established.
     */
    public void registerClient(String clientId, ClientHandler handler) {
        clients.put(clientId, handler);
        System.out.println("📋 Active clients: " + clients.size());
    }

    /**
     * Called by {@link ClientHandler} when the connection is closed.
     */
    public void unregisterClient(String clientId) {
        clients.remove(clientId);
        System.out.println("📋 Active clients: " + clients.size());
    }

    // ── Broadcasting ─────────────────────────────────────────────────────────

    /**
     * Sends a {@link SocketMessage} to <strong>every</strong> connected client.
     *
     * <p>Iteration over {@link ConcurrentHashMap#values()} is safe even if
     * clients connect or disconnect mid-broadcast.</p>
     */
    public void broadcast(SocketMessage msg) {
        for (ClientHandler handler : clients.values()) {
            try {
                handler.send(msg);
            } catch (Exception e) {
                System.err.println("⚠️  Failed to send to " + handler.getClientId()
                        + ": " + e.getMessage());
            }
        }
    }

    /**
     * Sends a {@link SocketMessage} to every connected client
     * <em>except</em> the one identified by {@code excludeId}.
     */
    public void broadcastExcept(SocketMessage msg, String excludeId) {
        for (var entry : clients.entrySet()) {
            if (!entry.getKey().equals(excludeId)) {
                try {
                    entry.getValue().send(msg);
                } catch (Exception e) {
                    System.err.println("⚠️  Failed to send to " + entry.getKey()
                            + ": " + e.getMessage());
                }
            }
        }
    }

    /**
     * Returns the number of currently connected clients.
     */
    public int getClientCount() {
        return clients.size();
    }

    // ── Entry point ──────────────────────────────────────────────────────────

    /**
     * Stand-alone launcher. Run with:
     * <pre>
     *   mvn compile exec:java -Dexec.mainClass="com.build.ecom.realtime.AuctionServer"
     * </pre>
     * Optional first argument overrides the default port.
     */
    public static void main(String[] args) {
        int port = DEFAULT_PORT;
        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                System.err.println("Invalid port, using default " + DEFAULT_PORT);
            }
        }
        new AuctionServer(port).start();
    }
}
