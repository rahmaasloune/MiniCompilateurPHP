import java.util.Scanner;
import java.util.Vector;

public class AnalyseurSyntaxique {
    static Vector<String[]> tokens;
    static int i;
    static Vector<String> erreurs;

    // -----------------------------
    // Méthodes utilitaires
    // -----------------------------
    static boolean estVariablePHP() {
        if (i < tokens.size() && tokens.get(i)[1].equals("Variable")) { i++; return true; }
        else { erreurs.add("Erreur Syntaxique: variable PHP attendue, trouve '" + (i < tokens.size() ? tokens.get(i)[0] : "EOF") + "'"); return false; }
    }

    static boolean estIdentificateur() {
        if (i < tokens.size() && (tokens.get(i)[1].equals("Identificateur") || tokens.get(i)[1].equals("MotClePerso"))) { i++; return true; }
        else { erreurs.add("Erreur Syntaxique: identificateur attendu, trouve '" + (i < tokens.size() ? tokens.get(i)[0] : "EOF") + "'"); return false; }
    }

    static boolean caract(String c) {
        if (i < tokens.size() && tokens.get(i)[0].equals(c)) { i++; return true; }
        else { erreurs.add("Erreur Syntaxique: caractere attendu '" + c + "', trouve '" + (i < tokens.size() ? tokens.get(i)[0] : "EOF") + "'"); return false; }
    }

    static boolean isValidExprStart() {
        if (i >= tokens.size()) return false;
        String type = tokens.get(i)[1], val = tokens.get(i)[0];
        return type.equals("Variable") || type.equals("Nombre") || type.equals("STRING_LITERAL") ||
               type.equals("MotCle") || type.equals("MotClePerso") ||
               val.equals("new") || val.equals("(") || val.equals("[") || val.equals("++") || val.equals("--") || val.equals("!");
    }

    static boolean isAssignmentOperator(String val) {
        return val.equals("=") || val.equals("+=") || val.equals("-=") || val.equals("*=") || val.equals("/=") || val.equals("%=");
    }

    static boolean isBinaryOperator(String val) {
        return val.equals("+") || val.equals("-") || val.equals("*") || val.equals("/") || val.equals("%") ||
               val.equals("==") || val.equals("!=") || val.equals("<") || val.equals(">") || val.equals("<=") || val.equals(">=");
    }
    
    // Récupération d'erreur : avance jusqu'à un marqueur de fin d'instruction/bloc
    static void recover() {
        while (i < tokens.size() && !tokens.get(i)[0].equals(";") && !tokens.get(i)[0].equals("}") && !tokens.get(i)[0].equals(")")) i++;
        if (i < tokens.size() && (tokens.get(i)[0].equals(";") || tokens.get(i)[0].equals(")") || tokens.get(i)[0].equals("}"))) i++;
    }


    
    static void ExprTerm() {
        if (i >= tokens.size()) return;
        String val = tokens.get(i)[0], type = tokens.get(i)[1];

        if (val.equals("new")) { i++; estIdentificateur(); if (i<tokens.size()&&tokens.get(i)[0].equals("(")){i++; ExprList(); caract(")");} return; }
        if (val.equals("++") || val.equals("--") || val.equals("!")) { i++; if (!isValidExprStart()) erreurs.add("Erreur Syntaxique: expression attendue après '" + val + "'"); ExprTerm(); return; }

        if (type.equals("Variable") || type.equals("Nombre") || type.equals("STRING_LITERAL")) i++;
        else if (val.equals("(")) { i++; Expr(); caract(")"); }
        else if (type.equals("Identificateur") || type.equals("MotCle") || type.equals("MotClePerso")) i++;
        else if (val.equals("[")) { i++; ExprList(); caract("]"); }
        else { erreurs.add("Erreur Syntaxique: expression attendue, trouvé '" + val + "'"); recover(); return; }

        while (i < tokens.size()) {
            val = tokens.get(i)[0];
            if (val.equals("(")) { i++; ExprList(); caract(")"); }
            else if (val.equals("[")) { i++; Expr(); caract("]"); }
            else if (val.equals("->")) { i++; estIdentificateur(); }
            else if (val.equals("++") || val.equals("--")) i++;
            else break;
        }
    }

    static void Expr() {
        ExprTerm();
        if (i >= tokens.size()) return;
        String val = tokens.get(i)[0];
        if (isAssignmentOperator(val)) { i++; Expr(); return; }
        if (isBinaryOperator(val)) { i++; ExprTerm(); return; }
    }

    static void ArrayElement() { Expr(); if (i < tokens.size() && tokens.get(i)[0].equals("=>")) { i++; Expr(); } }
    static void ExprList() { if (!isValidExprStart()) return; ArrayElement(); while (i < tokens.size() && tokens.get(i)[0].equals(",")) { i++; if (!isValidExprStart()) break; ArrayElement(); } }

  
    // Structures et Ignorance
   

   
    static void SkipBlock() {
        if (i < tokens.size() && tokens.get(i)[0].equals("{")) {
            i++; int count=1;
            while (i<tokens.size() && count>0){
                if(tokens.get(i)[0].equals("{")) count++;
                else if(tokens.get(i)[0].equals("}")) count--;
                i++;
            }
        } else { // Si ce n'est pas un bloc, on passe l'énoncé simple jusqu'à ';'
            while(i<tokens.size() && !tokens.get(i)[0].equals(";")) i++; 
            if(i<tokens.size()) i++;
        }
    }
    
    // NOUVEAU: Gère les structures à ignorer (if/while) - ne génère pas d'erreur syntaxique interne
    static void SkipStatement() {
        int start = i;
        
        // 1. Lire le mot-clé (if ou while)
        if (i < tokens.size()) {
            i++; // Consomme 'if' ou 'while'
        } else {
            return;
        }

        // 2. Tenter de lire les parenthèses ( )
        if (i < tokens.size() && tokens.get(i)[0].equals("(")) {
            i++; // Consomme '('
            // Récupère jusqu'à ')' (ou un marqueur de fin) sans générer d'erreurs
            while (i < tokens.size() && !tokens.get(i)[0].equals(")")) {
                i++;
            }
            if(i < tokens.size() && tokens.get(i)[0].equals(")")) i++; // Consomme ')'
        }

        // 3. Passe le bloc { } ou l'énoncé simple
        SkipBlock(); 
    }


    // -----------------------------
    // Foreach (Structure Principale)
    // -----------------------------
    static boolean ForeachStmt() {
        int start = i;
        if (i < tokens.size() && tokens.get(i)[0].equals("foreach")) {
            i++; if(!caract("(")){i=start; return false;}
            Expr(); if(!caract("as")){i=start; return false;}
            if(!estVariablePHP()){i=start; return false;}
            if(i<tokens.size() && tokens.get(i)[0].equals("=>")) { i++; if(!estVariablePHP()){i=start; return false; } }
            if(!caract(")")){ i=start; return false; }
            if(!caract("{")){ i=start; return false; }
            while(Statement()){}
            if(!caract("}")){ i=start; return false; }
            return true;
        }
        i=start; return false;
    }

    // -----------------------------
    // Fonction
    // -----------------------------
    static boolean FunctionDecl() {
        int start=i;
        if(i<tokens.size() && tokens.get(i)[0].equals("function")) {
            i++; if(!estIdentificateur()){i=start; return false;}
            if(!caract("(")){i=start; return false;}
            while(i<tokens.size() && !tokens.get(i)[0].equals(")")) {
                // Pour simplifier l'exemple, on considère seulement une variable comme paramètre
                if (i < tokens.size() && tokens.get(i)[1].equals("Variable")) {
                    estVariablePHP();
                } else {
                    // Si ce n'est pas une variable, on s'arrête ou on ajoute une erreur et on passe
                    erreurs.add("Erreur Syntaxique: parametre de fonction attendu, trouve '" + (i < tokens.size() ? tokens.get(i)[0] : "EOF") + "'");
                    recover();
                }
                
                if(i<tokens.size() && tokens.get(i)[0].equals(",")) i++;
            }
            caract(")");
            if(!caract("{")){i=start; return false;}
            while(Statement()){}
            caract("}");
            return true;
        }
        i=start; return false;
    }

    // -----------------------------
    // Instruction
    // -----------------------------
    static boolean Statement() {
        if(i>=tokens.size()) return false;
        String val=tokens.get(i)[0];
        
        // Gère les structures à ignorer (if, while)
        if(val.equals("if") || val.equals("while")) { SkipStatement(); return true; }
        
        // Gère la structure principale
        if(val.equals("foreach")) return ForeachStmt();
        
        if(val.equals("echo") || val.equals("die") || val.equals("return")) {
            i++; if(isValidExprStart()) Expr();
            if(i<tokens.size() && tokens.get(i)[0].equals(";")) i++; else erreurs.add("Erreur : ';' manquant apres instruction");
            return true;
        }
        if(isValidExprStart()) { Expr(); if(i<tokens.size() && tokens.get(i)[0].equals(";")) i++; else erreurs.add("Erreur : ';' manquant après instruction"); return true; }
        
        return false;
    }

    // -----------------------------
    // Programme
    // -----------------------------
    static void Program() {
        if(i<tokens.size() && tokens.get(i)[1].equals("OPEN_Prgrm")) i++;
        else erreurs.add("Erreur Syntaxique: Balise '<?php' manquante au debut");

        while(i<tokens.size() && !tokens.get(i)[1].equals("CLOSE_Prgrm")) {
            if(!(FunctionDecl() || Statement())) {
                erreurs.add("Erreur Syntaxique: Symbole inattendu '"+tokens.get(i)[0]+"'");
                i++;
            }
        }

        // Balise fermante CLOSE_Prgrm facultative
        if(i<tokens.size() && tokens.get(i)[1].equals("CLOSE_Prgrm")) i++;
    }


    public static void main(String[] args) {
        Scanner sc=new Scanner(System.in);
        while(true){
            System.out.println("\n Entrez votre programme PHP: ");
            String code="", line="";
            while(sc.hasNextLine() && !(line=sc.nextLine()).isEmpty()) code+=line+"\n";
            if(code.isEmpty()) continue;

            code = code.trim() + "#";

            Vector<String[]> erreursLex=new Vector<>();
            Vector<String[]> tokensLex = AnalyseurLexical.analyse(code, erreursLex);

            System.out.println("\n===== 1. TOKENS LEXICAUX =====");
            if(!erreursLex.isEmpty()){
                System.out.println("ERREURS LEXICALES DETECTEES. ANALYSE SYNTAXIQUE ANNULEE.");
                for(String[] t:tokensLex) if(t[1].equals("ERREUR_LEXICALE")) System.out.println("Lexeme: "+t[0]+" -> "+t[1]);
                continue;
            }
            for(String[] t:tokensLex) System.out.println(t[0]+" -> "+t[1]);

            tokens=tokensLex; i=0; erreurs=new Vector<>();
            Program();

            if(erreurs.isEmpty()) System.out.println("\nChaine acceptee: Aucune erreur syntaxique detectee.");
            else {
                System.out.println("\n=====  ERREURS SYNTAXIQUES =====");
                int n=1;
                for(String e:erreurs) System.out.println(n++ + "erreur - " + e);
            }
        }
    }
}
