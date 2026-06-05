package org.example.edumind_ai.utils;

import org.jfree.chart.JFreeChart;
import org.jfree.chart.axis.CategoryAxis;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.plot.XYPlot;
import org.jfree.chart.renderer.category.BarRenderer;
import org.jfree.chart.renderer.xy.XYLineAndShapeRenderer;
import org.jfree.data.category.DefaultCategoryDataset;
import org.jfree.data.xy.XYSeries;
import org.jfree.data.xy.XYSeriesCollection;

import java.awt.*;
import java.util.List;
import java.util.Map;

/**
 * Factory for creating JFreeChart charts used in the Dashboard.
 */
public class ChartFactory {

    /**
     * Bar chart: average score per subject.
     */
    public static JFreeChart createScoreBarChart(Map<String, Double> scoresBySubject) {
        DefaultCategoryDataset dataset = new DefaultCategoryDataset();
        scoresBySubject.forEach((subject, score) ->
            dataset.addValue(score, "Score moyen (%)", subject));

        CategoryAxis xAxis = new CategoryAxis("Matière");
        NumberAxis yAxis = new NumberAxis("Score (%)");
        yAxis.setRange(0, 100);

        BarRenderer renderer = new BarRenderer();
        renderer.setSeriesPaint(0, new Color(99, 102, 241));
        renderer.setDrawBarOutline(false);

        CategoryPlot plot = new CategoryPlot(dataset, xAxis, yAxis, renderer);
        plot.setBackgroundPaint(Color.WHITE);
        plot.setRangeGridlinePaint(new Color(229, 231, 235));

        JFreeChart chart = new JFreeChart(
            "Score moyen par matière",
            JFreeChart.DEFAULT_TITLE_FONT,
            plot,
            false
        );
        chart.setBackgroundPaint(Color.WHITE);
        return chart;
    }

    /**
     * Line chart: score progression over time (quiz results).
     */
    public static JFreeChart createProgressLineChart(List<Double> scores) {
        XYSeries series = new XYSeries("Score (%)");
        for (int i = 0; i < scores.size(); i++) {
            series.add(i + 1, scores.get(i));
        }

        XYSeriesCollection dataset = new XYSeriesCollection(series);

        NumberAxis xAxis = new NumberAxis("Session");
        NumberAxis yAxis = new NumberAxis("Score (%)");
        yAxis.setRange(0, 100);

        XYLineAndShapeRenderer renderer = new XYLineAndShapeRenderer(true, true);
        renderer.setSeriesPaint(0, new Color(16, 185, 129));
        renderer.setSeriesStroke(0, new BasicStroke(2.5f));

        XYPlot plot = new XYPlot(dataset, xAxis, yAxis, renderer);
        plot.setBackgroundPaint(Color.WHITE);
        plot.setRangeGridlinePaint(new Color(229, 231, 235));

        JFreeChart chart = new JFreeChart(
            "Progression des scores",
            JFreeChart.DEFAULT_TITLE_FONT,
            plot,
            false
        );
        chart.setBackgroundPaint(Color.WHITE);
        return chart;
    }
}
