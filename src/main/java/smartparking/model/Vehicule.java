package smartparking.model;

import smartparking.enums.TypeVehicule;

public class Vehicule {
    private long id;
    private String immatriculation;
    private String proprietaire;
    private TypeVehicule type;
    private boolean autorisationPmr;

    public Vehicule() {
    }

    public Vehicule(long id, String immatriculation, String proprietaire,
                    TypeVehicule type, boolean autorisationPmr) {
        this.id = id;
        this.immatriculation = immatriculation;
        this.proprietaire = proprietaire;
        this.type = type;
        this.autorisationPmr = autorisationPmr;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getImmatriculation() {
        return immatriculation;
    }

    public void setImmatriculation(String immatriculation) {
        this.immatriculation = immatriculation;
    }

    public String getProprietaire() {
        return proprietaire;
    }

    public void setProprietaire(String proprietaire) {
        this.proprietaire = proprietaire;
    }

    public TypeVehicule getType() {
        return type;
    }

    public void setType(TypeVehicule type) {
        this.type = type;
    }

    public boolean isAutorisationPmr() {
        return autorisationPmr;
    }

    public void setAutorisationPmr(boolean autorisationPmr) {
        this.autorisationPmr = autorisationPmr;
    }
}
