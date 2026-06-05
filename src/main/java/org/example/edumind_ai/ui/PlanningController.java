package org.example.edumind_ai.ui;

import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import org.example.edumind_ai.AppState;
import org.example.edumind_ai.ai.ClaudeClient;
import org.example.edumind_ai.ai.PromptBuilder;
import org.example.edumind_ai.ai.ResponseParser;
import org.example.edumind_ai.data.Course;
import org.example.edumind_ai.data.DatabaseManager;
import org.example.edumind_ai.data.StudyPlan;
import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URL;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Controller for planning.fxml
 */
public class PlanningController implements Initializable {

    @FXML private Label            monthLabel;
    @FXML private GridPane         calendarGrid;
    @FXML private ComboBox<Course> courseCombo;
    @FXML private DatePicker       examDatePicker;
    @FXML private Label            statusLabel;
    @FXML private VBox             upcomingList;

    private YearMonth       currentMonth;
    private List<StudyPlan> allPlans = new ArrayList<>();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        currentMonth = YearMonth.now();
        examDatePicker.setValue(LocalDate.now().plusWeeks(2));
        refresh();
    }

    public void refresh() {
        courseCombo.getItems().setAll(DatabaseManager.getCoursesByUser(AppState.getInstance().getCurrentUserId()));
        allPlans = DatabaseManager.getAllStudyPlans();
        buildCalendar();
        buildUpcomingList();
    }

    // ── Month Navigation ───────────────────────────────────────────────────

    @FXML private void prevMonth() { currentMonth = currentMonth.minusMonths(1); buildCalendar(); }
    @FXML private void nextMonth() { currentMonth = currentMonth.plusMonths(1); buildCalendar(); }

    // ── Calendar ───────────────────────────────────────────────────────────

    private void buildCalendar() {
        calendarGrid.getChildren().clear();

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.FRENCH);
        monthLabel.setText(currentMonth.format(fmt));

        // Day headers
        String[] days = {"Lun", "Mar", "Mer", "Jeu", "Ven", "Sam", "Dim"};
        for (int i = 0; i < 7; i++) {
            Label h = new Label(days[i]);
            h.getStyleClass().add("calendar-header");
            h.setMaxWidth(Double.MAX_VALUE);
            h.setAlignment(Pos.CENTER);
            calendarGrid.add(h, i, 0);
        }

        LocalDate firstDay = currentMonth.atDay(1);
        int startCol = firstDay.getDayOfWeek().getValue() - 1;

        Map<LocalDate, List<StudyPlan>> plansByDate = allPlans.stream()
            .filter(p -> p.getPlannedDate() != null)
            .collect(Collectors.groupingBy(StudyPlan::getPlannedDate));

        int col = startCol, row = 1;
        for (int day = 1; day <= currentMonth.lengthOfMonth(); day++) {
            LocalDate date = currentMonth.atDay(day);
            calendarGrid.add(buildDayCell(day, date, plansByDate.getOrDefault(date, Collections.emptyList())), col, row);
            if (++col == 7) { col = 0; row++; }
        }
    }

    private VBox buildDayCell(int day, LocalDate date, List<StudyPlan> plans) {
        VBox cell = new VBox(2);
        cell.getStyleClass().add("calendar-cell");
        cell.setPrefSize(90, 70);
        cell.setPadding(new Insets(4));

        Label dayLabel = new Label(String.valueOf(day));
        dayLabel.getStyleClass().add("calendar-day");
        if (date.equals(LocalDate.now())) cell.getStyleClass().add("calendar-today");
        cell.getChildren().add(dayLabel);

        for (StudyPlan plan : plans) {
            Label planLabel = new Label("• " + (plan.getCourseTitle() != null ? plan.getCourseTitle() : "Cours"));
            planLabel.getStyleClass().add(plan.isCompleted() ? "plan-done" : "plan-pending");
            planLabel.setWrapText(true);
            planLabel.setMaxWidth(80);
            planLabel.setOnMouseClicked(e -> {
                DatabaseManager.markStudyPlanCompleted(plan.getId(), !plan.isCompleted());
                refresh();
            });
            cell.getChildren().add(planLabel);
        }

        cell.setOnMouseClicked(e -> {
            if (e.getTarget() == cell || e.getTarget() == dayLabel)
                showAddSessionDialog(date);
        });
        return cell;
    }

    private void showAddSessionDialog(LocalDate date) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Ajouter une session");
        dialog.setHeaderText("Session du " + date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));

        ComboBox<Course> courseBox = new ComboBox<>();
        courseBox.getItems().setAll(DatabaseManager.getAllCourses());
        courseBox.setPromptText("Cours...");

        Spinner<Integer> durationSpinner = new Spinner<>(15, 240, 45, 15);
        TextField focusField = new TextField();
        focusField.setPromptText("Focus (ex: Chapitre 3)");

        GridPane grid = new GridPane();
        grid.setHgap(10); grid.setVgap(10);
        grid.add(new Label("Cours :"),       0, 0); grid.add(courseBox,       1, 0);
        grid.add(new Label("Durée (min) :"), 0, 1); grid.add(durationSpinner, 1, 1);
        grid.add(new Label("Focus :"),       0, 2); grid.add(focusField,      1, 2);

        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        dialog.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.OK && courseBox.getValue() != null) {
                DatabaseManager.saveStudyPlanEntry(
                    courseBox.getValue().getId(), date,
                    durationSpinner.getValue(), focusField.getText());
                refresh();
            }
        });
    }

    // ── AI Plan Generation ─────────────────────────────────────────────────

    @FXML private void generatePlan() {
        List<Course> courses = DatabaseManager.getAllCourses();
        if (courses.isEmpty()) { setStatus("⚠️ Importez d'abord des cours.", "status-warn"); return; }
        LocalDate examDate = examDatePicker.getValue();
        if (examDate == null || examDate.isBefore(LocalDate.now())) {
            setStatus("⚠️ Choisissez une date d'examen future.", "status-warn"); return;
        }

        setStatus("⏳ Génération du planning...", "status-info");

        StringBuilder sb = new StringBuilder("Cours disponibles : ");
        courses.forEach(c -> sb.append(c.getTitle()).append(" (id=").append(c.getId()).append("), "));
        sb.append("\nDate d'examen : ").append(examDate);
        sb.append("\nScores actuels : (voir tableau de bord)");

        Task<JSONObject> task = new Task<>() {
            @Override protected JSONObject call() throws Exception {
                String raw = ClaudeClient.sendPrompt(PromptBuilder.planningSystem(), sb.toString());
                return ResponseParser.parseJson(raw);
            }
        };
        task.setOnSucceeded(e -> {
            JSONArray plan = task.getValue().optJSONArray("plan");
            if (plan == null) { setStatus("❌ Plan vide reçu.", "status-error"); return; }
            int saved = 0;
            for (int i = 0; i < plan.length(); i++) {
                JSONObject entry = plan.getJSONObject(i);
                try {
                    LocalDate d  = LocalDate.parse(entry.optString("date"));
                    int courseId = entry.optInt("course_id", courses.get(0).getId());
                    int duration = entry.optInt("duration_minutes", 45);
                    String focus = entry.optString("focus", "Révision");
                    DatabaseManager.saveStudyPlanEntry(courseId, d, duration, focus);
                    saved++;
                } catch (Exception ex) {
                    System.err.println("Plan entry error: " + ex.getMessage());
                }
            }
            int finalSaved = saved;
            Platform.runLater(() -> {
                setStatus("✅ " + finalSaved + " sessions planifiées.", "status-ok");
                refresh();
            });
        });
        task.setOnFailed(e -> setStatus("❌ Erreur IA : " + task.getException().getMessage(), "status-error"));
        new Thread(task).start();
    }

    @FXML private void clearPlan() {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
            "Supprimer toutes les sessions du planning ?", ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText(null);
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                allPlans.forEach(sp -> DatabaseManager.deleteStudyPlan(sp.getId()));
                refresh();
                setStatus("✅ Planning effacé.", "status-ok");
            }
        });
    }

    // ── Upcoming List ──────────────────────────────────────────────────────

    private void buildUpcomingList() {
        upcomingList.getChildren().clear();
        LocalDate today = LocalDate.now();

        List<StudyPlan> upcoming = allPlans.stream()
            .filter(p -> p.getPlannedDate() != null && !p.getPlannedDate().isBefore(today))
            .sorted(Comparator.comparing(StudyPlan::getPlannedDate))
            .limit(10)
            .collect(Collectors.toList());

        if (upcoming.isEmpty()) {
            upcomingList.getChildren().add(new Label("Aucune session planifiée."));
            return;
        }

        for (StudyPlan sp : upcoming) {
            HBox row = new HBox(12);
            row.getStyleClass().add("upcoming-row");
            row.setAlignment(Pos.CENTER_LEFT);
            row.setPadding(new Insets(6, 10, 6, 10));

            Label dateLabel   = new Label(sp.getPlannedDate().format(DateTimeFormatter.ofPattern("dd/MM")));
            dateLabel.getStyleClass().add("upcoming-date"); dateLabel.setMinWidth(50);

            Label courseLabel = new Label(sp.getCourseTitle() != null ? sp.getCourseTitle() : "Cours");
            courseLabel.getStyleClass().add("upcoming-course");

            Label focusLabel  = new Label(sp.getFocus() != null ? sp.getFocus() : "");
            focusLabel.getStyleClass().add("upcoming-focus");

            Label durLabel    = new Label(sp.getDurationMinutes() + " min");
            durLabel.getStyleClass().add("upcoming-duration");

            CheckBox doneBox  = new CheckBox();
            doneBox.setSelected(sp.isCompleted());
            doneBox.setOnAction(e -> {
                DatabaseManager.markStudyPlanCompleted(sp.getId(), doneBox.isSelected());
                refresh();
            });

            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);

            row.getChildren().addAll(dateLabel, courseLabel, focusLabel, spacer, durLabel, doneBox);
            upcomingList.getChildren().add(row);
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
