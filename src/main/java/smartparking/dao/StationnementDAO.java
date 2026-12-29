package smartparking.dao;

import smartparking.enums.StatutStationnement;
import smartparking.model.Stationnement;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class StationnementDAO implements Repository<Stationnement, Long> {
    private final Connection connection;

    public StationnementDAO(Connection connection) {
        this.connection = connection;
    }

    @Override
    public void save(Stationnement stationnement) throws SQLException {
        String sql = "INSERT INTO stationnement "
                + "(vehicule_id, place_id, date_entree, date_sortie, montant, statut) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, stationnement.getVehiculeId());
            statement.setLong(2, stationnement.getPlaceId());
            statement.setTimestamp(3, Timestamp.valueOf(stationnement.getDateEntree()));
            statement.setTimestamp(4, stationnement.getDateSortie() == null
                    ? null : Timestamp.valueOf(stationnement.getDateSortie()));
            statement.setBigDecimal(5, stationnement.getMontant());
            statement.setString(6, stationnement.getStatut().name());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    stationnement.setId(keys.getLong(1));
                }
            }
        }
    }

    @Override
    public Optional<Stationnement> findById(Long id) throws SQLException {
        String sql = "SELECT id, vehicule_id, place_id, date_entree, date_sortie, montant, statut "
                + "FROM stationnement WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(map(result)) : Optional.empty();
            }
        }
    }

    public Optional<Stationnement> findActiveByVehiculeIdForUpdate(long vehiculeId) throws SQLException {
        String sql = "SELECT id, vehicule_id, place_id, date_entree, date_sortie, montant, statut "
                + "FROM stationnement WHERE vehicule_id = ? AND statut = 'ACTIF' FOR UPDATE";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, vehiculeId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(map(result)) : Optional.empty();
            }
        }
    }

    public List<Stationnement> findByVehiculeId(long vehiculeId) throws SQLException {
        String sql = "SELECT id, vehicule_id, place_id, date_entree, date_sortie, montant, statut "
                + "FROM stationnement WHERE vehicule_id = ? ORDER BY date_entree DESC";
        List<Stationnement> historique = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, vehiculeId);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    historique.add(map(result));
                }
            }
        }
        return historique;
    }

    @Override
    public List<Stationnement> findAll() throws SQLException {
        String sql = "SELECT id, vehicule_id, place_id, date_entree, date_sortie, montant, statut "
                + "FROM stationnement ORDER BY date_entree DESC";
        List<Stationnement> stationnements = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                stationnements.add(map(result));
            }
        }
        return stationnements;
    }

    @Override
    public void update(Stationnement stationnement) throws SQLException {
        String sql = "UPDATE stationnement SET vehicule_id = ?, place_id = ?, date_entree = ?, "
                + "date_sortie = ?, montant = ?, statut = ? WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, stationnement.getVehiculeId());
            statement.setLong(2, stationnement.getPlaceId());
            statement.setTimestamp(3, Timestamp.valueOf(stationnement.getDateEntree()));
            statement.setTimestamp(4, stationnement.getDateSortie() == null
                    ? null : Timestamp.valueOf(stationnement.getDateSortie()));
            statement.setBigDecimal(5, stationnement.getMontant());
            statement.setString(6, stationnement.getStatut().name());
            statement.setLong(7, stationnement.getId());
            statement.executeUpdate();
        }
    }

    @Override
    public void delete(Long id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("DELETE FROM stationnement WHERE id = ?")) {
            statement.setLong(1, id);
            statement.executeUpdate();
        }
    }

    private Stationnement map(ResultSet result) throws SQLException {
        Timestamp dateSortie = result.getTimestamp("date_sortie");
        return new Stationnement(result.getLong("id"), result.getLong("vehicule_id"),
                result.getLong("place_id"), result.getTimestamp("date_entree").toLocalDateTime(),
                dateSortie == null ? null : dateSortie.toLocalDateTime(),
                result.getBigDecimal("montant"),
                StatutStationnement.valueOf(result.getString("statut")));
    }
}
