package smartparking.integration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Assumptions;
import smartparking.enums.EtatPlace;
import smartparking.enums.StatutStationnement;
import smartparking.enums.TypePlace;
import smartparking.enums.TypeVehicule;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.UUID;

abstract class SupabaseIntegrationSupport {
    private String baseUrl;
    private String testUrl;
    private String user;
    private String password;
    private String schema;
    private String previousUrlProperty;
    private String previousUserProperty;
    private String previousPasswordProperty;

    void createIsolatedSupabaseSchema() throws Exception {
        baseUrl = requiredEnvironmentVariable("SMARTPARKING_DB_URL");
        user = requiredEnvironmentVariable("SMARTPARKING_DB_USER");
        password = requiredEnvironmentVariable("SMARTPARKING_DB_PASSWORD");
        if (baseUrl == null || user == null || password == null) {
            return;
        }

        baseUrl = requireSsl(baseUrl);
        schema = "smartparking_test_" + UUID.randomUUID().toString().replace("-", "");
        testUrl = appendParameter(baseUrl, "currentSchema", schema);
        saveAndSetConnectionProperties();

        try (Connection connection = DriverManager.getConnection(baseUrl, user, password);
             Statement statement = connection.createStatement()) {
            statement.execute("CREATE SCHEMA " + schema);
        } catch (SQLException exception) {
            restoreConnectionProperties();
            throw new SQLException("Could not create the isolated Supabase test schema.", exception);
        }

        try {
            loadSchema();
        } catch (Exception exception) {
            dropTestSchema();
            restoreConnectionProperties();
            throw exception;
        }
    }

    @BeforeEach
    void clearTestData() throws SQLException {
        Assumptions.assumeTrue(testUrl != null && user != null && password != null,
                "Supabase integration tests require SMARTPARKING_DB_URL, "
                        + "SMARTPARKING_DB_USER, and SMARTPARKING_DB_PASSWORD.");
        try (Connection connection = connect();
             Statement statement = connection.createStatement()) {
            statement.execute("TRUNCATE TABLE stationnement, place, vehicule, parking "
                    + "RESTART IDENTITY CASCADE");
        }
    }

    void removeIsolatedSupabaseSchema() throws SQLException {
        try {
            if (schema != null) {
                dropTestSchema();
            }
        } finally {
            if (testUrl != null) {
                restoreConnectionProperties();
            }
            password = null;
        }
    }

    protected Connection connect() throws SQLException {
        return DriverManager.getConnection(testUrl, user, password);
    }

    protected long createParking(String name, int capacity) throws SQLException {
        String sql = "INSERT INTO parking (nom, adresse, capacite) VALUES (?, ?, ?) RETURNING id";
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, name);
            statement.setString(2, "Adresse de test");
            statement.setInt(3, capacity);
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getLong(1);
            }
        }
    }

    protected long createPlace(long parkingId, int number, TypePlace type, EtatPlace state)
            throws SQLException {
        String sql = "INSERT INTO place (numero, type, etat, parking_id) VALUES (?, ?, ?, ?) RETURNING id";
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, number);
            statement.setString(2, type.name());
            statement.setString(3, state.name());
            statement.setLong(4, parkingId);
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getLong(1);
            }
        }
    }

    protected long createVehicle(String plate, TypeVehicule type, boolean pmr) throws SQLException {
        String sql = "INSERT INTO vehicule (immatriculation, proprietaire, type, autorisation_pmr) "
                + "VALUES (?, ?, ?, ?) RETURNING id";
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, plate);
            statement.setString(2, "Test User");
            statement.setString(3, type.name());
            statement.setBoolean(4, pmr);
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getLong(1);
            }
        }
    }

    protected long createSession(long vehicleId, long placeId, LocalDateTime entry,
                                 LocalDateTime exit, BigDecimal amount,
                                 StatutStationnement status) throws SQLException {
        String sql = "INSERT INTO stationnement "
                + "(vehicule_id, place_id, date_entree, date_sortie, montant, statut) "
                + "VALUES (?, ?, ?, ?, ?, ?) RETURNING id";
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, vehicleId);
            statement.setLong(2, placeId);
            statement.setObject(3, entry);
            statement.setObject(4, exit);
            statement.setBigDecimal(5, amount);
            statement.setString(6, status.name());
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getLong(1);
            }
        }
    }

    protected EtatPlace placeState(long placeId) throws SQLException {
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT etat FROM place WHERE id = ?")) {
            statement.setLong(1, placeId);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new SQLException("Test place not found: " + placeId);
                }
                return EtatPlace.valueOf(result.getString(1));
            }
        }
    }

    protected int sessionCount() throws SQLException {
        try (Connection connection = connect();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT COUNT(*) FROM stationnement")) {
            result.next();
            return result.getInt(1);
        }
    }

    protected int activeSessionCount(long vehicleId) throws SQLException {
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT COUNT(*) FROM stationnement WHERE vehicule_id = ? AND statut = 'ACTIF'")) {
            statement.setLong(1, vehicleId);
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getInt(1);
            }
        }
    }

    protected StatutStationnement sessionStatusForVehicle(long vehicleId) throws SQLException {
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT statut FROM stationnement WHERE vehicule_id = ?")) {
            statement.setLong(1, vehicleId);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new SQLException("Test session not found for vehicle: " + vehicleId);
                }
                return StatutStationnement.valueOf(result.getString(1));
            }
        }
    }

    protected BigDecimal sessionAmountForVehicle(long vehicleId) throws SQLException {
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT montant FROM stationnement WHERE vehicule_id = ?")) {
            statement.setLong(1, vehicleId);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new SQLException("Test session not found for vehicle: " + vehicleId);
                }
                return result.getBigDecimal(1);
            }
        }
    }

    protected void installRejectSessionInsertTrigger() throws SQLException {
        String function = "CREATE FUNCTION " + schema + ".reject_test_stationnement_insert() "
                + "RETURNS trigger LANGUAGE plpgsql AS $$ BEGIN "
                + "RAISE EXCEPTION 'forced integration-test failure'; END; $$";
        String trigger = "CREATE TRIGGER reject_test_stationnement_insert "
                + "BEFORE INSERT ON stationnement FOR EACH ROW EXECUTE FUNCTION "
                + schema + ".reject_test_stationnement_insert()";
        try (Connection connection = connect(); Statement statement = connection.createStatement()) {
            statement.execute(function);
            statement.execute(trigger);
        }
    }

    protected void removeRejectSessionInsertTrigger() throws SQLException {
        try (Connection connection = connect(); Statement statement = connection.createStatement()) {
            statement.execute("DROP TRIGGER IF EXISTS reject_test_stationnement_insert ON stationnement");
            statement.execute("DROP FUNCTION IF EXISTS " + schema + ".reject_test_stationnement_insert()");
        }
    }

    private void loadSchema() throws IOException, SQLException {
        String sql;
        try (InputStream input = getClass().getResourceAsStream("/db/schema.sql")) {
            if (input == null) {
                throw new IOException("Database schema resource /db/schema.sql was not found.");
            }
            sql = new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }

        try (Connection connection = connect(); Statement statement = connection.createStatement()) {
            for (String command : sql.split(";")) {
                if (!command.isBlank()) {
                    statement.execute(command);
                }
            }
        }
    }

    private void dropTestSchema() throws SQLException {
        try (Connection connection = DriverManager.getConnection(baseUrl, user, password);
             Statement statement = connection.createStatement()) {
            statement.execute("DROP SCHEMA IF EXISTS " + schema + " CASCADE");
        }
    }

    private void saveAndSetConnectionProperties() {
        previousUrlProperty = System.getProperty("smartparking.db.url");
        previousUserProperty = System.getProperty("smartparking.db.user");
        previousPasswordProperty = System.getProperty("smartparking.db.password");
        System.setProperty("smartparking.db.url", testUrl);
        System.setProperty("smartparking.db.user", user);
        System.setProperty("smartparking.db.password", password);
    }

    private void restoreConnectionProperties() {
        restoreProperty("smartparking.db.url", previousUrlProperty);
        restoreProperty("smartparking.db.user", previousUserProperty);
        restoreProperty("smartparking.db.password", previousPasswordProperty);
    }

    private void restoreProperty(String key, String previousValue) {
        if (previousValue == null) {
            System.clearProperty(key);
        } else {
            System.setProperty(key, previousValue);
        }
    }

    private String requiredEnvironmentVariable(String name) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? null : value;
    }

    private String requireSsl(String url) {
        if (url.matches(".*(?:\\?|&)sslmode=[^&]*.*")) {
            return url.replaceAll("([?&]sslmode=)[^&]*", "$1require");
        }
        return appendParameter(url, "sslmode", "require");
    }

    private String appendParameter(String url, String name, String value) {
        return url + (url.contains("?") ? "&" : "?") + name + "=" + value;
    }
}
