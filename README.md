# Registre MIV — Gestion des notes et des résultats à distance

Projet de programmation réseaux, Master 2 Informatique visuelle. Une étudiante se connecte depuis son navigateur pour consulter son relevé. La scolarité publie une note ou la corrige. Les deux espaces utilisent les résultats conservés sur un même serveur central.

## Lancer le projet

Sous Windows, décompresser le projet puis ouvrir un terminal dans le dossier qui contient `lancer.cmd`. Un **JDK 21** avec `java` et `javac` dans le PATH suffit. La compilation utilise les bibliothèques du JDK.

```powershell
.\lancer.cmd
```

Ouvrir **[le portail local](http://127.0.0.1:8080/)** dès que le terminal affiche « Portail web ». Laisser le terminal ouvert pendant la démonstration. Arrêter l’application avec **Ctrl+C**. Au premier démarrage le serveur crée `donnees/notes.csv` à partir des exemples. Il recharge ensuite ce fichier à chaque démarrage.

| Rôle | Identifiant | Mot de passe de démonstration | Situation initiale |
|---|---|---|---|
| Étudiante | `MIV001` | `Campus-Lina27` | Lina a trois notes sur quatre. |
| Étudiant | `MIV002` | `Campus-Sami27` | Sami a deux notes. |
| Étudiante | `MIV003` | `Campus-Ines27` | Inès attend ses premiers résultats. |
| Administration | `ADMIN` | `Scolarite-Demo27` | Le service de scolarité peut gérer les trois dossiers. |

Les noms, les coefficients, les notes et les mots de passe sont des exemples fictifs pour un semestre. L’interface fonctionne sans JavaScript, avec des champs étiquetés, une navigation au clavier et une disposition adaptée aux petits écrans.

## Architecture à présenter

```text
Navigateur étudiant ou administrateur
    │  HTTP sur TCP · connexion, consultation, formulaire de saisie
    ▼
PortailWeb + Pages                    présentation et adaptation HTTP
    │  recherche de « Scolarite » dans le registre, puis appel Java RMI
    ▼
ServiceCentral                       authentification, sessions, autorisations
    │
    ▼
DepotNotes                           contrôle des versions, notes et moyenne
    │  lecture / écriture UTF-8
    ▼
donnees/notes.csv                    stockage persistant sur la machine centrale
```

Le navigateur est un client léger. Le portail est à la fois serveur HTTP pour le navigateur et client RMI pour le service central. Le registre RMI écoute par défaut sur le port 1099 de la boucle locale. Il permet au portail de trouver l’objet métier. Les appels suivants atteignent cet objet sur son port RMI attribué par Java. Le navigateur a seulement besoin de l’adresse HTTP du portail.

**Exemple de parcours.** Lina ouvre son relevé. Le portail transmet son jeton de session et son matricule à `consulter`. Le service vérifie que ce dossier est le sien. Le dépôt assemble les lignes du relevé et calcule la moyenne. Le portail reçoit un objet `Releve` sérialisable et génère la page HTML.

## Plan de travail et fichiers à réaliser

Les chemins Java du tableau partent de `src/fr/campus/`. Chaque étape donne un résultat qu’on peut montrer ou expliquer séparément.

| Étape | Fichiers | Travail et résultat attendu |
|---|---|---|
| 1. Modéliser le sujet | `contrat/ServiceNotes.java`, `central/Promotion.java` | Définir le profil, le module, le coefficient, la ligne de note et le relevé. Décrire les appels distants de connexion, de consultation et d’enregistrement. |
| 2. Conserver les résultats | `central/DepotNotes.java`, `exemples/notes.csv` | Lire les notes au démarrage, valider une saisie, calculer la moyenne, écrire le fichier et retrouver la note après redémarrage. |
| 3. Construire le serveur métier | `central/ServiceCentral.java`, `central/ServeurCentral.java` | Vérifier les identifiants et les rôles, créer les sessions, exporter le service et l’inscrire dans le registre RMI. |
| 4. Relier le navigateur au métier | `web/PortailWeb.java` | Recevoir les requêtes HTTP, lire les formulaires, appeler le service RMI et traduire ses réponses en pages ou en erreurs. |
| 5. Construire les écrans | `web/Pages.java`, `web/style.css` | Réaliser la connexion, le relevé étudiant, le sélecteur de dossier et le formulaire d’ajout ou de correction. Le HTML est généré par les méthodes de `Pages`. |
| 6. Assembler et tester | `Demarrer.java`, `lancer.cmd`, `tests/verifier.py` | Lancer l’ensemble ou séparer les deux processus Java. Démontrer les droits d’accès, deux saisies concurrentes et la reprise après une panne. |

### Données et règles de gestion

Un étudiant est identifié par son matricule et un module par son code. La paire `(matricule, module)` désigne une note dans le semestre de démonstration. L’absence de ligne signifie « En attente ». Un zéro est une note publiée et entre dans la moyenne.

| Champ du fichier | Exemple | Rôle |
|---|---|---|
| matricule | MIV001 | Désigne le titulaire du relevé. |
| module | PR | Renvoie au module et à son coefficient. |
| note | 14.5 | Valeur de 0 à 20 inclus, avec au plus deux décimales. L’écran accepte aussi la virgule. |
| version | 1 | Augmente à chaque écriture. Une correction faite depuis un formulaire ancien déclenche un conflit. |

La moyenne pondérée vaut **somme(note × coefficient) / somme des coefficients des notes publiées**. Pour Lina au départ, le calcul est `(14 × 3 + 16,5 × 3 + 12 × 2) / 8 = 14,44` après arrondi. Les méthodes synchronisées du dépôt protègent la lecture et l’écriture simultanées. Le dépôt écrit les nouvelles notes dans un fichier temporaire, remplace atomiquement le CSV central, puis met à jour les données en mémoire.

### Correspondance avec les supports fournis

Les pages indiquées correspondent au numéro de page du PDF. Le chapitre 2 de 2026, pages 6–7, propose un exercice très proche sur la gestion scolaire avec Django et PostgreSQL. Ce projet reprend les rôles et les trois couches de cet exercice. Le choix de Java RMI et d’un fichier central permet de réutiliser les TP et de lancer le projet avec le JDK seul.

| Support | Notion étudiée | Où la retrouver dans le projet |
|---|---|---|
| 2026 · Chap1, p. 15–17 | Transparence d’accès et de partage | Chaque étudiant consulte un relevé par le même portail. Les accès concurrents au dépôt sont contrôlés. |
| 2026 · Chap2, p. 2–8 et 24–25 | Présentation, métier, persistance et client léger | Navigateur et vues HTML, service Java, dépôt central. |
| 2026 · Chap3, p. 22–33 | Appel de méthode distante, objet et registre | Contrat partagé, export du service et recherche par nom. |
| 2026 · TP1, p. 1–3 | Flux et fichiers en Java | Lecture et écriture du CSV en UTF-8. |
| 2026 · TP2, p. 1–2 | Threads et synchronisation d’une ressource partagée | Traitement HTTP par plusieurs threads et opérations `synchronized` sur le dépôt. |
| 2026 · TP3, p. 1–2 | Client/serveur TCP, ports et échanges requête/réponse | Le navigateur dialogue en HTTP sur TCP. Le serveur HTTP du JDK prend en charge les sockets et le décodage du protocole. |
| 2026 · TP4, p. 1 et 4–5 | Interface distante, implémentation, enregistrement, recherche côté client | `ServiceNotes`, `ServeurCentral` et `PortailWeb`. Le registre est créé dans le programme. |
| 2027 · Programmation Réseaux, chapitre 1, p. 13, 17–19 et 27 | HTTP, adresse IP, port, TCP et concurrence | Accès depuis un autre poste et gestion des corrections simultanées. |
| 2027 · Chapitre 2, Architecture centralisée, p. 60–65 | Découpage en niveaux et accès aux données par le serveur | Trois responsabilités logiques. Les composants Java peuvent s’exécuter sur le même poste. |
| 2027 · Cours 3, Mécanismes de communication, p. 14–17 | Appel RMI illustré par le calcul d’une moyenne étudiante | Le service distant renvoie les notes et leur moyenne pondérée. |

## Démonstration pour la soutenance

1. Ouvrir **deux sessions de navigateur indépendantes**, par exemple une fenêtre normale et une fenêtre privée. Connecter Lina dans la première et la scolarité dans la seconde. Deux onglets de la même session partagent le cookie.
2. Chez Lina, montrer les trois notes publiées, la moyenne initiale de **14,44/20** et « En attente » pour Vision artificielle.
3. Dans la scolarité, choisir Lina, puis **Saisir** pour Vision artificielle. Publier **15/20**. Actualiser le relevé étudiant. Il affiche quatre notes et **14,55/20**.
4. Cliquer sur **Modifier** pour la même matière. Essayer **21** pour montrer la validation, puis enregistrer **17**. Après actualisation, la moyenne est **14,95/20**.
5. Dans la session de Lina, ouvrir `/releve?etudiant=MIV002` sur le portail. Le serveur refuse l’accès au relevé de Sami. Dans la session administrative, ce dossier est accessible depuis le sélecteur.
6. Redémarrer le serveur, reconnecter Lina et vérifier que le **17/20** est conservé. Pour montrer un conflit, ouvrir deux formulaires sur la même note avant de valider le premier, puis tenter d’enregistrer le second.

### Montrer deux processus Java et un accès à distance

Après avoir arrêté le mode tout-en-un, ouvrir deux terminaux dans le dossier du projet. Dans le premier, exécuter `.\lancer.cmd central`. Attendre le message du registre RMI. Dans le second, exécuter `.\lancer.cmd web`. Le portail et le service central s’exécutent alors dans deux JVM et communiquent réellement via le registre et l’objet distant.

Pour la démonstration depuis **un deuxième ordinateur sur le même réseau de TP**, démarrer le service central comme ci-dessus. Dans le terminal du portail, remplacer l’adresse d’exemple ci-dessous par l’IPv4 réseau du poste serveur, visible avec `ipconfig`.

```powershell
$env:CAMPUS_HTTP_HOST = "192.168.1.25"
.\lancer.cmd web
```

Sur le deuxième ordinateur, ouvrir `http://192.168.1.25:8080/` avec l’adresse choisie. La communication vers ce port TCP doit être autorisée sur le réseau du laboratoire. Le registre et l’objet RMI restent liés à la boucle locale du serveur. Le mode HTTP et les comptes de démonstration sont destinés à des données fictives sur un réseau de TP.

### Rejouer les vérifications

Le test facultatif demande Python 3.10 ou supérieur et le JDK 21. Depuis le dossier du projet, exécuter `python tests/verifier.py`. Il compile le code, lance deux JVM sur des ports temporaires et utilise son propre fichier de notes. Il vérifie les identifiants incorrects, l’isolation des dossiers, les valeurs refusées, le zéro, la moyenne, l’ajout, la correction, le conflit entre deux écritures, la déconnexion, l’arrêt et la reprise du serveur central.

**Trame de présentation** — Commencer par les deux acteurs et leurs droits. Suivre une consultation du navigateur au fichier. Faire la démonstration de publication et de correction. Conclure avec les preuves de concurrence et de persistance. Une limite à expliquer est la dépendance au serveur central pour accéder aux relevés.
