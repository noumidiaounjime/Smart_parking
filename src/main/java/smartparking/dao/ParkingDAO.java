package smartparking.dao;

import smartparking.model.Parking;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ParkingDAO implements Repository<Parking, Long> {
    private final Connection connection;

    public ParkingDAO(Connection connection) {
        this.connection = connection;
    }

    @Override
    public void save(Parking parking) throws SQLException {
        String sql = "INSERT INTO parking (nom, adresse, capacite) VALUES (?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, parking.getNom());
            statement.setString(2, parking.getAdresse());
            statement.setInt(3, parking.getCapacite());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    parking.setId(keys.getLong(1));
                }
            }
        }
    }

    @Override
    public Optional<Parking> findById(Long id) throws SQLException {
        String sql = "SELECT id, nom, adresse, capacite FROM parking WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(map(result)) : Optional.empty();
            }
        }
    }

    public Optional<Parking> findByIdForUpdate(long id) throws SQLException {
        String sql = "SELECT id, nom, adresse, capacite FROM parking WHERE id = ? FOR UPDATE";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(map(result)) : Optional.empty();
            }
        }
    }

    @Override
    public List<Parking> findAll() throws SQLException {
        String sql = "SELECT id, nom, adresse, capacite FROM parking ORDER BY id";
        List<Parking> parkings = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                parkings.add(map(result));
            }
        }
        return parkings;
    }

    @Override
    public void update(Parking parking) throws SQLException {
        String sql = "UPDATE parking SET nom = ?, adresse = ?, capacite = ? WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, parking.getNom());
            statement.setString(2, parking.getAdresse());
            statement.setInt(3, parking.getCapacite());
            statement.setLong(4, parking.getId());
            statement.executeUpdate();
        }
    }

    @Override
    public void delete(Long id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("DELETE FROM parking WHERE id = ?")) {
            statement.setLong(1, id);
            statement.executeUpdate();
        }
    }

    private Parking map(ResultSet result) throws SQLException {
        return new Parking(result.getLong("id"), result.getString("nom"),
                result.getString("adresse"), result.getInt("capacite"));
    }
}
