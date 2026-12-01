package ch.heigvd.model;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class Text {

    //mettre + de texte et des trucs qui sont cools à écrire
    private static final List<String> POOL = List.of(
            "Le renard brun saute par dessus le chien paresseux",
            "La programmation reseau demande de la rigueur et de la patience",
            "Un bon protocole applicatif est simple clair et bien documente",
            "Les sockets TCP garantissent l ordre et la fiabilite des donnees",
            "Taper vite sans faire d erreur est un art qui s apprend"
    );

    private final String content;

    public Text(String content) {
        this.content = content.replace('\n', ' ').replace('\r', ' ');
    }

    public static Text random() {
        return new Text(POOL.get(ThreadLocalRandom.current().nextInt(POOL.size())));
    }

    public String getContent() {
        return content;
    }

    public int length() {
        return content.length();
    }

    public double accuracy(String typed) {
        int total = Math.max(content.length(), typed.length());
        return total == 0 ? 0 : 100.0 * matches(typed) / total;
    }
    //on considere que en moyenne un mot fait 5 lettres pour calculer le wpm
    public double wpm(String typed, long elapsedMs) {
        return (matches(typed) / 5.0) / (Math.max(elapsedMs, 1) / 60000.0); //60000 cest le nb de ms dans une min si jms
    }

    private int matches(String typed) {
        int n = Math.min(content.length(), typed.length());
        int count = 0;
        for (int i = 0; i < n; i++) {
            if (content.charAt(i) == typed.charAt(i)) {
                count++;
            }
        }
        return count;
    }
}