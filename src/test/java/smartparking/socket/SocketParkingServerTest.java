package smartparking.socket;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

class SocketParkingServerTest {
    @Test
    void repondAuxCommandesInconnuesEtSarreteProprement() throws Exception {
        try (SocketParkingServer server = new SocketParkingServer(0)) {
            AtomicReference<IOException> serverFailure = new AtomicReference<>();
            Thread serverThread = new Thread(() -> {
                try {
                    server.serve();
                } catch (IOException exception) {
                    serverFailure.set(exception);
                }
            }, "socket-protocol-test-server");
            serverThread.start();

            List<String> response;
            try {
                response = SocketParkingClient.sendCommand(
                        "127.0.0.1", server.getPort(), "UNKNOWN");
            } finally {
                server.close();
                serverThread.join(5_000);
            }

            assertEquals(List.of("ERROR|BAD_REQUEST|Commande inconnue."), response);
            assertFalse(serverThread.isAlive(), "Le serveur socket doit libérer son thread.");
            assertNull(serverFailure.get());
        }
    }
}
