package fr.campus.central;

import fr.campus.contrat.ServiceNotes;
import java.net.*;
import java.nio.file.Path;
import java.rmi.registry.*;
import java.rmi.server.*;

public final class ServeurCentral {
    // Garder l'implémentation exportée en vie pendant toute la durée du serveur.
    private static ServiceCentral service;
    private static Registry registre;

    public static void demarrer(int port, Path fichier) throws Exception {
        System.setProperty("java.rmi.server.hostname", "127.0.0.1");
        RMIServerSocketFactory locale = p -> new ServerSocket(p, 50, InetAddress.getByName("127.0.0.1"));
        registre = LocateRegistry.createRegistry(port, null, locale);
        service = new ServiceCentral(new DepotNotes(fichier, Path.of("exemples", "notes.csv")));
        var distant = UnicastRemoteObject.exportObject(service, 0, null, locale);
        registre.rebind(ServiceNotes.NOM, distant);
        System.out.println("Service central RMI sur 127.0.0.1:" + port + " | " + fichier.toAbsolutePath());
    }
}
