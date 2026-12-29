package smartparking.util;

import io.github.cdimascio.dotenv.Dotenv;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class DatabaseConnection {
    private static final Dotenv DOTENV = Dotenv.configure().ignoreIfMissing().load();
    private static final String URL_PROPERTY = "smartparking.db.url";
    private static final String USER_PROPERTY = "smartparking.db.user";
    private static final String PASSWORD_PROPERTY = "smartparking.db.password";

    private DatabaseConnection() {
    }

    public static Connection getConnection() throws SQLException {
        String url = configuration(URL_PROPERTY, "SMARTPARKING_DB_URL", DOTENV);
        String user = configuration(USER_PROPERTY, "SMARTPARKING_DB_USER", DOTENV);
        String password = configuration(PASSWORD_PROPERTY, "SMARTPARKING_DB_PASSWORD", DOTENV);

        if (url == null || user == null || password == null) {
            throw new SQLException(
                    "Configuration JDBC manquante. Définissez smartparking.db.url, "
                            + "smartparking.db.user et smartparking.db.password "
                            + "(dans .env, les variables SMARTPARKING_DB_* ou les propriétés Java).");
        }

        return DriverManager.getConnection(url, user, password);
    }

    static String configuration(String property, String environmentVariable, Dotenv dotenv) {
        String value = System.getProperty(property);
        if (value == null || value.isBlank()) {
            value = System.getenv(environmentVariable);
        }
        if (value == null || value.isBlank()) {
            value = dotenv.get(environmentVariable);
        }
        return value == null || value.isBlank() ? null : value;
    }
}
