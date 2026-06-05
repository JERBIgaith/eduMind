package org.example.edumind_ai.ui;

import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import org.example.edumind_ai.AppState;
import org.example.edumind_ai.ai.ClaudeClient;
import org.example.edumind_ai.ai.PromptBuilder;
import org.example.edumind_ai.ai.ResponseParser;
import org.example.edumind_ai.data.Course;
import org.example.edumind_ai.data.DatabaseManager;
import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;

/**
 * Controller for quiz-setup.fxml
 */
public class QuizController implements Initializable {

    @FXML private ComboBox<Course>   courseCombo;
    @FXML private ComboBox<String>   difficultyCombo;
    @FXML private Spinner<Integer>   numQuestionsSpinner;
    @FXML private Label              statusLabel;
    @FXML private VBox               quizContent;   // dynamic area below setup card

    // The setup card VBox (first child of root VBox, index 1 after title)
    // We show/hide it by toggling quizContent
    private VBox setupCard;

    private List<JSONObject> questions = new ArrayList<>();
    private int currentIndex = 0;
    private int score        = 0;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        difficultyCombo.getItems().addAll("easy", "medium", "hard");
        difficultyCombo.setValue("medium");
        // Store reference to setup card (parent of courseCombo)
        setupCard = (VBox) courseCombo.getParent().getParent();
    }

    public void refresh() {
        courseCombo.getItems().setAll(DatabaseManager.getCoursesByUser(AppState.getInstance().getCurrentUserId()));
        showSetup();
    }

    // ── Setup → Start ──────────────────────────────────────────────────────

    @FXML private void startQuiz() {
        Course course = courseCombo.getValue();
        if (course == null) { setStatus("⚠️ Sélectionnez un cours.", "status-warn"); return; }
        String content = course.getContentText();
        if (content == null || content.isBlank()) {
            setStatus("⚠️ Ce cours n'a pas de contenu.", "status-warn"); return;
        }

        int numQ = numQuestionsSpinner.getValue();
        String diff = difficultyCombo.getValue();
        setStatus("⏳ Génération des questions...", "status-info");

        Task<JSONObject> task = new Task<>() {
            @Override protected JSONObject call() throws Exception {
                String raw = ClaudeClient.sendPrompt(PromptBuilder.quizSystem(numQ, diff), content);
                return ResponseParser.parseJson(raw);
            }
        };
        task.setOnSucceeded(e -> {
            JSONArray arr = task.getValue().optJSONArray("questions");
            if (arr == null || arr.length() == 0) {
                setStatus("❌ Aucune question générée.", "status-error"); return;
            }
            questions.clear();
            for (int i = 0; i < arr.length(); i++) questions.add(arr.getJSONObject(i));
            currentIndex = 0; score = 0;
            Platform.runLater(this::showQuestion);
        });
        task.setOnFailed(e -> setStatus("❌ Erreur IA : " + task.getException().getMessage(), "status-error"));
        new Thread(task).start();
    }

    // ── Question View ──────────────────────────────────────────────────────

    private void showQuestion() {
        if (currentIndex >= questions.size()) { showResult(); return; }

        hideSetup();
        quizContent.getChildren().clear();

        JSONObject q = questions.get(currentIndex);

        Label progress = new Label("Question " + (currentIndex + 1) + " / " + questions.size());
        progress.getStyleClass().add("quiz-progress");

        ProgressBar bar = new ProgressBar((double) currentIndex / questions.size());
        bar.setMaxWidth(Double.MAX_VALUE);
        bar.getStyleClass().add("quiz-progress-bar");

        Label qLabel = new Label(q.optString("question"));
        qLabel.setWrapText(true);
        qLabel.getStyleClass().add("quiz-question");

        VBox optionsBox = new VBox(8);
        ToggleGroup group = new ToggleGroup();
        JSONObject options = q.optJSONObject("options");
        for (String key : new String[]{"A", "B", "C", "D"}) {
            if (options != null && options.has(key)) {
                RadioButton rb = new RadioButton(key + ". " + options.getString(key));
                rb.setToggleGroup(group);
                rb.setUserData(key);
                rb.setWrapText(true);
                rb.getStyleClass().add("quiz-option");
                optionsBox.getChildren().add(rb);
            }
        }

        Label feedbackLabel = new Label("");
        feedbackLabel.setWrapText(true);
        feedbackLabel.getStyleClass().add("quiz-feedback");

        Button btnValidate = new Button("Valider");
        btnValidate.getStyleClass().add("btn-primary");
        btnValidate.setOnAction(e -> {
            Toggle sel = group.getSelectedToggle();
            if (sel == null) return;

            String chosen  = (String) sel.getUserData();
            String correct = q.optString("correct_answer");
            String expl    = q.optString("explanation", "");

            optionsBox.getChildren().forEach(n -> n.setDisable(true));
            btnValidate.setDisable(true);

            if (chosen.equals(correct)) {
                score++;
                feedbackLabel.setText("✅ Correct ! " + expl);
                feedbackLabel.getStyleClass().removeAll("feedback-wrong");
                feedbackLabel.getStyleClass().add("feedback-correct");
            } else {
                feedbackLabel.setText("❌ Incorrect. Bonne réponse : " + correct + ". " + expl);
                feedbackLabel.getStyleClass().removeAll("feedback-correct");
                feedbackLabel.getStyleClass().add("feedback-wrong");
            }

            // Highlight options
            optionsBox.getChildren().forEach(n -> {
                if (n instanceof RadioButton rb) {
                    if (rb.getUserData().equals(correct))
                        rb.getStyleClass().add("option-correct");
                    else if (rb.getUserData().equals(chosen) && !chosen.equals(correct))
                        rb.getStyleClass().add("option-wrong");
                }
            });

            Button btnNext = new Button(currentIndex + 1 < questions.size() ? "Suivant →" : "Voir résultats");
            btnNext.getStyleClass().add("btn-primary");
            btnNext.setOnAction(ev -> { currentIndex++; showQuestion(); });
            quizContent.getChildren().add(btnNext);
        });

        quizContent.getChildren().addAll(progress, bar, qLabel, optionsBox, feedbackLabel, btnValidate);
    }

    // ── Result View ────────────────────────────────────────────────────────

    private void showResult() {
        hideSetup();
        quizContent.getChildren().clear();

        double pct = questions.isEmpty() ? 0 : (score * 100.0 / questions.size());
        String emoji = pct >= 80 ? "🏆" : pct >= 60 ? "👍" : "📚";

        Label title = new Label(emoji + " Résultat du Quiz");
        title.getStyleClass().add("panel-title");

        Label scoreLabel = new Label(score + " / " + questions.size() + " (" + String.format("%.0f%%", pct) + ")");
        scoreLabel.getStyleClass().add("result-score");

        ProgressBar bar = new ProgressBar(pct / 100.0);
        bar.setMaxWidth(400);
        bar.getStyleClass().add("result-bar");

        String msg = pct >= 80 ? "Excellent travail !" : pct >= 60 ? "Bon résultat, continuez !" : "Révisez ce cours davantage.";
        Label msgLabel = new Label(msg);
        msgLabel.getStyleClass().add("result-message");

        Button btnRetry = new Button("🔄 Nouveau Quiz");
        btnRetry.getStyleClass().add("btn-primary");
        btnRetry.setOnAction(e -> {
            Course course = courseCombo.getValue();
            if (course != null)
                DatabaseManager.saveQuizResult(course.getId(), score, questions.size(), difficultyCombo.getValue());
            showSetup();
        });

        VBox resultBox = new VBox(16, title, scoreLabel, bar, msgLabel, btnRetry);
        resultBox.setAlignment(Pos.CENTER);
        resultBox.setPadding(new javafx.geometry.Insets(40));

        // Save result
        Course course = courseCombo.getValue();
        if (course != null)
            DatabaseManager.saveQuizResult(course.getId(), score, questions.size(), difficultyCombo.getValue());

        quizContent.getChildren().add(resultBox);
    }

    // ── Helpers ────────────────────────────────────────────────────────────

    private void showSetup() {
        if (setupCard != null) { setupCard.setVisible(true); setupCard.setManaged(true); }
        quizContent.getChildren().clear();
        setStatus("", "");
    }

    private void hideSetup() {
        if (setupCard != null) { setupCard.setVisible(false); setupCard.setManaged(false); }
    }

    private void setStatus(String msg, String styleClass) {
        Platform.runLater(() -> {
            statusLabel.setText(msg);
            statusLabel.getStyleClass().removeAll(
                "status-ok", "status-warn", "status-error", "status-info");
            if (!styleClass.isBlank()) statusLabel.getStyleClass().add(styleClass);
        });
    }
}
