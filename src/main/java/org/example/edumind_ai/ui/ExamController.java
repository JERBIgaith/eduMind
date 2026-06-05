package org.example.edumind_ai.ui;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.Duration;
import org.example.edumind_ai.AppState;
import org.example.edumind_ai.ai.ClaudeClient;
import org.example.edumind_ai.ai.PromptBuilder;
import org.example.edumind_ai.ai.ResponseParser;
import org.example.edumind_ai.data.Course;
import org.example.edumind_ai.data.DatabaseManager;
import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URL;
import java.util.*;

/**
 * Controller for exam.fxml
 */
public class ExamController implements Initializable {

    // Setup view
    @FXML private VBox         setupView;
    @FXML private ComboBox<Course> courseCombo;
    @FXML private Label        statusLabel;

    // Exam view
    @FXML private ScrollPane   examScrollPane;
    @FXML private VBox         examView;
    @FXML private Label        examTitleLabel;
    @FXML private Label        examInfoLabel;
    @FXML private Label        timerLabel;
    @FXML private VBox         questionsContainer;

    // Result view
    @FXML private VBox  resultView;
    @FXML private Label resultTitleLabel;
    @FXML private Label resultScoreLabel;
    @FXML private Label resultTimeLabel;
    @FXML private Label resultMsgLabel;

    private JSONObject examData;
    private Timeline   timer;
    private int        secondsElapsed = 0;

    private final Map<Integer, Object>      userAnswers  = new LinkedHashMap<>();
    private final Map<Integer, ToggleGroup> toggleGroups = new LinkedHashMap<>();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        showSetupView();
    }

    public void refresh() {
        courseCombo.getItems().setAll(DatabaseManager.getCoursesByUser(AppState.getInstance().getCurrentUserId()));
        stopTimer();
        showSetupView();
    }

    // ── Generate Exam ──────────────────────────────────────────────────────

    @FXML private void generateExam() {
        Course course = courseCombo.getValue();
        if (course == null) { setStatus("⚠️ Sélectionnez un cours.", "status-warn"); return; }
        String content = course.getContentText();
        if (content == null || content.isBlank()) {
            setStatus("⚠️ Ce cours n'a pas de contenu.", "status-warn"); return;
        }

        setStatus("⏳ Génération de l'examen...", "status-info");

        Task<JSONObject> task = new Task<>() {
            @Override protected JSONObject call() throws Exception {
                String raw = ClaudeClient.sendPrompt(PromptBuilder.examSystem(), content);
                return ResponseParser.parseJson(raw);
            }
        };
        task.setOnSucceeded(e -> Platform.runLater(() -> buildExamView(task.getValue())));
        task.setOnFailed(e -> setStatus("❌ Erreur IA : " + task.getException().getMessage(), "status-error"));
        new Thread(task).start();
    }

    // ── Build Exam View ────────────────────────────────────────────────────

    private void buildExamView(JSONObject data) {
        this.examData = data;
        userAnswers.clear();
        toggleGroups.clear();
        questionsContainer.getChildren().clear();

        examTitleLabel.setText("📝 " + data.optString("exam_title", "Examen"));
        examInfoLabel.setText("Total : " + data.optInt("total_points", 20)
            + " pts  |  Durée : " + data.optInt("duration_minutes", 60) + " min");

        JSONArray sections = data.optJSONArray("sections");
        int qIndex = 0;
        if (sections != null) {
            for (int s = 0; s < sections.length(); s++) {
                JSONObject section = sections.getJSONObject(s);
                String type  = section.optString("type");
                String title = section.optString("title");

                Label sectionLabel = new Label(title);
                sectionLabel.getStyleClass().add("section-title");
                questionsContainer.getChildren().addAll(sectionLabel, new Separator());

                JSONArray qs = section.optJSONArray("questions");
                if (qs == null) continue;
                for (int i = 0; i < qs.length(); i++) {
                    questionsContainer.getChildren().add(
                        buildQuestionBox(qs.getJSONObject(i), type, qIndex));
                    qIndex++;
                }
            }
        }

        startTimer();
        showExamView();
    }

    private VBox buildQuestionBox(JSONObject q, String type, int index) {
        VBox box = new VBox(8);
        box.getStyleClass().add("question-box");
        box.setPadding(new Insets(12));

        int pts = q.optInt("points", 1);
        Label qLabel = new Label((index + 1) + ". " + q.optString("question")
            + "  [" + pts + " pt(s)]");
        qLabel.setWrapText(true);
        qLabel.getStyleClass().add("exam-question");
        box.getChildren().add(qLabel);

        ToggleGroup group = new ToggleGroup();
        toggleGroups.put(index, group);

        if ("qcm".equals(type)) {
            JSONObject options = q.optJSONObject("options");
            for (String key : new String[]{"A", "B", "C", "D"}) {
                if (options != null && options.has(key)) {
                    RadioButton rb = new RadioButton(key + ". " + options.getString(key));
                    rb.setToggleGroup(group);
                    rb.setUserData(key);
                    rb.setWrapText(true);
                    rb.getStyleClass().add("quiz-option");
                    box.getChildren().add(rb);
                }
            }
        } else if ("true_false".equals(type)) {
            RadioButton rbTrue  = new RadioButton("Vrai");
            RadioButton rbFalse = new RadioButton("Faux");
            rbTrue.setToggleGroup(group);  rbTrue.setUserData(true);
            rbFalse.setToggleGroup(group); rbFalse.setUserData(false);
            HBox row = new HBox(16, rbTrue, rbFalse);
            box.getChildren().add(row);
        }

        group.selectedToggleProperty().addListener((obs, old, nw) -> {
            if (nw != null) userAnswers.put(index, nw.getUserData());
        });

        return box;
    }

    // ── Submit ─────────────────────────────────────────────────────────────

    @FXML private void submitExam() {
        stopTimer();

        int totalScore = 0, totalPoints = 0, qIndex = 0;
        JSONArray sections = examData != null ? examData.optJSONArray("sections") : null;

        if (sections != null) {
            for (int s = 0; s < sections.length(); s++) {
                JSONObject section = sections.getJSONObject(s);
                String type = section.optString("type");
                JSONArray qs = section.optJSONArray("questions");
                if (qs == null) continue;
                for (int i = 0; i < qs.length(); i++) {
                    JSONObject q = qs.getJSONObject(i);
                    int pts = q.optInt("points", 1);
                    totalPoints += pts;
                    Object ans = userAnswers.get(qIndex);
                    if (ans != null) {
                        if ("qcm".equals(type) && q.optString("correct_answer").equals(ans))
                            totalScore += pts;
                        else if ("true_false".equals(type)
                                 && Boolean.valueOf(q.optBoolean("correct_answer")).equals(ans))
                            totalScore += pts;
                    }
                    qIndex++;
                }
            }
        }

        Course course = courseCombo.getValue();
        if (course != null)
            DatabaseManager.saveExamResult(course.getId(), totalScore, totalPoints, secondsElapsed / 60);

        showResultView(totalScore, totalPoints);
    }

    private void showResultView(int score, int total) {
        double pct = total > 0 ? (score * 100.0 / total) : 0;
        String emoji = pct >= 80 ? "🏆" : pct >= 60 ? "👍" : "📚";

        resultTitleLabel.setText(emoji + " Résultat de l'Examen");
        resultScoreLabel.setText(score + " / " + total + " (" + String.format("%.0f%%", pct) + ")");
        resultTimeLabel.setText("⏱ Temps : " + String.format("%02d:%02d", secondsElapsed / 60, secondsElapsed % 60));
        resultMsgLabel.setText(pct >= 80 ? "Excellent ! Vous maîtrisez ce cours."
            : pct >= 60 ? "Bon résultat. Quelques points à revoir."
            : "Révisez ce cours avant l'examen réel.");

        showView(resultView);
    }

    @FXML private void resetExam() { refresh(); }

    // ── Timer ──────────────────────────────────────────────────────────────

    private void startTimer() {
        secondsElapsed = 0;
        stopTimer();
        timer = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            secondsElapsed++;
            timerLabel.setText(String.format("⏱ %02d:%02d", secondsElapsed / 60, secondsElapsed % 60));
        }));
        timer.setCycleCount(Timeline.INDEFINITE);
        timer.play();
    }

    private void stopTimer() {
        if (timer != null) { timer.stop(); timer = null; }
    }

    // ── View Switching ─────────────────────────────────────────────────────

    private void showSetupView()  { showView(setupView); }
    private void showExamView()   { showView(examScrollPane); }

    private void showView(javafx.scene.Node target) {
        for (javafx.scene.Node n : new javafx.scene.Node[]{setupView, examScrollPane, resultView}) {
            boolean show = n == target;
            n.setVisible(show);
            n.setManaged(show);
        }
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
