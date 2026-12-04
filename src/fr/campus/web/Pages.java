package fr.campus.web;

import fr.campus.contrat.ServiceNotes.*;
import java.math.BigDecimal;
import java.util.List;

/** Vues HTML rendues sur le serveur. Tous les formulaires fonctionnent sans JavaScript. */
final class Pages {
    private static String h(Object valeur) {
        if (valeur == null) return "";
        return valeur.toString().replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;");
    }

    private static String nombre(BigDecimal valeur) {
        return valeur == null ? "—" : valeur.stripTrailingZeros().toPlainString().replace('.', ',');
    }

    private static String page(String titre, Profil profil, String corps) {
        String compte = profil == null ? "" : """
            <div class="account"><span>%s</span><form method="post" action="/deconnexion">
            <button class="quiet">Déconnexion</button></form></div>""".formatted(h(profil.nom()));
        return """
            <!doctype html><html lang="fr"><head><meta charset="utf-8">
            <meta name="viewport" content="width=device-width,initial-scale=1">
            <title>%s · Registre MIV</title><link rel="stylesheet" href="/style.css"></head><body>
            <a class="skip" href="#contenu">Aller au contenu</a>
            <header><div class="wrap bar"><a class="brand" href="/" aria-label="Registre MIV, accueil">
            <i class="mark" aria-hidden="true"></i><span>Registre <b>MIV</b></span></a>%s</div></header>
            <main id="contenu" class="wrap" tabindex="-1">%s</main>
            <footer class="wrap"><span>Registre MIV</span><span>Master 2 · Informatique visuelle</span></footer>
            </body></html>""".formatted(h(titre), compte, corps);
    }

    private static String alerte(String message) {
        return message.isEmpty() ? "" : "<p class=\"alert\" role=\"alert\">" + h(message) + "</p>";
    }

    static String connexion(String message, String identifiant) {
        return page("Connexion", null, """
            <div class="entry">
            <section class="cover" aria-labelledby="titre-accueil">
              <div><p class="kicker light">Scolarité · Master 2</p><h1 id="titre-accueil">Le registre<br> des notes<span>.</span></h1>
              <p class="intro">Consultez votre relevé de notes et suivez les résultats publiés pour chaque module.</p></div>
              <div class="cover-bottom"><span class="discipline">Informatique visuelle</span>
              <span>Année universitaire 2026–2027</span></div>
            </section>
            <section class="login"><p class="kicker">Portail académique</p><h2>Connexion</h2>
            <p class="sub">Accédez à votre espace étudiant ou de scolarité.</p>%s
            <form method="post" action="/connexion">
              <label for="id">Identifiant</label><input id="id" name="identifiant" value="%s" autocomplete="username" maxlength="40" required>
              <label for="mdp">Mot de passe</label><input id="mdp" name="motDePasse" type="password" autocomplete="current-password" maxlength="256" required>
              <button class="primary full">Se connecter</button>
            </form>
            <details><summary>Comptes de démonstration</summary>
            <p>Étudiante · <code>MIV001</code><br>Mot de passe · <code>Campus-Lina27</code></p>
            <p>Scolarité · <code>ADMIN</code><br>Mot de passe · <code>Scolarite-Demo27</code></p></details>
            </section></div>""".formatted(alerte(message), h(identifiant)));
    }

    static String tableau(Profil profil, Releve releve, List<Profil> etudiants, boolean succes) {
        boolean admin = profil.administrateur();
        String titre = admin ? "Gestion des notes" : "Mon relevé de notes";
        var corps = new StringBuilder("<section class=\"heading\"><p class=\"kicker\">")
            .append(admin ? "Espace scolarité" : "Espace étudiant").append(" · Semestre 1</p><h1>")
            .append(titre).append("</h1><p class=\"sub\">Master 2 Informatique visuelle · 2026–2027</p></section>");
        if (succes) corps.append("<p class=\"success\" role=\"status\">La note a été enregistrée. Le relevé est à jour.</p>");
        if (admin) {
            corps.append("<form class=\"picker\" method=\"get\" action=\"/releve\"><div><label for=\"etudiant\">Dossier étudiant</label>")
                .append("<select id=\"etudiant\" name=\"etudiant\">");
            for (Profil p : etudiants) {
                corps.append("<option value=\"").append(h(p.identifiant())).append("\"")
                    .append(p.equals(releve.etudiant()) ? " selected" : "").append(">")
                    .append(h(p.nom())).append(" · ").append(h(p.identifiant())).append("</option>");
            }
            corps.append("</select></div><button class=\"secondary\">Afficher le relevé</button></form>");
        }
        String moyenne = releve.moyenne() == null ? "En attente"
                : nombre(releve.moyenne()) + " <small>/ 20</small>";
        corps.append("""
            <section class="summary" aria-label="Synthèse du relevé">
            <div><p class="kicker">Titulaire du relevé</p><h2>%s</h2><span class="mono">Matricule %s</span></div>
            <div><p class="kicker">Moyenne pondérée</p><strong>%s</strong></div>
            <div><p class="kicker">Notes publiées</p><strong>%d <small>/ %d</small></strong></div></section>
            <section class="results"><h2>Résultats par module</h2><div class="table-scroll" tabindex="0" role="region" aria-label="Tableau des résultats">
            <table><caption class="sr">Notes du premier semestre pour %s</caption>
            <thead><tr><th scope="col">Module</th><th scope="col">Coeff.</th><th scope="col">Note / 20</th>%s</tr></thead><tbody>
            """.formatted(h(releve.etudiant().nom()), h(releve.etudiant().identifiant()), moyenne,
                releve.publiees(), releve.lignes().size(), h(releve.etudiant().nom()), admin ? "<th scope=\"col\">Action</th>" : ""));
        for (Ligne l : releve.lignes()) {
            Matiere m = l.matiere();
            String note = l.note() == null ? "<span class=\"pending\">En attente</span>" : "<b>" + nombre(l.note()) + "</b>";
            corps.append("<tr><th scope=\"row\"><span class=\"code\">").append(h(m.code())).append("</span>")
                .append(h(m.libelle())).append("</th><td>").append(m.coefficient()).append("</td><td>").append(note).append("</td>");
            if (admin) {
                corps.append("<td><a href=\"/saisie?etudiant=").append(h(releve.etudiant().identifiant()))
                    .append("&amp;module=").append(h(m.code())).append("\">").append(l.note() == null ? "Saisir" : "Modifier")
                    .append("<span class=\"sr\"> la note de ").append(h(m.libelle())).append("</span></a></td>");
            }
            corps.append("</tr>");
        }
        corps.append("</tbody></table></div><p class=\"footnote\">La moyenne utilise les coefficients des modules dont la note est publiée.</p></section>");
        return page(titre, profil, corps.toString());
    }

    static String saisie(Profil profil, Releve releve, Ligne l, String saisie, String erreur) {
        String id = h(releve.etudiant().identifiant());
        String titre = l.note() == null ? "Saisir une note" : "Modifier une note";
        String contenu = """
            <div class="edit"><a href="/releve?etudiant=%s">Retour au relevé</a>
            <section class="heading"><p class="kicker">Espace scolarité · Semestre 1</p><h1>%s</h1></section>
            <div class="edit-card"><p class="kicker">%s · %s</p><h2>%s</h2>
            <p class="sub">%s · Coefficient %d</p>
            <p>Note actuelle · <b>%s</b></p>%s
            <form method="post" action="/notes">
              <input type="hidden" name="etudiant" value="%s"><input type="hidden" name="module" value="%s">
              <input type="hidden" name="version" value="%d">
              <label for="note">Note sur 20</label><input id="note" name="note" value="%s" inputmode="decimal" maxlength="5" required aria-describedby="aide-note">
              <p class="help" id="aide-note">De 0 à 20. Vous pouvez saisir une virgule, par exemple 14,5.</p>
              <div class="actions"><button class="primary">Enregistrer la note</button><a href="/releve?etudiant=%s">Annuler</a></div>
            </form></div></div>""".formatted(id, titre, id, h(releve.etudiant().nom()), h(l.matiere().libelle()),
                h(l.matiere().code()), l.matiere().coefficient(), l.note() == null ? "En attente" : nombre(l.note())+" / 20",
                alerte(erreur), id, h(l.matiere().code()), l.version(), h(saisie), id);
        return page(titre, profil, contenu);
    }

    static String erreur(String message) {
        return page("Demande interrompue", null, "<div class=\"edit\"><h1>Demande interrompue</h1>"
                + alerte(message) + "<a href=\"/\">Revenir au portail</a></div>");
    }
}
