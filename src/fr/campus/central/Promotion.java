package fr.campus.central;

import fr.campus.contrat.ServiceNotes.Matiere;
import fr.campus.contrat.ServiceNotes.Profil;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

final class Promotion {
    private record Compte(Profil profil, String sel, String empreinte) {}
    private static final List<Compte> COMPTES = List.of(
        new Compte(new Profil("MIV001", "Lina Amrani", false),
            "c4a98d5931ad88dc84386ea998789ebe", "9124bc092775e847e671306a57485b9b44ff21b46baa06ef0d299e12552dc742"),
        new Compte(new Profil("MIV002", "Sami Haddad", false),
            "3a157554d727c9e832614676c78e25d7", "7a903485a63119d53b9cff2cd904842935f44ac2317b180996fbcc4d556fccbb"),
        new Compte(new Profil("MIV003", "Inès Rahmani", false),
            "f72fc7a50fc1d83a2f4acb7242fd5ec1", "41317239b5dccd9f3525174369f0aa92340ffb14e394381a1da1bb79450c17eb"),
        new Compte(new Profil("ADMIN", "Service de scolarité", true),
            "107cc2a2499b53ad5af28ae30d6803ba", "4c09816607ecd9fe2bd9c001144469b30a0d8caedfc7e0fb79686dbebf9b805c")
    );
    static final List<Profil> ETUDIANTS = COMPTES.stream().map(Compte::profil)
            .filter(p -> !p.administrateur()).toList();
    static final List<Matiere> MATIERES = List.of(
        new Matiere("PR", "Programmation réseaux", 3),
        new Matiere("TAI", "Traitement et analyse d’images", 3),
        new Matiere("IG", "Informatique graphique", 2),
        new Matiere("VA", "Vision artificielle", 2)
    );

    static Profil authentifier(String id, String motDePasse) throws GeneralSecurityException {
        if (id == null || motDePasse == null || motDePasse.length() > 256) return null;
        String identifiant = id.strip().toUpperCase(Locale.ROOT);
        Compte compte = COMPTES.stream().filter(c -> c.profil.identifiant().equals(identifiant))
                .findFirst().orElse(COMPTES.get(0));
        HexFormat hex = HexFormat.of();
        PBEKeySpec spec = new PBEKeySpec(motDePasse.toCharArray(), hex.parseHex(compte.sel), 120000, 256);
        try {
            byte[] valeur = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            boolean valide = MessageDigest.isEqual(valeur, hex.parseHex(compte.empreinte));
            return valide && compte.profil.identifiant().equals(identifiant) ? compte.profil : null;
        } finally {
            spec.clearPassword();
        }
    }
}
