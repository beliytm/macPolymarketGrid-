//src/main/java/com/alex/andreiev/bn/gridbot/modules/InteractiveStatisticTableModule.java
package modules;

import javafx.animation.*;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import modules.ViewModule.StatisticVw;
import javafx.collections.ObservableList;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.BooleanProperty;
import lombok.extern.log4j.Log4j2;
import javafx.scene.layout.Region;

import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

@Log4j2
public class InteractiveStatisticTableModule {
    
    private static final DateTimeFormatter formatter = CommonUtilsModule.dateFormatter;
    
    public static TableView<StatisticVw> createInteractiveStatisticTable(
            ObservableList<StatisticVw> statisticList) {
        
        var logger = org.apache.logging.log4j.LogManager.getLogger(InteractiveStatisticTableModule.class);
        logger.info("=== CREATE INTERACTIVE TABLE START ===");
        
        TableView<StatisticVw> tableView = new TableView<>(statisticList);
        tableView.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);
        tableView.setPlaceholder(new Label("No statistics data"));
        tableView.setPrefHeight(400);
        
        TableColumn<StatisticVw, StatisticVw> mainColumn = new TableColumn<>("STATISTICS");
        mainColumn.setPrefWidth(800);
        mainColumn.setSortable(false);
        mainColumn.setResizable(false);
        mainColumn.setCellFactory(col -> new StatisticRowCell());
        mainColumn.setCellValueFactory(cd -> new javafx.beans.property.SimpleObjectProperty<>(cd.getValue()));
        
        tableView.getColumns().add(mainColumn);
        
        logger.info("Created statistics table");
        
        tableView.setRowFactory(tv -> new ExpandableStatisticRow());
        
        logger.info("=== CREATE INTERACTIVE TABLE SUCCESS ===");
        
        return tableView;
    }
    
    public static class StatisticRowCell extends TableCell<StatisticVw, StatisticVw> {
        private HBox contentBox;
        private Label expandIcon;
        private Label botInfoLabel;
        private boolean isExpanded = false;
        
        public StatisticRowCell() {
            contentBox = new HBox();
            contentBox.setSpacing(12);
            contentBox.setAlignment(Pos.CENTER_LEFT);
            contentBox.setPadding(new Insets(5, 15, 5, 15));
            contentBox.setStyle("-fx-background-color: transparent;");
            
            expandIcon = new Label("▶");
            expandIcon.setStyle(
                "-fx-text-fill: #1BB394; " +
                "-fx-font-size: 12; " +
                "-fx-font-weight: bold; " +
                "-fx-min-width: 15; " +
                "-fx-text-alignment: CENTER;"
            );
            
            botInfoLabel = new Label();
            botInfoLabel.setStyle(
                "-fx-text-fill: white; " +
                "-fx-font-size: 12; " +
                "-fx-font-family: 'Inter'; " +
                "-fx-font-weight: normal;"
            );
            HBox.setHgrow(botInfoLabel, Priority.ALWAYS);
            
            contentBox.getChildren().addAll(expandIcon, botInfoLabel);
            
            setOnMouseClicked(event -> {
                if (getItem() != null && getTableRow() != null && !getTableRow().isEmpty()) {
                    ExpandableStatisticRow row = (ExpandableStatisticRow) getTableRow();
                    if (row != null) {
                        row.toggleExpanded(getItem());
                        isExpanded = row.isExpanded;
                    }
                }
            });
            
            setStyle("-fx-background-color: transparent; -fx-padding: 0;");
        }
        
        @Override
        protected void updateItem(StatisticVw item, boolean empty) {
            super.updateItem(item, empty);
            
            if (empty || item == null) {
                setGraphic(null);
                setText(null);
                setStyle("-fx-background-color: transparent; -fx-padding: 0; -fx-border-width: 0;");
            } else {
                String botInfo = String.format(
                    "Bot #%d | %s | Reset: %s | Total: %.2f | Grid: %.2f",
                    item.getBotId(),
                    item.getTradePairs(),
                    formatter.format(item.getResetDate()),
                    item.getTotalProfit(),
                    item.getGridProfit()
                );
                botInfoLabel.setText(botInfo);
                expandIcon.setText(isExpanded ? "▼" : "▶");
                setGraphic(contentBox);
                setText(null);
                
                setStyle("-fx-background-color: transparent; -fx-text-fill: white; -fx-padding: 0; -fx-border-width: 0;");
            }
        }
    }
    
    public static class ExpandableStatisticRow extends TableRow<StatisticVw> {
        private VBox expandedContent;
        boolean isExpanded = false;
        private final double EXPANDED_HEIGHT = 120;
        private final double COLLAPSED_HEIGHT = Region.USE_COMPUTED_SIZE;
        private Timeline activeTimeline;
        
        @Override
        protected void updateItem(StatisticVw item, boolean empty) {
            super.updateItem(item, empty);
            
            // Полная очистка при обновлении
            if (activeTimeline != null) {
                activeTimeline.stop();
                activeTimeline = null;
            }
            
            setStyle("-fx-background-color: transparent; -fx-border-width: 0; -fx-padding: 0;");
            
            if (empty || item == null) {
                // Полностью очищаем рядок
                setPrefHeight(Region.USE_COMPUTED_SIZE);
                setMinHeight(Region.USE_COMPUTED_SIZE);
                setMaxHeight(Region.USE_COMPUTED_SIZE);
                isExpanded = false;
                expandedContent = null;
                setGraphic(null);
                setText(null);
            } else {
                // Сбрасываем состояние для новых элементов
                if (!isExpanded) {
                    setPrefHeight(Region.USE_COMPUTED_SIZE);
                    setMinHeight(Region.USE_COMPUTED_SIZE);
                    setMaxHeight(Region.USE_COMPUTED_SIZE);
                    setGraphic(null);
                    setText(null);
                }
            }
        }
        
        void toggleExpanded(StatisticVw statistic) {
            if (!isExpanded) {
                expandRow(statistic);
            } else {
                collapseRow();
            }
        }
        
        private void expandRow(StatisticVw statistic) {
            // Отменяем все активные анимации
            if (activeTimeline != null) {
                activeTimeline.stop();
                activeTimeline = null;
            }
            
            expandedContent = createDetailsPaneForStatistic(statistic);
            
            expandedContent.setOnMouseClicked(event -> {
                event.consume();
                collapseRow();
            });
            
            setGraphic(expandedContent);
            
            activeTimeline = new Timeline(
                new KeyFrame(Duration.ZERO, 
                    new KeyValue(this.minHeightProperty(), Region.USE_COMPUTED_SIZE)),
                new KeyFrame(Duration.millis(250),
                    new KeyValue(this.minHeightProperty(), EXPANDED_HEIGHT, Interpolator.EASE_OUT))
            );
            
            activeTimeline.setOnFinished(e -> {
                setPrefHeight(EXPANDED_HEIGHT);
                setHeight(EXPANDED_HEIGHT);
                activeTimeline = null;
            });
            activeTimeline.play();
            
            isExpanded = true;
            log.info("Expanded row for statistic: {}", statistic.getId());
        }
        
        private void collapseRow() {
            if (activeTimeline != null) {
                activeTimeline.stop();
                activeTimeline = null;
            }
            
            activeTimeline = new Timeline(
                new KeyFrame(Duration.ZERO, 
                    new KeyValue(this.minHeightProperty(), EXPANDED_HEIGHT)),
                new KeyFrame(Duration.millis(250),
                    new KeyValue(this.minHeightProperty(), Region.USE_COMPUTED_SIZE, Interpolator.EASE_OUT))
            );
            
            activeTimeline.setOnFinished(e -> {
                setGraphic(null);
                expandedContent = null;
                setPrefHeight(Region.USE_COMPUTED_SIZE);
                setHeight(Region.USE_COMPUTED_SIZE);
                setMinHeight(Region.USE_COMPUTED_SIZE);
                
                if (getTableView() != null) {
                    getTableView().refresh();
                }
                activeTimeline = null;
            });
            activeTimeline.play();
            
            isExpanded = false;
            log.info("Collapsed row");
        }
    }
        

private static VBox createDetailsPaneForStatistic(StatisticVw statistic) {
    var logger = org.apache.logging.log4j.LogManager.getLogger(InteractiveStatisticTableModule.class);
    
    logger.info("=== OPEN DETAILS PANE START ===");
    logger.info("Statistic ID: {}, BotId: {}, totalProfit: {}, gridProfit: {}", 
        statistic.getId(), 
        statistic.getBotId(),
        statistic.getTotalProfit(),
        statistic.getGridProfit());
    
    VBox detailsPane = new VBox();
    detailsPane.setStyle(
        "-fx-background-color: transparent; " +
        "-fx-border-color: #1BB394; " +
        "-fx-border-width: 1; " +
        "-fx-padding: 10; " +
        "-fx-border-radius: 4; " +
        "-fx-background-radius: 4;"
    );
    detailsPane.setSpacing(8);
    detailsPane.setPadding(new Insets(10));
    
    detailsPane.setMinWidth(500);
    detailsPane.setPrefWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
    detailsPane.setMaxWidth(Double.MAX_VALUE);
    
    Label titleLabel = new Label(String.format("Bot #%d | %s | Reset: %s", 
        statistic.getBotId(), 
        statistic.getTradePairs(),
        statistic.getResetDate() != null ? formatter.format(statistic.getResetDate()).substring(0, 10) : "N/A"));
    titleLabel.setStyle(
        "-fx-text-fill: #1BB394; " +
        "-fx-font-size: 12; " +
        "-fx-font-weight: bold; " +
        "-fx-font-family: 'Inter';"
    );
    
    VBox fieldsContainer = new VBox();
    fieldsContainer.setSpacing(6);
    fieldsContainer.setMinWidth(480);
    
    Double investmentSum = (statistic.getInvestmentSum() != null && statistic.getInvestmentSum() > 0) 
        ? statistic.getInvestmentSum() 
        : 0.0;
    addDetailField(fieldsContainer, "Investment sum:", String.format("%.2f USDT", investmentSum));
    
    Double totalProfit = (statistic.getTotalProfit() != null && statistic.getTotalProfit() != 0) 
        ? statistic.getTotalProfit() 
        : 0.0;
    addDetailField(fieldsContainer, "Total Profit:", String.format("%.2f USDT", totalProfit));
    
    Integer gridCount = (statistic.getGridCount() != null && statistic.getGridCount() > 0) 
        ? statistic.getGridCount() 
        : 0;
    addDetailField(fieldsContainer, "Grid count:", String.valueOf(gridCount));
    
    Double gridProfit = (statistic.getGridProfit() != null && statistic.getGridProfit() != 0) 
        ? statistic.getGridProfit() 
        : 0.0;
    addDetailField(fieldsContainer, "Grid Profit:", String.format("%.2f USDT", gridProfit));
    
    logger.info("Details pane created - Investment: {}, Total: {}, GridCount: {}, GridProfit: {}", 
        investmentSum, totalProfit, gridCount, gridProfit);
    
    detailsPane.getChildren().addAll(titleLabel, fieldsContainer);
    
    logger.info("=== OPEN DETAILS PANE SUCCESS ===");
    return detailsPane;
}

private static void addDetailField(VBox container, String label, String value) {
    HBox fieldBox = new HBox();
    fieldBox.setSpacing(15);
    fieldBox.setAlignment(Pos.CENTER_LEFT);
    fieldBox.setMinWidth(480);
    
    Label labelNode = new Label(label);
    labelNode.setStyle(
        "-fx-text-fill: white; " +
        "-fx-font-size: 11; " +
        "-fx-font-family: 'Inter'; " +
        "-fx-opacity: 0.7; " +
        "-fx-min-width: 130;"
    );
    
    String displayValue = (value == null || value.trim().isEmpty()) ? "0" : value;
    
    Label valueNode = new Label(displayValue);
    valueNode.setStyle(
        "-fx-text-fill: #1BB394; " +
        "-fx-font-size: 11; " +
        "-fx-font-weight: bold; " +
        "-fx-font-family: 'Inter'; " +
        "-fx-wrap-text: true;"
    );
    valueNode.setMaxWidth(Double.MAX_VALUE);
    
    fieldBox.getChildren().addAll(labelNode, valueNode);
    HBox.setHgrow(valueNode, Priority.ALWAYS);
    container.getChildren().add(fieldBox);
}

private static void addInfoLine(VBox vbox, String label, String value) {
    HBox lineBox = new HBox();
    lineBox.setSpacing(8);
    
    Label labelNode = new Label(label);
    labelNode.setStyle(
        "-fx-text-fill: white; " +
        "-fx-font-size: 12; " +
        "-fx-font-family: 'Inter'; " +
        "-fx-min-width: 90; " +
        "-fx-opacity: 0.6;"
    );
    
    Label valueNode = new Label(value);
    valueNode.setStyle(
        "-fx-text-fill: white; " +
        "-fx-font-size: 12; " +
        "-fx-font-weight: normal; " +
        "-fx-font-family: 'Inter';"
    );
    valueNode.setWrapText(true);
    
    lineBox.getChildren().addAll(labelNode, valueNode);
    vbox.getChildren().add(lineBox);
}
    
    private static String formatDuration(long minutes) {
        long days = minutes / 1440;
        long hours = (minutes % 1440) / 60;
        long mins = minutes % 60;
        
        StringBuilder sb = new StringBuilder();
        if (days > 0) sb.append(days).append("d ");
        if (hours > 0) sb.append(hours).append("h ");
        if (mins > 0) sb.append(mins).append("m");
        
        return sb.toString().trim().isEmpty() ? "0m" : sb.toString().trim();
    }
}
