package smartparking.model;

import smartparking.enums.EtatPlace;
import smartparking.enums.TypePlace;

public class Place {
    private long id;
    private int numero;
    private TypePlace type;
    private EtatPlace etat;
    private long parkingId;

    public Place() {
    }

    public Place(long id, int numero, TypePlace type, EtatPlace etat, long parkingId) {
        this.id = id;
        this.numero = numero;
        this.type = type;
        this.etat = etat;
        this.parkingId = parkingId;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public int getNumero() {
        return numero;
    }

    public void setNumero(int numero) {
        this.numero = numero;
    }

    public TypePlace getType() {
        return type;
    }

    public void setType(TypePlace type) {
        this.type = type;
    }

    public EtatPlace getEtat() {
        return etat;
    }

    public void setEtat(EtatPlace etat) {
        this.etat = etat;
    }

    public long getParkingId() {
        return parkingId;
    }

    public void setParkingId(long parkingId) {
        this.parkingId = parkingId;
    }
}
