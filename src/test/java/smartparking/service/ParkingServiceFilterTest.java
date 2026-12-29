package smartparking.service;

import org.junit.jupiter.api.Test;
import smartparking.enums.EtatPlace;
import smartparking.enums.StatutStationnement;
import smartparking.enums.TypePlace;
import smartparking.enums.TypeVehicule;
import smartparking.model.Place;
import smartparking.model.Stationnement;
import smartparking.model.Vehicule;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ParkingServiceFilterTest {
    @Test
    void filtreLesPlacesLibresSeulement() {
        List<Place> places = List.of(
                new Place(1, 1, TypePlace.STANDARD, EtatPlace.LIBRE, 1),
                new Place(2, 2, TypePlace.PMR, EtatPlace.OCCUPEE, 1),
                new Place(3, 3, TypePlace.ELECTRIQUE, EtatPlace.HORS_SERVICE, 1));

        List<Place> resultat = ParkingService.filtrerPlacesDisponibles(places);

        assertEquals(List.of(1L), resultat.stream().map(Place::getId).toList());
    }

    @Test
    void filtreLesVehiculesElectriques() {
        List<Vehicule> vehicules = List.of(
                new Vehicule(1, "AA-101-AA", "Amina", TypeVehicule.NON_ELECTRIQUE, false),
                new Vehicule(2, "BB-202-BB", "Youssef", TypeVehicule.ELECTRIQUE, false));

        List<Vehicule> resultat = ParkingService.filtrerVehiculesElectriques(vehicules);

        assertEquals(List.of("BB-202-BB"),
                resultat.stream().map(Vehicule::getImmatriculation).toList());
    }

    @Test
    void filtreStrictementLesStationnementsSuperieursA50DhEtIgnoreLesSessionsActives() {
        LocalDateTime entree = LocalDateTime.of(2026, 1, 1, 8, 0);
        List<Stationnement> stationnements = List.of(
                new Stationnement(1, 1, 1, entree, entree.plusHours(10),
                        new BigDecimal("50.00"), StatutStationnement.CLOTURE),
                new Stationnement(2, 2, 2, entree, entree.plusHours(11),
                        new BigDecimal("55.00"), StatutStationnement.CLOTURE),
                new Stationnement(3, 3, 3, entree, null, null, StatutStationnement.ACTIF));

        List<Stationnement> resultat =
                ParkingService.filtrerStationnementsSuperieursA50Dh(stationnements);

        assertEquals(List.of(2L), resultat.stream().map(Stationnement::getId).toList());
    }
}
