package smartparking.integration;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import smartparking.enums.EtatPlace;
import smartparking.enums.StatutStationnement;
import smartparking.enums.TypePlace;
import smartparking.enums.TypeVehicule;
import smartparking.exception.StationnementIntrouvableException;
import smartparking.service.StationnementService;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class SupabaseSortieIntegrationTest extends SupabaseIntegrationSupport {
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
    void t05_sortieApresDeuxHeuresEtQuinzeEstFacturee15Dh() throws Exception {
        long parkingId = createParking("T05", 1);
        long placeId = createPlace(parkingId, 1, TypePlace.STANDARD, EtatPlace.OCCUPEE);
        long vehicleId = createVehicle("T05-EXIT", TypeVehicule.NON_ELECTRIQUE, false);
        LocalDateTime entree = LocalDateTime.now().minusMinutes(135);
        createSession(vehicleId, placeId, entree, null, null, StatutStationnement.ACTIF);

        BigDecimal montant = service.enregistrerSortie("T05-EXIT");

        assertEquals(new BigDecimal("15.00"), montant);
        assertEquals(EtatPlace.LIBRE, placeState(placeId));
        assertEquals(0, activeSessionCount(vehicleId));
        assertEquals(StatutStationnement.CLOTURE, sessionStatusForVehicle(vehicleId));
        assertEquals(new BigDecimal("15.00"), sessionAmountForVehicle(vehicleId));
        assertEquals(1, sessionCount());
    }

    @Test
    void t06_sortieSansSessionActiveEstRefusee() throws Exception {
        createVehicle("T06-NO-ACTIVE", TypeVehicule.NON_ELECTRIQUE, false);

        assertThrows(StationnementIntrouvableException.class,
                () -> service.enregistrerSortie("T06-NO-ACTIVE"));
        assertEquals(0, sessionCount());
    }
}
