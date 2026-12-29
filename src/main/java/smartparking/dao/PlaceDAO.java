package smartparking.dao;

import smartparking.enums.EtatPlace;
import smartparking.enums.TypePlace;
import smartparking.model.Place;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class PlaceDAO implements Repository<Place, Long> {
    private final Connection connection;

    public PlaceDAO(Connection connection) {
        this.connection = connection;
    }

    @Override
    public void save(Place place) throws SQLException {
        String sql = "INSERT INTO place (numero, type, etat, parking_id) VALUES (?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, place.getNumero());
            statement.setString(2, place.getType().name());
            statement.setString(3, place.getEtat().name());
            statement.setLong(4, place.getParkingId());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    place.setId(keys.getLong(1));
                }
            }
        }
    }

    @Override
    public Optional<Place> findById(Long id) throws SQLException {
        String sql = "SELECT id, numero, type, etat, parking_id FROM place WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(map(result)) : Optional.empty();
            }
        }
    }

    @Override
    public List<Place> findAll() throws SQLException {
        String sql = "SELECT id, numero, type, etat, parking_id FROM place ORDER BY parking_id, numero";
        List<Place> places = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                places.add(map(result));
            }
        }
        return places;
    }

    public List<Place> findByParkingId(long parkingId) throws SQLException {
        String sql = "SELECT id, numero, type, etat, parking_id FROM place "
                + "WHERE parking_id = ? ORDER BY numero";
        List<Place> places = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, parkingId);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    places.add(map(result));
                }
            }
        }
        return places;
    }

    public int countByParkingId(long parkingId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM place WHERE parking_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, parkingId);
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getInt(1);
            }
        }
    }

    public Optional<Place> findAvailableCompatibleForUpdate(long parkingId, List<TypePlace> priority)
            throws SQLException {
        if (priority.isEmpty()) {
            return Optional.empty();
        }

        String placeholders = String.join(", ", java.util.Collections.nCopies(priority.size(), "?"));
        StringBuilder caseOrder = new StringBuilder("CASE type ");
        for (int i = 0; i < priority.size(); i++) {
            caseOrder.append("WHEN ? THEN ").append(i).append(' ');
        }
        caseOrder.append("ELSE ").append(priority.size()).append(" END");

        String sql = "SELECT id, numero, type, etat, parking_id FROM place "
                + "WHERE parking_id = ? AND etat = 'LIBRE' AND type IN (" + placeholders + ") "
                + "ORDER BY " + caseOrder + ", numero LIMIT 1 FOR UPDATE SKIP LOCKED";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            int index = 1;
            statement.setLong(index++, parkingId);
            for (TypePlace type : priority) {
                statement.setString(index++, type.name());
            }
            for (TypePlace type : priority) {
                statement.setString(index++, type.name());
            }
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(map(result)) : Optional.empty();
            }
        }
    }

    public boolean updateEtat(long placeId, EtatPlace expected, EtatPlace next) throws SQLException {
        String sql = "UPDATE place SET etat = ? WHERE id = ? AND etat = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, next.name());
            statement.setLong(2, placeId);
            statement.setString(3, expected.name());
            return statement.executeUpdate() == 1;
        }
    }

    @Override
    public void update(Place place) throws SQLException {
        String sql = "UPDATE place SET numero = ?, type = ?, etat = ?, parking_id = ? WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, place.getNumero());
            statement.setString(2, place.getType().name());
            statement.setString(3, place.getEtat().name());
            statement.setLong(4, place.getParkingId());
            statement.setLong(5, place.getId());
            statement.executeUpdate();
        }
    }

    @Override
    public void delete(Long id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("DELETE FROM place WHERE id = ?")) {
            statement.setLong(1, id);
            statement.executeUpdate();
        }
    }

    private Place map(ResultSet result) throws SQLException {
        return new Place(result.getLong("id"), result.getInt("numero"),
                TypePlace.valueOf(result.getString("type")),
                EtatPlace.valueOf(result.getString("etat")), result.getLong("parking_id"));
    }
}
