package smartparking.integration;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import smartparking.enums.EtatPlace;
import smartparking.enums.StatutStationnement;
import smartparking.enums.TypePlace;
import smartparking.enums.TypeVehicule;
import smartparking.exception.PlaceIndisponibleException;
import smartparking.exception.StationnementActifException;
import smartparking.exception.VehiculeIntrouvableException;
import smartparking.model.Stationnement;
import smartparking.service.StationnementService;
import smartparking.socket.SocketParkingClient;
import smartparking.socket.SocketParkingServer;

import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class SupabaseEntreeIntegrationTest extends SupabaseIntegrationSupport {
    private final StationnementService service = new StationnementService();

    @BeforeAll
    void initializeDatabase() throws Exception {
        createIsolatedSupabaseSchema();
    }

    @AfterAll
    void cleanDatabase() throws SQLException {
        removeIsolatedSupabaseSchema();
    }

    @Test
    void t01_entreeValidePersisteLaSessionEtOccupeLaPlace() throws Exception {
        long parkingId = createParking("T01", 1);
        long placeId = createPlace(parkingId, 1, TypePlace.STANDARD, EtatPlace.LIBRE);
        long vehicleId = createVehicle("T01-VALID", TypeVehicule.NON_ELECTRIQUE, false);

        Stationnement session = service.enregistrerEntree("T01-VALID", parkingId);

        assertEquals(StatutStationnement.ACTIF, session.getStatut());
        assertEquals(placeId, session.getPlaceId());
        assertEquals(EtatPlace.OCCUPEE, placeState(placeId));
        assertEquals(1, activeSessionCount(vehicleId));
    }

    @Test
    void t02_vehiculeInconnuEstRefuse() throws Exception {
        long parkingId = createParking("T02", 1);

        assertThrows(VehiculeIntrouvableException.class,
                () -> service.enregistrerEntree("T02-UNKNOWN", parkingId));
        assertEquals(0, sessionCount());
    }

    @Test
    void t03_deuxiemeEntreeDuMemeVehiculeEstRefusee() throws Exception {
        long parkingId = createParking("T03", 2);
        createPlace(parkingId, 1, TypePlace.STANDARD, EtatPlace.LIBRE);
        createPlace(parkingId, 2, TypePlace.STANDARD, EtatPlace.LIBRE);
        long vehicleId = createVehicle("T03-DUPLICATE", TypeVehicule.NON_ELECTRIQUE, false);

        service.enregistrerEntree("T03-DUPLICATE", parkingId);

        assertThrows(StationnementActifException.class,
                () -> service.enregistrerEntree("T03-DUPLICATE", parkingId));
        assertEquals(1, activeSessionCount(vehicleId));
        assertEquals(1, sessionCount());
    }

    @Test
    void t04_placeIncompatibleEstRefusee() throws Exception {
        long parkingId = createParking("T04", 1);
        long pmrPlace = createPlace(parkingId, 1, TypePlace.PMR, EtatPlace.LIBRE);
        createVehicle("T04-NON-PMR", TypeVehicule.NON_ELECTRIQUE, false);

        assertThrows(PlaceIndisponibleException.class,
                () -> service.enregistrerEntree("T04-NON-PMR", parkingId));
        assertEquals(EtatPlace.LIBRE, placeState(pmrPlace));
        assertEquals(0, sessionCount());
    }

    @Test
    void t07_placeHorsServiceNestJamaisAttribuee() throws Exception {
        long parkingId = createParking("T07", 1);
        long placeId = createPlace(parkingId, 1, TypePlace.STANDARD, EtatPlace.HORS_SERVICE);
        createVehicle("T07-OUT-OF-SERVICE", TypeVehicule.NON_ELECTRIQUE, false);

        assertThrows(PlaceIndisponibleException.class,
                () -> service.enregistrerEntree("T07-OUT-OF-SERVICE", parkingId));
        assertEquals(EtatPlace.HORS_SERVICE, placeState(placeId));
        assertEquals(0, sessionCount());
    }

    @Test
    void t08_vehiculeElectriquePrefereUnePlaceElectrique() throws Exception {
        long parkingId = createParking("T08", 2);
        long standardId = createPlace(parkingId, 1, TypePlace.STANDARD, EtatPlace.LIBRE);
        long electricId = createPlace(parkingId, 2, TypePlace.ELECTRIQUE, EtatPlace.LIBRE);
        createVehicle("T08-ELECTRIC", TypeVehicule.ELECTRIQUE, false);

        Stationnement session = service.enregistrerEntree("T08-ELECTRIC", parkingId);

        assertEquals(electricId, session.getPlaceId());
        assertEquals(EtatPlace.LIBRE, placeState(standardId));
        assertEquals(EtatPlace.OCCUPEE, placeState(electricId));
    }

    @Test
    void demandesConcurrentesNeReutilisentJamaisLaMemePlace() throws Exception {
        long parkingId = createParking("THREADS-2-PLACES", 2);
        long firstPlaceId = createPlace(parkingId, 1, TypePlace.STANDARD, EtatPlace.LIBRE);
        long secondPlaceId = createPlace(parkingId, 2, TypePlace.STANDARD, EtatPlace.LIBRE);
        createVehicle("THREAD-VEHICLE-1", TypeVehicule.NON_ELECTRIQUE, false);
        createVehicle("THREAD-VEHICLE-2", TypeVehicule.NON_ELECTRIQUE, false);
        createVehicle("THREAD-VEHICLE-3", TypeVehicule.NON_ELECTRIQUE, false);

        CountDownLatch ready = new CountDownLatch(3);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService workers = Executors.newFixedThreadPool(3);
        List<Future<Stationnement>> requests = new ArrayList<>();
        try {
            for (int index = 1; index <= 3; index++) {
                String plate = "THREAD-VEHICLE-" + index;
                requests.add(workers.submit(() -> {
                    ready.countDown();
                    if (!start.await(15, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("Le signal de départ concurrent n'a pas été reçu.");
                    }
                    return service.enregistrerEntree(plate, parkingId);
                }));
            }

            assertTrue(ready.await(15, TimeUnit.SECONDS), "Les trois demandes doivent être prêtes.");
            start.countDown();

            List<Stationnement> accepted = new ArrayList<>();
            int rejected = 0;
            for (Future<Stationnement> request : requests) {
                try {
                    accepted.add(request.get(90, TimeUnit.SECONDS));
                } catch (ExecutionException exception) {
                    assertInstanceOf(PlaceIndisponibleException.class, exception.getCause());
                    rejected++;
                }
            }

            assertEquals(2, accepted.size());
            assertEquals(1, rejected);
            assertEquals(2, accepted.stream().map(Stationnement::getPlaceId).distinct().count());
            assertEquals(2, sessionCount());
            assertEquals(EtatPlace.OCCUPEE, placeState(firstPlaceId));
            assertEquals(EtatPlace.OCCUPEE, placeState(secondPlaceId));
        } finally {
            start.countDown();
            workers.shutdownNow();
            assertTrue(workers.awaitTermination(10, TimeUnit.SECONDS),
                    "Les threads de test doivent tous s'arrêter.");
        }
    }

    @Test
    void clientSocketExecuteListeEntreeEtSortieViaLesServices() throws Exception {
        long parkingId = createParking("SOCKET-TEST", 1);
        long placeId = createPlace(parkingId, 1, TypePlace.STANDARD, EtatPlace.LIBRE);
        long vehicleId = createVehicle("SOCKET-VEHICLE", TypeVehicule.NON_ELECTRIQUE, false);

        try (SocketParkingServer server = new SocketParkingServer(0)) {
            AtomicReference<IOException> serverFailure = new AtomicReference<>();
            Thread serverThread = new Thread(() -> {
                try {
                    server.serve();
                } catch (IOException exception) {
                    serverFailure.set(exception);
                }
            }, "socket-integration-server");
            serverThread.start();

            try {
                List<String> placesResponse =
                        SocketParkingClient.sendCommand("127.0.0.1", server.getPort(), "LIST_PLACES");
                assertTrue(placesResponse.contains(
                        "PLACE|" + parkingId + "|" + placeId + "|1|STANDARD|LIBRE"));

                List<String> entryResponse = SocketParkingClient.sendCommand(
                        "127.0.0.1", server.getPort(), "ENTER SOCKET-VEHICLE");
                assertTrue(entryResponse.get(0).startsWith("OK|ENTER|"));
                assertTrue(entryResponse.get(0).endsWith("|" + placeId + "|" + parkingId));

                Thread.sleep(50);
                List<String> exitResponse = SocketParkingClient.sendCommand(
                        "127.0.0.1", server.getPort(), "EXIT SOCKET-VEHICLE");
                assertEquals("OK|EXIT|5.00", exitResponse.get(0));
            } finally {
                server.close();
                serverThread.join(5_000);
            }

            assertFalse(serverThread.isAlive(), "Le serveur socket doit s'arrêter proprement.");
            assertNull(serverFailure.get());
        }

        assertEquals(EtatPlace.LIBRE, placeState(placeId));
        assertEquals(StatutStationnement.CLOTURE, sessionStatusForVehicle(vehicleId));
    }
}
