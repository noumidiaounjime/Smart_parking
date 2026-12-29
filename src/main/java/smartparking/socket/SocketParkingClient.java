package smartparking.socket;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.StringJoiner;

public final class SocketParkingClient {
    private static final int CONNECT_TIMEOUT_MILLIS = 3_000;
    private static final int READ_TIMEOUT_MILLIS = 15_000;

    private SocketParkingClient() {
    }

    public static List<String> sendCommand(String host, int port, String command) throws IOException {
        if (command == null || command.isBlank()) {
            throw new IllegalArgumentException("La commande ne peut pas être vide.");
        }

        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), CONNECT_TIMEOUT_MILLIS);
            socket.setSoTimeout(READ_TIMEOUT_MILLIS);
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                 BufferedWriter writer = new BufferedWriter(
                         new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8))) {
                writer.write(command);
                writer.newLine();
                writer.flush();

                List<String> response = new ArrayList<>();
                String line;
                while ((line = reader.readLine()) != null) {
                    if ("END".equals(line)) {
                        return List.copyOf(response);
                    }
                    response.add(line);
                }
                throw new IOException("Le serveur a fermé la connexion sans envoyer END.");
            }
        }
    }

    public static void main(String[] args) throws IOException {
        if (args.length < 3) {
            throw new IllegalArgumentException(
                    "Usage : SocketParkingClient <hôte> <port> <commande> [argument]");
        }

        int port = Integer.parseInt(args[1]);
        StringJoiner command = new StringJoiner(" ");
        for (int index = 2; index < args.length; index++) {
            command.add(args[index]);
        }

        for (String line : sendCommand(args[0], port, command.toString())) {
            System.out.println(line);
        }
    }
}
