package smartparking.socket;

import smartparking.exception.OperationInvalideException;
import smartparking.exception.PlaceIndisponibleException;
import smartparking.exception.StationnementActifException;
import smartparking.exception.StationnementIntrouvableException;
import smartparking.exception.VehiculeIntrouvableException;
import smartparking.model.Parking;
import smartparking.model.Place;
import smartparking.model.Stationnement;
import smartparking.service.ParkingService;
import smartparking.service.StationnementService;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class ParkingSocketCommandHandler {
    private final ParkingService parkingService;
    private final StationnementService stationnementService;

    public ParkingSocketCommandHandler() {
        this(new ParkingService(), new StationnementService());
    }

    ParkingSocketCommandHandler(ParkingService parkingService,
                                StationnementService stationnementService) {
        this.parkingService = parkingService;
        this.stationnementService = stationnementService;
    }

    public List<String> handle(String request) {
        if (request == null || request.isBlank()) {
            return error("BAD_REQUEST", "Commande vide.");
        }

        String[] parts = request.trim().split("\\s+");
        String command = parts[0].toUpperCase(Locale.ROOT);
        try {
            return switch (command) {
                case "LIST_PLACES" -> listPlaces(parts);
                case "ENTER" -> enter(parts);
                case "EXIT" -> exit(parts);
                default -> error("BAD_REQUEST", "Commande inconnue.");
            };
        } catch (SQLException exception) {
            System.err.println("Erreur JDBC du serveur socket : " + exception.getMessage());
            return error("DATABASE", exception.getMessage());
        } catch (VehiculeIntrouvableException | StationnementActifException
                 | StationnementIntrouvableException | PlaceIndisponibleException
                 | OperationInvalideException exception) {
            return error("BUSINESS", exception.getMessage());
        }
    }

    private List<String> listPlaces(String[] parts) throws SQLException, OperationInvalideException {
        if (parts.length != 1) {
            return error("BAD_REQUEST", "Usage : LIST_PLACES");
        }

        List<String> response = new ArrayList<>();
        response.add("OK|LIST_PLACES");
        for (Parking parking : parkingService.listerParkings()) {
            for (Place place : parkingService.listerPlaces(parking.getId())) {
                response.add("PLACE|" + parking.getId() + "|" + place.getId() + "|"
                        + place.getNumero() + "|" + place.getType().name() + "|"
                        + place.getEtat().name());
            }
        }
        return response;
    }

    private List<String> enter(String[] parts)
            throws SQLException, VehiculeIntrouvableException, StationnementActifException,
            PlaceIndisponibleException, OperationInvalideException {
        if (parts.length != 2) {
            return error("BAD_REQUEST", "Usage : ENTER <immatriculation>");
        }

        List<Parking> parkings = parkingService.listerParkings();
        if (parkings.isEmpty()) {
            return error("BUSINESS", "Aucun parking n'est configuré.");
        }

        PlaceIndisponibleException derniereIndisponibilite = null;
        for (Parking parking : parkings) {
            try {
                Stationnement stationnement =
                        stationnementService.enregistrerEntree(parts[1], parking.getId());
                return List.of("OK|ENTER|" + stationnement.getId() + "|"
                        + stationnement.getPlaceId() + "|" + parking.getId());
            } catch (PlaceIndisponibleException exception) {
                derniereIndisponibilite = exception;
            }
        }
        throw derniereIndisponibilite;
    }

    private List<String> exit(String[] parts)
            throws SQLException, VehiculeIntrouvableException,
            StationnementIntrouvableException, OperationInvalideException {
        if (parts.length != 2) {
            return error("BAD_REQUEST", "Usage : EXIT <immatriculation>");
        }

        BigDecimal montant = stationnementService.enregistrerSortie(parts[1]);
        return List.of("OK|EXIT|" + montant.toPlainString());
    }

    private List<String> error(String category, String message) {
        String safeMessage = message == null ? "Erreur sans détail."
                : message.replace('\r', ' ').replace('\n', ' ').replace('|', '/');
        return List.of("ERROR|" + category + "|" + safeMessage);
    }
}
