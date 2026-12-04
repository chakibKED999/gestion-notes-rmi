package fr.campus.contrat;

import java.io.Serializable;
import java.math.BigDecimal;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

/** Contrat partagé par le serveur central et son client, le portail web. */
public interface ServiceNotes extends Remote {
    String NOM = "Scolarite";

    record Profil(String identifiant, String nom, boolean administrateur) implements Serializable {}
    record Matiere(String code, String libelle, int coefficient) implements Serializable {}
    record Ligne(Matiere matiere, BigDecimal note, long version) implements Serializable {}
    record Releve(Profil etudiant, List<Ligne> lignes, BigDecimal moyenne, int publiees)
            implements Serializable {}

    enum Motif { IDENTIFIANTS, SESSION, INTERDIT, INTROUVABLE, NOTE_INVALIDE, CONFLIT }

    class Refus extends Exception {
        private static final long serialVersionUID = 1L;
        public final Motif motif;
        public Refus(Motif motif, String message) {
            super(message);
            this.motif = motif;
        }
    }

    String connecter(String identifiant, String motDePasse) throws RemoteException, Refus;
    void deconnecter(String session) throws RemoteException;
    Profil profil(String session) throws RemoteException, Refus;
    List<Profil> etudiants(String session) throws RemoteException, Refus;
    Releve consulter(String session, String matricule) throws RemoteException, Refus;
    void enregistrer(String session, String matricule, String module, String note, long version)
            throws RemoteException, Refus;
}
