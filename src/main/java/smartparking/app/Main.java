package smartparking.app;

import smartparking.enums.EtatPlace;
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
import smartparking.service.ParkingService;
import smartparking.service.StatistiqueService;
import smartparking.service.StatistiquesParking;
import smartparking.service.StationnementService;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;

public class Main {
    private final Scanner scanner = new Scanner(System.in);
    private final ParkingService parkingService = new ParkingService();
    private final StationnementService stationnementService = new StationnementService();
    private final StatistiqueService statistiqueService = new StatistiqueService();

    public static void main(String[] args) {
        new Main().run();
    }

    private void run() {
        boolean continuer = true;
        while (continuer) {
            afficherMenu();
            String choix = scanner.nextLine().trim();
            try {
                switch (choix) {
                    case "1" -> gererParkings();
                    case "2" -> gererPlaces();
                    case "3" -> gererVehicules();
                    case "4" -> enregistrerEntree();
                    case "5" -> enregistrerSortie();
                    case "6" -> afficherDisponibilites();
                    case "7" -> afficherHistorique();
                    case "8" -> afficherStatistiques();
                    case "9" -> afficherVehiculesElectriques();
                    case "10" -> afficherStationnementsSuperieursA50Dh();
                    case "0" -> continuer = false;
                    default -> System.out.println("Choix invalide.");
                }
            } catch (SQLException exception) {
                System.err.println("Erreur technique JDBC : " + exception.getMessage());
                exception.printStackTrace(System.err);
            } catch (VehiculeIntrouvableException | StationnementActifException
                     | StationnementIntrouvableException | PlaceIndisponibleException
                     | OperationInvalideException exception) {
                System.out.println("Opération refusée : " + exception.getMessage());
            } catch (IllegalArgumentException exception) {
                System.out.println("Saisie invalide : " + exception.getMessage());
            }
        }
        System.out.println("Au revoir.");
    }

    private void afficherMenu() {
        System.out.println("""
                =========== SMARTPARKING CONNECT ===========
                1. Gestion des parkings
                2. Gestion des places
                3. Gestion des véhicules
                4. Enregistrer une entrée
                5. Enregistrer une sortie
                6. Places disponibles
                7. Historique des stationnements
                8. Statistiques
                9. Véhicules électriques
                10. Stationnements supérieurs à 50 DH
                0. Quitter
                """);
        System.out.print("Votre choix : ");
    }

    private void gererParkings() throws SQLException, OperationInvalideException {
        System.out.println("1. Lister  2. Ajouter  3. Supprimer  4. Modifier");
        switch (scanner.nextLine().trim()) {
            case "1" -> afficherParkings(parkingService.listerParkings());
            case "2" -> {
                System.out.print("Nom : ");
                String nom = scanner.nextLine();
                System.out.print("Adresse : ");
                String adresse = scanner.nextLine();
                parkingService.ajouterParking(nom, adresse, lireEntier("Capacité : "));
                System.out.println("Parking ajouté.");
            }
            case "3" -> {
                parkingService.supprimerParking(lireLong("ID du parking : "));
                System.out.println("Parking supprimé.");
            }
            case "4" -> {
                long id = lireLong("ID du parking : ");
                System.out.print("Nouveau nom : ");
                String nom = scanner.nextLine();
                System.out.print("Nouvelle adresse : ");
                String adresse = scanner.nextLine();
                parkingService.modifierParking(id, nom, adresse, lireEntier("Nouvelle capacité : "));
                System.out.println("Parking modifié.");
            }
            default -> System.out.println("Choix invalide.");
        }
    }

    private void gererPlaces() throws SQLException, OperationInvalideException {
        System.out.println("1. Lister  2. Ajouter  3. Modifier l'état  4. Supprimer");
        switch (scanner.nextLine().trim()) {
            case "1" -> afficherPlaces(parkingService.listerPlaces(lireLong("ID du parking : ")));
            case "2" -> {
                long parkingId = lireLong("ID du parking : ");
                int numero = lireEntier("Numéro de la place : ");
                TypePlace type = lireEnum(TypePlace.class, "Type (STANDARD, ELECTRIQUE, PMR) : ");
                parkingService.ajouterPlace(parkingId, numero, type);
                System.out.println("Place ajoutée.");
            }
            case "3" -> {
                long placeId = lireLong("ID de la place : ");
                EtatPlace etat = lireEnum(EtatPlace.class, "État (LIBRE, OCCUPEE, HORS_SERVICE) : ");
                parkingService.modifierEtatPlace(placeId, etat);
                System.out.println("État modifié.");
            }
            case "4" -> {
                parkingService.supprimerPlace(lireLong("ID de la place : "));
                System.out.println("Place supprimée.");
            }
            default -> System.out.println("Choix invalide.");
        }
    }

    private void gererVehicules() throws SQLException, OperationInvalideException {
        System.out.println("1. Lister  2. Ajouter  3. Supprimer  4. Modifier");
        switch (scanner.nextLine().trim()) {
            case "1" -> afficherVehicules(parkingService.listerVehicules());
            case "2" -> {
                System.out.print("Immatriculation : ");
                String immatriculation = scanner.nextLine();
                System.out.print("Propriétaire : ");
                String proprietaire = scanner.nextLine();
                TypeVehicule type = lireEnum(TypeVehicule.class, "Type (ELECTRIQUE, NON_ELECTRIQUE) : ");
                System.out.print("Autorisation PMR (o/n) : ");
                boolean pmr = lireOuiNon(scanner.nextLine());
                parkingService.ajouterVehicule(immatriculation, proprietaire, type, pmr);
                System.out.println("Véhicule ajouté.");
            }
            case "3" -> {
                parkingService.supprimerVehicule(lireLong("ID du véhicule : "));
                System.out.println("Véhicule supprimé.");
            }
            case "4" -> {
                long id = lireLong("ID du véhicule : ");
                System.out.print("Nouvelle immatriculation : ");
                String immatriculation = scanner.nextLine();
                System.out.print("Nouveau propriétaire : ");
                String proprietaire = scanner.nextLine();
                TypeVehicule type = lireEnum(TypeVehicule.class, "Type (ELECTRIQUE, NON_ELECTRIQUE) : ");
                System.out.print("Autorisation PMR (o/n) : ");
                boolean pmr = lireOuiNon(scanner.nextLine());
                parkingService.modifierVehicule(id, immatriculation, proprietaire, type, pmr);
                System.out.println("Véhicule modifié.");
            }
            default -> System.out.println("Choix invalide.");
        }
    }

    private void enregistrerEntree()
            throws SQLException, VehiculeIntrouvableException, StationnementActifException,
            PlaceIndisponibleException, OperationInvalideException {
        System.out.print("Immatriculation : ");
        String immatriculation = scanner.nextLine();
        long parkingId = lireLong("ID du parking : ");
        Stationnement stationnement = stationnementService.enregistrerEntree(immatriculation, parkingId);
        System.out.println("Entrée enregistrée. Session " + stationnement.getId()
                + ", place " + stationnement.getPlaceId() + ".");
    }

    private void enregistrerSortie()
            throws SQLException, VehiculeIntrouvableException, StationnementIntrouvableException,
            OperationInvalideException {
        System.out.print("Immatriculation : ");
        BigDecimal montant = stationnementService.enregistrerSortie(scanner.nextLine());
        System.out.println("Sortie enregistrée. Montant dû : " + montant + " DH.");
    }

    private void afficherDisponibilites() throws SQLException, OperationInvalideException {
        long parkingId = lireLong("ID du parking : ");
        afficherPlaces(parkingService.listerPlacesDisponibles(parkingId));
    }

    private void afficherHistorique() throws SQLException, VehiculeIntrouvableException {
        System.out.print("Immatriculation : ");
        List<Stationnement> historique = parkingService.historique(scanner.nextLine());
        historique.forEach(session -> System.out.printf(
                "Session %d | place %d | %s | entrée %s | sortie %s | montant %s DH%n",
                session.getId(), session.getPlaceId(), session.getStatut(),
                session.getDateEntree(), session.getDateSortie(), session.getMontant()));
    }

    private void afficherStatistiques() throws SQLException {
        List<StatistiquesParking> statistiques = statistiqueService.classementParkings();
        statistiques.forEach(stat -> System.out.printf(
                "%s | occupation %.2f%% | recettes %s DH | durée moyenne %.1f min%n",
                stat.getNomParking(), stat.getTauxOccupation(), stat.getRecettes(),
                stat.getDureeMoyenneMinutes()));
    }

    private void afficherVehiculesElectriques() throws SQLException {
        afficherVehicules(parkingService.listerVehiculesElectriques());
    }

    private void afficherStationnementsSuperieursA50Dh() throws SQLException {
        List<Stationnement> stationnements = parkingService.listerStationnementsSuperieursA50Dh();
        stationnements.forEach(session -> System.out.printf(
                "Session %d | véhicule %d | place %d | montant %s DH | statut %s%n",
                session.getId(), session.getVehiculeId(), session.getPlaceId(),
                session.getMontant(), session.getStatut()));
    }

    private void afficherParkings(List<Parking> parkings) {
        parkings.forEach(parking -> System.out.printf("%d | %s | %s | capacité %d%n",
                parking.getId(), parking.getNom(), parking.getAdresse(), parking.getCapacite()));
    }

    private void afficherPlaces(List<Place> places) {
        places.forEach(place -> System.out.printf("%d | n°%d | %s | %s | parking %d%n",
                place.getId(), place.getNumero(), place.getType(), place.getEtat(), place.getParkingId()));
    }

    private void afficherVehicules(List<Vehicule> vehicules) {
        vehicules.forEach(vehicule -> System.out.printf("%d | %s | %s | %s | PMR %s%n",
                vehicule.getId(), vehicule.getImmatriculation(), vehicule.getProprietaire(),
                vehicule.getType(), vehicule.isAutorisationPmr() ? "oui" : "non"));
    }

    private int lireEntier(String libelle) {
        System.out.print(libelle);
        return Integer.parseInt(scanner.nextLine().trim());
    }

    private long lireLong(String libelle) {
        System.out.print(libelle);
        return Long.parseLong(scanner.nextLine().trim());
    }

    private boolean lireOuiNon(String valeur) {
        return switch (valeur.trim().toLowerCase()) {
            case "o", "oui" -> true;
            case "n", "non" -> false;
            default -> throw new IllegalArgumentException("Répondre par o/oui ou n/non.");
        };
    }

    private <T extends Enum<T>> T lireEnum(Class<T> enumType, String libelle) {
        System.out.print(libelle);
        return Enum.valueOf(enumType, scanner.nextLine().trim().toUpperCase());
    }
}
