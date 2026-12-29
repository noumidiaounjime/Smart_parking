package smartparking.util;

import io.github.cdimascio.dotenv.Dotenv;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DatabaseConnectionTest {
    @Test
    void readsConfigurationFromDotEnvWhenNoHigherPriorityValueExists(@TempDir Path directory)
            throws IOException {
        String suffix = UUID.randomUUID().toString().replace("-", "").toUpperCase();
        String environmentVariable = "SMARTPARKING_TEST_" + suffix;
        String property = "smartparking.test." + suffix;
        Files.writeString(directory.resolve(".env"), environmentVariable + "=dotenv-value");
        Dotenv dotenv = Dotenv.configure().directory(directory.toString()).load();

        assertEquals("dotenv-value",
                DatabaseConnection.configuration(property, environmentVariable, dotenv));
    }

    @Test
    void systemPropertyTakesPriorityOverDotEnv(@TempDir Path directory) throws IOException {
        String suffix = UUID.randomUUID().toString().replace("-", "").toUpperCase();
        String environmentVariable = "SMARTPARKING_TEST_" + suffix;
        String property = "smartparking.test." + suffix;
        Files.writeString(directory.resolve(".env"), environmentVariable + "=dotenv-value");
        Dotenv dotenv = Dotenv.configure().directory(directory.toString()).load();
        System.setProperty(property, "system-property-value");

        try {
            assertEquals("system-property-value",
                    DatabaseConnection.configuration(property, environmentVariable, dotenv));
        } finally {
            System.clearProperty(property);
        }
    }
}
