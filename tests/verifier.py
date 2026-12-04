"""Parcours de bout en bout sur deux JVM, dans un dossier de données temporaire."""
from concurrent.futures import ThreadPoolExecutor
from contextlib import ExitStack
from http.client import HTTPConnection
from http.cookies import SimpleCookie
from pathlib import Path
from tempfile import TemporaryDirectory
from typing import NamedTuple
from urllib.parse import urlencode
import os
import socket
import subprocess
import time

RACINE = Path(__file__).resolve().parents[1]


def port_libre():
    with socket.socket() as sock:
        sock.bind(("127.0.0.1", 0))
        return sock.getsockname()[1]


def demarrer(mode, classes, env, dossier, pile):
    journal = dossier / f"{mode}-{time.monotonic_ns()}.log"
    sortie = pile.enter_context(journal.open("wb"))
    processus = subprocess.Popen(
        ["java", "-cp", str(classes), "fr.campus.Demarrer", mode],
        cwd=RACINE, env=env, stdout=sortie, stderr=subprocess.STDOUT,
    )
    pile.callback(arreter, processus)
    attendu = b"Service central RMI sur" if mode == "central" else b"Portail web"
    for _ in range(120):
        if processus.poll() is not None:
            raise RuntimeError(journal.read_text(errors="replace"))
        if attendu in journal.read_bytes():
            return processus
        time.sleep(.1)
    raise RuntimeError(f"Le processus {mode} ne répond pas.")


def arreter(processus):
    if processus.poll() is None:
        processus.terminate()
        processus.wait(timeout=10)


class Reponse(NamedTuple):
    statut: int
    texte: str
    cookie: str | None


class Portail:
    def __init__(self, port):
        self.port = port

    def requete(self, chemin, statut, champs=None, session=None):
        connexion = HTTPConnection("127.0.0.1", self.port, timeout=6)
        entetes = {}
        corps = None
        if session:
            entetes["Cookie"] = f"campus_session={session}"
        if champs is not None:
            entetes.update({"Origin": f"http://127.0.0.1:{self.port}",
                            "Content-Type": "application/x-www-form-urlencoded"})
            corps = urlencode(champs)
        try:
            connexion.request("POST" if champs is not None else "GET", chemin, corps, entetes)
            reponse = connexion.getresponse()
            texte = reponse.read().decode("utf-8")
            attendus = (statut,) if isinstance(statut, int) else statut
            assert reponse.status in attendus, (chemin, reponse.status, attendus, texte[-500:])
            return Reponse(reponse.status, texte, reponse.getheader("Set-Cookie"))
        finally:
            connexion.close()

    def login(self, identifiant, mdp):
        reponse = self.requete("/connexion", 303, {"identifiant": identifiant, "motDePasse": mdp})
        return SimpleCookie(reponse.cookie)["campus_session"].value

    def note(self, session, valeur, version, statut):
        return self.requete("/notes", statut, {"etudiant": "MIV001", "module": "VA",
                             "note": valeur, "version": str(version)}, session)


def verifier():
    with TemporaryDirectory() as tmp, ExitStack() as pile:
        dossier = Path(tmp)
        classes = dossier / "classes"
        classes.mkdir()
        subprocess.run(["javac", "--release", "21", "-encoding", "UTF-8", "-d", str(classes),
                        "-sourcepath", "src", "src/fr/campus/Demarrer.java"], cwd=RACINE, check=True)
        rmi, http = port_libre(), port_libre()
        while http == rmi:
            http = port_libre()
        env = {**os.environ, "CAMPUS_HTTP_HOST": "127.0.0.1", "CAMPUS_HTTP_PORT": str(http),
               "CAMPUS_RMI_PORT": str(rmi), "CAMPUS_NOTES": str(dossier / "notes.csv")}
        central = demarrer("central", classes, env, dossier, pile)
        demarrer("web", classes, env, dossier, pile)
        web = Portail(http)
        web.requete("/", 200)
        web.requete("/style.css", 200)
        web.requete("/releve", 401)
        web.requete("/connexion", 401, {"identifiant": "ADMIN", "motDePasse": "incorrect"})
        lina = web.login("miv001", "Campus-Lina27")
        ines = web.login("MIV003", "Campus-Ines27")
        admin = web.login("ADMIN", "Scolarite-Demo27")
        releve = web.requete("/releve", 200, session=lina).texte
        assert "Lina Amrani" in releve and "14,44" in releve and "En attente" in releve
        vide = web.requete("/releve", 200, session=ines).texte
        assert "<strong>En attente</strong>" in vide
        web.requete("/releve?etudiant=MIV002", 403, session=lina)
        web.requete("/saisie?etudiant=MIV001&module=VA", 403, session=lina)
        web.note(lina, "19", 0, 403)
        web.requete("/releve?etudiant=MIV002", 200, session=admin)
        web.requete("/saisie?etudiant=MIV001&module=VA", 200, session=admin)
        for invalide in ("21", "-1", "12,345", "", "NaN"):
            web.note(admin, invalide, 0, 422)
        web.note(admin, "0", 0, 303)
        zero = web.requete("/releve", 200, session=lina).texte
        assert "11,55" in zero
        web.note(admin, "14,5", 1, 303)
        corrige = web.requete("/releve", 200, session=lina).texte
        assert "<b>14,5</b>" in corrige and "14,45" in corrige
        print("OK - Connexion, isolation des dossiers, ajout, correction et moyenne.")

        def concurrent(valeur):
            return web.note(admin, valeur, 2, (303, 409)).statut

        with ThreadPoolExecutor(max_workers=2) as clients:
            assert sorted(clients.map(concurrent, ["16", "17"])) == [303, 409]
        avant = web.requete("/releve", 200, session=lina).texte
        assert ("<b>16</b>" in avant) != ("<b>17</b>" in avant)
        web.requete("/deconnexion", 303, {}, admin)
        web.requete("/releve", 401, session=admin)
        arreter(central)
        web.requete("/releve", 503, session=lina)
        demarrer("central", classes, env, dossier, pile)
        web.requete("/releve", 401, session=lina)
        apres = web.requete("/releve", 200, session=web.login("MIV001", "Campus-Lina27")).texte
        assert avant == apres
        print("OK - Conflit concurrent, déconnexion, panne et persistance après redémarrage.")


if __name__ == "__main__":
    verifier()
