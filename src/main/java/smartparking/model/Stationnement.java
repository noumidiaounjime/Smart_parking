package smartparking.model;

import smartparking.enums.StatutStationnement;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Stationnement {
    private long id;
    private long vehiculeId;
    private long placeId;
    private LocalDateTime dateEntree;
    private LocalDateTime dateSortie;
    private BigDecimal montant;
    private StatutStationnement statut;

    public Stationnement() {
    }

    public Stationnement(long id, long vehiculeId, long placeId, LocalDateTime dateEntree,
                         LocalDateTime dateSortie, BigDecimal montant, StatutStationnement statut) {
        this.id = id;
        this.vehiculeId = vehiculeId;
        this.placeId = placeId;
        this.dateEntree = dateEntree;
        this.dateSortie = dateSortie;
        this.montant = montant;
        this.statut = statut;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getVehiculeId() {
        return vehiculeId;
    }

    public void setVehiculeId(long vehiculeId) {
        this.vehiculeId = vehiculeId;
    }

    public long getPlaceId() {
        return placeId;
    }

    public void setPlaceId(long placeId) {
        this.placeId = placeId;
    }

    public LocalDateTime getDateEntree() {
        return dateEntree;
    }

    public void setDateEntree(LocalDateTime dateEntree) {
        this.dateEntree = dateEntree;
    }

    public LocalDateTime getDateSortie() {
        return dateSortie;
    }

    public void setDateSortie(LocalDateTime dateSortie) {
        this.dateSortie = dateSortie;
    }

    public BigDecimal getMontant() {
        return montant;
    }

    public void setMontant(BigDecimal montant) {
        this.montant = montant;
    }

    public StatutStationnement getStatut() {
        return statut;
    }

    public void setStatut(StatutStationnement statut) {
        this.statut = statut;
    }
}
