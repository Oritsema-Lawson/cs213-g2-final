package clinic.ui;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.function.Function;

import javafx.beans.property.SimpleStringProperty;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;

public class UiHelper {

    private static final DateTimeFormatter DT_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public static <T> TableColumn<T, String> column(String title, double width, Function<T, String> extractor) {
        TableColumn<T, String> col = new TableColumn<>(title);
        col.setPrefWidth(width);
        col.setCellValueFactory(cell -> {
            String value = extractor.apply(cell.getValue());
            return new SimpleStringProperty(value == null ? "" : value);
        });
        return col;
    }

    public static Label sectionTitle(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("section-title");
        return label;
    }

    public static String formatDateTime(LocalDateTime dt) {
        return dt == null ? "" : dt.format(DT_FORMAT);
    }

    public static Date parseBirthDate(String dobString) { //Format yyyyMmDd
        if (dobString == null || dobString.isBlank()) {
            return new Date();
        }
        LocalDate localDate = LocalDate.parse(dobString.trim());
        return Date.from(localDate.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }
}
