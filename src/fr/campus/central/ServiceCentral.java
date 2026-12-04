package fr.campus.central;

import fr.campus.contrat.ServiceNotes;
import java.io.IOException;
import java.rmi.RemoteException;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

final class ServiceCentral implements ServiceNotes {
    private record Session(Profil profil, Instant expiration) {}
    private final Map<String, Session> sessions = new ConcurrentHashMap<>();
    private final SecureRandom aleatoire = new SecureRandom();
    private final DepotNotes depot;

    ServiceCentral(DepotNotes depot) { this.depot = depot; }

    @Override public String connecter(String id, String motDePasse) throws RemoteException, Refus {
        Profil profil;
        try {
            profil = Promotion.authentifier(id, motDePasse);
        } catch (GeneralSecurityException e) {
            throw new RemoteException("Authentification indisponible.", e);
        }
        if (profil == null) throw new Refus(Motif.IDENTIFIANTS, "Identifiant ou mot de passe incorrect.");
        Instant maintenant = Instant.now();
        sessions.values().removeIf(s -> !s.expiration.isAfter(maintenant));
        byte[] octets = new byte[32];
        aleatoire.nextBytes(octets);
        String jeton = Base64.getUrlEncoder().withoutPadding().encodeToString(octets);
        sessions.put(jeton, new Session(profil, maintenant.plusSeconds(1800)));
        return jeton;
    }

    @Override public void deconnecter(String session) {
        if (session != null) sessions.remove(session);
    }

    @Override public Profil profil(String session) throws Refus {
        Session s = session == null ? null : sessions.get(session);
        if (s != null && s.expiration.isAfter(Instant.now())) return s.profil;
        if (s != null) sessions.remove(session, s);
        throw new Refus(Motif.SESSION, "Connectez-vous pour accéder à votre espace.");
    }

    private void exigerAdministration(String session) throws Refus {
        if (!profil(session).administrateur()) throw new Refus(Motif.INTERDIT, "Accès réservé au service de scolarité.");
    }

    @Override public List<Profil> etudiants(String session) throws Refus {
        exigerAdministration(session);
        return Promotion.ETUDIANTS;
    }

    @Override public Releve consulter(String session, String matricule) throws Refus {
        Profil demandeur = profil(session);
        if (!demandeur.administrateur() && !demandeur.identifiant().equals(matricule))
            throw new Refus(Motif.INTERDIT, "Vous pouvez uniquement consulter votre propre relevé.");
        return depot.consulter(matricule);
    }

    @Override public void enregistrer(String session, String matricule, String module, String note, long version)
            throws Refus, RemoteException {
        exigerAdministration(session);
        try {
            depot.enregistrer(matricule, module, note, version);
        } catch (IOException e) {
            throw new RemoteException("Écriture du fichier impossible.", e);
        }
    }
}
