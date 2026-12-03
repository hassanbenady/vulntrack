package tn.fss.vulntrack.client;

/**
 * Point d'entrée sans héritage de Application : permet de lancer l'interface depuis le classpath
 * (java -cp ... tn.fss.vulntrack.client.Launcher) en plus de « mvn javafx:run ».
 */
public class Launcher {
    public static void main(String[] args) {
        App.main(args);
    }
}
