package smartparking.util;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DataUtilsTest {
    @Test
    void filtrerNeConserveQueLesElementsCorrespondantAuPredicat() {
        List<Integer> valeurs = List.of(1, 2, 3, 4, 5);

        List<Integer> resultat = DataUtils.filtrer(valeurs, valeur -> valeur % 2 == 0);

        assertEquals(List.of(2, 4), resultat);
        assertEquals(List.of(1, 2, 3, 4, 5), valeurs);
    }

    @Test
    void filtrerRefuseUneListeNulle() {
        assertThrows(NullPointerException.class, () -> DataUtils.filtrer(null, valeur -> true));
    }
}
