package org.example.edumind_ai.ui;

import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import org.example.edumind_ai.AppState;
import org.example.edumind_ai.ai.ClaudeClient;
import org.example.edumind_ai.ai.PromptBuilder;
import org.example.edumind_ai.ai.ResponseParser;
import org.example.edumind_ai.data.Course;
import org.example.edumind_ai.data.DatabaseManager;
import org.example.edumind_ai.utils.PDFImporter;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;

/**
 * Controller for course.fxml
 */
public class CourseController implements Initializable {

    @FXML private ListView<Course> courseList;
    @FXML private TextField        titleField;
    @FXML private TextField        subjectField;
    @FXML private TextArea         contentArea;
    @FXML private Label            statusLabel;

    // Summary section
    @FXML private VBox  summaryBox;
    @FXML private Label summaryText;
    @FXML private VBox  keyPointsBox;
    @FXML private VBox  definitionsBox;
    @FXML private VBox  formulasBox;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        refreshCourseList();
        courseList.getSelectionModel().selectedItemProperty().addListener(
            (obs, old, selected) -> { if (selected != null) loadCourse(selected); }
        );
    }

    // ── Course List ────────────────────────────────────────────────────────

    private void refreshCourseList() {
        List<Course> courses = DatabaseManager.getCoursesByUser(AppState.getInstance().getCurrentUserId());
        courseList.getItems().setAll(courses);
    }

    private void loadCourse(Course course) {
        titleField.setText(course.getTitle());
        subjectField.setText(course.getSubject() != null ? course.getSubject() : "");
        contentArea.setText(course.getContentText() != null ? course.getContentText() : "");
        hideSummary();

        String existing = DatabaseManager.getSummary(course.getId());
        if (existing != null) {
            try { displaySummary(new JSONObject(existing)); } catch (Exception ignored) {}
        }
    }

    // ── Actions ────────────────────────────────────────────────────────────

    @FXML private void saveCourse() {
        String title   = titleField.getText().trim();
        String subject = subjectField.getText().trim();
        String content = contentArea.getText().trim();

        if (title.isEmpty())   { setStatus("⚠️ Veuillez saisir un titre.", "status-warn"); return; }
        if (content.isEmpty()) { setStatus("⚠️ Le contenu est vide.",      "status-warn"); return; }

        int id = DatabaseManager.saveCourseForUser(AppState.getInstance().getCurrentUserId(), title, subject, content);
        if (id > 0) {
            setStatus("✅ Cours sauvegardé.", "status-ok");
            refreshCourseList();
        } else {
            setStatus("❌ Erreur lors de la sauvegarde.", "status-error");
        }
    }

    @FXML private void deleteCourse() {
        Course selected = courseList.getSelectionModel().getSelectedItem();
        if (selected == null) return;

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
            "Supprimer \"" + selected.getTitle() + "\" ?", ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText(null);
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                DatabaseManager.deleteCourse(selected.getId());
                refreshCourseList();
                titleField.clear(); subjectField.clear(); contentArea.clear();
                hideSummary();
                setStatus("✅ Cours supprimé.", "status-ok");
            }
        });
    }

    @FXML private void importPDF() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Importer un PDF");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF Files", "*.pdf"));
        File file = chooser.showOpenDialog(contentArea.getScene().getWindow());
        if (file == null) return;

        setStatus("⏳ Extraction du PDF...", "status-info");
        Task<String> task = new Task<>() {
            @Override protected String call() throws Exception {
                return PDFImporter.extractText(file);
            }
        };
        task.setOnSucceeded(e -> {
            contentArea.setText(task.getValue());
            if (titleField.getText().isBlank())
                titleField.setText(file.getName().replace(".pdf", ""));
            setStatus("✅ PDF importé.", "status-ok");
        });
        task.setOnFailed(e -> setStatus("❌ Erreur PDF : " + task.getException().getMessage(), "status-error"));
        new Thread(task).start();
    }

    @FXML private void generateSummary() {
        String content = contentArea.getText().trim();
        if (content.isEmpty()) { setStatus("⚠️ Contenu vide.", "status-warn"); return; }

        setStatus("⏳ Génération du résumé...", "status-info");
        hideSummary();

        Task<JSONObject> task = new Task<>() {
            @Override protected JSONObject call() throws Exception {
                String raw = ClaudeClient.sendPrompt(PromptBuilder.summarySystem(), content);
                return ResponseParser.parseJson(raw);
            }
        };
        task.setOnSucceeded(e -> {
            JSONObject json = task.getValue();
            Course selected = courseList.getSelectionModel().getSelectedItem();
            if (selected != null) DatabaseManager.saveSummary(selected.getId(), json.toString());
            Platform.runLater(() -> {
                displaySummary(json);
                setStatus("✅ Résumé généré.", "status-ok");
            });
        });
        task.setOnFailed(e -> setStatus("❌ Erreur IA : " + task.getException().getMessage(), "status-error"));
        new Thread(task).start();
    }

    // ── Summary Display ────────────────────────────────────────────────────

    private void displaySummary(JSONObject json) {
        summaryText.setText(json.optString("summary", ""));

        keyPointsBox.getChildren().clear();
        JSONArray kp = json.optJSONArray("key_points");
        if (kp != null) {
            for (int i = 0; i < kp.length(); i++) {
                Label l = new Label("• " + kp.getString(i));
                l.setWrapText(true); l.getStyleClass().add("key-point");
                keyPointsBox.getChildren().add(l);
            }
        }

        definitionsBox.getChildren().clear();
        JSONArray defs = json.optJSONArray("definitions");
        if (defs != null) {
            for (int i = 0; i < defs.length(); i++) {
                JSONObject d = defs.getJSONObject(i);
                Label l = new Label("▸ " + d.optString("term") + " : " + d.optString("definition"));
                l.setWrapText(true); l.getStyleClass().add("definition");
                definitionsBox.getChildren().add(l);
            }
        }

        formulasBox.getChildren().clear();
        JSONArray formulas = json.optJSONArray("important_formulas");
        if (formulas != null) {
            for (int i = 0; i < formulas.length(); i++) {
                Label l = new Label("  " + formulas.getString(i));
                l.getStyleClass().add("formula");
                formulasBox.getChildren().add(l);
            }
        }

        summaryBox.setVisible(true);
        summaryBox.setManaged(true);
    }

    private void hideSummary() {
        summaryBox.setVisible(false);
        summaryBox.setManaged(false);
    }

    // ── Status ─────────────────────────────────────────────────────────────

    private void setStatus(String msg, String styleClass) {
        Platform.runLater(() -> {
            statusLabel.setText(msg);
            statusLabel.getStyleClass().removeAll(
                "status-ok", "status-warn", "status-error", "status-info");
            statusLabel.getStyleClass().add(styleClass);
        });
    }
}
