package org.example.edumind_ai.ui;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import org.example.edumind_ai.AppState;
import org.example.edumind_ai.data.DatabaseManager;
import org.example.edumind_ai.data.SearchResult;
import org.example.edumind_ai.data.StudyPlan;

import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ResourceBundle;
import java.util.Timer;
import java.util.TimerTask;

public class MainWindowController implements Initializable {

    @FXML private Label      studentLabel;
    @FXML private StackPane  contentArea;
    @FXML private Button     btnDashboard;
    @FXML private Button     btnCourses;
    @FXML private Button     btnQuiz;
    @FXML private Button     btnExam;
    @FXML private Button     btnNotes;
    @FXML private Button     btnPlanning;
    @FXML private Button     themeBtn;
    @FXML private TextField  searchField;
    @FXML private VBox       searchDropdown;
    @FXML private ListView<SearchResult> searchResultsList;
    @FXML private Label      progressLabel;

    private Button activeButton;

    // Cached nodes
    private Node dashboardNode, coursesNode, quizNode, examNode, notesNode, planningNode;

    // Cached controllers
    private DashboardController  dashboardController;
    private QuizController       quizController;
    private ExamController       examController;
    private NotesController      notesController;
    private PlanningController   planningController;

    // Notification timer
    private Timer notifTimer;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        AppState state = AppState.getInstance();
        studentLabel.setText(state.getStudentName() + " (" + (state.getCurrentUser() != null ? state.getCurrentUser().getAvatar() : "Etudiant") + ")");
        themeBtn.setText(state.isDarkMode() ? "☀️" : "🌙");
        activeButton = btnDashboard;

        // Search result click
        searchResultsList.setCellFactory(lv -> new ListCell<>() {
            @Override protected void updateItem(SearchResult item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setGraphic(null); return; }
                HBox row = new HBox(10);
                row.setPadding(new Insets(6));
                Label icon  = new Label(item.getIcon());
                VBox  info  = new VBox(2);
                Label title = new Label(item.getTitle()); title.getStyleClass().add("search-result-title");
                Label sub   = new Label(item.getSubtitle()); sub.getStyleClass().add("search-result-subtitle");
                info.getChildren().addAll(title, sub);
                row.getChildren().addAll(icon, info);
                setGraphic(row);
            }
        });
        searchResultsList.setOnMouseClicked(e -> {
            SearchResult r = searchResultsList.getSelectionModel().getSelectedItem();
            if (r != null) {
                hideSearch();
                if ("course".equals(r.getType())) showCourses();
                else if ("note".equals(r.getType())) showNotes();
            }
        });

        // Close search on outside click
        contentArea.setOnMouseClicked(e -> hideSearch());

        updateProgressLabel();
        startNotificationChecker();
        showDashboard();
    }

    // ── Navigation ─────────────────────────────────────────────────────────

    @FXML public void showDashboard() {
        setActive(btnDashboard);
        if (dashboardNode == null) {
            FXMLLoader loader = loadFxml("/fxml/dashboard.fxml");
            if (loader == null) return;
            dashboardNode = loader.getRoot();
            dashboardController = loader.getController();
        }
        dashboardController.refresh();
        setContent(dashboardNode);
    }

    @FXML public void showCourses() {
        setActive(btnCourses);
        if (coursesNode == null) {
            FXMLLoader loader = loadFxml("/fxml/course.fxml");
            if (loader == null) return;
            coursesNode = loader.getRoot();
        }
        setContent(coursesNode);
    }

    @FXML public void showQuiz() {
        setActive(btnQuiz);
        if (quizNode == null) {
            FXMLLoader loader = loadFxml("/fxml/quiz-setup.fxml");
            if (loader == null) return;
            quizNode = loader.getRoot();
            quizController = loader.getController();
        }
        quizController.refresh();
        setContent(quizNode);
    }

    @FXML public void showExam() {
        setActive(btnExam);
        if (examNode == null) {
            FXMLLoader loader = loadFxml("/fxml/exam.fxml");
            if (loader == null) return;
            examNode = loader.getRoot();
            examController = loader.getController();
        }
        examController.refresh();
        setContent(examNode);
    }

    @FXML public void showNotes() {
        setActive(btnNotes);
        if (notesNode == null) {
            FXMLLoader loader = loadFxml("/fxml/notes.fxml");
            if (loader == null) return;
            notesNode = loader.getRoot();
            notesController = loader.getController();
        }
        notesController.refresh();
        setContent(notesNode);
    }

    @FXML public void showPlanning() {
        setActive(btnPlanning);
        if (planningNode == null) {
            FXMLLoader loader = loadFxml("/fxml/planning.fxml");
            if (loader == null) return;
            planningNode = loader.getRoot();
            planningController = loader.getController();
        }
        planningController.refresh();
        setContent(planningNode);
    }

    // ── Search ─────────────────────────────────────────────────────────────

    @FXML private void onSearch() {
        String query = searchField.getText().trim();
        if (query.length() < 2) { hideSearch(); return; }

        List<SearchResult> results = DatabaseManager.search(query, AppState.getInstance().getCurrentUserId());
        if (results.isEmpty()) { hideSearch(); return; }

        searchResultsList.getItems().setAll(results);
        searchDropdown.setVisible(true);
        searchDropdown.setManaged(true);
    }

    private void hideSearch() {
        searchDropdown.setVisible(false);
        searchDropdown.setManaged(false);
    }

    // ── Dark Mode Toggle ───────────────────────────────────────────────────

    @FXML private void toggleTheme() {
        AppState state = AppState.getInstance();
        boolean dark = !state.isDarkMode();
        state.setDarkMode(dark);
        themeBtn.setText(dark ? "☀️" : "🌙");

        Scene scene = contentArea.getScene();
        scene.getStylesheets().clear();
        scene.getStylesheets().add(getClass().getResource("/styles/app.css").toExternalForm());
        if (dark) scene.getStylesheets().add(getClass().getResource("/styles/dark.css").toExternalForm());

        // Persist theme
        if (state.getCurrentUser() != null) {
            DatabaseManager.updateUserTheme(state.getCurrentUser().getId(), dark ? "dark" : "light");
            state.getCurrentUser().setTheme(dark ? "dark" : "light");
        }

        // Reload panels to apply theme
        dashboardNode = null; coursesNode = null; quizNode = null;
        examNode = null; notesNode = null; planningNode = null;
        showDashboard();
    }

    // ── Notifications ──────────────────────────────────────────────────────

    @FXML private void showNotifications() {
        List<StudyPlan> plans = DatabaseManager.getAllStudyPlans();
        LocalDate today = LocalDate.now();

        StringBuilder msg = new StringBuilder();
        int count = 0;
        for (StudyPlan sp : plans) {
            if (sp.getPlannedDate() != null && sp.getPlannedDate().equals(today) && !sp.isCompleted()) {
                msg.append("• ").append(sp.getCourseTitle() != null ? sp.getCourseTitle() : "Cours")
                   .append(" — ").append(sp.getFocus() != null ? sp.getFocus() : "Révision")
                   .append(" (").append(sp.getDurationMinutes()).append(" min)\n");
                count++;
            }
        }

        if (count == 0) {
            showAlert("🔔 Notifications", "Aucune session planifiée pour aujourd'hui.", Alert.AlertType.INFORMATION);
        } else {
            showAlert("🔔 Sessions d'aujourd'hui (" + count + ")",
                "Vous avez " + count + " session(s) planifiée(s) aujourd'hui :\n\n" + msg,
                Alert.AlertType.INFORMATION);
        }
    }

    private void startNotificationChecker() {
        notifTimer = new Timer(true);
        notifTimer.scheduleAtFixedRate(new TimerTask() {
            @Override public void run() {
                List<StudyPlan> plans = DatabaseManager.getAllStudyPlans();
                LocalDate today = LocalDate.now();
                long todayCount = plans.stream()
                    .filter(p -> p.getPlannedDate() != null && p.getPlannedDate().equals(today) && !p.isCompleted())
                    .count();
                if (todayCount > 0) {
                    Platform.runLater(() -> updateProgressLabel());
                }
            }
        }, 0, 60_000); // check every minute
    }

    // ── Progress Label ─────────────────────────────────────────────────────

    private void updateProgressLabel() {
        int courses = DatabaseManager.countCourses();
        double avg  = DatabaseManager.avgScore();
        progressLabel.setText(courses + " cours  |  " + String.format("%.0f%%", avg) + " moy.");
    }

    // ── Logout ─────────────────────────────────────────────────────────────

    @FXML private void logout() {
        if (notifTimer != null) notifTimer.cancel();
        AppState.getInstance().setCurrentUser(null);
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/login.fxml"));
            Scene scene = new Scene(loader.load(), 900, 650);
            scene.getStylesheets().add(getClass().getResource("/styles/app.css").toExternalForm());
            Stage stage = (Stage) contentArea.getScene().getWindow();
            stage.setScene(scene);
            stage.setTitle("EduMind AI — Connexion");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ── Helpers ────────────────────────────────────────────────────────────

    private void setContent(Node node) { contentArea.getChildren().setAll(node); }

    private void setActive(Button btn) {
        if (activeButton != null) activeButton.getStyleClass().remove("nav-btn-active");
        btn.getStyleClass().add("nav-btn-active");
        activeButton = btn;
    }

    private FXMLLoader loadFxml(String path) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(path));
            loader.load();
            return loader;
        } catch (Exception e) {
            System.err.println("Failed to load FXML: " + path + " — " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }

    private void showAlert(String title, String content, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}
