package smartparking.service;

import smartparking.dao.ParkingDAO;
import smartparking.dao.PlaceDAO;
import smartparking.dao.StationnementDAO;
import smartparking.dao.VehiculeDAO;
import smartparking.enums.EtatPlace;
import smartparking.enums.StatutStationnement;
import smartparking.enums.TypePlace;
import smartparking.enums.TypeVehicule;
import smartparking.exception.OperationInvalideException;
import smartparking.exception.PlaceIndisponibleException;
import smartparking.exception.StationnementActifException;
import smartparking.exception.StationnementIntrouvableException;
import smartparking.exception.VehiculeIntrouvableException;
import smartparking.model.Parking;
import smartparking.model.Place;
import smartparking.model.Stationnement;
import smartparking.model.Vehicule;
import smartparking.util.DatabaseConnection;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class StationnementService {
    private static final BigDecimal TARIF_HORAIRE = new BigDecimal("5.00");

    public Stationnement enregistrerEntree(String immatriculation, long parkingId)
            throws SQLException, VehiculeIntrouvableException, StationnementActifException,
            PlaceIndisponibleException, OperationInvalideException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                VehiculeDAO vehiculeDAO = new VehiculeDAO(connection);
                ParkingDAO parkingDAO = new ParkingDAO(connection);
                PlaceDAO placeDAO = new PlaceDAO(connection);
                StationnementDAO stationnementDAO = new StationnementDAO(connection);

                Vehicule vehicule = vehiculeDAO.findByImmatriculationForUpdate(immatriculation)
                        .orElseThrow(() -> new VehiculeIntrouvableException(
                                "Véhicule introuvable : " + immatriculation));
                Parking parking = parkingDAO.findById(parkingId)
                        .orElseThrow(() -> new OperationInvalideException(
                                "Parking introuvable : " + parkingId));
                if (stationnementDAO.findActiveByVehiculeIdForUpdate(vehicule.getId()).isPresent()) {
                    throw new StationnementActifException(
                            "Le véhicule " + immatriculation + " possède déjà un stationnement actif.");
                }

                List<TypePlace> priorite = prioriteDesPlaces(vehicule);
                Place place = placeDAO.findAvailableCompatibleForUpdate(parking.getId(), priorite)
                        .orElseThrow(() -> new PlaceIndisponibleException(
                                "Aucune place compatible et disponible dans le parking " + parking.getNom() + "."));
                if (!placeDAO.updateEtat(place.getId(), EtatPlace.LIBRE, EtatPlace.OCCUPEE)) {
                    throw new PlaceIndisponibleException("La place sélectionnée n'est plus disponible.");
                }

                Stationnement stationnement = new Stationnement(0, vehicule.getId(), place.getId(),
                        LocalDateTime.now(), null, null, StatutStationnement.ACTIF);
                stationnementDAO.save(stationnement);
                connection.commit();
                return stationnement;
            } catch (SQLException | VehiculeIntrouvableException | StationnementActifException
                     | PlaceIndisponibleException | OperationInvalideException | RuntimeException exception) {
                rollback(connection, exception);
                throw exception;
            }
        }
    }

    public BigDecimal enregistrerSortie(String immatriculation)
            throws SQLException, VehiculeIntrouvableException, StationnementIntrouvableException,
            OperationInvalideException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                VehiculeDAO vehiculeDAO = new VehiculeDAO(connection);
                PlaceDAO placeDAO = new PlaceDAO(connection);
                StationnementDAO stationnementDAO = new StationnementDAO(connection);

                Vehicule vehicule = vehiculeDAO.findByImmatriculationForUpdate(immatriculation)
                        .orElseThrow(() -> new VehiculeIntrouvableException(
                                "Véhicule introuvable : " + immatriculation));
                Stationnement stationnement = stationnementDAO
                        .findActiveByVehiculeIdForUpdate(vehicule.getId())
                        .orElseThrow(() -> new StationnementIntrouvableException(
                                "Aucun stationnement actif pour " + immatriculation + "."));

                LocalDateTime dateSortie = LocalDateTime.now();
                if (!dateSortie.isAfter(stationnement.getDateEntree())) {
                    throw new OperationInvalideException(
                            "La date de sortie doit être postérieure à la date d'entrée.");
                }
                BigDecimal montant = calculerMontant(stationnement.getDateEntree(), dateSortie);
                stationnement.setDateSortie(dateSortie);
                stationnement.setMontant(montant);
                stationnement.setStatut(StatutStationnement.CLOTURE);
                stationnementDAO.update(stationnement);

                if (!placeDAO.updateEtat(stationnement.getPlaceId(), EtatPlace.OCCUPEE, EtatPlace.LIBRE)) {
                    throw new OperationInvalideException(
                            "La place associée au stationnement n'est pas dans l'état OCCUPEE.");
                }
                connection.commit();
                return montant;
            } catch (SQLException | VehiculeIntrouvableException | StationnementIntrouvableException
                     | OperationInvalideException | RuntimeException exception) {
                rollback(connection, exception);
                throw exception;
            }
        }
    }

    private List<TypePlace> prioriteDesPlaces(Vehicule vehicule) {
        List<TypePlace> priorite = new ArrayList<>();
        if (vehicule.getType() == TypeVehicule.ELECTRIQUE) {
            priorite.add(TypePlace.ELECTRIQUE);
            priorite.add(TypePlace.STANDARD);
        } else {
            priorite.add(TypePlace.STANDARD);
        }
        if (vehicule.isAutorisationPmr()) {
            priorite.add(TypePlace.PMR);
        }
        return priorite;
    }

    static BigDecimal calculerMontant(LocalDateTime entree, LocalDateTime sortie) {
        Duration duree = Duration.between(entree, sortie);
        long secondesArrondies = duree.getSeconds() + (duree.getNano() > 0 ? 1 : 0);
        long heuresCommencees = Math.max(1, (secondesArrondies + 3599) / 3600);
        return TARIF_HORAIRE.multiply(BigDecimal.valueOf(heuresCommencees));
    }

    private void rollback(Connection connection, Exception original) {
        try {
            connection.rollback();
        } catch (SQLException rollbackFailure) {
            original.addSuppressed(rollbackFailure);
        }
    }
}
