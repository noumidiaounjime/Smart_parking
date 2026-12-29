package smartparking.service;

import java.math.BigDecimal;

public class StatistiquesParking {
    private final long parkingId;
    private final String nomParking;
    private final double tauxOccupation;
    private final BigDecimal recettes;
    private final double dureeMoyenneMinutes;

    public StatistiquesParking(long parkingId, String nomParking, double tauxOccupation,
                               BigDecimal recettes, double dureeMoyenneMinutes) {
        this.parkingId = parkingId;
        this.nomParking = nomParking;
        this.tauxOccupation = tauxOccupation;
        this.recettes = recettes;
        this.dureeMoyenneMinutes = dureeMoyenneMinutes;
    }

    public long getParkingId() {
        return parkingId;
    }

    public String getNomParking() {
        return nomParking;
    }

    public double getTauxOccupation() {
        return tauxOccupation;
    }

    public BigDecimal getRecettes() {
        return recettes;
    }

    public double getDureeMoyenneMinutes() {
        return dureeMoyenneMinutes;
    }
}
