package org.example.edumind_ai.ai;

/**
 * Builds system prompts for each AI feature.
 */
public class PromptBuilder {

    public static String summarySystem() {
        return """
            Tu es un tuteur. Analyse ce cours et retourne UNIQUEMENT ce JSON valide :
            {"summary":"résumé en 3-5 phrases","key_points":["point 1","point 2","point 3"],"definitions":[{"term":"...","definition":"..."}],"important_formulas":["formule 1"]}
            Rien d'autre que le JSON.
            """;
    }

    public static String quizSystem(int numQuestions, String difficulty) {
        return String.format("""
            Génère %d questions QCM. Difficulté: %s. Retourne UNIQUEMENT ce JSON:
            {"questions":[{"question":"...","options":{"A":"...","B":"...","C":"...","D":"..."},"correct_answer":"A","explanation":"..."}]}
            Rien d'autre que le JSON.
            """, numQuestions, difficulty);
    }

    public static String examSystem() {
        return """
            Crée un examen depuis ce cours avec QCM et vrai/faux. Retourne UNIQUEMENT ce JSON:
            {"exam_title":"...","total_points":20,"duration_minutes":60,"sections":[{"type":"qcm","title":"QCM","questions":[{"question":"...","options":{"A":"...","B":"...","C":"...","D":"..."},"correct_answer":"A","points":2,"explanation":"..."}]},{"type":"true_false","title":"Vrai/Faux","questions":[{"question":"...","correct_answer":true,"points":2,"explanation":"..."}]}]}
            Rien d'autre que le JSON.
            """;
    }

    public static String planningSystem() {
        return """
            Génère un planning de révision journalier jusqu'à la date d'examen.
            Retourne UNIQUEMENT un JSON valide avec ce format exact :
            {
              "plan": [
                {"date": "2025-06-01", "course_id": 1, "duration_minutes": 45, "focus": "Chapitre 2 - Révision"},
                {"date": "2025-06-02", "course_id": 2, "duration_minutes": 30, "focus": "Exercices pratiques"}
              ]
            }
            Ne retourne rien d'autre que le JSON.
            """;
    }

    public static String noteHintSystem() {
        return """
            Tu es un tuteur académique. L'étudiant te montre ses notes sur un cours.
            Suggère 3 à 5 compléments ou points importants qu'il devrait ajouter à ses notes.
            Réponds en français, de façon concise et structurée avec des puces.
            """;
    }
}
