package clinic;

import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;

import clinic.model.Room;
import clinic.model.Staff;
import clinic.model.Visit;
import clinic.persistence.FileDatabase;
import clinic.service.Clinic;
import clinic.ui.AppointmentsTab;
import clinic.ui.ResourcesTab;
import clinic.ui.TriageTab;
import clinic.ui.VisitsTab;
import javafx.application.Application;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.stage.Stage;

public class Main extends Application {

    private Clinic clinic;
    private TriageTab triageTab;
    private VisitsTab visitsTab;
    private AppointmentsTab appointmentsTab;
    private ResourcesTab resourcesTab;

    private final Label summaryLabel = new Label();
    private final Label statusLabel = new Label("Ready.");

    @Override
    public void start(Stage stage) {
        clinic = new Clinic("Clinic Triage & Resource Simulator", new FileDatabase("data"));
        if (Files.exists(Path.of("data", "rooms.csv"))) {
            clinic.loadAllData();
            statusLabel.setText("Loaded clinic data from data/ folder.");
        } else {
            clinic.loadSampleData();
            statusLabel.setText("Loaded sample clinic data. Click 'Save Data' anytime to persist to CSV.");
        }

        triageTab = new TriageTab(clinic, this);
        visitsTab = new VisitsTab(clinic, this);
        appointmentsTab = new AppointmentsTab(clinic, this);
        resourcesTab = new ResourcesTab(clinic, this);

        TabPane tabPane = new TabPane(
                createTab("1. Triage & Queue", triageTab),
                createTab("2. Visits & Care", visitsTab),
                createTab("3. Appointments", appointmentsTab),
                createTab("4. Rooms & Staff", resourcesTab));

        BorderPane root = new BorderPane();
        root.setTop(buildHeaderBar());
        root.setCenter(tabPane);
        root.setBottom(buildStatusBar());

        Scene scene = new Scene(root, 1140, 720);
        applyStylesheet(scene);

        refreshAll();

        stage.setTitle(clinic.getClinicName());
        stage.setScene(scene);
        stage.show();
    }

    private HBox buildHeaderBar() {
        Label title = new Label(clinic.getClinicName());
        title.getStyleClass().add("header-title");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button saveBtn = new Button("Save Data");
        saveBtn.setOnAction(ev -> {
            clinic.saveAllData();
            showStatus("Saved rooms, patients, staff, and appointments to data/*.csv.");
        });

        Button loadBtn = new Button("Load Data");
        loadBtn.setOnAction(ev -> {
            clinic.loadAllData();
            refreshAll();
            showStatus("Reloaded clinic data from data/*.csv.");
        });

        Button sampleBtn = new Button("Load Sample Data");
        sampleBtn.setOnAction(ev -> {
            clinic.loadSampleData();
            refreshAll();
            showStatus("Reset clinic to sample rooms, staff, patients, and appointment.");
        });

        HBox bar = new HBox(12, title, summaryLabel, spacer, saveBtn, loadBtn, sampleBtn);
        bar.getStyleClass().add("header-bar");
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(10, 14, 10, 14));
        return bar;
    }

    private HBox buildStatusBar() {
        HBox bar = new HBox(statusLabel);
        bar.getStyleClass().add("status-bar");
        bar.setPadding(new Insets(6, 14, 6, 14));
        return bar;
    }

    private Tab createTab(String title, javafx.scene.Node content) {
        Tab tab = new Tab(title, content);
        tab.setClosable(false);
        return tab;
    }

    private void applyStylesheet(Scene scene) {
        URL resource = getClass().getResource("/style.css");
        if (resource != null) {
            scene.getStylesheets().add(resource.toExternalForm());
        } else if (Files.exists(Path.of("src/main/resources/style.css"))) {
            scene.getStylesheets().add(Path.of("src/main/resources/style.css").toUri().toString());
        }
    }

    public void showStatus(String message) {
        statusLabel.setText(message);
    }

    public void refreshAll() {
        triageTab.refresh();
        visitsTab.refresh();
        appointmentsTab.refresh();
        resourcesTab.refresh();

        long activeVisits = clinic.getVisits().stream().filter(Visit::isActive).count();
        long freeRooms = clinic.getRooms().stream().filter(Room::isAvailable).count();
        long freeStaff = clinic.getStaff().stream().filter(Staff::isAvailable).count();

        summaryLabel.setText("   |   Queue: " + clinic.getTriageQueue().size()
                + "   |   Active Visits: " + activeVisits
                + "   |   Free Rooms: " + freeRooms + "/" + clinic.getRooms().size()
                + "   |   Free Staff: " + freeStaff + "/" + clinic.getStaff().size());
    }

    public static void main(String[] args) {
        launch(args);
    }
}
