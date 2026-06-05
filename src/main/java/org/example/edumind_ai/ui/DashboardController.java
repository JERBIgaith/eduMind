package org.example.edumind_ai.ui;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.layout.*;
import org.example.edumind_ai.data.DatabaseManager;
import org.example.edumind_ai.data.QuizResult;

import java.net.URL;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Controller for dashboard.fxml
 */
public class DashboardController implements Initializable {

    @FXML private HBox    statsRow;
    @FXML private HBox    chartsRow;
    @FXML private GridPane riskGrid;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        refresh();
    }

    public void refresh() {
        buildStats();
        buildCharts();
        buildRiskMatrix();
    }

    // ── Stats Cards ────────────────────────────────────────────────────────

    private void buildStats() {
        statsRow.getChildren().clear();
        statsRow.setSpacing(16);

        int    totalCourses = DatabaseManager.countCourses();
        double avgScore     = DatabaseManager.avgScore();
        int    totalMinutes = DatabaseManager.totalStudyMinutes();
        int    totalExams   = DatabaseManager.countExams();

        statsRow.getChildren().addAll(
            statCard("📚", "Cours importés",    String.valueOf(totalCourses),          "card-blue"),
            statCard("🎯", "Score moyen",       String.format("%.0f%%", avgScore),     "card-green"),
            statCard("⏱️", "Temps de révision", totalMinutes + " min",                 "card-orange"),
            statCard("📝", "Examens passés",    String.valueOf(totalExams),            "card-purple")
        );
    }

    private VBox statCard(String icon, String label, String value, String colorStyle) {
        VBox card = new VBox(6);
        card.getStyleClass().addAll("stat-card", colorStyle);
        card.setPadding(new Insets(16));
        card.setPrefWidth(180);

        Label iconLbl  = new Label(icon);  iconLbl.getStyleClass().add("stat-icon");
        Label valueLbl = new Label(value); valueLbl.getStyleClass().add("stat-value");
        Label nameLbl  = new Label(label); nameLbl.getStyleClass().add("stat-label");

        card.getChildren().addAll(iconLbl, valueLbl, nameLbl);
        return card;
    }

    // ── Charts ─────────────────────────────────────────────────────────────

    private void buildCharts() {
        chartsRow.getChildren().clear();
        chartsRow.setSpacing(16);

        List<QuizResult> results = DatabaseManager.getAllQuizResults();

        // ── Bar chart using native JavaFX ──────────────────────────────────
        Map<String, List<Double>> bySubject = new LinkedHashMap<>();
        for (QuizResult r : results) {
            String subj = r.getCourseSubject() != null ? r.getCourseSubject() : "Autre";
            bySubject.computeIfAbsent(subj, k -> new ArrayList<>()).add(r.getPercentage());
        }
        Map<String, Double> avgBySubject = new LinkedHashMap<>();
        bySubject.forEach((s, vals) ->
            avgBySubject.put(s, vals.stream().mapToDouble(Double::doubleValue).average().orElse(0)));

        javafx.scene.chart.CategoryAxis xBar = new javafx.scene.chart.CategoryAxis();
        javafx.scene.chart.NumberAxis yBar = new javafx.scene.chart.NumberAxis(0, 100, 10);
        xBar.setLabel("Matière");
        yBar.setLabel("Score (%)");
        javafx.scene.chart.BarChart<String, Number> barChart =
            new javafx.scene.chart.BarChart<>(xBar, yBar);
        barChart.setTitle("Score moyen par matière");
        barChart.setLegendVisible(false);
        barChart.setAnimated(false);
        javafx.scene.chart.XYChart.Series<String, Number> barSeries = new javafx.scene.chart.XYChart.Series<>();
        if (avgBySubject.isEmpty()) {
            barSeries.getData().add(new javafx.scene.chart.XYChart.Data<>("Aucune donnée", 0));
        } else {
            avgBySubject.forEach((subj, avg) ->
                barSeries.getData().add(new javafx.scene.chart.XYChart.Data<>(subj, avg)));
        }
        barChart.getData().add(barSeries);
        barChart.setPrefSize(480, 280);
        barChart.setStyle("-fx-background-color: white; -fx-background-radius: 12;");

        // ── Line chart using native JavaFX ─────────────────────────────────
        List<Double> scores = results.stream()
            .sorted(Comparator.comparing(QuizResult::getDate,
                    Comparator.nullsLast(Comparator.naturalOrder())))
            .map(QuizResult::getPercentage)
            .collect(Collectors.toList());

        javafx.scene.chart.NumberAxis xLine = new javafx.scene.chart.NumberAxis();
        javafx.scene.chart.NumberAxis yLine = new javafx.scene.chart.NumberAxis(0, 100, 10);
        xLine.setLabel("Session");
        yLine.setLabel("Score (%)");
        javafx.scene.chart.LineChart<Number, Number> lineChart =
            new javafx.scene.chart.LineChart<>(xLine, yLine);
        lineChart.setTitle("Progression des scores");
        lineChart.setLegendVisible(false);
        lineChart.setAnimated(false);
        lineChart.setCreateSymbols(true);
        javafx.scene.chart.XYChart.Series<Number, Number> lineSeries = new javafx.scene.chart.XYChart.Series<>();
        if (scores.isEmpty()) {
            lineSeries.getData().add(new javafx.scene.chart.XYChart.Data<>(1, 0));
        } else {
            for (int i = 0; i < scores.size(); i++)
                lineSeries.getData().add(new javafx.scene.chart.XYChart.Data<>(i + 1, scores.get(i)));
        }
        lineChart.getData().add(lineSeries);
        lineChart.setPrefSize(480, 280);
        lineChart.setStyle("-fx-background-color: white; -fx-background-radius: 12;");

        VBox barBox = new VBox(barChart);
        barBox.getStyleClass().add("chart-card");

        VBox lineBox = new VBox(lineChart);
        lineBox.getStyleClass().add("chart-card");

        chartsRow.getChildren().addAll(barBox, lineBox);
    }

    // ── Risk Matrix ────────────────────────────────────────────────────────

    private void buildRiskMatrix() {
        riskGrid.getChildren().clear();

        // Header row
        riskGrid.add(headerCell("Matière"),    0, 0);
        riskGrid.add(headerCell("Score Moy."), 1, 0);
        riskGrid.add(headerCell("Statut"),     2, 0);

        List<QuizResult> results = DatabaseManager.getAllQuizResults();
        Map<String, List<Double>> bySubject = new LinkedHashMap<>();
        for (QuizResult r : results) {
            String subj = r.getCourseSubject() != null ? r.getCourseSubject() : "Autre";
            bySubject.computeIfAbsent(subj, k -> new ArrayList<>()).add(r.getPercentage());
        }

        if (bySubject.isEmpty()) {
            Label empty = new Label("Aucun résultat de quiz disponible.");
            empty.getStyleClass().add("empty-label");
            riskGrid.add(empty, 0, 1, 3, 1);
            return;
        }

        int row = 1;
        for (Map.Entry<String, List<Double>> entry : bySubject.entrySet()) {
            double avg = entry.getValue().stream().mapToDouble(Double::doubleValue).average().orElse(0);
            String status; String statusStyle;
            if (avg >= 70)      { status = "✅ Bon";      statusStyle = "risk-green"; }
            else if (avg >= 50) { status = "⚠️ Moyen";   statusStyle = "risk-orange"; }
            else                { status = "🔴 À risque"; statusStyle = "risk-red"; }

            riskGrid.add(cell(entry.getKey()),               0, row);
            riskGrid.add(cell(String.format("%.0f%%", avg)), 1, row);
            Label badge = new Label(status);
            badge.getStyleClass().addAll("risk-badge", statusStyle);
            riskGrid.add(badge, 2, row);
            row++;
        }
    }

    private Label headerCell(String text) {
        Label l = new Label(text); l.getStyleClass().add("table-header"); return l;
    }
    private Label cell(String text) {
        Label l = new Label(text); l.getStyleClass().add("table-cell"); return l;
    }
}
