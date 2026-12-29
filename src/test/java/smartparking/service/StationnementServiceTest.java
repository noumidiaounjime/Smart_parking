package smartparking.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StationnementServiceTest {
    private static final LocalDateTime ENTREE = LocalDateTime.of(2026, 1, 1, 8, 0);

    @Test
    void factureAuMinimumUneHeure() {
        assertEquals(new BigDecimal("5.00"),
                StationnementService.calculerMontant(ENTREE, ENTREE.plusMinutes(20)));
    }

    @Test
    void factureUneHeureCommencee() {
        assertEquals(new BigDecimal("5.00"),
                StationnementService.calculerMontant(ENTREE, ENTREE.plusHours(1)));
    }

    @Test
    void factureTroisHeuresPourDeuxHeuresEtQuart() {
        assertEquals(new BigDecimal("15.00"),
                StationnementService.calculerMontant(ENTREE, ENTREE.plusHours(2).plusMinutes(15)));
    }

    @Test
    void arronditUneFractionAuDessusDUneHeureVersLHeureCommenceeSuivante() {
        assertEquals(new BigDecimal("10.00"),
                StationnementService.calculerMontant(ENTREE, ENTREE.plusHours(1).plusNanos(1)));
    }
}
