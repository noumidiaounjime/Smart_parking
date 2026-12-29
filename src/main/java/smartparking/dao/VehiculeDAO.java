package smartparking.dao;

import smartparking.enums.TypeVehicule;
import smartparking.model.Vehicule;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class VehiculeDAO implements Repository<Vehicule, Long> {
    private final Connection connection;

    public VehiculeDAO(Connection connection) {
        this.connection = connection;
    }

    @Override
    public void save(Vehicule vehicule) throws SQLException {
        String sql = "INSERT INTO vehicule (immatriculation, proprietaire, type, autorisation_pmr) "
                + "VALUES (?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, vehicule.getImmatriculation());
            statement.setString(2, vehicule.getProprietaire());
            statement.setString(3, vehicule.getType().name());
            statement.setBoolean(4, vehicule.isAutorisationPmr());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    vehicule.setId(keys.getLong(1));
                }
            }
        }
    }

    @Override
    public Optional<Vehicule> findById(Long id) throws SQLException {
        String sql = "SELECT id, immatriculation, proprietaire, type, autorisation_pmr "
                + "FROM vehicule WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(map(result)) : Optional.empty();
            }
        }
    }

    public Optional<Vehicule> findByImmatriculation(String immatriculation) throws SQLException {
        return findByImmatriculation(immatriculation, false);
    }

    public Optional<Vehicule> findByImmatriculationForUpdate(String immatriculation) throws SQLException {
        return findByImmatriculation(immatriculation, true);
    }

    private Optional<Vehicule> findByImmatriculation(String immatriculation, boolean forUpdate)
            throws SQLException {
        String sql = "SELECT id, immatriculation, proprietaire, type, autorisation_pmr "
                + "FROM vehicule WHERE immatriculation = ?" + (forUpdate ? " FOR UPDATE" : "");
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, immatriculation);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(map(result)) : Optional.empty();
            }
        }
    }

    @Override
    public List<Vehicule> findAll() throws SQLException {
        String sql = "SELECT id, immatriculation, proprietaire, type, autorisation_pmr "
                + "FROM vehicule ORDER BY immatriculation";
        List<Vehicule> vehicules = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                vehicules.add(map(result));
            }
        }
        return vehicules;
    }

    @Override
    public void update(Vehicule vehicule) throws SQLException {
        String sql = "UPDATE vehicule SET immatriculation = ?, proprietaire = ?, "
                + "type = ?, autorisation_pmr = ? WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, vehicule.getImmatriculation());
            statement.setString(2, vehicule.getProprietaire());
            statement.setString(3, vehicule.getType().name());
            statement.setBoolean(4, vehicule.isAutorisationPmr());
            statement.setLong(5, vehicule.getId());
            statement.executeUpdate();
        }
    }

    @Override
    public void delete(Long id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("DELETE FROM vehicule WHERE id = ?")) {
            statement.setLong(1, id);
            statement.executeUpdate();
        }
    }

    private Vehicule map(ResultSet result) throws SQLException {
        return new Vehicule(result.getLong("id"), result.getString("immatriculation"),
                result.getString("proprietaire"),
                TypeVehicule.valueOf(result.getString("type")), result.getBoolean("autorisation_pmr"));
    }
}
