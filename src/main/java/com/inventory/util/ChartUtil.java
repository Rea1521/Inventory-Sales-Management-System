package com.inventory.util;

import javafx.scene.chart.*;
import javafx.scene.paint.Color;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Map;

public class ChartUtil {
    
    public static BarChart<String, Number> createSalesChart(Map<LocalDate, BigDecimal> salesData) {
        CategoryAxis xAxis = new CategoryAxis();
        NumberAxis yAxis = new NumberAxis();
        yAxis.setLabel("Amount ($)");
        
        BarChart<String, Number> chart = new BarChart<>(xAxis, yAxis);
        chart.setTitle("Daily Sales");
        chart.setAnimated(false);
        
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Sales");
        
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM/dd");
        
        for (Map.Entry<LocalDate, BigDecimal> entry : salesData.entrySet()) {
            series.getData().add(new XYChart.Data<>(
                entry.getKey().format(formatter), 
                entry.getValue()
            ));
        }
        
        chart.getData().add(series);
        
        // Style the chart
        chart.setStyle("-fx-bar-fill: #2196F3;");
        
        return chart;
    }
    
    public static PieChart createCategoryChart(Map<String, BigDecimal> categoryData) {
        PieChart chart = new PieChart();
        chart.setTitle("Sales by Category");
        
        for (Map.Entry<String, BigDecimal> entry : categoryData.entrySet()) {
            PieChart.Data slice = new PieChart.Data(
                entry.getKey() + " ($" + entry.getValue() + ")", 
                entry.getValue().doubleValue()
            );
            chart.getData().add(slice);
        }
        
        // Color the slices
        int colorIndex = 0;
        Color[] colors = {
            Color.web("#2196F3"), Color.web("#4CAF50"), Color.web("#FF9800"),
            Color.web("#9C27B0"), Color.web("#F44336"), Color.web("#009688")
        };
        
        for (PieChart.Data data : chart.getData()) {
            data.getNode().setStyle(
                "-fx-pie-color: " + toRgbString(colors[colorIndex % colors.length]) + ";"
            );
            colorIndex++;
        }
        
        return chart;
    }
    
    public static LineChart<String, Number> createTrendChart(Map<LocalDate, BigDecimal> trendData) {
        CategoryAxis xAxis = new CategoryAxis();
        NumberAxis yAxis = new NumberAxis();
        yAxis.setLabel("Amount ($)");
        
        LineChart<String, Number> chart = new LineChart<>(xAxis, yAxis);
        chart.setTitle("Sales Trend");
        chart.setCreateSymbols(true);
        chart.setAnimated(false);
        
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Revenue");
        
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM/dd");
        
        for (Map.Entry<LocalDate, BigDecimal> entry : trendData.entrySet()) {
            series.getData().add(new XYChart.Data<>(
                entry.getKey().format(formatter),
                entry.getValue()
            ));
        }
        
        chart.getData().add(series);
        
        return chart;
    }
    
    private static String toRgbString(Color color) {
        return String.format("#%02X%02X%02X",
            (int)(color.getRed() * 255),
            (int)(color.getGreen() * 255),
            (int)(color.getBlue() * 255));
    }
}