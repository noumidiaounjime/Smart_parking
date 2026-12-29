package smartparking.service;

import smartparking.dao.ParkingDAO;
import smartparking.dao.PlaceDAO;
import smartparking.dao.StationnementDAO;
import smartparking.dao.VehiculeDAO;
import smartparking.enums.EtatPlace;
import smartparking.enums.TypePlace;
import smartparking.enums.TypeVehicule;
import smartparking.exception.OperationInvalideException;
import smartparking.exception.VehiculeIntrouvableException;
import smartparking.model.Parking;
import smartparking.model.Place;
import smartparking.model.Stationnement;
import smartparking.model.Vehicule;
import smartparking.util.DataUtils;
import smartparking.util.DatabaseConnection;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public class ParkingService {
    public List<Parking> listerParkings() throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            return new ParkingDAO(connection).findAll();
        }
    }

    public List<Place> listerPlaces(long parkingId) throws SQLException, OperationInvalideException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            Parking parking = new ParkingDAO(connection).findById(parkingId)
                    .orElseThrow(() -> new OperationInvalideException("Parking introuvable : " + parkingId));
            return new PlaceDAO(connection).findByParkingId(parking.getId());
        }
    }

    public List<Place> listerPlacesDisponibles(long parkingId)
            throws SQLException, OperationInvalideException {
        return filtrerPlacesDisponibles(listerPlaces(parkingId));
    }

    static List<Place> filtrerPlacesDisponibles(List<Place> places) {
        return DataUtils.filtrer(places, place -> place.getEtat() == EtatPlace.LIBRE);
    }

    public List<Vehicule> listerVehicules() throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            return new VehiculeDAO(connection).findAll();
        }
    }

    public List<Vehicule> listerVehiculesElectriques() throws SQLException {
        return filtrerVehiculesElectriques(listerVehicules());
    }

    static List<Vehicule> filtrerVehiculesElectriques(List<Vehicule> vehicules) {
        return DataUtils.filtrer(vehicules, vehicule -> vehicule.getType() == TypeVehicule.ELECTRIQUE);
    }

    public List<Stationnement> listerStationnementsSuperieursA50Dh() throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            List<Stationnement> stationnements = new StationnementDAO(connection).findAll();
            return filtrerStationnementsSuperieursA50Dh(stationnements);
        }
    }

    static List<Stationnement> filtrerStationnementsSuperieursA50Dh(List<Stationnement> stationnements) {
        BigDecimal seuil = new BigDecimal("50.00");
        return DataUtils.filtrer(stationnements, stationnement ->
                stationnement.getMontant() != null && stationnement.getMontant().compareTo(seuil) > 0);
    }

    public List<Stationnement> historique(String immatriculation)
            throws SQLException, VehiculeIntrouvableException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            Vehicule vehicule = new VehiculeDAO(connection).findByImmatriculation(immatriculation)
                    .orElseThrow(() -> new VehiculeIntrouvableException(
                            "Véhicule introuvable : " + immatriculation));
            return new StationnementDAO(connection).findByVehiculeId(vehicule.getId());
        }
    }

    public void ajouterParking(String nom, String adresse, int capacite)
            throws SQLException, OperationInvalideException {
        if (nom == null || nom.isBlank() || adresse == null || adresse.isBlank() || capacite <= 0) {
            throw new OperationInvalideException("Nom, adresse et capacité positive sont obligatoires.");
        }
        try (Connection connection = DatabaseConnection.getConnection()) {
            new ParkingDAO(connection).save(new Parking(0, nom.trim(), adresse.trim(), capacite));
        }
    }

    public void supprimerParking(long parkingId) throws SQLException, OperationInvalideException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            ParkingDAO dao = new ParkingDAO(connection);
            if (dao.findById(parkingId).isEmpty()) {
                throw new OperationInvalideException("Parking introuvable : " + parkingId);
            }
            dao.delete(parkingId);
        }
    }

    public void modifierParking(long parkingId, String nom, String adresse, int capacite)
            throws SQLException, OperationInvalideException {
        if (nom == null || nom.isBlank() || adresse == null || adresse.isBlank() || capacite <= 0) {
            throw new OperationInvalideException("Nom, adresse et capacité positive sont obligatoires.");
        }
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                ParkingDAO parkingDAO = new ParkingDAO(connection);
                Parking parking = parkingDAO.findByIdForUpdate(parkingId)
                        .orElseThrow(() -> new OperationInvalideException(
                                "Parking introuvable : " + parkingId));
                if (new PlaceDAO(connection).countByParkingId(parkingId) > capacite) {
                    throw new OperationInvalideException(
                            "La capacité ne peut pas être inférieure au nombre de places existantes.");
                }
                parking.setNom(nom.trim());
                parking.setAdresse(adresse.trim());
                parking.setCapacite(capacite);
                parkingDAO.update(parking);
                connection.commit();
            } catch (SQLException | OperationInvalideException | RuntimeException exception) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackFailure) {
                    exception.addSuppressed(rollbackFailure);
                }
                throw exception;
            }
        }
    }

    public void ajouterPlace(long parkingId, int numero, TypePlace type)
            throws SQLException, OperationInvalideException {
        if (numero <= 0 || type == null) {
            throw new OperationInvalideException("Le numéro et le type de place sont obligatoires.");
        }
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                Parking parking = new ParkingDAO(connection).findByIdForUpdate(parkingId)
                        .orElseThrow(() -> new OperationInvalideException(
                                "Parking introuvable : " + parkingId));
                PlaceDAO placeDAO = new PlaceDAO(connection);
                if (placeDAO.countByParkingId(parkingId) >= parking.getCapacite()) {
                    throw new OperationInvalideException(
                            "La capacité maximale du parking est déjà atteinte.");
                }
                placeDAO.save(new Place(0, numero, type, EtatPlace.LIBRE, parkingId));
                connection.commit();
            } catch (SQLException | OperationInvalideException | RuntimeException exception) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackFailure) {
                    exception.addSuppressed(rollbackFailure);
                }
                throw exception;
            }
        }
    }

    public void modifierEtatPlace(long placeId, EtatPlace nouvelEtat)
            throws SQLException, OperationInvalideException {
        if (nouvelEtat == null) {
            throw new OperationInvalideException("L'état de la place est obligatoire.");
        }
        try (Connection connection = DatabaseConnection.getConnection()) {
            PlaceDAO placeDAO = new PlaceDAO(connection);
            Place place = placeDAO.findById(placeId)
                    .orElseThrow(() -> new OperationInvalideException("Place introuvable : " + placeId));
            if (place.getEtat() == EtatPlace.OCCUPEE && nouvelEtat != EtatPlace.OCCUPEE
                    || place.getEtat() != EtatPlace.OCCUPEE && nouvelEtat == EtatPlace.OCCUPEE) {
                throw new OperationInvalideException(
                        "L'état OCCUPEE est réservé aux entrées et sorties enregistrées.");
            }
            place.setEtat(nouvelEtat);
            placeDAO.update(place);
        }
    }

    public void supprimerPlace(long placeId) throws SQLException, OperationInvalideException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            PlaceDAO placeDAO = new PlaceDAO(connection);
            Place place = placeDAO.findById(placeId)
                    .orElseThrow(() -> new OperationInvalideException("Place introuvable : " + placeId));
            if (place.getEtat() == EtatPlace.OCCUPEE) {
                throw new OperationInvalideException("Une place occupée ne peut pas être supprimée.");
            }
            placeDAO.delete(placeId);
        }
    }

    public void ajouterVehicule(String immatriculation, String proprietaire, TypeVehicule type,
                                boolean autorisationPmr)
            throws SQLException, OperationInvalideException {
        if (immatriculation == null || immatriculation.isBlank() || proprietaire == null
                || proprietaire.isBlank() || type == null) {
            throw new OperationInvalideException(
                    "Immatriculation, propriétaire et type de véhicule sont obligatoires.");
        }
        try (Connection connection = DatabaseConnection.getConnection()) {
            new VehiculeDAO(connection).save(new Vehicule(0, immatriculation.trim(),
                    proprietaire.trim(), type, autorisationPmr));
        }
    }

    public void modifierVehicule(long vehiculeId, String immatriculation, String proprietaire,
                                 TypeVehicule type, boolean autorisationPmr)
            throws SQLException, OperationInvalideException {
        if (immatriculation == null || immatriculation.isBlank() || proprietaire == null
                || proprietaire.isBlank() || type == null) {
            throw new OperationInvalideException(
                    "Immatriculation, propriétaire et type de véhicule sont obligatoires.");
        }
        try (Connection connection = DatabaseConnection.getConnection()) {
            VehiculeDAO vehiculeDAO = new VehiculeDAO(connection);
            Vehicule vehicule = vehiculeDAO.findById(vehiculeId)
                    .orElseThrow(() -> new OperationInvalideException(
                            "Véhicule introuvable : " + vehiculeId));
            vehicule.setImmatriculation(immatriculation.trim());
            vehicule.setProprietaire(proprietaire.trim());
            vehicule.setType(type);
            vehicule.setAutorisationPmr(autorisationPmr);
            vehiculeDAO.update(vehicule);
        }
    }

    public void supprimerVehicule(long vehiculeId) throws SQLException, OperationInvalideException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            VehiculeDAO dao = new VehiculeDAO(connection);
            if (dao.findById(vehiculeId).isEmpty()) {
                throw new OperationInvalideException("Véhicule introuvable : " + vehiculeId);
            }
            dao.delete(vehiculeId);
        }
    }
}
