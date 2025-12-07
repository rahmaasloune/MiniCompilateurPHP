import java.util.Scanner;
import java.util.Vector;

public class AnalyseurLexical {

    // Liste COMPLÈTE des mots-clés PHP
    static String[] phpKeywords = {
        "__halt_compiler", "abstract", "and", "array", "as", "break", "callable", "case",
        "catch", "class", "clone", "const", "continue", "declare", "default", "die", "do",
        "echo", "else", "elseif", "empty", "enddeclare", "endfor", "endforeach", "endif",
        "endswitch", "endwhile", "enum", "eval", "exit", "extends", "final", "finally",
        "fn", "for", "foreach", "function", "global", "goto", "if", "implements", "include",
        "include_once", "instanceof", "insteadof", "interface", "isset", "list", "match",
        "namespace", "new", "or", "print", "private", "protected", "public", "readonly",
        "require", "require_once", "return", "static", "switch", "throw", "trait", "try",
        "unset", "use", "var", "while", "xor", "yield"
    };

    // Mots-clés personnels à détecter
    static String[] clePersonnel = {"asloune", "rahma"};

    // Liste COMPLÈTE des opérateurs PHP
    static String[] operators = {
        "===", "!==", "<=>", "<<=", ">>=", "??", "||", "&&", "++", "--", "->", "::",
        "+=", "-=", "*=", "/=", "%=", ".=", "**=", "==", "!=", "<=", ">=", "=>",
        "<<", ">>", "|=", "&=", "^=", "~=", "?", ":", "=", "<", ">", "!", "+",
        "-", "*", "/", "%", ".", "|", "&", "^", "~", "@"
    };

    static String[] punctuation = {"{", "}", "(", ")", ";", "[", "]", ","};

    // Vérifie si un mot est dans la liste
    static boolean contientExact(String mot, String[] liste) {
        for (String x : liste) if (x.equals(mot)) return true;
        return false;
    }

    // Vérifie si un mot est dans la liste (insensible à la casse)
    static boolean contientIgnoreMN(String mot, String[] liste) {
        String inner = mot.replace("\"", "").replace("'", "");
        for (String x : liste) if (x.equalsIgnoreCase(inner)) return true;
        return false;
    }

    // Retourne le type du lexème
    static String type(String lex) {
        if (contientExact(lex, phpKeywords)) return "MotCle";
        if (contientIgnoreMN(lex, clePersonnel)) return "MotClePerso";
        if (contientExact(lex, operators)) return "Operateur";
        if (contientExact(lex, punctuation)) return "Punctuation";
        if (lex.matches("[0-9]+")) return "Nombre";
        if (lex.matches("\\$[a-zA-Z_][a-zA-Z0-9_]*")) return "Variable";
        if (lex.matches("[a-zA-Z_][a-zA-Z0-9_]*")) return "Identificateur";
        return "ERREUR_LEXICALE";
    }

    public static Vector<String[]> analyse(String code, Vector<String[]> erreurs) {

        code = code.replace('\u00A0', ' '); // Remplace espaces insécables
        
        Vector<String[]> tokens = new Vector<>();
        int i = 0;
        int ligne = 1;

        while (i < code.length()) {

            char c = code.charAt(i);

            if (c == '#') break;

            // -----------------------------------------
            //     DÉTECTION OPEN/CLOSE PHP
            // -----------------------------------------
            if (code.startsWith("<?php", i)) {
                tokens.add(new String[]{"<?php", "OPEN_Prgrm"});
                i += 5;
                continue;
            }

            if (code.startsWith("?>", i)) {
                tokens.add(new String[]{"?>", "CLOSE_Prgrm"});
                i += 2;
                continue;
            }

            // Sauter espaces
            if (Character.isWhitespace(c)) {
                if (c == '\n') ligne++;
                i++;
                continue;
            }

            // Commentaire //
            if (code.startsWith("//", i)) {
                i += 2;
                while (i < code.length() && code.charAt(i) != '\n' && code.charAt(i) != '#') i++;
                continue;
            }

            // Commentaire /* ... */
            if (code.startsWith("/*", i)) {
                i += 2;
                while (i < code.length() && !code.startsWith("*/", i) && code.charAt(i) != '#') {
                    if (code.charAt(i) == '\n') ligne++;
                    i++;
                }
                if (code.startsWith("*/", i)) i += 2;
                continue;
            }

            if (i >= code.length() || code.charAt(i) == '#') break;

            String s = "" + code.charAt(i);

            // Opérateurs (le plus long d'abord)
            String longestMatch = "";
            for (String op : operators) {
                if (code.startsWith(op, i) && op.length() > longestMatch.length()) {
                    longestMatch = op;
                }
            }
            if (!longestMatch.isEmpty()) {
                tokens.add(new String[]{longestMatch, "Operateur"});
                i += longestMatch.length();
                continue;
            }

            // Ponctuation
            if (contientExact(s, punctuation)) {
                tokens.add(new String[]{s, "Punctuation"});
                i++;
                continue;
            }

            // Chaînes
            if (c == '"' || c == '\'') {
                char quote = c;
                int start = i;
                i++;
                boolean closed = false;
                
                while (i < code.length() && code.charAt(i) != '#') {
                    if (code.charAt(i) == '\\' && i + 1 < code.length()) {
                        i += 2;
                        continue;
                    }
                    if (code.charAt(i) == quote) {
                        i++;
                        closed = true;
                        break;
                    }
                    if (code.charAt(i) == '\n') ligne++;
                    i++;
                }

                String full = code.substring(start, i);
                String inner = full.length() > 1 && closed ? full.substring(1, full.length() - 1) : full.substring(1); // Ajustement si non fermé

                if (contientIgnoreMN(inner, clePersonnel)) {
                    tokens.add(new String[]{full, "MotClePerso"});
                } else {
                    tokens.add(new String[]{full, "STRING_LITERAL"});
                }

                if (!closed) {
                    erreurs.add(new String[]{"String non fermée", "ERREUR_LEXICALE", String.valueOf(ligne)});
                }
                continue;
            }

            // Identificateurs / Variables
            if (Character.isLetter(c) || c == '_' || c == '$') {
                int start = i;
                i++;
                while (i < code.length() &&
                        (Character.isLetterOrDigit(code.charAt(i)) || code.charAt(i) == '_'))
                    i++;
                
                String word = code.substring(start, i);
                tokens.add(new String[]{word, type(word)});
                continue;
            }

            // Nombres
            if (Character.isDigit(c)) {
                int start = i;
                while (i < code.length() && Character.isDigit(code.charAt(i))) i++;
                tokens.add(new String[]{code.substring(start, i), "Nombre"});
                continue;
            }

            // Caractère inconnu
            erreurs.add(new String[]{"" + c, "ERREUR_LEXICALE", String.valueOf(ligne)});
            tokens.add(new String[]{"" + c, "ERREUR_LEXICALE"});
            i++;
        }

        return tokens;
    }

    
    public static void main(String[] args) {

        Scanner sc = new Scanner(System.in);

        while (true) {
            System.out.println("\nEcris ton programme PHP  :");

            StringBuilder codeBuilder = new StringBuilder();

            while (true) {
                String ligne = sc.nextLine();
                if (ligne.isEmpty()) break;
                codeBuilder.append(ligne).append("\n");
            }

            String code = codeBuilder.toString() + "#"; 

            Vector<String[]> erreurs = new Vector<>();
            Vector<String[]> tokens = analyse(code, erreurs);

            System.out.println("\n===== TOKENS =====");
            for (String[] t : tokens)
                System.out.println("Token : " + t[0] + " -> " + t[1]);

            if (erreurs.isEmpty()) {
                System.out.println("\nAucune erreur lexicale.");
            } else {
                System.out.println("\n===== ERREURS LEXICALES =====");
                for (String[] e : erreurs)
                    System.out.println("Erreur : " + e[0] + " -> " + e[1] + " a la ligne " + e[2]);
            }
        }
    }
}
