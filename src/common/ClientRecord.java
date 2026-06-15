package common;

import java.io.Serializable;

public class ClientRecord implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private String numClient;
    private String nom;
    private String adresse;
    private double solde;

    public ClientRecord() {}

    public ClientRecord(String numClient, String nom, String adresse, double solde) {
        this.numClient = numClient;
        this.nom = nom;
        this.adresse = adresse;
        this.solde = solde;
    }

    // Getters and Setters
    public String getNumClient() { return numClient; }
    public void setNumClient(String numClient) { this.numClient = numClient; }
    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }
    public String getAdresse() { return adresse; }
    public void setAdresse(String adresse) { this.adresse = adresse; }
    public double getSolde() { return solde; }
    public void setSolde(double solde) { this.solde = solde; }

    @Override
    public String toString() {
        return "ClientRecord [numClient=" + numClient + ", nom=" + nom + ", adresse=" + adresse + ", solde=" + solde + "]";
    }
}
