package org.example.edumind_ai.ai;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Properties;

/**
 * AI client using Google Gemini API (free tier).
 * API key loaded from config.properties → gemini.api.key
 *
 * Free tier: 60 requests/min, no credit card needed.
 * Get your key at: https://aistudio.google.com/app/apikey
 */
public class ClaudeClient {

    private static final String API_URL =
        "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash-lite:generateContent?key=";

    private static String API_KEY;

    static {
        try (InputStream in = ClaudeClient.class.getResourceAsStream("/config.properties")) {
            Properties props = new Properties();
            props.load(in);
            API_KEY = props.getProperty("gemini.api.key", "");
        } catch (Exception e) {
            System.err.println("ClaudeClient config load error: " + e.getMessage());
        }
    }

    /**
     * Sends a prompt to Gemini and returns the text response.
     *
     * @param systemPrompt  The system instruction
     * @param userMessage   The user message (course content, etc.)
     * @return              Gemini's text response
     * @throws Exception    On network or API errors
     */
    public static String sendPrompt(String systemPrompt, String userMessage) throws Exception {
        if (API_KEY == null || API_KEY.isBlank() || API_KEY.equals("YOUR_GEMINI_API_KEY_HERE")) {
            throw new IllegalStateException(
                "Clé API Gemini non configurée.\n" +
                "1. Allez sur https://aistudio.google.com/app/apikey\n" +
                "2. Créez une clé gratuite\n" +
                "3. Collez-la dans config.properties → gemini.api.key"
            );
        }

        HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(30))
            .build();

        // Gemini request body: combine system + user into one prompt
        // Truncate course content to 3000 chars to stay within free tier limits
        String truncatedUser = userMessage.length() > 3000
            ? userMessage.substring(0, 3000) + "..."
            : userMessage;
        String fullPrompt = systemPrompt + "\n\n" + truncatedUser;

        JSONObject part = new JSONObject().put("text", fullPrompt);
        JSONObject content = new JSONObject()
            .put("parts", new JSONArray().put(part));
        JSONObject body = new JSONObject()
            .put("contents", new JSONArray().put(content));

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(API_URL + API_KEY))
            .header("Content-Type", "application/json")
            .timeout(Duration.ofSeconds(120))
            .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
            .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            throw new RuntimeException("Gemini API Error " + response.statusCode() + ": " + response.body());
        }

        JSONObject json = new JSONObject(response.body());
        return json
            .getJSONArray("candidates")
            .getJSONObject(0)
            .getJSONObject("content")
            .getJSONArray("parts")
            .getJSONObject(0)
            .getString("text");
    }
}
