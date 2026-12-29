package smartparking.ui;

import javafx.application.Application;
import javafx.concurrent.Task;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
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

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

public class SmartParkingFxApp extends Application {
    private final ParkingService parkingService = new ParkingService();
    private final StationnementService stationnementService = new StationnementService();
    private final StatistiqueService statistiqueService = new StatistiqueService();
    private final ExecutorService executor = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "smartparking-jdbc");
        thread.setDaemon(true);
        return thread;
    });

    private final TableView<Parking> parkingsTable = new TableView<>();
    private final TableView<Place> placesTable = new TableView<>();
    private final TableView<Vehicule> vehiculesTable = new TableView<>();
    private final TableView<Stationnement> historiqueTable = new TableView<>();
    private final TableView<StatistiquesParking> statistiquesTable = new TableView<>();
    private final ComboBox<Parking> parkingFilterSelector = new ComboBox<>();
    private final ComboBox<Parking> entryParkingSelector = new ComboBox<>();
    private final TextField immatriculationField = new TextField();
    private final TextField historiqueField = new TextField();
    private final Label parkingCountValue = new Label("0");
    private final Label parkingCapacityValue = new Label("0");

    @Override
    public void start(Stage stage) {
        configurerTables();
        TabPane tabs = new TabPane(
                tab("Parkings", vueParkings()),
                tab("Places", vuePlaces()),
                tab("Véhicules", vueVehicules()),
                tab("Entrées / sorties", vueEntreesSorties()),
                tab("Historique", vueHistorique()),
                tab("Statistiques", vueStatistiques()));
        stage.setTitle("SmartParking Connect");
        Scene scene = new Scene(tabs, 1100, 740);
        scene.getStylesheets().add(getClass()
                .getResource("/smartparking/ui/smartparking.css").toExternalForm());
        stage.setMinWidth(900);
        stage.setMinHeight(620);
        stage.setScene(scene);
        stage.show();
        rafraichirDonnees();
    }

    @Override
    public void stop() {
        executor.shutdownNow();
    }

    private Tab tab(String titre, VBox contenu) {
        Tab tab = new Tab(titre, contenu);
        tab.setClosable(false);
        return tab;
    }

    private VBox vueParkings() {
        Label rubrique = new Label("ESPACE DE GESTION");
        rubrique.getStyleClass().add("eyebrow");
        Label titre = new Label("Parkings");
        titre.getStyleClass().add("page-title");
        Label description = new Label("Suivez vos sites et leur capacité en un coup d’œil.");
        description.getStyleClass().add("page-subtitle");
        VBox entete = new VBox(6, rubrique, titre, description);

        HBox indicateurs = new HBox(16,
                carteStatistique("Parkings enregistrés", parkingCountValue, "Sites configurés"),
                carteStatistique("Capacité totale", parkingCapacityValue, "Places disponibles au total"));

        Button actualiser = new Button("Actualiser");
        actualiser.getStyleClass().add("primary-button");
        actualiser.setOnAction(event -> rafraichirDonnees());
        Label listeTitre = new Label("Tous les parkings");
        listeTitre.getStyleClass().add("section-title");
        Label listeDescription = new Label("Consultez les parkings configurés et leur capacité.");
        listeDescription.getStyleClass().add("section-subtitle");
        VBox listeEntete = new VBox(4, listeTitre, listeDescription);
        HBox barreActions = new HBox(16, listeEntete, actualiser);
        barreActions.getStyleClass().add("toolbar");
        HBox.setHgrow(listeEntete, Priority.ALWAYS);

        VBox tableauCarte = new VBox(14, barreActions, parkingsTable);
        tableauCarte.getStyleClass().add("table-card");
        VBox.setVgrow(tableauCarte, Priority.ALWAYS);
        VBox.setVgrow(parkingsTable, Priority.ALWAYS);

        VBox page = new VBox(22, entete, indicateurs, tableauCarte);
        page.getStyleClass().add("page");
        return page;
    }

    private VBox carteStatistique(String titre, Label valeur, String detail) {
        Label labelTitre = new Label(titre);
        labelTitre.getStyleClass().add("stat-card-title");
        valeur.getStyleClass().add("stat-card-value");
        Label labelDetail = new Label(detail);
        labelDetail.getStyleClass().add("stat-card-detail");
        VBox carte = new VBox(8, labelTitre, valeur, labelDetail);
        carte.getStyleClass().add("stat-card");
        HBox.setHgrow(carte, Priority.ALWAYS);
        return carte;
    }

    private VBox vuePlaces() {
        parkingFilterSelector.setPromptText("Sélectionner un parking");
        Button afficher = new Button("Places disponibles");
        afficher.setOnAction(event -> {
            Parking parking = parkingFilterSelector.getValue();
            if (parking == null) {
                afficherErreur("Sélectionnez un parking.");
                return;
            }
            executer(() -> parkingService.listerPlacesDisponibles(parking.getId()),
                    places -> placesTable.getItems().setAll(places));
        });
        Button toutes = new Button("Toutes les places");
        toutes.setOnAction(event -> {
            Parking parking = parkingFilterSelector.getValue();
            if (parking == null) {
                afficherErreur("Sélectionnez un parking.");
                return;
            }
            executer(() -> parkingService.listerPlaces(parking.getId()),
                    places -> placesTable.getItems().setAll(places));
        });
        return new VBox(10, new HBox(10, parkingFilterSelector, afficher, toutes), placesTable);
    }

    private VBox vueVehicules() {
        Button actualiser = new Button("Actualiser");
        actualiser.setOnAction(event ->
                executer(parkingService::listerVehicules,
                        vehicules -> vehiculesTable.getItems().setAll(vehicules)));
        return new VBox(10, new Label("Véhicules enregistrés"), actualiser, vehiculesTable);
    }

    private VBox vueEntreesSorties() {
        immatriculationField.setPromptText("Immatriculation");
        entryParkingSelector.setPromptText("Parking pour une entrée");
        Button entree = new Button("Enregistrer une entrée");
        entree.setOnAction(event -> {
            Parking parking = entryParkingSelector.getValue();
            if (parking == null || immatriculationField.getText().isBlank()) {
                afficherErreur("Saisissez une immatriculation et sélectionnez un parking.");
                return;
            }
            executer(() -> stationnementService.enregistrerEntree(
                            immatriculationField.getText().trim(), parking.getId()),
                    session -> {
                        afficherInformation("Entrée enregistrée sur la place " + session.getPlaceId() + ".");
                        rafraichirDonnees();
                    });
        });
        Button sortie = new Button("Enregistrer une sortie");
        sortie.setOnAction(event -> {
            if (immatriculationField.getText().isBlank()) {
                afficherErreur("Saisissez une immatriculation.");
                return;
            }
            executer(() -> stationnementService.enregistrerSortie(immatriculationField.getText().trim()),
                    (BigDecimal montant) -> {
                        afficherInformation("Sortie enregistrée. Montant : " + montant + " DH.");
                        rafraichirDonnees();
                    });
        });
        return new VBox(10, new Label("Opérations de stationnement"),
                new HBox(10, immatriculationField, entryParkingSelector, entree, sortie));
    }

    private VBox vueHistorique() {
        historiqueField.setPromptText("Immatriculation");
        Button rechercher = new Button("Rechercher");
        rechercher.setOnAction(event -> {
            if (historiqueField.getText().isBlank()) {
                afficherErreur("Saisissez une immatriculation.");
                return;
            }
            executer(() -> parkingService.historique(historiqueField.getText().trim()),
                    historique -> historiqueTable.getItems().setAll(historique));
        });
        return new VBox(10, new HBox(10, historiqueField, rechercher), historiqueTable);
    }

    private VBox vueStatistiques() {
        Button actualiser = new Button("Calculer");
        actualiser.setOnAction(event ->
                executer(statistiqueService::classementParkings,
                        statistiques -> statistiquesTable.getItems().setAll(statistiques)));
        return new VBox(10, actualiser, statistiquesTable);
    }

    private void configurerTables() {
        preparerTable(parkingsTable, "Aucun parking enregistré pour le moment.");
        preparerTable(placesTable, "Aucune place à afficher.");
        preparerTable(vehiculesTable, "Aucun véhicule à afficher.");
        preparerTable(historiqueTable, "Aucun stationnement à afficher.");
        preparerTable(statistiquesTable, "Aucune statistique à afficher.");

        ajouterColonne(parkingsTable, "ID", "id");
        ajouterColonne(parkingsTable, "Nom", "nom");
        ajouterColonne(parkingsTable, "Adresse", "adresse");
        ajouterColonne(parkingsTable, "Capacité", "capacite");

        ajouterColonne(placesTable, "ID", "id");
        ajouterColonne(placesTable, "Numéro", "numero");
        ajouterColonne(placesTable, "Type", "type");
        ajouterColonne(placesTable, "État", "etat");
        ajouterColonne(placesTable, "Parking", "parkingId");

        ajouterColonne(vehiculesTable, "ID", "id");
        ajouterColonne(vehiculesTable, "Immatriculation", "immatriculation");
        ajouterColonne(vehiculesTable, "Propriétaire", "proprietaire");
        ajouterColonne(vehiculesTable, "Type", "type");
        ajouterColonne(vehiculesTable, "Autorisation PMR", "autorisationPmr");

        ajouterColonne(historiqueTable, "Session", "id");
        ajouterColonne(historiqueTable, "Place", "placeId");
        ajouterColonne(historiqueTable, "Entrée", "dateEntree");
        ajouterColonne(historiqueTable, "Sortie", "dateSortie");
        ajouterColonne(historiqueTable, "Montant (DH)", "montant");
        ajouterColonne(historiqueTable, "Statut", "statut");

        ajouterColonne(statistiquesTable, "Parking", "nomParking");
        ajouterColonne(statistiquesTable, "Occupation (%)", "tauxOccupation");
        ajouterColonne(statistiquesTable, "Recettes (DH)", "recettes");
        ajouterColonne(statistiquesTable, "Durée moyenne (min)", "dureeMoyenneMinutes");
    }

    private <T> void preparerTable(TableView<T> table, String messageVide) {
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPlaceholder(new Label(messageVide));
    }

    private <T> void ajouterColonne(TableView<T> table, String titre, String propriete) {
        TableColumn<T, Object> colonne = new TableColumn<>(titre);
        colonne.setCellValueFactory(new PropertyValueFactory<>(propriete));
        colonne.setPrefWidth(150);
        table.getColumns().add(colonne);
    }

    private void rafraichirDonnees() {
        executer(parkingService::listerParkings, parkings -> {
            parkingsTable.getItems().setAll(parkings);
            parkingCountValue.setText(Integer.toString(parkings.size()));
            parkingCapacityValue.setText(Integer.toString(
                    parkings.stream().mapToInt(Parking::getCapacite).sum()));
            parkingFilterSelector.getItems().setAll(parkings);
            entryParkingSelector.getItems().setAll(parkings);
            if (!parkings.isEmpty() && parkingFilterSelector.getValue() == null) {
                parkingFilterSelector.setValue(parkings.get(0));
                entryParkingSelector.setValue(parkings.get(0));
            }
        });
        executer(parkingService::listerVehicules, vehiculesTable.getItems()::setAll);
        executer(statistiqueService::classementParkings, statistiquesTable.getItems()::setAll);
    }

    private <T> void executer(CheckedSupplier<T> operation, Consumer<T> onSuccess) {
        Task<T> task = new Task<>() {
            @Override
            protected T call() throws Exception {
                return operation.get();
            }
        };
        task.setOnSucceeded(event -> onSuccess.accept(task.getValue()));
        task.setOnFailed(event -> afficherErreur(
                "L'opération a échoué : " + task.getException().getMessage()));
        executor.execute(task);
    }

    private void afficherErreur(String message) {
        afficherAlerte(Alert.AlertType.ERROR, "Erreur", message);
    }

    private void afficherInformation(String message) {
        afficherAlerte(Alert.AlertType.INFORMATION, "SmartParking Connect", message);
    }

    private void afficherAlerte(Alert.AlertType type, String titre, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(titre);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    @FunctionalInterface
    private interface CheckedSupplier<T> {
        T get() throws SQLException, VehiculeIntrouvableException, StationnementActifException,
                StationnementIntrouvableException, PlaceIndisponibleException,
                OperationInvalideException;
    }
}
