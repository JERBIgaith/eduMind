package org.example.edumind_ai.ai;

import org.json.JSONObject;

/**
 * Parses raw Claude API responses, extracting the JSON block even if
 * the model adds surrounding text.
 */
public class ResponseParser {

    /**
     * Extracts and parses the first JSON object found in the response text.
     */
    public static JSONObject parseJson(String rawResponse) throws Exception {
        if (rawResponse == null || rawResponse.isBlank()) {
            throw new IllegalArgumentException("Réponse vide de l'API.");
        }

        // Find the first '{' and last '}' to extract the JSON block
        int start = rawResponse.indexOf('{');
        int end   = rawResponse.lastIndexOf('}');

        if (start == -1 || end == -1 || end <= start) {
            throw new IllegalArgumentException("Aucun JSON trouvé dans la réponse : " + rawResponse);
        }

        String jsonStr = rawResponse.substring(start, end + 1);
        return new JSONObject(jsonStr);
    }
}
