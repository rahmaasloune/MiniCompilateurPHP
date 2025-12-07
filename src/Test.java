import java.util.*;
import java.io.*;

public class Test {

    public static void main(String[] args) throws FileNotFoundException {
        String nomFichier = "input.txt"; 

        // Lecture du fichier
        Scanner sc = new Scanner(new File(nomFichier));
        StringBuilder codeBuilder = new StringBuilder();
        while (sc.hasNextLine()) codeBuilder.append(sc.nextLine()).append("\n");
        sc.close();

        codeBuilder.append("#"); // marqueur de fin
        String code = codeBuilder.toString();

        // =============================
        // Analyse lexicale
        // =============================
        Vector<String[]> erreursLex = new Vector<>();
        Vector<String[]> tokens = AnalyseurLexical.analyse(code, erreursLex);

        System.out.println("\n========== TOKENS ==========");
        for (String[] t : tokens) 
            System.out.println("Token : " + t[0] + " -> " + t[1]);

        // =============================
        // Analyse syntaxique
        // =============================
        AnalyseurSyntaxique.tokens = tokens;           // assigner tokens statique
        AnalyseurSyntaxique.i = 0;                     // index initial
        AnalyseurSyntaxique.erreurs = new Vector<>();  // initialiser erreurs
        AnalyseurSyntaxique.Program();                 // lancer l'analyse

        // =============================
        // Affichage final
        // =============================
        if (erreursLex.isEmpty() && AnalyseurSyntaxique.erreurs.isEmpty()) {
            System.out.println("\ncode accepte");
        } else {
            if (!erreursLex.isEmpty()) {
                System.out.println("\nErreurs lexicales :");
                for (String[] e : erreursLex)
                    System.out.println("  - '" + e[0] + "' (ligne " + e[2] + ")");
            }
            if (!AnalyseurSyntaxique.erreurs.isEmpty()) {
                System.out.println("\nErreurs syntaxiques :");
                for (String e : AnalyseurSyntaxique.erreurs)
                    System.out.println("  - " + e);
            }
        }
    }
}
