package smartparking.socket;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public final class SocketParkingServer implements AutoCloseable {
    public static final int DEFAULT_PORT = 5050;
    private static final int WORKER_COUNT = 8;
    private static final int QUEUE_CAPACITY = 32;
    private static final int READ_TIMEOUT_MILLIS = 10_000;
    private static final int MAX_REQUEST_LENGTH = 512;

    private final ServerSocket serverSocket;
    private final ParkingSocketCommandHandler commandHandler;
    private final ThreadPoolExecutor clientWorkers;
    private final Set<Socket> activeClients = ConcurrentHashMap.newKeySet();
    private volatile boolean running;

    public SocketParkingServer(int port) throws IOException {
        this(port, new ParkingSocketCommandHandler());
    }

    SocketParkingServer(int port, ParkingSocketCommandHandler commandHandler) throws IOException {
        this.commandHandler = commandHandler;
        this.serverSocket = new ServerSocket();
        serverSocket.setReuseAddress(true);
        serverSocket.bind(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), port));

        AtomicInteger threadNumber = new AtomicInteger();
        this.clientWorkers = new ThreadPoolExecutor(
                WORKER_COUNT,
                WORKER_COUNT,
                0L,
                TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(QUEUE_CAPACITY),
                task -> new Thread(task, "smartparking-socket-client-" + threadNumber.incrementAndGet()),
                new ThreadPoolExecutor.AbortPolicy());
    }

    public int getPort() {
        return serverSocket.getLocalPort();
    }

    public void serve() throws IOException {
        if (running) {
            throw new IllegalStateException("Le serveur socket est déjà démarré.");
        }
        running = true;
        while (running) {
            Socket client;
            try {
                client = serverSocket.accept();
            } catch (SocketException exception) {
                if (!running) {
                    break;
                }
                throw exception;
            }

            activeClients.add(client);
            try {
                clientWorkers.execute(() -> handleClient(client));
            } catch (RejectedExecutionException exception) {
                activeClients.remove(client);
                sendResponseAndClose(client, List.of("ERROR|BUSY|Serveur occupé.", "END"));
            }
        }
    }

    @Override
    public void close() {
        running = false;
        try {
            serverSocket.close();
        } catch (IOException exception) {
            System.err.println("Impossible de fermer le serveur socket : " + exception.getMessage());
        }

        for (Socket client : activeClients) {
            closeClient(client);
        }
        clientWorkers.shutdownNow();
        try {
            if (!clientWorkers.awaitTermination(5, TimeUnit.SECONDS)) {
                System.err.println("Certains traitements socket ne se sont pas arrêtés à temps.");
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }

    private void handleClient(Socket client) {
        try (client;
             BufferedReader reader = new BufferedReader(
                     new InputStreamReader(client.getInputStream(), StandardCharsets.UTF_8));
             BufferedWriter writer = new BufferedWriter(
                     new OutputStreamWriter(client.getOutputStream(), StandardCharsets.UTF_8))) {
            client.setSoTimeout(READ_TIMEOUT_MILLIS);

            String request;
            try {
                request = reader.readLine();
            } catch (SocketTimeoutException exception) {
                writeResponse(writer, List.of("ERROR|TIMEOUT|Aucune commande reçue.", "END"));
                return;
            }

            if (request != null && request.length() > MAX_REQUEST_LENGTH) {
                writeResponse(writer, List.of("ERROR|BAD_REQUEST|Commande trop longue.", "END"));
                return;
            }
            List<String> response = new ArrayList<>(commandHandler.handle(request));
            response.add("END");
            writeResponse(writer, response);
        } catch (IOException exception) {
            System.err.println("Connexion socket interrompue : " + exception.getMessage());
        } finally {
            activeClients.remove(client);
        }
    }

    private void sendResponseAndClose(Socket client, List<String> response) {
        try (client;
             BufferedWriter writer = new BufferedWriter(
                     new OutputStreamWriter(client.getOutputStream(), StandardCharsets.UTF_8))) {
            writeResponse(writer, response);
        } catch (IOException exception) {
            System.err.println("Impossible de répondre au client socket : " + exception.getMessage());
        }
    }

    private void writeResponse(BufferedWriter writer, List<String> response) throws IOException {
        for (String line : response) {
            writer.write(line);
            writer.newLine();
        }
        writer.flush();
    }

    private void closeClient(Socket client) {
        try {
            client.close();
        } catch (IOException exception) {
            System.err.println("Impossible de fermer un client socket : " + exception.getMessage());
        }
    }

    public static void main(String[] args) throws IOException {
        int port = args.length == 0 ? DEFAULT_PORT : Integer.parseInt(args[0]);
        try (SocketParkingServer server = new SocketParkingServer(port)) {
            Runtime.getRuntime().addShutdownHook(new Thread(server::close, "smartparking-socket-shutdown"));
            System.out.println("Serveur SmartParking à l'écoute sur 127.0.0.1:" + server.getPort());
            server.serve();
        }
    }
}
