package org.example.edumind_ai.ui;

import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import org.example.edumind_ai.AppState;
import org.example.edumind_ai.ai.ClaudeClient;
import org.example.edumind_ai.ai.PromptBuilder;
import org.example.edumind_ai.data.Course;
import org.example.edumind_ai.data.DatabaseManager;

import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;

/**
 * Controller for notes.fxml
 */
public class NotesController implements Initializable {

    @FXML private ListView<Course> courseList;
    @FXML private TextArea         noteArea;
    @FXML private TextArea         aiHintArea;
    @FXML private Label            statusLabel;

    private Course currentCourse;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        courseList.getSelectionModel().selectedItemProperty().addListener(
            (obs, old, selected) -> { if (selected != null) loadNote(selected); }
        );
        refresh();
    }

    public void refresh() {
        List<Course> courses = DatabaseManager.getCoursesByUser(AppState.getInstance().getCurrentUserId());
        courseList.getItems().setAll(courses);
    }

    private void loadNote(Course course) {
        currentCourse = course;
        String content = DatabaseManager.getNote(course.getId());
        noteArea.setText(content != null ? content : "");
        aiHintArea.clear();
        setStatus("", "");
    }

    @FXML private void saveNote() {
        if (currentCourse == null) { setStatus("⚠️ Sélectionnez un cours.", "status-warn"); return; }
        DatabaseManager.saveNote(currentCourse.getId(), noteArea.getText());
        setStatus("✅ Notes sauvegardées.", "status-ok");
    }

    @FXML private void getAIHint() {
        if (currentCourse == null) { setStatus("⚠️ Sélectionnez un cours.", "status-warn"); return; }
        String notes = noteArea.getText().trim();
        if (notes.isBlank()) { setStatus("⚠️ Écrivez d'abord quelques notes.", "status-warn"); return; }

        setStatus("⏳ Consultation de l'IA...", "status-info");
        aiHintArea.setText("Chargement...");

        Task<String> task = new Task<>() {
            @Override protected String call() throws Exception {
                return ClaudeClient.sendPrompt(PromptBuilder.noteHintSystem(), notes);
            }
        };
        task.setOnSucceeded(e -> Platform.runLater(() -> {
            aiHintArea.setText(task.getValue());
            setStatus("✅ Suggestions reçues.", "status-ok");
        }));
        task.setOnFailed(e -> {
            aiHintArea.setText("");
            setStatus("❌ Erreur IA : " + task.getException().getMessage(), "status-error");
        });
        new Thread(task).start();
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
