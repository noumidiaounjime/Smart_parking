package smartparking.integration;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import smartparking.enums.EtatPlace;
import smartparking.enums.StatutStationnement;
import smartparking.enums.TypePlace;
import smartparking.enums.TypeVehicule;
import smartparking.service.StatistiqueService;
import smartparking.service.StatistiquesParking;
import smartparking.service.StationnementService;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class SupabaseStatsRollbackIntegrationTest extends SupabaseIntegrationSupport {
    private final StatistiqueService statistiqueService = new StatistiqueService();
    private final StationnementService stationnementService = new StationnementService();

    @BeforeAll
    void initializeDatabase() throws Exception {
        createIsolatedSupabaseSchema();
    }

    @AfterAll
    void cleanDatabase() throws SQLException {
        removeIsolatedSupabaseSchema();
    }

    @Test
    void t09_statistiquesCorrespondentAuCalculManuel() throws Exception {
        long parkingId = createParking("T09-STATS", 4);
        long occupiedPlace = createPlace(parkingId, 1, TypePlace.STANDARD, EtatPlace.OCCUPEE);
        createPlace(parkingId, 2, TypePlace.STANDARD, EtatPlace.LIBRE);
        createPlace(parkingId, 3, TypePlace.PMR, EtatPlace.HORS_SERVICE);
        createPlace(parkingId, 4, TypePlace.ELECTRIQUE, EtatPlace.LIBRE);
        long firstVehicle = createVehicle("T09-ONE", TypeVehicule.NON_ELECTRIQUE, false);
        long secondVehicle = createVehicle("T09-TWO", TypeVehicule.ELECTRIQUE, false);
        long parkedVehicle = createVehicle("T09-ACTIVE", TypeVehicule.NON_ELECTRIQUE, false);
        LocalDateTime now = LocalDateTime.now();
        createSession(firstVehicle, occupiedPlace, now.minusMinutes(135), now,
                new BigDecimal("15.00"), StatutStationnement.CLOTURE);
        createSession(secondVehicle, occupiedPlace, now.minusHours(1), now,
                new BigDecimal("10.00"), StatutStationnement.CLOTURE);
        createSession(parkedVehicle, occupiedPlace, now.minusMinutes(10), null,
                null, StatutStationnement.ACTIF);

        List<StatistiquesParking> classement = statistiqueService.classementParkings();
        StatistiquesParking stats = classement.stream()
                .filter(item -> item.getParkingId() == parkingId)
                .findFirst()
                .orElseThrow();

        assertEquals(25.0, stats.getTauxOccupation(), 0.001);
        assertEquals(new BigDecimal("25.00"), stats.getRecettes());
        assertEquals(97.5, stats.getDureeMoyenneMinutes(), 0.001);
    }

    @Test
    void t10_echecApresReservationAnnuleLesModificationsDeLaTransaction() throws Exception {
        long parkingId = createParking("T10-ROLLBACK", 1);
        long placeId = createPlace(parkingId, 1, TypePlace.STANDARD, EtatPlace.LIBRE);
        createVehicle("T10-ROLLBACK", TypeVehicule.NON_ELECTRIQUE, false);
        installRejectSessionInsertTrigger();

        try {
            assertThrows(SQLException.class,
                    () -> stationnementService.enregistrerEntree("T10-ROLLBACK", parkingId));
        } finally {
            removeRejectSessionInsertTrigger();
        }

        assertEquals(EtatPlace.LIBRE, placeState(placeId));
        assertEquals(0, sessionCount());
    }
}
