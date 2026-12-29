package smartparking.service;

import smartparking.dao.ParkingDAO;
import smartparking.dao.PlaceDAO;
import smartparking.dao.StationnementDAO;
import smartparking.enums.EtatPlace;
import smartparking.enums.StatutStationnement;
import smartparking.model.Parking;
import smartparking.model.Place;
import smartparking.model.Stationnement;
import smartparking.util.DatabaseConnection;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Duration;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class StatistiqueService {
    public List<StatistiquesParking> classementParkings() throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            List<Parking> parkings = new ParkingDAO(connection).findAll();
            List<Place> places = new PlaceDAO(connection).findAll();
            List<Stationnement> stationnements = new StationnementDAO(connection).findAll();

            Map<Long, List<Place>> placesParParking = places.stream()
                    .collect(Collectors.groupingBy(Place::getParkingId));
            Map<Long, Long> parkingParPlace = places.stream()
                    .collect(Collectors.toMap(Place::getId, Place::getParkingId));
            Map<Long, List<Stationnement>> sessionsParParking = stationnements.stream()
                    .filter(session -> parkingParPlace.containsKey(session.getPlaceId()))
                    .collect(Collectors.groupingBy(session -> parkingParPlace.get(session.getPlaceId())));

            return parkings.stream()
                    .map(parking -> calculerStatistiques(parking,
                            placesParParking.getOrDefault(parking.getId(), List.of()),
                            sessionsParParking.getOrDefault(parking.getId(), List.of())))
                    .sorted(Comparator.comparing(StatistiquesParking::getRecettes).reversed()
                            .thenComparing(StatistiquesParking::getNomParking))
                    .toList();
        }
    }

    private StatistiquesParking calculerStatistiques(Parking parking, List<Place> places,
                                                       List<Stationnement> sessions) {
        long occupees = places.stream().filter(place -> place.getEtat() == EtatPlace.OCCUPEE).count();
        double tauxOccupation = places.isEmpty() ? 0.0 : 100.0 * occupees / places.size();
        List<Stationnement> cloturees = sessions.stream()
                .filter(session -> session.getStatut() == StatutStationnement.CLOTURE)
                .toList();
        BigDecimal recettes = cloturees.stream()
                .map(Stationnement::getMontant)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        double dureeMoyenne = cloturees.stream()
                .mapToLong(session -> Duration.between(
                        session.getDateEntree(), session.getDateSortie()).toMinutes())
                .average()
                .orElse(0.0);

        return new StatistiquesParking(parking.getId(), parking.getNom(), tauxOccupation,
                recettes, dureeMoyenne);
    }
}
