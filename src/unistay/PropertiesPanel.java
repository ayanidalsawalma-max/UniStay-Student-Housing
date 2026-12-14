package unistay;

import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.FileChooser;

import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.sql.*;
import java.util.Optional;

public class PropertiesPanel extends VBox {

    private final String NAVY_BLUE = "#092F50";
    private final String GOLDEN_YELLOW = "#D9AD3D";

    private TabPane tabPane;
    private Tab tabBuildings;
    private Tab tabUnits;
    private Tab tabRooms;
    private Tab tabFacilities;

    // --- بيانات المباني ---
    private TableView<BuildingRecord> bldTable;
    private ObservableList<BuildingRecord> bldMaster = FXCollections.observableArrayList();
    private FilteredList<BuildingRecord> bldFiltered;
    private ComboBox<String> bldSearchBy;
    private TextField bldSearchField;
    private ComboBox<String> bldCampusFilter;
    private ComboBox<String> bldCategoryFilter;
    private Label bldCountLabel;

    // --- بيانات الوحدات السكنية ---
    private TableView<UnitRecord> unitTable;
    private ObservableList<UnitRecord> unitMaster = FXCollections.observableArrayList();
    private FilteredList<UnitRecord> unitFiltered;
    private ComboBox<String> unitSearchBy;
    private TextField unitSearchField;
    private ComboBox<String> unitBuildingFilter;
    private ComboBox<String> unitAvailFilter;
    private Label unitCountLabel;

    // --- بيانات الغرف ---
    private TableView<RoomRecord> roomTable;
    private ObservableList<RoomRecord> roomMaster = FXCollections.observableArrayList();
    private FilteredList<RoomRecord> roomFiltered;
    private ComboBox<String> roomSearchBy;
    private TextField roomSearchField;
    private ComboBox<String> roomUnitFilter;
    private ComboBox<String> roomAvailFilter;
    private Label roomCountLabel;

    // --- بيانات المرافق والقوانين ---
    private TableView<FacilityRecord> facTable;
    private ObservableList<FacilityRecord> facMaster = FXCollections.observableArrayList();
    private FilteredList<FacilityRecord> facFiltered;
    private ComboBox<String> facSearchBy;
    private TextField facSearchField;
    private ComboBox<String> facUnitFilter;
    private ComboBox<String> facCategoryFilter;
    private ComboBox<String> facConditionFilter;
    private Label facCountLabel;

    public PropertiesPanel() {
        setSpacing(15);
        setPadding(new Insets(20));
        setStyle("-fx-background-color: white; -fx-background-radius: 14;");
        setEffect(new DropShadow(10, Color.color(0, 0, 0, 0.05)));

        tabPane = new TabPane();
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabPane.setStyle("-fx-font-family: 'Montserrat'; -fx-font-size: 13px;");

        tabBuildings = new Tab("1. Buildings", buildBuildingsTab());
        tabUnits = new Tab("2. Housing Units", buildUnitsTab());
        tabRooms = new Tab("3. Rooms", buildRoomsTab());
        tabFacilities = new Tab("4. Facilities & Rules", buildFacilitiesTab());

        tabPane.getTabs().addAll(tabBuildings, tabUnits, tabRooms, tabFacilities);
        getChildren().add(tabPane);

        refreshAllData();
    }

    private void refreshAllData() {
        loadBuildings();
        loadUnits();
        loadRooms();
        loadFacilities();
    }

    // =========================================================================
    // التبويب الأول: المباني (BUILDING) + الصور
    // =========================================================================
    private VBox buildBuildingsTab() {
        VBox box = new VBox(15);
        box.setPadding(new Insets(18, 5, 5, 5));

        HBox filterBar = new HBox(10);
        filterBar.setAlignment(Pos.CENTER_LEFT);

        bldSearchBy = new ComboBox<>(FXCollections.observableArrayList(
                "Building Name", "Building ID", "Owner Name", "Area", "Nearest Gate"
        ));
        bldSearchBy.setValue("Building Name");
        styleCombo(bldSearchBy, true);

        bldSearchField = new TextField();
        bldSearchField.setPromptText("Search buildings...");
        bldSearchField.setPrefWidth(210);
        styleTextField(bldSearchField);

        bldCampusFilter = new ComboBox<>(FXCollections.observableArrayList("All Campuses", "New Campus", "Old Campus"));
        bldCampusFilter.setValue("All Campuses");
        styleCombo(bldCampusFilter, false);

        bldCategoryFilter = new ComboBox<>(FXCollections.observableArrayList("All Categories", "Male", "Female"));
        bldCategoryFilter.setValue("All Categories");
        styleCombo(bldCategoryFilter, false);

        Button btnReset = createBtn("Reset", "#ECEFF4", NAVY_BLUE);
        btnReset.setMinWidth(70);
        btnReset.setOnAction(e -> {
            bldSearchBy.setValue("Building Name");
            bldSearchField.clear();
            bldCampusFilter.setValue("All Campuses");
            bldCategoryFilter.setValue("All Categories");
        });

        filterBar.getChildren().addAll(bldSearchBy, bldSearchField, bldCampusFilter, bldCategoryFilter, btnReset);

        HBox actionBar = new HBox(8);
        actionBar.setAlignment(Pos.CENTER_RIGHT);

        bldCountLabel = new Label("Showing 0 Buildings");
        bldCountLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #7F8C8D; -fx-font-size: 12px;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button btnAdd = createBtn("+ Add Building", NAVY_BLUE, "white");
        Button btnView = createBtn("View & Photo", "#6E9FBC", "white");
        Button btnEdit = createBtn("Edit", GOLDEN_YELLOW, NAVY_BLUE);
        Button btnDelete = createBtn("Delete", "#D97878", "white");
        Button btnDrillUnits = createBtn("Manage Units ->", "#6FA898", "white");

        btnAdd.setOnAction(e -> openBuildingDialog(null));
        btnView.setOnAction(e -> viewBuildingDetails());
        btnEdit.setOnAction(e -> {
            BuildingRecord sel = bldTable.getSelectionModel().getSelectedItem();
            if (sel == null) { showAlert(Alert.AlertType.WARNING, "No Selection", "Select a building to edit."); return; }
            openBuildingDialog(sel);
        });
        btnDelete.setOnAction(e -> deleteBuilding());
        btnDrillUnits.setOnAction(e -> {
            BuildingRecord sel = bldTable.getSelectionModel().getSelectedItem();
            if (sel == null) { showAlert(Alert.AlertType.WARNING, "No Selection", "Select a building to view its units."); return; }
            String target = sel.getBuildingId() + " - " + sel.getBuildingName();
            unitBuildingFilter.setValue(target);
            tabPane.getSelectionModel().select(tabUnits);
        });

        actionBar.getChildren().addAll(bldCountLabel, spacer, btnAdd, btnView, btnEdit, btnDelete, btnDrillUnits);

        bldTable = new TableView<>();
        bldTable.setPrefHeight(430);
        bldTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        bldTable.setRowFactory(tv -> {
            TableRow<BuildingRecord> row = new TableRow<>();
            row.setOnMouseClicked(ev -> { if (ev.getClickCount() == 2 && !row.isEmpty()) viewBuildingDetails(); });
            return row;
        });

        TableColumn<BuildingRecord, String> cId = new TableColumn<>("ID");
        cId.setCellValueFactory(c -> c.getValue().buildingIdProperty());
        cId.setMaxWidth(85);

        TableColumn<BuildingRecord, String> cName = new TableColumn<>("Building Name");
        cName.setCellValueFactory(c -> c.getValue().buildingNameProperty());

        TableColumn<BuildingRecord, String> cArea = new TableColumn<>("Area");
        cArea.setCellValueFactory(c -> c.getValue().areaProperty());

        TableColumn<BuildingRecord, String> cCampus = new TableColumn<>("Nearest Campus");
        cCampus.setCellValueFactory(c -> c.getValue().nearestCampusProperty());

        TableColumn<BuildingRecord, String> cCat = new TableColumn<>("Category");
        cCat.setCellValueFactory(c -> c.getValue().studentCategoryProperty());
        cCat.setMaxWidth(85);

        TableColumn<BuildingRecord, Number> cFloors = new TableColumn<>("Floors");
        cFloors.setCellValueFactory(c -> c.getValue().totalFloorsProperty());
        cFloors.setMaxWidth(60);

        TableColumn<BuildingRecord, String> cOwner = new TableColumn<>("Owner");
        cOwner.setCellValueFactory(c -> c.getValue().ownerNameProperty());

        TableColumn<BuildingRecord, Boolean> cPhoto = new TableColumn<>("Photo");
        cPhoto.setCellValueFactory(c -> c.getValue().hasPhotoProperty());
        cPhoto.setMaxWidth(105);
        cPhoto.setCellFactory(col -> createPhotoBadgeCell());

        bldTable.getColumns().addAll(cId, cName, cArea, cCampus, cCat, cFloors, cOwner, cPhoto);

        bldFiltered = new FilteredList<>(bldMaster, p -> true);
        bldTable.setItems(bldFiltered);

        bldSearchBy.valueProperty().addListener((o, ov, nv) -> filterBuildings());
        bldSearchField.textProperty().addListener((o, ov, nv) -> filterBuildings());
        bldCampusFilter.valueProperty().addListener((o, ov, nv) -> filterBuildings());
        bldCategoryFilter.valueProperty().addListener((o, ov, nv) -> filterBuildings());

        box.getChildren().addAll(filterBar, actionBar, bldTable);
        return box;
    }

    private void loadBuildings() {
        bldMaster.clear();
        String sql = "SELECT b.*, o.\"firstName\" AS o_first, o.\"lastName\" AS o_last, o.\"phone\" AS o_phone " +
                     "FROM unistay.\"BUILDING\" b " +
                     "JOIN unistay.\"OWNER\" o ON b.\"ownerSsn\" = o.\"ssn\" " +
                     "ORDER BY b.\"buildingId\"";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                bldMaster.add(new BuildingRecord(
                        rs.getString("buildingId"),
                        rs.getString("buildingName"),
                        rs.getString("city"),
                        rs.getString("area"),
                        rs.getString("street"),
                        rs.getString("landmark"),
                        rs.getString("nearestCampus"),
                        rs.getString("studentCategory"),
                        rs.getInt("totalFloors"),
                        rs.getBoolean("hasFamilyAccommodation"),
                        rs.getString("securityPhone"),
                        rs.getBoolean("hasElevator"),
                        rs.getString("nearestGate"),
                        rs.getInt("distanceToCampusMeters"),
                        rs.getString("imageUrl"),
                        rs.getBoolean("hasParking"),
                        rs.getInt("walkMinutesToCampus"),
                        rs.getString("ownerSsn"),
                        rs.getString("o_first") + " " + rs.getString("o_last"),
                        rs.getString("o_phone")
                ));
            }
            refreshBuildingFilterCombo();
            filterBuildings();
        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, "Database Error", "Error loading buildings: " + e.getMessage());
        }
    }

    private void refreshBuildingFilterCombo() {
        if (unitBuildingFilter == null) return;
        String prev = unitBuildingFilter.getValue();
        unitBuildingFilter.getItems().clear();
        unitBuildingFilter.getItems().add("All Buildings");
        for (BuildingRecord b : bldMaster) {
            unitBuildingFilter.getItems().add(b.getBuildingId() + " - " + b.getBuildingName());
        }
        if (prev != null && unitBuildingFilter.getItems().contains(prev)) {
            unitBuildingFilter.setValue(prev);
        } else {
            unitBuildingFilter.setValue("All Buildings");
        }
    }

    private void filterBuildings() {
        String by = bldSearchBy.getValue();
        String kw = bldSearchField.getText() == null ? "" : bldSearchField.getText().trim().toLowerCase();
        String campus = bldCampusFilter.getValue();
        String cat = bldCategoryFilter.getValue();

        bldFiltered.setPredicate(b -> {
            boolean mCampus = campus == null || campus.equals("All Campuses") || b.getNearestCampus().equalsIgnoreCase(campus);
            boolean mCat = cat == null || cat.equals("All Categories") || b.getStudentCategory().equalsIgnoreCase(cat);
            boolean mKw = true;
            if (!kw.isEmpty() && by != null) {
                switch (by) {
                    case "Building Name" -> mKw = b.getBuildingName().toLowerCase().contains(kw);
                    case "Building ID" -> mKw = b.getBuildingId().toLowerCase().contains(kw);
                    case "Owner Name" -> mKw = b.getOwnerName().toLowerCase().contains(kw);
                    case "Area" -> mKw = b.getArea().toLowerCase().contains(kw);
                    case "Nearest Gate" -> mKw = safe(b.getNearestGate()).toLowerCase().contains(kw);
                }
            }
            return mCampus && mCat && mKw;
        });
        bldCountLabel.setText("Showing " + bldFiltered.size() + " of " + bldMaster.size() + " Buildings");
    }

    private void viewBuildingDetails() {
        BuildingRecord sel = bldTable.getSelectionModel().getSelectedItem();
        if (sel == null) { showAlert(Alert.AlertType.WARNING, "No Selection", "Select a building first."); return; }

        Dialog<Void> d = new Dialog<>();
        d.setTitle("Building Profile & Photo - " + sel.getBuildingId());
        d.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        HBox wrapper = new HBox(22);
        wrapper.setPadding(new Insets(20));
        wrapper.setStyle("-fx-font-family: 'Montserrat'; -fx-background-color: white;");

        VBox detailsCol = new VBox(12);
        Label title = new Label(sel.getBuildingName() + " (" + sel.getBuildingId() + ")");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: " + NAVY_BLUE + ";");

        GridPane g = new GridPane();
        g.setHgap(15);
        g.setVgap(8);
        addRow(g, 0, "Owner:", sel.getOwnerName() + " (SSN: " + sel.getOwnerSsn() + ")");
        addRow(g, 1, "Owner Phone:", sel.getOwnerPhone());
        addRow(g, 2, "Location:", sel.getCity() + ", " + sel.getArea() + ", " + safe(sel.getStreet()));
        addRow(g, 3, "Landmark:", safe(sel.getLandmark()));
        addRow(g, 4, "Campus & Gate:", sel.getNearestCampus() + " - " + safe(sel.getNearestGate()));
        addRow(g, 5, "Distance / Walk:", sel.getDistanceMeters() + " m (" + sel.getWalkMinutes() + " min walk)");
        addRow(g, 6, "Category & Floors:", sel.getStudentCategory() + " | " + sel.getTotalFloors() + " Floors");
        addRow(g, 7, "Amenities:", "Elevator: " + yesNo(sel.isHasElevator()) + " | Parking: " + yesNo(sel.isHasParking()) + " | Family: " + yesNo(sel.isHasFamily()));
        addRow(g, 8, "Security Phone:", safe(sel.getSecurityPhone()));

        detailsCol.getChildren().addAll(title, g);

        Node photoCard = buildPhotoViewerCard(sel.getImageUrl(), "Building Photo");
        wrapper.getChildren().addAll(detailsCol, photoCard);

        d.getDialogPane().setContent(wrapper);
        d.showAndWait();
    }

    private void openBuildingDialog(BuildingRecord existing) {
        boolean isEdit = (existing != null);
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(isEdit ? "Edit Building - " + existing.getBuildingId() : "Add New Building");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        VBox box = new VBox(14);
        box.setPadding(new Insets(20));
        box.setStyle("-fx-font-family: 'Montserrat'; -fx-background-color: white;");

        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(10);

        String genId = isEdit ? existing.getBuildingId() : generateNextId("unistay.\"BUILDING\"", "buildingId", "BLD-", 3, 0);
        TextField txtId = new TextField(genId);
        txtId.setEditable(false);
        txtId.setStyle("-fx-background-color: #EEF2F8; -fx-font-weight: bold;");

        TextField txtName = new TextField(isEdit ? existing.getBuildingName() : "");
        TextField txtCity = new TextField(isEdit ? existing.getCity() : "Nablus");
        TextField txtArea = new TextField(isEdit ? raw(existing.getArea()) : "");
        TextField txtStreet = new TextField(isEdit ? raw(existing.getStreet()) : "");
        TextField txtLandmark = new TextField(isEdit ? raw(existing.getLandmark()) : "");

        ComboBox<String> cmbCampus = new ComboBox<>(FXCollections.observableArrayList("New Campus", "Old Campus"));
        cmbCampus.setValue(isEdit ? existing.getNearestCampus() : "New Campus");

        ComboBox<String> cmbCategory = new ComboBox<>(FXCollections.observableArrayList("Male", "Female"));
        cmbCategory.setValue(isEdit ? existing.getStudentCategory() : "Male");

        Spinner<Integer> spFloors = new Spinner<>(1, 30, isEdit ? existing.getTotalFloors() : 4);
        spFloors.setEditable(true);

        TextField txtGate = new TextField(isEdit ? raw(existing.getNearestGate()) : "");
        TextField txtDist = new TextField(isEdit ? String.valueOf(existing.getDistanceMeters()) : "200");
        TextField txtWalk = new TextField(isEdit ? String.valueOf(existing.getWalkMinutes()) : "3");
        TextField txtSecPhone = new TextField(isEdit ? raw(existing.getSecurityPhone()) : "");

        CheckBox chkElevator = new CheckBox("Has Elevator");
        chkElevator.setSelected(isEdit && existing.isHasElevator());
        CheckBox chkParking = new CheckBox("Has Parking");
        chkParking.setSelected(isEdit && existing.isHasParking());
        CheckBox chkFamily = new CheckBox("Family Accommodation");
        chkFamily.setSelected(isEdit && existing.isHasFamily());

        ComboBox<String> cmbOwner = new ComboBox<>();
        loadOwnersIntoCombo(cmbOwner);
        if (isEdit) {
            for (String item : cmbOwner.getItems()) {
                if (item.startsWith(existing.getOwnerSsn())) { cmbOwner.setValue(item); break; }
            }
        }

        // حقل رفع ومعاينة صورة المبنى
        TextField txtImageUrl = new TextField(isEdit ? raw(existing.getImageUrl()) : "");
        VBox photoUploaderBox = createPhotoUploaderBox(txtImageUrl, "buildings", genId);

        grid.addRow(0, new Label("Building ID (Auto):"), txtId, new Label("Building Name *:"), txtName);
        grid.addRow(1, new Label("Owner *:"), cmbOwner, new Label("Student Category *:"), cmbCategory);
        grid.addRow(2, new Label("Nearest Campus *:"), cmbCampus, new Label("Nearest Gate:"), txtGate);
        grid.addRow(3, new Label("Total Floors *:"), spFloors, new Label("Security Phone:"), txtSecPhone);
        grid.addRow(4, new Label("Distance (m):"), txtDist, new Label("Walk Minutes:"), txtWalk);
        grid.addRow(5, new Label("City *:"), txtCity, new Label("Area *:"), txtArea);
        grid.addRow(6, new Label("Street:"), txtStreet, new Label("Landmark:"), txtLandmark);

        HBox checks = new HBox(18, chkElevator, chkParking, chkFamily);
        box.getChildren().addAll(grid, checks, new Separator(), photoUploaderBox);

        ScrollPane sp = new ScrollPane(box);
        sp.setFitToWidth(true);
        sp.setPrefViewportHeight(540);
        dialog.getDialogPane().setContent(sp);

        Optional<ButtonType> res = dialog.showAndWait();
        if (res.isPresent() && res.get() == ButtonType.OK) {
            if (txtName.getText().trim().isEmpty() || txtCity.getText().trim().isEmpty()
                    || txtArea.getText().trim().isEmpty() || cmbOwner.getValue() == null) {
                showAlert(Alert.AlertType.WARNING, "Missing Fields", "Please fill Building Name, Owner, City, and Area.");
                return;
            }
            int distVal, walkVal;
            try {
                distVal = Integer.parseInt(txtDist.getText().trim());
                walkVal = Integer.parseInt(txtWalk.getText().trim());
                if (distVal < 0 || walkVal < 0) throw new NumberFormatException();
            } catch (NumberFormatException ex) {
                showAlert(Alert.AlertType.WARNING, "Invalid Number", "Distance and Walk Minutes must be valid non-negative integers.");
                return;
            }

            String ownerSsn = cmbOwner.getValue().split(" - ")[0].trim();

            try (Connection conn = DBConnection.getConnection()) {
                if (!isEdit) {
                    String sql = "INSERT INTO unistay.\"BUILDING\" " +
                            "(\"buildingId\", \"buildingName\", \"city\", \"area\", \"street\", \"landmark\", \"nearestCampus\", " +
                            "\"studentCategory\", \"totalFloors\", \"hasFamilyAccommodation\", \"securityPhone\", \"hasElevator\", " +
                            "\"nearestGate\", \"distanceToCampusMeters\", \"imageUrl\", \"hasParking\", \"walkMinutesToCampus\", \"ownerSsn\") " +
                            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                    try (PreparedStatement pst = conn.prepareStatement(sql)) {
                        pst.setString(1, genId);
                        pst.setString(2, txtName.getText().trim());
                        pst.setString(3, txtCity.getText().trim());
                        pst.setString(4, txtArea.getText().trim());
                        pst.setString(5, emptyToNull(txtStreet.getText()));
                        pst.setString(6, emptyToNull(txtLandmark.getText()));
                        pst.setString(7, cmbCampus.getValue());
                        pst.setString(8, cmbCategory.getValue());
                        pst.setInt(9, spFloors.getValue());
                        pst.setBoolean(10, chkFamily.isSelected());
                        pst.setString(11, emptyToNull(txtSecPhone.getText()));
                        pst.setBoolean(12, chkElevator.isSelected());
                        pst.setString(13, emptyToNull(txtGate.getText()));
                        pst.setInt(14, distVal);
                        pst.setString(15, emptyToNull(txtImageUrl.getText()));
                        pst.setBoolean(16, chkParking.isSelected());
                        pst.setInt(17, walkVal);
                        pst.setString(18, ownerSsn);
                        pst.executeUpdate();
                    }
                } else {
                    String sql = "UPDATE unistay.\"BUILDING\" SET " +
                            "\"buildingName\"=?, \"city\"=?, \"area\"=?, \"street\"=?, \"landmark\"=?, \"nearestCampus\"=?, " +
                            "\"studentCategory\"=?, \"totalFloors\"=?, \"hasFamilyAccommodation\"=?, \"securityPhone\"=?, \"hasElevator\"=?, " +
                            "\"nearestGate\"=?, \"distanceToCampusMeters\"=?, \"imageUrl\"=?, \"hasParking\"=?, \"walkMinutesToCampus\"=?, \"ownerSsn\"=? " +
                            "WHERE \"buildingId\"=?";
                    try (PreparedStatement pst = conn.prepareStatement(sql)) {
                        pst.setString(1, txtName.getText().trim());
                        pst.setString(2, txtCity.getText().trim());
                        pst.setString(3, txtArea.getText().trim());
                        pst.setString(4, emptyToNull(txtStreet.getText()));
                        pst.setString(5, emptyToNull(txtLandmark.getText()));
                        pst.setString(6, cmbCampus.getValue());
                        pst.setString(7, cmbCategory.getValue());
                        pst.setInt(8, spFloors.getValue());
                        pst.setBoolean(9, chkFamily.isSelected());
                        pst.setString(10, emptyToNull(txtSecPhone.getText()));
                        pst.setBoolean(11, chkElevator.isSelected());
                        pst.setString(12, emptyToNull(txtGate.getText()));
                        pst.setInt(13, distVal);
                        pst.setString(14, emptyToNull(txtImageUrl.getText()));
                        pst.setBoolean(15, chkParking.isSelected());
                        pst.setInt(16, walkVal);
                        pst.setString(17, ownerSsn);
                        pst.setString(18, existing.getBuildingId());
                        pst.executeUpdate();
                    }
                }
                refreshAllData();
            } catch (SQLException ex) {
                showAlert(Alert.AlertType.ERROR, "Database Error", ex.getMessage());
            }
        }
    }

    private void deleteBuilding() {
        BuildingRecord sel = bldTable.getSelectionModel().getSelectedItem();
        if (sel == null) { showAlert(Alert.AlertType.WARNING, "No Selection", "Select a building to delete."); return; }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Delete building " + sel.getBuildingName() + "?", ButtonType.OK, ButtonType.CANCEL);
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement pst = conn.prepareStatement("DELETE FROM unistay.\"BUILDING\" WHERE \"buildingId\" = ?")) {
                pst.setString(1, sel.getBuildingId());
                pst.executeUpdate();
                refreshAllData();
            } catch (SQLException ex) {
                showAlert(Alert.AlertType.ERROR, "Cannot Delete Building", "This building contains registered housing units.\n" + ex.getMessage());
            }
        }
    }

    // =========================================================================
    // التبويب الثاني: الوحدات السكنية (HOUSING_UNIT) + الصور
    // =========================================================================
    private VBox buildUnitsTab() {
        VBox box = new VBox(15);
        box.setPadding(new Insets(18, 5, 5, 5));

        HBox filterBar = new HBox(10);
        filterBar.setAlignment(Pos.CENTER_LEFT);

        unitSearchBy = new ComboBox<>(FXCollections.observableArrayList(
                "Unit Number", "Unit ID", "Building Name", "Unit Type", "Rental Basis"
        ));
        unitSearchBy.setValue("Unit Number");
        styleCombo(unitSearchBy, true);

        unitSearchField = new TextField();
        unitSearchField.setPromptText("Search units...");
        unitSearchField.setPrefWidth(200);
        styleTextField(unitSearchField);

        unitBuildingFilter = new ComboBox<>();
        unitBuildingFilter.getItems().add("All Buildings");
        unitBuildingFilter.setValue("All Buildings");
        styleCombo(unitBuildingFilter, false);

        unitAvailFilter = new ComboBox<>(FXCollections.observableArrayList("All Units", "Available Only", "Unavailable / Occupied"));
        unitAvailFilter.setValue("All Units");
        styleCombo(unitAvailFilter, false);

        Button btnReset = createBtn("Reset", "#ECEFF4", NAVY_BLUE);
        btnReset.setMinWidth(70);
        btnReset.setOnAction(e -> {
            unitSearchBy.setValue("Unit Number");
            unitSearchField.clear();
            unitBuildingFilter.setValue("All Buildings");
            unitAvailFilter.setValue("All Units");
        });

        filterBar.getChildren().addAll(unitSearchBy, unitSearchField, unitBuildingFilter, unitAvailFilter, btnReset);

        HBox actionBar = new HBox(8);
        actionBar.setAlignment(Pos.CENTER_RIGHT);

        unitCountLabel = new Label("Showing 0 Units");
        unitCountLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #7F8C8D; -fx-font-size: 12px;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button btnAdd = createBtn("+ Add Unit", NAVY_BLUE, "white");
        Button btnView = createBtn("View & Photo", "#6E9FBC", "white");
        Button btnEdit = createBtn("Edit", GOLDEN_YELLOW, NAVY_BLUE);
        Button btnDelete = createBtn("Delete", "#D97878", "white");
        Button btnDrillRooms = createBtn("Rooms ->", "#6FA898", "white");
        Button btnDrillFac = createBtn("Facilities ->", "#9A83A8", "white");

        btnAdd.setOnAction(e -> openUnitDialog(null));
        btnView.setOnAction(e -> viewUnitDetails());
        btnEdit.setOnAction(e -> {
            UnitRecord sel = unitTable.getSelectionModel().getSelectedItem();
            if (sel == null) { showAlert(Alert.AlertType.WARNING, "No Selection", "Select a unit to edit."); return; }
            openUnitDialog(sel);
        });
        btnDelete.setOnAction(e -> deleteUnit());
        btnDrillRooms.setOnAction(e -> {
            UnitRecord sel = unitTable.getSelectionModel().getSelectedItem();
            if (sel == null) { showAlert(Alert.AlertType.WARNING, "No Selection", "Select a unit to manage its rooms."); return; }
            roomUnitFilter.setValue(sel.getUnitId() + " - " + sel.getBuildingName() + " (" + sel.getUnitNumber() + ")");
            tabPane.getSelectionModel().select(tabRooms);
        });
        btnDrillFac.setOnAction(e -> {
            UnitRecord sel = unitTable.getSelectionModel().getSelectedItem();
            if (sel == null) { showAlert(Alert.AlertType.WARNING, "No Selection", "Select a unit to manage its facilities."); return; }
            facUnitFilter.setValue(sel.getUnitId() + " - " + sel.getBuildingName() + " (" + sel.getUnitNumber() + ")");
            tabPane.getSelectionModel().select(tabFacilities);
        });

        actionBar.getChildren().addAll(unitCountLabel, spacer, btnAdd, btnView, btnEdit, btnDelete, btnDrillRooms, btnDrillFac);

        unitTable = new TableView<>();
        unitTable.setPrefHeight(430);
        unitTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        unitTable.setRowFactory(tv -> {
            TableRow<UnitRecord> row = new TableRow<>();
            row.setOnMouseClicked(ev -> { if (ev.getClickCount() == 2 && !row.isEmpty()) viewUnitDetails(); });
            return row;
        });

        TableColumn<UnitRecord, String> cId = new TableColumn<>("Unit ID");
        cId.setCellValueFactory(c -> c.getValue().unitIdProperty());
        cId.setMaxWidth(90);

        TableColumn<UnitRecord, String> cBld = new TableColumn<>("Building");
        cBld.setCellValueFactory(c -> c.getValue().buildingNameProperty());

        TableColumn<UnitRecord, String> cNum = new TableColumn<>("Unit #");
        cNum.setCellValueFactory(c -> c.getValue().unitNumberProperty());
        cNum.setMaxWidth(70);

        TableColumn<UnitRecord, Number> cFloor = new TableColumn<>("Floor");
        cFloor.setCellValueFactory(c -> c.getValue().floorProperty());
        cFloor.setMaxWidth(55);

        TableColumn<UnitRecord, String> cType = new TableColumn<>("Type");
        cType.setCellValueFactory(c -> c.getValue().unitTypeProperty());

        TableColumn<UnitRecord, String> cBasis = new TableColumn<>("Basis");
        cBasis.setCellValueFactory(c -> c.getValue().rentalBasisProperty());
        cBasis.setMaxWidth(80);

        TableColumn<UnitRecord, String> cRent = new TableColumn<>("Rent");
        cRent.setCellValueFactory(c -> c.getValue().rentDisplayProperty());

        TableColumn<UnitRecord, Boolean> cPhoto = new TableColumn<>("Photo");
        cPhoto.setCellValueFactory(c -> c.getValue().hasPhotoProperty());
        cPhoto.setMaxWidth(100);
        cPhoto.setCellFactory(col -> createPhotoBadgeCell());

        TableColumn<UnitRecord, Boolean> cAvail = new TableColumn<>("Status");
        cAvail.setCellValueFactory(c -> c.getValue().isAvailableProperty());
        cAvail.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Boolean avail, boolean empty) {
                super.updateItem(avail, empty);
                if (empty || avail == null) {
                    setGraphic(null);
                } else {
                    Label badge = new Label(avail ? "AVAILABLE" : "OCCUPIED");
                    badge.setPadding(new Insets(4, 10, 4, 10));
                    badge.setStyle(avail
                        ? "-fx-background-color: #D4EFDF; -fx-text-fill: #1E8449; ..."
                        : "-fx-background-color: #FADBD8; -fx-text-fill: #C0392B; ..."
                        );
                    setGraphic(badge);
                    setAlignment(Pos.CENTER);
                }
            }
        });

        unitTable.getColumns().addAll(cId, cBld, cNum, cFloor, cType, cBasis, cRent, cPhoto, cAvail);

        unitFiltered = new FilteredList<>(unitMaster, p -> true);
        unitTable.setItems(unitFiltered);

        unitSearchBy.valueProperty().addListener((o, ov, nv) -> filterUnits());
        unitSearchField.textProperty().addListener((o, ov, nv) -> filterUnits());
        unitBuildingFilter.valueProperty().addListener((o, ov, nv) -> filterUnits());
        unitAvailFilter.valueProperty().addListener((o, ov, nv) -> filterUnits());

        box.getChildren().addAll(filterBar, actionBar, unitTable);
        return box;
    }

    private void loadUnits() {
        unitMaster.clear();
        String sql = "SELECT hu.*, b.\"buildingName\", b.\"totalFloors\", ma.\"agreementNumber\" " +
                     "FROM unistay.\"HOUSING_UNIT\" hu " +
                     "JOIN unistay.\"BUILDING\" b ON hu.\"buildingId\" = b.\"buildingId\" " +
                     "JOIN unistay.\"MANAGEMENT_AGREEMENT\" ma ON hu.\"agreementId\" = ma.\"agreementId\" " +
                     "ORDER BY hu.\"unitId\"";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                unitMaster.add(new UnitRecord(
                        rs.getString("unitId"),
                        rs.getString("unitNumber"),
                        rs.getInt("floor"),
                        rs.getString("unitType"),
                        rs.getBigDecimal("areaSqm"),
                        rs.getInt("roomCount"),
                        rs.getInt("bathroomCount"),
                        rs.getInt("approvedTotalCapacity"),
                        rs.getString("rentalBasis"),
                        rs.getBigDecimal("rentAmount"),
                        rs.getString("currency"),
                        rs.getString("paymentPeriod"),
                        rs.getString("waterMeterNo"),
                        rs.getString("electricityMeterNo"),
                        rs.getInt("waterTankCount"),
                        rs.getBoolean("hasInternet"),
                        rs.getString("internetSubscriptionNo"),
                        rs.getString("internetSpeed"),
                        rs.getBoolean("hasGeneralBalcony"),
                        rs.getBoolean("isAvailable"),
                        rs.getString("approvalStatus"),
                        rs.getString("imageUrl"),
                        rs.getString("readinessStatus"),
                        rs.getBoolean("allowsSmoking"),
                        rs.getBoolean("allowsPets"),
                        rs.getString("buildingId"),
                        rs.getString("buildingName"),
                        rs.getString("agreementId"),
                        rs.getString("agreementNumber")
                ));
            }
            refreshUnitFilterCombos();
            filterUnits();
        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, "Database Error", "Error loading housing units: " + e.getMessage());
        }
    }

    private void refreshUnitFilterCombos() {
        ComboBox<?>[] combos = {roomUnitFilter, facUnitFilter};
        for (ComboBox<?> rawCombo : combos) {
            if (rawCombo == null) continue;
            @SuppressWarnings("unchecked")
            ComboBox<String> combo = (ComboBox<String>) rawCombo;
            String prev = combo.getValue();
            combo.getItems().clear();
            combo.getItems().add("All Units");
            for (UnitRecord u : unitMaster) {
                combo.getItems().add(u.getUnitId() + " - " + u.getBuildingName() + " (" + u.getUnitNumber() + ")");
            }
            if (prev != null && combo.getItems().contains(prev)) combo.setValue(prev);
            else combo.setValue("All Units");
        }
    }

    private void filterUnits() {
        String by = unitSearchBy.getValue();
        String kw = unitSearchField.getText() == null ? "" : unitSearchField.getText().trim().toLowerCase();
        String bldFilter = unitBuildingFilter.getValue();
        String availFilter = unitAvailFilter.getValue();

        unitFiltered.setPredicate(u -> {
            boolean mBld = bldFilter == null || bldFilter.equals("All Buildings")
                    || bldFilter.startsWith(u.getBuildingId() + " -");
            boolean mAvail = true;
            if ("Available Only".equals(availFilter)) mAvail = u.isAvailable();
            else if ("Unavailable / Occupied".equals(availFilter)) mAvail = !u.isAvailable();

            boolean mKw = true;
            if (!kw.isEmpty() && by != null) {
                switch (by) {
                    case "Unit Number" -> mKw = u.getUnitNumber().toLowerCase().contains(kw);
                    case "Unit ID" -> mKw = u.getUnitId().toLowerCase().contains(kw);
                    case "Building Name" -> mKw = u.getBuildingName().toLowerCase().contains(kw);
                    case "Unit Type" -> mKw = u.getUnitType().toLowerCase().contains(kw);
                    case "Rental Basis" -> mKw = u.getRentalBasis().toLowerCase().contains(kw);
                }
            }
            return mBld && mAvail && mKw;
        });
        unitCountLabel.setText("Showing " + unitFiltered.size() + " of " + unitMaster.size() + " Housing Units");
    }

    private void viewUnitDetails() {
        UnitRecord sel = unitTable.getSelectionModel().getSelectedItem();
        if (sel == null) { showAlert(Alert.AlertType.WARNING, "No Selection", "Select a housing unit first."); return; }

        Dialog<Void> d = new Dialog<>();
        d.setTitle("Housing Unit Details & Photo - " + sel.getUnitId());
        d.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        HBox wrapper = new HBox(22);
        wrapper.setPadding(new Insets(20));
        wrapper.setStyle("-fx-font-family: 'Montserrat'; -fx-background-color: white;");

        VBox detailsCol = new VBox(12);
        Label title = new Label(sel.getBuildingName() + " - Unit " + sel.getUnitNumber() + " (" + sel.getUnitId() + ")");
        title.setStyle("-fx-font-size: 17px; -fx-font-weight: bold; -fx-text-fill: " + NAVY_BLUE + ";");

        GridPane g = new GridPane();
        g.setHgap(15);
        g.setVgap(8);
        addRow(g, 0, "Type & Floor:", sel.getUnitType() + " (Floor " + sel.getFloor() + ")");
        addRow(g, 1, "Area & Layout:", sel.getAreaSqm() + " sqm | " + sel.getRoomCount() + " Rooms, " + sel.getBathroomCount() + " Baths");
        addRow(g, 2, "Capacity & Basis:", sel.getApprovedCapacity() + " Students | Basis: " + sel.getRentalBasis());
        addRow(g, 3, "Rent:", sel.getRentDisplay());
        addRow(g, 4, "Management Contract:", sel.getAgreementNumber() + " (" + sel.getAgreementId() + ")");
        addRow(g, 5, "Meters & Tanks:", "Water: " + safe(sel.getWaterMeterNo()) + " | Elec: " + safe(sel.getElectricityMeterNo()) + " | Tanks: " + sel.getWaterTankCount());
        addRow(g, 6, "Internet:", sel.isHasInternet() ? ("Yes (" + safe(sel.getInternetSpeed()) + " - Sub: " + safe(sel.getInternetSubNo()) + ")") : "No");
        addRow(g, 7, "Status:", (sel.isAvailable() ? "Available" : "Occupied") + " | Readiness: " + sel.getReadinessStatus() + " | Approval: " + sel.getApprovalStatus());
        addRow(g, 8, "Policies:", "Balcony: " + yesNo(sel.isHasGeneralBalcony()) + " | Smoking: " + yesNo(sel.isAllowsSmoking()) + " | Pets: " + yesNo(sel.isAllowsPets()));

        detailsCol.getChildren().addAll(title, g);

        Node photoCard = buildPhotoViewerCard(sel.getImageUrl(), "Unit " + sel.getUnitNumber() + " Photo");
        wrapper.getChildren().addAll(detailsCol, photoCard);

        d.getDialogPane().setContent(wrapper);
        d.showAndWait();
    }

    private void openUnitDialog(UnitRecord existing) {
        boolean isEdit = (existing != null);
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(isEdit ? "Edit Housing Unit - " + existing.getUnitId() : "Add New Housing Unit");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        VBox box = new VBox(12);
        box.setPadding(new Insets(20));
        box.setStyle("-fx-font-family: 'Montserrat'; -fx-background-color: white;");

        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(10);

        String genId = isEdit ? existing.getUnitId() : generateNextId("unistay.\"HOUSING_UNIT\"", "unitId", "UNT-", 3, 500);
        TextField txtId = new TextField(genId);
        txtId.setEditable(false);
        txtId.setStyle("-fx-background-color: #EEF2F8; -fx-font-weight: bold;");

        ComboBox<String> cmbBld = new ComboBox<>();
        for (BuildingRecord b : bldMaster) {
            cmbBld.getItems().add(b.getBuildingId() + " - " + b.getBuildingName());
        }
        if (isEdit) {
            cmbBld.setValue(existing.getBuildingId() + " - " + existing.getBuildingName());
        } else if (!cmbBld.getItems().isEmpty()) {
            cmbBld.getSelectionModel().selectFirst();
        }

        ComboBox<String> cmbAgreement = new ComboBox<>();
        loadAgreementsIntoCombo(cmbAgreement);
        if (isEdit) {
            for (String item : cmbAgreement.getItems()) {
                if (item.startsWith(existing.getAgreementId())) { cmbAgreement.setValue(item); break; }
            }
        }

        TextField txtUnitNum = new TextField(isEdit ? existing.getUnitNumber() : "");
        Spinner<Integer> spFloor = new Spinner<>(0, 30, isEdit ? existing.getFloor() : 1);
        spFloor.setEditable(true);

        ComboBox<String> cmbType = new ComboBox<>(FXCollections.observableArrayList("Apartment", "Studio", "Duplex"));
        cmbType.setValue(isEdit ? existing.getUnitType() : "Apartment");

        TextField txtArea = new TextField(isEdit ? existing.getAreaSqm().toPlainString() : "100.00");
        Spinner<Integer> spRooms = new Spinner<>(1, 10, isEdit ? existing.getRoomCount() : 2);
        Spinner<Integer> spBaths = new Spinner<>(0, 6, isEdit ? existing.getBathroomCount() : 1);
        Spinner<Integer> spCap = new Spinner<>(1, 15, isEdit ? existing.getApprovedCapacity() : 4);

        ComboBox<String> cmbBasis = new ComboBox<>(FXCollections.observableArrayList("PLACE", "ROOM", "UNIT", "FLEXIBLE"));
        cmbBasis.setValue(isEdit ? existing.getRentalBasis() : "PLACE");

        TextField txtRent = new TextField(isEdit && existing.getRentAmount() != null ? existing.getRentAmount().toPlainString() : "600.00");
        ComboBox<String> cmbCurrency = new ComboBox<>(FXCollections.observableArrayList("ILS", "JOD", "USD"));
        cmbCurrency.setValue(isEdit ? existing.getCurrency() : "ILS");

        ComboBox<String> cmbPeriod = new ComboBox<>(FXCollections.observableArrayList("Monthly", "Semester", "Annual"));
        cmbPeriod.setValue(isEdit ? existing.getPaymentPeriod() : "Monthly");

        TextField txtWater = new TextField(isEdit ? raw(existing.getWaterMeterNo()) : "");
        TextField txtElec = new TextField(isEdit ? raw(existing.getElectricityMeterNo()) : "");
        Spinner<Integer> spTanks = new Spinner<>(0, 10, isEdit ? existing.getWaterTankCount() : 1);

        CheckBox chkInternet = new CheckBox("Has Internet");
        chkInternet.setSelected(isEdit && existing.isHasInternet());
        TextField txtNetSub = new TextField(isEdit ? raw(existing.getInternetSubNo()) : "");
        TextField txtNetSpeed = new TextField(isEdit ? raw(existing.getInternetSpeed()) : "");
        txtNetSub.setDisable(!chkInternet.isSelected());
        txtNetSpeed.setDisable(!chkInternet.isSelected());
        chkInternet.selectedProperty().addListener((o, ov, nv) -> {
            txtNetSub.setDisable(!nv);
            txtNetSpeed.setDisable(!nv);
        });

        ComboBox<String> cmbApproval = new ComboBox<>(FXCollections.observableArrayList("APPROVED", "PENDING_REPAIR", "PENDING"));
        cmbApproval.setValue(isEdit ? existing.getApprovalStatus() : "APPROVED");

        ComboBox<String> cmbReadiness = new ComboBox<>(FXCollections.observableArrayList("READY", "RENTED", "MAINTENANCE"));
        cmbReadiness.setValue(isEdit ? existing.getReadinessStatus() : "READY");

        CheckBox chkAvail = new CheckBox("Is Available");
        chkAvail.setSelected(!isEdit || existing.isAvailable());
        CheckBox chkBalcony = new CheckBox("General Balcony");
        chkBalcony.setSelected(isEdit && existing.isHasGeneralBalcony());
        CheckBox chkSmoking = new CheckBox("Allows Smoking");
        chkSmoking.setSelected(isEdit && existing.isAllowsSmoking());
        CheckBox chkPets = new CheckBox("Allows Pets");
        chkPets.setSelected(isEdit && existing.isAllowsPets());

        // حقل رفع ومعاينة صورة الشقة
        TextField txtImageUrl = new TextField(isEdit ? raw(existing.getImageUrl()) : "");
        VBox photoUploaderBox = createPhotoUploaderBox(txtImageUrl, "units", genId);

        grid.addRow(0, new Label("Unit ID (Auto):"), txtId, new Label("Building *:"), cmbBld);
        grid.addRow(1, new Label("Unit Number *:"), txtUnitNum, new Label("Floor *:"), spFloor);
        grid.addRow(2, new Label("Unit Type *:"), cmbType, new Label("Area (sqm) *:"), txtArea);
        grid.addRow(3, new Label("Rooms Count *:"), spRooms, new Label("Bathrooms *:"), spBaths);
        grid.addRow(4, new Label("Approved Cap. *:"), spCap, new Label("Rental Basis *:"), cmbBasis);
        grid.addRow(5, new Label("Rent Amount *:"), txtRent, new Label("Currency *:"), cmbCurrency);
        grid.addRow(6, new Label("Payment Period *:"), cmbPeriod, new Label("Mgt Agreement *:"), cmbAgreement);
        grid.addRow(7, new Label("Water Meter:"), txtWater, new Label("Elec. Meter:"), txtElec);
        grid.addRow(8, new Label("Water Tanks:"), spTanks, new Label("Approval Status:"), cmbApproval);
        grid.addRow(9, new Label("Readiness Status:"), cmbReadiness, chkInternet, txtNetSpeed);
        grid.addRow(10, new Label("Internet Sub #:"), txtNetSub, chkAvail, chkBalcony);

        HBox policyRow = new HBox(18, chkSmoking, chkPets);
        box.getChildren().addAll(grid, policyRow, new Separator(), photoUploaderBox);

        ScrollPane sp = new ScrollPane(box);
        sp.setFitToWidth(true);
        sp.setPrefViewportHeight(540);
        dialog.getDialogPane().setContent(sp);

        Optional<ButtonType> res = dialog.showAndWait();
        if (res.isPresent() && res.get() == ButtonType.OK) {
            if (cmbBld.getValue() == null || cmbAgreement.getValue() == null || txtUnitNum.getText().trim().isEmpty()) {
                showAlert(Alert.AlertType.WARNING, "Missing Fields", "Please select Building, Management Agreement, and enter Unit Number.");
                return;
            }
            BigDecimal areaVal, rentVal;
            try {
                areaVal = new BigDecimal(txtArea.getText().trim());
                rentVal = new BigDecimal(txtRent.getText().trim());
                if (areaVal.compareTo(BigDecimal.ZERO) <= 0 || rentVal.compareTo(BigDecimal.ZERO) <= 0) {
                    throw new NumberFormatException();
                }
            } catch (NumberFormatException ex) {
                showAlert(Alert.AlertType.WARNING, "Invalid Numbers", "Area and Rent Amount must be positive numbers.");
                return;
            }

            String bldId = cmbBld.getValue().split(" - ")[0].trim();
            String agrId = cmbAgreement.getValue().split(" - ")[0].trim();
            int floorVal = spFloor.getValue();

            for (BuildingRecord b : bldMaster) {
                if (b.getBuildingId().equals(bldId) && floorVal > b.getTotalFloors()) {
                    showAlert(Alert.AlertType.WARNING, "Logical Validation Error",
                            "Floor " + floorVal + " exceeds total floors (" + b.getTotalFloors() + ") of " + b.getBuildingName() + ".");
                    return;
                }
            }

            try (Connection conn = DBConnection.getConnection()) {
                String dupSql = isEdit
                        ? "SELECT 1 FROM unistay.\"HOUSING_UNIT\" WHERE \"buildingId\"=? AND \"unitNumber\"=? AND \"unitId\"<>?"
                        : "SELECT 1 FROM unistay.\"HOUSING_UNIT\" WHERE \"buildingId\"=? AND \"unitNumber\"=?";
                try (PreparedStatement chk = conn.prepareStatement(dupSql)) {
                    chk.setString(1, bldId);
                    chk.setString(2, txtUnitNum.getText().trim());
                    if (isEdit) chk.setString(3, existing.getUnitId());
                    if (chk.executeQuery().next()) {
                        showAlert(Alert.AlertType.WARNING, "Duplicate Unit", "Unit " + txtUnitNum.getText().trim() + " already exists in this building.");
                        return;
                    }
                }

                if (!isEdit) {
                    String sql = "INSERT INTO unistay.\"HOUSING_UNIT\" " +
                            "(\"unitId\", \"unitNumber\", \"floor\", \"unitType\", \"areaSqm\", \"roomCount\", \"bathroomCount\", " +
                            "\"approvedTotalCapacity\", \"rentalBasis\", \"rentAmount\", \"currency\", \"paymentPeriod\", " +
                            "\"waterMeterNo\", \"electricityMeterNo\", \"waterTankCount\", \"hasInternet\", \"internetSubscriptionNo\", " +
                            "\"internetSpeed\", \"hasGeneralBalcony\", \"isAvailable\", \"approvalStatus\", \"imageUrl\", \"readinessStatus\", " +
                            "\"allowsSmoking\", \"allowsPets\", \"buildingId\", \"agreementId\") " +
                            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                    try (PreparedStatement pst = conn.prepareStatement(sql)) {
                        pst.setString(1, genId);
                        pst.setString(2, txtUnitNum.getText().trim());
                        pst.setInt(3, floorVal);
                        pst.setString(4, cmbType.getValue());
                        pst.setBigDecimal(5, areaVal);
                        pst.setInt(6, spRooms.getValue());
                        pst.setInt(7, spBaths.getValue());
                        pst.setInt(8, spCap.getValue());
                        pst.setString(9, cmbBasis.getValue());
                        pst.setBigDecimal(10, rentVal);
                        pst.setString(11, cmbCurrency.getValue());
                        pst.setString(12, cmbPeriod.getValue());
                        pst.setString(13, emptyToNull(txtWater.getText()));
                        pst.setString(14, emptyToNull(txtElec.getText()));
                        pst.setInt(15, spTanks.getValue());
                        pst.setBoolean(16, chkInternet.isSelected());
                        pst.setString(17, chkInternet.isSelected() ? emptyToNull(txtNetSub.getText()) : null);
                        pst.setString(18, chkInternet.isSelected() ? emptyToNull(txtNetSpeed.getText()) : null);
                        pst.setBoolean(19, chkBalcony.isSelected());
                        pst.setBoolean(20, chkAvail.isSelected());
                        pst.setString(21, cmbApproval.getValue());
                        pst.setString(22, emptyToNull(txtImageUrl.getText()));
                        pst.setString(23, cmbReadiness.getValue());
                        pst.setBoolean(24, chkSmoking.isSelected());
                        pst.setBoolean(25, chkPets.isSelected());
                        pst.setString(26, bldId);
                        pst.setString(27, agrId);
                        pst.executeUpdate();
                    }
                } else {
                    String sql = "UPDATE unistay.\"HOUSING_UNIT\" SET " +
                            "\"unitNumber\"=?, \"floor\"=?, \"unitType\"=?, \"areaSqm\"=?, \"roomCount\"=?, \"bathroomCount\"=?, " +
                            "\"approvedTotalCapacity\"=?, \"rentalBasis\"=?, \"rentAmount\"=?, \"currency\"=?, \"paymentPeriod\"=?, " +
                            "\"waterMeterNo\"=?, \"electricityMeterNo\"=?, \"waterTankCount\"=?, \"hasInternet\"=?, \"internetSubscriptionNo\"=?, " +
                            "\"internetSpeed\"=?, \"hasGeneralBalcony\"=?, \"isAvailable\"=?, \"approvalStatus\"=?, \"imageUrl\"=?, \"readinessStatus\"=?, " +
                            "\"allowsSmoking\"=?, \"allowsPets\"=?, \"buildingId\"=?, \"agreementId\"=? " +
                            "WHERE \"unitId\"=?";
                    try (PreparedStatement pst = conn.prepareStatement(sql)) {
                        pst.setString(1, txtUnitNum.getText().trim());
                        pst.setInt(2, floorVal);
                        pst.setString(3, cmbType.getValue());
                        pst.setBigDecimal(4, areaVal);
                        pst.setInt(5, spRooms.getValue());
                        pst.setInt(6, spBaths.getValue());
                        pst.setInt(7, spCap.getValue());
                        pst.setString(8, cmbBasis.getValue());
                        pst.setBigDecimal(9, rentVal);
                        pst.setString(10, cmbCurrency.getValue());
                        pst.setString(11, cmbPeriod.getValue());
                        pst.setString(12, emptyToNull(txtWater.getText()));
                        pst.setString(13, emptyToNull(txtElec.getText()));
                        pst.setInt(14, spTanks.getValue());
                        pst.setBoolean(15, chkInternet.isSelected());
                        pst.setString(16, chkInternet.isSelected() ? emptyToNull(txtNetSub.getText()) : null);
                        pst.setString(17, chkInternet.isSelected() ? emptyToNull(txtNetSpeed.getText()) : null);
                        pst.setBoolean(18, chkBalcony.isSelected());
                        pst.setBoolean(19, chkAvail.isSelected());
                        pst.setString(20, cmbApproval.getValue());
                        pst.setString(21, emptyToNull(txtImageUrl.getText()));
                        pst.setString(22, cmbReadiness.getValue());
                        pst.setBoolean(23, chkSmoking.isSelected());
                        pst.setBoolean(24, chkPets.isSelected());
                        pst.setString(25, bldId);
                        pst.setString(26, agrId);
                        pst.setString(27, existing.getUnitId());
                        pst.executeUpdate();
                    }
                }
                refreshAllData();
            } catch (SQLException ex) {
                showAlert(Alert.AlertType.ERROR, "Database Error", ex.getMessage());
            }
        }
    }

    private void deleteUnit() {
        UnitRecord sel = unitTable.getSelectionModel().getSelectedItem();
        if (sel == null) { showAlert(Alert.AlertType.WARNING, "No Selection", "Select a housing unit to delete."); return; }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete Unit " + sel.getUnitNumber() + " in " + sel.getBuildingName() + "?", ButtonType.OK, ButtonType.CANCEL);
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement pst = conn.prepareStatement("DELETE FROM unistay.\"HOUSING_UNIT\" WHERE \"unitId\" = ?")) {
                pst.setString(1, sel.getUnitId());
                pst.executeUpdate();
                refreshAllData();
            } catch (SQLException ex) {
                showAlert(Alert.AlertType.ERROR, "Cannot Delete Unit", "This unit is linked to active leases or facilities.\n" + ex.getMessage());
            }
        }
    }

    // =========================================================================
    // التبويب الثالث: الغرف (ROOM) + الصور
    // =========================================================================
    private VBox buildRoomsTab() {
        VBox box = new VBox(15);
        box.setPadding(new Insets(18, 5, 5, 5));

        HBox filterBar = new HBox(10);
        filterBar.setAlignment(Pos.CENTER_LEFT);

        roomSearchBy = new ComboBox<>(FXCollections.observableArrayList("Room Number", "Room ID", "Unit Number", "Building Name"));
        roomSearchBy.setValue("Room Number");
        styleCombo(roomSearchBy, true);

        roomSearchField = new TextField();
        roomSearchField.setPromptText("Search rooms...");
        roomSearchField.setPrefWidth(200);
        styleTextField(roomSearchField);

        roomUnitFilter = new ComboBox<>();
        roomUnitFilter.getItems().add("All Units");
        roomUnitFilter.setValue("All Units");
        styleCombo(roomUnitFilter, false);

        roomAvailFilter = new ComboBox<>(FXCollections.observableArrayList("All Rooms", "Available Only", "Full / Rented"));
        roomAvailFilter.setValue("All Rooms");
        styleCombo(roomAvailFilter, false);

        Button btnReset = createBtn("Reset", "#ECEFF4", NAVY_BLUE);
        btnReset.setMinWidth(70);
        btnReset.setOnAction(e -> {
            roomSearchBy.setValue("Room Number");
            roomSearchField.clear();
            roomUnitFilter.setValue("All Units");
            roomAvailFilter.setValue("All Rooms");
        });

        filterBar.getChildren().addAll(roomSearchBy, roomSearchField, roomUnitFilter, roomAvailFilter, btnReset);

        HBox actionBar = new HBox(8);
        actionBar.setAlignment(Pos.CENTER_RIGHT);

        roomCountLabel = new Label("Showing 0 Rooms");
        roomCountLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #7F8C8D; -fx-font-size: 12px;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button btnAdd = createBtn("+ Add Room", NAVY_BLUE, "white");
        Button btnView = createBtn("View & Photo", "#6E9FBC", "white");
        Button btnEdit = createBtn("Edit", GOLDEN_YELLOW, NAVY_BLUE);
        Button btnDelete = createBtn("Delete", "#D97878", "white");

        btnAdd.setOnAction(e -> openRoomDialog(null));
        btnView.setOnAction(e -> viewRoomDetails());
        btnEdit.setOnAction(e -> {
            RoomRecord sel = roomTable.getSelectionModel().getSelectedItem();
            if (sel == null) { showAlert(Alert.AlertType.WARNING, "No Selection", "Select a room to edit."); return; }
            openRoomDialog(sel);
        });
        btnDelete.setOnAction(e -> deleteRoom());

        actionBar.getChildren().addAll(roomCountLabel, spacer, btnAdd, btnView, btnEdit, btnDelete);

        roomTable = new TableView<>();
        roomTable.setPrefHeight(430);
        roomTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        roomTable.setRowFactory(tv -> {
            TableRow<RoomRecord> row = new TableRow<>();
            row.setOnMouseClicked(ev -> { if (ev.getClickCount() == 2 && !row.isEmpty()) viewRoomDetails(); });
            return row;
        });

        TableColumn<RoomRecord, String> cId = new TableColumn<>("Room ID");
        cId.setCellValueFactory(c -> c.getValue().roomIdProperty());
        cId.setMaxWidth(90);

        TableColumn<RoomRecord, String> cBld = new TableColumn<>("Building");
        cBld.setCellValueFactory(c -> c.getValue().buildingNameProperty());

        TableColumn<RoomRecord, String> cUnit = new TableColumn<>("Unit");
        cUnit.setCellValueFactory(c -> c.getValue().unitNumberProperty());
        cUnit.setMaxWidth(70);

        TableColumn<RoomRecord, String> cNum = new TableColumn<>("Room #");
        cNum.setCellValueFactory(c -> c.getValue().roomNumberProperty());

        TableColumn<RoomRecord, String> cOcc = new TableColumn<>("Occupancy");
        cOcc.setCellValueFactory(c -> c.getValue().occupancyDisplayProperty());
        cOcc.setMaxWidth(90);

        TableColumn<RoomRecord, String> cArea = new TableColumn<>("Area (sqm)");
        cArea.setCellValueFactory(c -> c.getValue().areaDisplayProperty());

        TableColumn<RoomRecord, String> cRent = new TableColumn<>("Place Rent");
        cRent.setCellValueFactory(c -> c.getValue().placeRentDisplayProperty());

        TableColumn<RoomRecord, Boolean> cPhoto = new TableColumn<>("Photo");
        cPhoto.setCellValueFactory(c -> c.getValue().hasPhotoProperty());
        cPhoto.setMaxWidth(100);
        cPhoto.setCellFactory(col -> createPhotoBadgeCell());

        TableColumn<RoomRecord, Boolean> cAvail = new TableColumn<>("Status");
        cAvail.setCellValueFactory(c -> c.getValue().isAvailableProperty());
        cAvail.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Boolean avail, boolean empty) {
                super.updateItem(avail, empty);
                if (empty || avail == null) {
                    setGraphic(null);
                } else {
                    Label badge = new Label(avail ? "AVAILABLE" : "FULL / RENTED");
                    badge.setPadding(new Insets(4, 10, 4, 10));
                    badge.setStyle(avail
                            ? "-fx-background-color: #D4EFDF; -fx-text-fill: #1E8449; -fx-font-weight: bold; -fx-font-size: 11px; -fx-background-radius: 12;"
                            : "-fx-background-color: #FADBD8; -fx-text-fill: #C0392B; -fx-font-weight: bold; -fx-font-size: 11px; -fx-background-radius: 12;");
                    setGraphic(badge);
                    setAlignment(Pos.CENTER);
                }
            }
        });

        roomTable.getColumns().addAll(cId, cBld, cUnit, cNum, cOcc, cArea, cRent, cPhoto, cAvail);

        roomFiltered = new FilteredList<>(roomMaster, p -> true);
        roomTable.setItems(roomFiltered);

        roomSearchBy.valueProperty().addListener((o, ov, nv) -> filterRooms());
        roomSearchField.textProperty().addListener((o, ov, nv) -> filterRooms());
        roomUnitFilter.valueProperty().addListener((o, ov, nv) -> filterRooms());
        roomAvailFilter.valueProperty().addListener((o, ov, nv) -> filterRooms());

        box.getChildren().addAll(filterBar, actionBar, roomTable);
        return box;
    }

    private void loadRooms() {
        roomMaster.clear();
        String sql = "SELECT r.*, hu.\"unitNumber\", b.\"buildingName\" " +
                     "FROM unistay.\"ROOM\" r " +
                     "JOIN unistay.\"HOUSING_UNIT\" hu ON r.\"unitId\" = hu.\"unitId\" " +
                     "JOIN unistay.\"BUILDING\" b ON hu.\"buildingId\" = b.\"buildingId\" " +
                     "ORDER BY r.\"roomId\"";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                roomMaster.add(new RoomRecord(
                        rs.getString("roomId"),
                        rs.getString("roomNumber"),
                        rs.getInt("approvedCapacity"),
                        rs.getInt("currentOccupants"),
                        rs.getBigDecimal("areaSqm"),
                        rs.getBoolean("hasPrivateBathroom"),
                        rs.getBoolean("hasPrivateBalcony"),
                        rs.getString("viewType"),
                        rs.getString("imageUrl"),
                        rs.getBoolean("isAvailable"),
                        rs.getString("readinessStatus"),
                        rs.getBigDecimal("placeRent"),
                        rs.getString("unitId"),
                        rs.getString("unitNumber"),
                        rs.getString("buildingName")
                ));
            }
            filterRooms();
        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, "Database Error", "Error loading rooms: " + e.getMessage());
        }
    }

    private void filterRooms() {
        String by = roomSearchBy.getValue();
        String kw = roomSearchField.getText() == null ? "" : roomSearchField.getText().trim().toLowerCase();
        String unitF = roomUnitFilter.getValue();
        String availF = roomAvailFilter.getValue();

        roomFiltered.setPredicate(r -> {
            boolean mUnit = unitF == null || unitF.equals("All Units") || unitF.startsWith(r.getUnitId() + " -");
            boolean mAvail = true;
            if ("Available Only".equals(availF)) mAvail = r.isAvailable();
            else if ("Full / Rented".equals(availF)) mAvail = !r.isAvailable();

            boolean mKw = true;
            if (!kw.isEmpty() && by != null) {
                switch (by) {
                    case "Room Number" -> mKw = r.getRoomNumber().toLowerCase().contains(kw);
                    case "Room ID" -> mKw = r.getRoomId().toLowerCase().contains(kw);
                    case "Unit Number" -> mKw = r.getUnitNumber().toLowerCase().contains(kw);
                    case "Building Name" -> mKw = r.getBuildingName().toLowerCase().contains(kw);
                }
            }
            return mUnit && mAvail && mKw;
        });
        roomCountLabel.setText("Showing " + roomFiltered.size() + " of " + roomMaster.size() + " Rooms");
    }

    private void viewRoomDetails() {
        RoomRecord sel = roomTable.getSelectionModel().getSelectedItem();
        if (sel == null) { showAlert(Alert.AlertType.WARNING, "No Selection", "Select a room first."); return; }

        Dialog<Void> d = new Dialog<>();
        d.setTitle("Room Details & Photo - " + sel.getRoomId());
        d.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        HBox wrapper = new HBox(22);
        wrapper.setPadding(new Insets(20));
        wrapper.setStyle("-fx-font-family: 'Montserrat'; -fx-background-color: white;");

        VBox detailsCol = new VBox(12);
        Label title = new Label(sel.getBuildingName() + " / Unit " + sel.getUnitNumber() + " / Room " + sel.getRoomNumber());
        title.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: " + NAVY_BLUE + ";");

        GridPane g = new GridPane();
        g.setHgap(15);
        g.setVgap(8);
        addRow(g, 0, "Room ID:", sel.getRoomId());
        addRow(g, 1, "Occupancy:", sel.getCurrentOccupants() + " / " + sel.getApprovedCapacity() + " Students");
        addRow(g, 2, "Area:", sel.getAreaSqm().toPlainString() + " sqm");
        addRow(g, 3, "Place Rent:", sel.getPlaceRent() != null ? sel.getPlaceRent().toPlainString() + " / place" : "Whole Unit Basis");
        addRow(g, 4, "View Type:", sel.getViewType());
        addRow(g, 5, "Features:", "Private Bath: " + yesNo(sel.isHasPrivateBathroom()) + " | Private Balcony: " + yesNo(sel.isHasPrivateBalcony()));
        addRow(g, 6, "Status:", (sel.isAvailable() ? "Available" : "Full / Rented") + " (" + sel.getReadinessStatus() + ")");

        detailsCol.getChildren().addAll(title, g);

        Node photoCard = buildPhotoViewerCard(sel.getImageUrl(), "Room " + sel.getRoomNumber() + " Photo");
        wrapper.getChildren().addAll(detailsCol, photoCard);

        d.getDialogPane().setContent(wrapper);
        d.showAndWait();
    }

    private void openRoomDialog(RoomRecord existing) {
        boolean isEdit = (existing != null);
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(isEdit ? "Edit Room - " + existing.getRoomId() : "Add New Room");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        VBox box = new VBox(12);
        box.setPadding(new Insets(20));
        box.setStyle("-fx-font-family: 'Montserrat'; -fx-background-color: white;");

        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(10);

        String genId = isEdit ? existing.getRoomId() : generateNextId("unistay.\"ROOM\"", "roomId", "RM-", 3, 600);
        TextField txtId = new TextField(genId);
        txtId.setEditable(false);
        txtId.setStyle("-fx-background-color: #EEF2F8; -fx-font-weight: bold;");

        ComboBox<String> cmbUnit = new ComboBox<>();
        for (UnitRecord u : unitMaster) {
            cmbUnit.getItems().add(u.getUnitId() + " - " + u.getBuildingName() + " (" + u.getUnitNumber() + ")");
        }
        if (isEdit) {
            cmbUnit.setValue(existing.getUnitId() + " - " + existing.getBuildingName() + " (" + existing.getUnitNumber() + ")");
        } else if (!cmbUnit.getItems().isEmpty()) {
            cmbUnit.getSelectionModel().selectFirst();
        }

        TextField txtNum = new TextField(isEdit ? existing.getRoomNumber() : "");
        ComboBox<Integer> cmbCap = new ComboBox<>(FXCollections.observableArrayList(1, 2));
        cmbCap.setValue(isEdit ? existing.getApprovedCapacity() : 2);

        Spinner<Integer> spOcc = new Spinner<>(0, 2, isEdit ? existing.getCurrentOccupants() : 0);
        TextField txtArea = new TextField(isEdit ? existing.getAreaSqm().toPlainString() : "20.00");
        TextField txtPlaceRent = new TextField(isEdit && existing.getPlaceRent() != null ? existing.getPlaceRent().toPlainString() : "300.00");
        txtPlaceRent.setPromptText("Optional for whole-unit");

        TextField txtView = new TextField(isEdit ? raw(existing.getViewType()) : "Street View");
        ComboBox<String> cmbReady = new ComboBox<>(FXCollections.observableArrayList("READY", "RENTED", "MAINTENANCE"));
        cmbReady.setValue(isEdit ? existing.getReadinessStatus() : "READY");

        CheckBox chkBath = new CheckBox("Private Bathroom");
        chkBath.setSelected(isEdit && existing.isHasPrivateBathroom());
        CheckBox chkBalcony = new CheckBox("Private Balcony");
        chkBalcony.setSelected(isEdit && existing.isHasPrivateBalcony());
        CheckBox chkAvail = new CheckBox("Is Available");
        chkAvail.setSelected(!isEdit || existing.isAvailable());

        // حقل رفع ومعاينة صورة الغرفة
        TextField txtImageUrl = new TextField(isEdit ? raw(existing.getImageUrl()) : "");
        VBox photoUploaderBox = createPhotoUploaderBox(txtImageUrl, "rooms", genId);

        grid.addRow(0, new Label("Room ID (Auto):"), txtId, new Label("Housing Unit *:"), cmbUnit);
        grid.addRow(1, new Label("Room Number *:"), txtNum, new Label("Approved Cap. (1-2):"), cmbCap);
        grid.addRow(2, new Label("Current Occupants:"), spOcc, new Label("Area (sqm) *:"), txtArea);
        grid.addRow(3, new Label("Place Rent:"), txtPlaceRent, new Label("View Type:"), txtView);
        grid.addRow(4, new Label("Readiness Status:"), cmbReady, chkAvail, chkBath);
        grid.addRow(5, chkBalcony);

        box.getChildren().addAll(grid, new Separator(), photoUploaderBox);
        dialog.getDialogPane().setContent(box);

        Optional<ButtonType> res = dialog.showAndWait();
        if (res.isPresent() && res.get() == ButtonType.OK) {
            if (cmbUnit.getValue() == null || txtNum.getText().trim().isEmpty()) {
                showAlert(Alert.AlertType.WARNING, "Missing Fields", "Please select Housing Unit and enter Room Number.");
                return;
            }
            int cap = cmbCap.getValue();
            int occ = spOcc.getValue();
            if (occ > cap) {
                showAlert(Alert.AlertType.WARNING, "Logical Validation Error",
                        "Current occupants (" + occ + ") cannot exceed approved room capacity (" + cap + ").");
                return;
            }

            BigDecimal areaVal, placeRentVal = null;
            try {
                areaVal = new BigDecimal(txtArea.getText().trim());
                if (areaVal.compareTo(BigDecimal.ZERO) <= 0) throw new NumberFormatException();
                if (!txtPlaceRent.getText().trim().isEmpty()) {
                    placeRentVal = new BigDecimal(txtPlaceRent.getText().trim());
                    if (placeRentVal.compareTo(BigDecimal.ZERO) <= 0) throw new NumberFormatException();
                }
            } catch (NumberFormatException ex) {
                showAlert(Alert.AlertType.WARNING, "Invalid Numbers", "Area and Place Rent must be positive numbers.");
                return;
            }

            String unitId = cmbUnit.getValue().split(" - ")[0].trim();

            try (Connection conn = DBConnection.getConnection()) {
                String dupSql = isEdit
                        ? "SELECT 1 FROM unistay.\"ROOM\" WHERE \"unitId\"=? AND \"roomNumber\"=? AND \"roomId\"<>?"
                        : "SELECT 1 FROM unistay.\"ROOM\" WHERE \"unitId\"=? AND \"roomNumber\"=?";
                try (PreparedStatement chk = conn.prepareStatement(dupSql)) {
                    chk.setString(1, unitId);
                    chk.setString(2, txtNum.getText().trim());
                    if (isEdit) chk.setString(3, existing.getRoomId());
                    if (chk.executeQuery().next()) {
                        showAlert(Alert.AlertType.WARNING, "Duplicate Room", "Room " + txtNum.getText().trim() + " already exists in this unit.");
                        return;
                    }
                }

                if (!isEdit) {
                    String sql = "INSERT INTO unistay.\"ROOM\" " +
                            "(\"roomId\", \"roomNumber\", \"approvedCapacity\", \"currentOccupants\", \"areaSqm\", " +
                            "\"hasPrivateBathroom\", \"hasPrivateBalcony\", \"viewType\", \"imageUrl\", \"isAvailable\", \"readinessStatus\", \"placeRent\", \"unitId\") " +
                            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                    try (PreparedStatement pst = conn.prepareStatement(sql)) {
                        pst.setString(1, genId);
                        pst.setString(2, txtNum.getText().trim());
                        pst.setInt(3, cap);
                        pst.setInt(4, occ);
                        pst.setBigDecimal(5, areaVal);
                        pst.setBoolean(6, chkBath.isSelected());
                        pst.setBoolean(7, chkBalcony.isSelected());
                        pst.setString(8, emptyToNull(txtView.getText()));
                        pst.setString(9, emptyToNull(txtImageUrl.getText()));
                        pst.setBoolean(10, chkAvail.isSelected());
                        pst.setString(11, cmbReady.getValue());
                        pst.setBigDecimal(12, placeRentVal);
                        pst.setString(13, unitId);
                        pst.executeUpdate();
                    }
                } else {
                    String sql = "UPDATE unistay.\"ROOM\" SET " +
                            "\"roomNumber\"=?, \"approvedCapacity\"=?, \"currentOccupants\"=?, \"areaSqm\"=?, " +
                            "\"hasPrivateBathroom\"=?, \"hasPrivateBalcony\"=?, \"viewType\"=?, \"imageUrl\"=?, \"isAvailable\"=?, " +
                            "\"readinessStatus\"=?, \"placeRent\"=?, \"unitId\"=? WHERE \"roomId\"=?";
                    try (PreparedStatement pst = conn.prepareStatement(sql)) {
                        pst.setString(1, txtNum.getText().trim());
                        pst.setInt(2, cap);
                        pst.setInt(3, occ);
                        pst.setBigDecimal(4, areaVal);
                        pst.setBoolean(5, chkBath.isSelected());
                        pst.setBoolean(6, chkBalcony.isSelected());
                        pst.setString(7, emptyToNull(txtView.getText()));
                        pst.setString(8, emptyToNull(txtImageUrl.getText()));
                        pst.setBoolean(9, chkAvail.isSelected());
                        pst.setString(10, cmbReady.getValue());
                        pst.setBigDecimal(11, placeRentVal);
                        pst.setString(12, unitId);
                        pst.setString(13, existing.getRoomId());
                        pst.executeUpdate();
                    }
                }
                refreshAllData();
            } catch (SQLException ex) {
                showAlert(Alert.AlertType.ERROR, "Database Error", ex.getMessage());
            }
        }
    }

    private void deleteRoom() {
        RoomRecord sel = roomTable.getSelectionModel().getSelectedItem();
        if (sel == null) { showAlert(Alert.AlertType.WARNING, "No Selection", "Select a room to delete."); return; }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Delete Room " + sel.getRoomNumber() + "?", ButtonType.OK, ButtonType.CANCEL);
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement pst = conn.prepareStatement("DELETE FROM unistay.\"ROOM\" WHERE \"roomId\" = ?")) {
                pst.setString(1, sel.getRoomId());
                pst.executeUpdate();
                refreshAllData();
            } catch (SQLException ex) {
                showAlert(Alert.AlertType.ERROR, "Cannot Delete Room", "This room has active tenancy agreements.\n" + ex.getMessage());
            }
        }
    }

    // =========================================================================
    // التبويب الرابع: المرافق والقوانين (FACILITY_AND_CONDITION)
    // =========================================================================
    private VBox buildFacilitiesTab() {
        VBox box = new VBox(15);
        box.setPadding(new Insets(18, 5, 5, 5));

        HBox filterBar = new HBox(10);
        filterBar.setAlignment(Pos.CENTER_LEFT);

        facSearchBy = new ComboBox<>(FXCollections.observableArrayList("Title", "Facility ID", "Unit Number", "Building Name"));
        facSearchBy.setValue("Title");
        styleCombo(facSearchBy, true);

        facSearchField = new TextField();
        facSearchField.setPromptText("Search facilities or rules...");
        facSearchField.setPrefWidth(190);
        styleTextField(facSearchField);

        facUnitFilter = new ComboBox<>();
        facUnitFilter.getItems().add("All Units");
        facUnitFilter.setValue("All Units");
        styleCombo(facUnitFilter, false);

        facCategoryFilter = new ComboBox<>(FXCollections.observableArrayList("All Categories", "Furniture", "Appliance", "Rule"));
        facCategoryFilter.setValue("All Categories");
        styleCombo(facCategoryFilter, false);

        facConditionFilter = new ComboBox<>(FXCollections.observableArrayList("All Conditions", "New", "Good", "Fair", "Needs Repair", "N/A"));
        facConditionFilter.setValue("All Conditions");
        styleCombo(facConditionFilter, false);

        Button btnReset = createBtn("Reset", "#ECEFF4", NAVY_BLUE);
        btnReset.setMinWidth(70);
        btnReset.setOnAction(e -> {
            facSearchBy.setValue("Title");
            facSearchField.clear();
            facUnitFilter.setValue("All Units");
            facCategoryFilter.setValue("All Categories");
            facConditionFilter.setValue("All Conditions");
        });

        filterBar.getChildren().addAll(facSearchBy, facSearchField, facUnitFilter, facCategoryFilter, facConditionFilter, btnReset);

        HBox actionBar = new HBox(10);
        actionBar.setAlignment(Pos.CENTER_RIGHT);

        facCountLabel = new Label("Showing 0 Items");
        facCountLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #7F8C8D; -fx-font-size: 12px;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button btnAdd = createBtn("+ Add Facility / Rule", NAVY_BLUE, "white");
        Button btnEdit = createBtn("Edit", GOLDEN_YELLOW, NAVY_BLUE);
        Button btnDelete = createBtn("Delete", "#D97878", "white");

        btnAdd.setOnAction(e -> openFacilityDialog(null));
        btnEdit.setOnAction(e -> {
            FacilityRecord sel = facTable.getSelectionModel().getSelectedItem();
            if (sel == null) { showAlert(Alert.AlertType.WARNING, "No Selection", "Select an item to edit."); return; }
            openFacilityDialog(sel);
        });
        btnDelete.setOnAction(e -> deleteFacility());

        actionBar.getChildren().addAll(facCountLabel, spacer, btnAdd, btnEdit, btnDelete);

        facTable = new TableView<>();
        facTable.setPrefHeight(430);
        facTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        TableColumn<FacilityRecord, String> cId = new TableColumn<>("ID");
        cId.setCellValueFactory(c -> c.getValue().facilityIdProperty());
        cId.setMaxWidth(90);

        TableColumn<FacilityRecord, String> cBld = new TableColumn<>("Building");
        cBld.setCellValueFactory(c -> c.getValue().buildingNameProperty());

        TableColumn<FacilityRecord, String> cUnit = new TableColumn<>("Unit");
        cUnit.setCellValueFactory(c -> c.getValue().unitNumberProperty());
        cUnit.setMaxWidth(75);

        TableColumn<FacilityRecord, String> cTitle = new TableColumn<>("Title");
        cTitle.setCellValueFactory(c -> c.getValue().titleProperty());

        TableColumn<FacilityRecord, String> cCat = new TableColumn<>("Category");
        cCat.setCellValueFactory(c -> c.getValue().categoryProperty());
        cCat.setMaxWidth(100);

        TableColumn<FacilityRecord, Number> cQty = new TableColumn<>("Qty");
        cQty.setCellValueFactory(c -> c.getValue().quantityProperty());
        cQty.setMaxWidth(55);

        TableColumn<FacilityRecord, String> cCond = new TableColumn<>("Condition");
        cCond.setCellValueFactory(c -> c.getValue().itemConditionProperty());
        cCond.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String cond, boolean empty) {
                super.updateItem(cond, empty);
                if (empty || cond == null) {
                    setGraphic(null);
                } else {
                    Label badge = new Label(cond);
                    badge.setPadding(new Insets(4, 10, 4, 10));
                    if (cond.equalsIgnoreCase("Needs Repair")) {
                        badge.setStyle("-fx-background-color: #FADBD8; -fx-text-fill: #C0392B; -fx-font-weight: bold; -fx-font-size: 11px; -fx-background-radius: 12;");
                    } else if (cond.equalsIgnoreCase("New") || cond.equalsIgnoreCase("Good")) {
                        badge.setStyle("-fx-background-color: #D4EFDF; -fx-text-fill: #1E8449; -fx-font-weight: bold; -fx-font-size: 11px; -fx-background-radius: 12;");
                    } else {
                        badge.setStyle("-fx-background-color: #EAECEE; -fx-text-fill: #2C3E50; -fx-font-weight: bold; -fx-font-size: 11px; -fx-background-radius: 12;");
                    }
                    setGraphic(badge);
                    setAlignment(Pos.CENTER);
                }
            }
        });

        TableColumn<FacilityRecord, String> cPen = new TableColumn<>("Penalty");
        cPen.setCellValueFactory(c -> c.getValue().penaltyDisplayProperty());
        cPen.setMaxWidth(85);

        TableColumn<FacilityRecord, String> cStaff = new TableColumn<>("Logged By");
        cStaff.setCellValueFactory(c -> c.getValue().staffNameProperty());

        facTable.getColumns().addAll(cId, cBld, cUnit, cTitle, cCat, cQty, cCond, cPen, cStaff);

        facFiltered = new FilteredList<>(facMaster, p -> true);
        facTable.setItems(facFiltered);

        facSearchBy.valueProperty().addListener((o, ov, nv) -> filterFacilities());
        facSearchField.textProperty().addListener((o, ov, nv) -> filterFacilities());
        facUnitFilter.valueProperty().addListener((o, ov, nv) -> filterFacilities());
        facCategoryFilter.valueProperty().addListener((o, ov, nv) -> filterFacilities());
        facConditionFilter.valueProperty().addListener((o, ov, nv) -> filterFacilities());

        box.getChildren().addAll(filterBar, actionBar, facTable);
        return box;
    }

    private void loadFacilities() {
        facMaster.clear();
        String sql = "SELECT f.*, hu.\"unitNumber\", b.\"buildingName\", s.\"firstName\" AS s_first, s.\"lastName\" AS s_last " +
                     "FROM unistay.\"FACILITY_AND_CONDITION\" f " +
                     "JOIN unistay.\"HOUSING_UNIT\" hu ON f.\"unitId\" = hu.\"unitId\" " +
                     "JOIN unistay.\"BUILDING\" b ON hu.\"buildingId\" = b.\"buildingId\" " +
                     "JOIN unistay.\"STAFF\" s ON f.\"staffId\" = s.\"staffId\" " +
                     "ORDER BY f.\"facilityId\"";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                facMaster.add(new FacilityRecord(
                        rs.getString("facilityId"),
                        rs.getString("title"),
                        rs.getString("category"),
                        rs.getInt("quantity"),
                        rs.getString("itemCondition"),
                        rs.getBoolean("isMandatoryRule"),
                        rs.getBigDecimal("violationPenalty"),
                        rs.getString("description"),
                        rs.getString("unitId"),
                        rs.getString("unitNumber"),
                        rs.getString("buildingName"),
                        rs.getString("staffId"),
                        rs.getString("s_first") + " " + rs.getString("s_last")
                ));
            }
            filterFacilities();
        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, "Database Error", "Error loading facilities: " + e.getMessage());
        }
    }

    private void filterFacilities() {
        String by = facSearchBy.getValue();
        String kw = facSearchField.getText() == null ? "" : facSearchField.getText().trim().toLowerCase();
        String unitF = facUnitFilter.getValue();
        String catF = facCategoryFilter.getValue();
        String condF = facConditionFilter.getValue();

        facFiltered.setPredicate(f -> {
            boolean mUnit = unitF == null || unitF.equals("All Units") || unitF.startsWith(f.getUnitId() + " -");
            boolean mCat = catF == null || catF.equals("All Categories") || f.getCategory().equalsIgnoreCase(catF);
            boolean mCond = condF == null || condF.equals("All Conditions") || f.getItemCondition().equalsIgnoreCase(condF);
            boolean mKw = true;
            if (!kw.isEmpty() && by != null) {
                switch (by) {
                    case "Title" -> mKw = f.getTitle().toLowerCase().contains(kw);
                    case "Facility ID" -> mKw = f.getFacilityId().toLowerCase().contains(kw);
                    case "Unit Number" -> mKw = f.getUnitNumber().toLowerCase().contains(kw);
                    case "Building Name" -> mKw = f.getBuildingName().toLowerCase().contains(kw);
                }
            }
            return mUnit && mCat && mCond && mKw;
        });
        facCountLabel.setText("Showing " + facFiltered.size() + " of " + facMaster.size() + " Facilities & Rules");
    }

    private void openFacilityDialog(FacilityRecord existing) {
        boolean isEdit = (existing != null);
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(isEdit ? "Edit Facility / Rule - " + existing.getFacilityId() : "Add Facility or Rule");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));
        grid.setStyle("-fx-font-family: 'Montserrat';");

        String genId = isEdit ? existing.getFacilityId() : generateNextId("unistay.\"FACILITY_AND_CONDITION\"", "facilityId", "FAC-", 3, 700);
        TextField txtId = new TextField(genId);
        txtId.setEditable(false);
        txtId.setStyle("-fx-background-color: #EEF2F8; -fx-font-weight: bold;");

        ComboBox<String> cmbUnit = new ComboBox<>();
        for (UnitRecord u : unitMaster) {
            cmbUnit.getItems().add(u.getUnitId() + " - " + u.getBuildingName() + " (" + u.getUnitNumber() + ")");
        }
        if (isEdit) cmbUnit.setValue(existing.getUnitId() + " - " + existing.getBuildingName() + " (" + existing.getUnitNumber() + ")");
        else if (!cmbUnit.getItems().isEmpty()) cmbUnit.getSelectionModel().selectFirst();

        TextField txtTitle = new TextField(isEdit ? existing.getTitle() : "");
        ComboBox<String> cmbCat = new ComboBox<>(FXCollections.observableArrayList("Furniture", "Appliance", "Rule"));
        cmbCat.setValue(isEdit ? existing.getCategory() : "Furniture");

        Spinner<Integer> spQty = new Spinner<>(1, 50, isEdit ? existing.getQuantity() : 1);
        ComboBox<String> cmbCond = new ComboBox<>(FXCollections.observableArrayList("New", "Good", "Fair", "Needs Repair", "N/A"));
        cmbCond.setValue(isEdit ? existing.getItemCondition() : "Good");

        CheckBox chkMandatory = new CheckBox("Mandatory Building Rule");
        chkMandatory.setSelected(isEdit && existing.isMandatoryRule());

        cmbCat.valueProperty().addListener((o, ov, nv) -> {
            if ("Rule".equals(nv)) {
                chkMandatory.setSelected(true);
                cmbCond.setValue("N/A");
            }
        });

        TextField txtPenalty = new TextField(isEdit && existing.getViolationPenalty() != null ? existing.getViolationPenalty().toPlainString() : "50.00");
        ComboBox<String> cmbStaff = new ComboBox<>();
        loadStaffIntoCombo(cmbStaff);
        if (isEdit) {
            for (String s : cmbStaff.getItems()) {
                if (s.startsWith(existing.getStaffId())) { cmbStaff.setValue(s); break; }
            }
        }

        TextField txtDesc = new TextField(isEdit ? raw(existing.getDescription()) : "");

        grid.addRow(0, new Label("Facility ID (Auto):"), txtId, new Label("Housing Unit *:"), cmbUnit);
        grid.addRow(1, new Label("Title *:"), txtTitle, new Label("Category *:"), cmbCat);
        grid.addRow(2, new Label("Quantity *:"), spQty, new Label("Condition *:"), cmbCond);
        grid.addRow(3, new Label("Violation Penalty:"), txtPenalty, new Label("Inspector / Staff *:"), cmbStaff);
        grid.addRow(4, new Label("Description:"), txtDesc, chkMandatory);

        dialog.getDialogPane().setContent(grid);

        Optional<ButtonType> res = dialog.showAndWait();
        if (res.isPresent() && res.get() == ButtonType.OK) {
            if (cmbUnit.getValue() == null || cmbStaff.getValue() == null || txtTitle.getText().trim().isEmpty()) {
                showAlert(Alert.AlertType.WARNING, "Missing Fields", "Please fill Unit, Title, and Staff.");
                return;
            }
            BigDecimal penVal = null;
            try {
                if (!txtPenalty.getText().trim().isEmpty()) {
                    penVal = new BigDecimal(txtPenalty.getText().trim());
                    if (penVal.compareTo(BigDecimal.ZERO) < 0) throw new NumberFormatException();
                }
            } catch (NumberFormatException ex) {
                showAlert(Alert.AlertType.WARNING, "Invalid Penalty", "Violation penalty must be a non-negative number.");
                return;
            }

            String unitId = cmbUnit.getValue().split(" - ")[0].trim();
            String staffId = cmbStaff.getValue().split(" - ")[0].trim();

            try (Connection conn = DBConnection.getConnection()) {
                if (!isEdit) {
                    String sql = "INSERT INTO unistay.\"FACILITY_AND_CONDITION\" " +
                            "(\"facilityId\", \"title\", \"category\", \"quantity\", \"itemCondition\", \"isMandatoryRule\", \"violationPenalty\", \"description\", \"unitId\", \"staffId\") " +
                            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                    try (PreparedStatement pst = conn.prepareStatement(sql)) {
                        pst.setString(1, genId);
                        pst.setString(2, txtTitle.getText().trim());
                        pst.setString(3, cmbCat.getValue());
                        pst.setInt(4, spQty.getValue());
                        pst.setString(5, cmbCond.getValue());
                        pst.setBoolean(6, chkMandatory.isSelected());
                        pst.setBigDecimal(7, penVal);
                        pst.setString(8, emptyToNull(txtDesc.getText()));
                        pst.setString(9, unitId);
                        pst.setString(10, staffId);
                        pst.executeUpdate();
                    }
                } else {
                    String sql = "UPDATE unistay.\"FACILITY_AND_CONDITION\" SET " +
                            "\"title\"=?, \"category\"=?, \"quantity\"=?, \"itemCondition\"=?, \"isMandatoryRule\"=?, " +
                            "\"violationPenalty\"=?, \"description\"=?, \"unitId\"=?, \"staffId\"=? WHERE \"facilityId\"=?";
                    try (PreparedStatement pst = conn.prepareStatement(sql)) {
                        pst.setString(1, txtTitle.getText().trim());
                        pst.setString(2, cmbCat.getValue());
                        pst.setInt(3, spQty.getValue());
                        pst.setString(4, cmbCond.getValue());
                        pst.setBoolean(5, chkMandatory.isSelected());
                        pst.setBigDecimal(6, penVal);
                        pst.setString(7, emptyToNull(txtDesc.getText()));
                        pst.setString(8, unitId);
                        pst.setString(9, staffId);
                        pst.setString(10, existing.getFacilityId());
                        pst.executeUpdate();
                    }
                }
                refreshAllData();
            } catch (SQLException ex) {
                showAlert(Alert.AlertType.ERROR, "Database Error", ex.getMessage());
            }
        }
    }

    private void deleteFacility() {
        FacilityRecord sel = facTable.getSelectionModel().getSelectedItem();
        if (sel == null) { showAlert(Alert.AlertType.WARNING, "No Selection", "Select an item to delete."); return; }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Delete " + sel.getTitle() + "?", ButtonType.OK, ButtonType.CANCEL);
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement pst = conn.prepareStatement("DELETE FROM unistay.\"FACILITY_AND_CONDITION\" WHERE \"facilityId\" = ?")) {
                pst.setString(1, sel.getFacilityId());
                pst.executeUpdate();
                refreshAllData();
            } catch (SQLException ex) {
                showAlert(Alert.AlertType.ERROR, "Database Error", ex.getMessage());
            }
        }
    }

    // =========================================================================
    // نظام إرفاق الصور ومعاينتها (Photo Uploader & Viewer)
    // =========================================================================
    private VBox createPhotoUploaderBox(TextField txtImageUrl, String subFolder, String entityId) {
        VBox box = new VBox(10);
        box.setPadding(new Insets(12));
        box.setStyle("-fx-background-color: #F8FAFC; -fx-background-radius: 10; -fx-border-color: #CBD5E1; -fx-border-radius: 10;");

        Label lblHeader = new Label("📷 Property Photo Attachment");
        lblHeader.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: " + NAVY_BLUE + ";");

        txtImageUrl.setPromptText("No photo attached yet (Click Upload Photo)");
        txtImageUrl.setEditable(false);
        txtImageUrl.setPrefWidth(320);
        txtImageUrl.setStyle("-fx-background-color: white; -fx-border-color: #DCE1E7; -fx-border-radius: 6; -fx-padding: 6 10;");

        Button btnBrowse = createBtn("Upload Photo...", "#6FA898", "white");
        Button btnClear = createBtn("Clear", "#ECEFF4", NAVY_BLUE);

        ImageView previewImg = new ImageView();
        previewImg.setFitWidth(240);
        previewImg.setFitHeight(140);
        previewImg.setPreserveRatio(true);

        Label lblPreviewNote = new Label();
        lblPreviewNote.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748B;");

        Runnable refreshPreview = () -> {
            String pathVal = txtImageUrl.getText();
            if (pathVal == null || pathVal.trim().isEmpty()) {
                previewImg.setImage(null);
                lblPreviewNote.setText("No image selected.");
                return;
            }
            File f = new File(pathVal.trim());
            if (f.exists()) {
                previewImg.setImage(new Image(f.toURI().toString()));
                lblPreviewNote.setText("Loaded: " + f.getName());
            } else {
                previewImg.setImage(null);
                lblPreviewNote.setText("Stored DB Reference: " + pathVal + " (Click Upload Photo to attach a local file)");
            }
        };

        refreshPreview.run();

        btnBrowse.setOnAction(e -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Select Property Photo (" + entityId + ")");
            chooser.getExtensionFilters().addAll(
                    new FileChooser.ExtensionFilter("Image Files", "*.png", "*.jpg", "*.jpeg", "*.webp", "*.gif")
            );
            File selectedFile = chooser.showOpenDialog(this.getScene().getWindow());
            if (selectedFile != null) {
                try {
                    Path targetDir = Paths.get("property_images", subFolder);
                    Files.createDirectories(targetDir);

                    String ext = ".jpg";
                    int dot = selectedFile.getName().lastIndexOf('.');
                    if (dot > 0) ext = selectedFile.getName().substring(dot);

                    Path dest = targetDir.resolve(entityId + "_photo" + ext);
                    Files.copy(selectedFile.toPath(), dest, StandardCopyOption.REPLACE_EXISTING);

                    String storedPath = dest.toString().replace("\\", "/");
                    txtImageUrl.setText(storedPath);
                    refreshPreview.run();
                } catch (Exception ex) {
                    showAlert(Alert.AlertType.ERROR, "Upload Error", "Failed to copy image: " + ex.getMessage());
                }
            }
        });

        btnClear.setOnAction(e -> {
            txtImageUrl.clear();
            refreshPreview.run();
        });

        HBox controlsRow = new HBox(10, txtImageUrl, btnBrowse, btnClear);
        controlsRow.setAlignment(Pos.CENTER_LEFT);

        box.getChildren().addAll(lblHeader, controlsRow, previewImg, lblPreviewNote);
        return box;
    }

    private Node buildPhotoViewerCard(String imageUrl, String caption) {
        VBox card = new VBox(10);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(16));
        card.setPrefWidth(310);
        card.setStyle("-fx-background-color: #F8FAFC; -fx-background-radius: 12; -fx-border-color: #E2E8F0; -fx-border-radius: 12;");

        Label lblCap = new Label("📷 " + caption);
        lblCap.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: " + NAVY_BLUE + ";");

        if (imageUrl != null && !imageUrl.trim().isEmpty()) {
            File f = new File(imageUrl.trim());
            if (f.exists()) {
                ImageView iv = new ImageView(new Image(f.toURI().toString()));
                iv.setFitWidth(275);
                iv.setFitHeight(200);
                iv.setPreserveRatio(true);
                Label lblFile = new Label(f.getName());
                lblFile.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748B;");
                card.getChildren().addAll(lblCap, iv, lblFile);
                return card;
            } else {
                Label lblPlaceholder = new Label("🖼️ Image Reference Saved in DB:\n" + imageUrl + "\n\n(Click 'Edit' -> 'Upload Photo' to attach a real image from your PC)");
                lblPlaceholder.setWrapText(true);
                lblPlaceholder.setAlignment(Pos.CENTER);
                lblPlaceholder.setStyle("-fx-font-size: 11px; -fx-text-fill: #475569; -fx-padding: 25 10;");
                card.getChildren().addAll(lblCap, lblPlaceholder);
                return card;
            }
        }

        Label lblNoImg = new Label("No photo attached to this property yet.\nUse 'Edit' to upload a photo.");
        lblNoImg.setWrapText(true);
        lblNoImg.setAlignment(Pos.CENTER);
        lblNoImg.setStyle("-fx-font-size: 12px; -fx-text-fill: #94A3B8; -fx-padding: 35 10;");
        card.getChildren().addAll(lblCap, lblNoImg);
        return card;
    }

    private <T> TableCell<T, Boolean> createPhotoBadgeCell() {
        return new TableCell<>() {
            @Override
            protected void updateItem(Boolean hasPhoto, boolean empty) {
                super.updateItem(hasPhoto, empty);
                if (empty || hasPhoto == null) {
                    setGraphic(null);
                } else {
                    Label badge = new Label(hasPhoto ? "📷 Attached" : "No Photo");
                    badge.setPadding(new Insets(3, 9, 3, 9));
                    badge.setStyle(hasPhoto
                            ? "-fx-background-color: #E8F8F5; -fx-text-fill: #117864; -fx-font-weight: bold; -fx-font-size: 11px; -fx-background-radius: 10;"
                            : "-fx-background-color: #F2F4F4; -fx-text-fill: #7F8C8D; -fx-font-size: 11px; -fx-background-radius: 10;");
                    setGraphic(badge);
                    setAlignment(Pos.CENTER);
                }
            }
        };
    }

    // =========================================================================
    // دوال مساعدة مشتركة
    // =========================================================================
    private String generateNextId(String table, String col, String prefix, int digits, int minBase) {
        int startPos = prefix.length() + 1;
        String sql = "SELECT COALESCE(MAX(CAST(SUBSTRING(\"" + col + "\" FROM " + startPos + ") AS INT)), " + minBase + ") + 1 " +
                     "FROM " + table + " WHERE \"" + col + "\" ~ '^" + prefix + "[0-9]+$'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            if (rs.next()) {
                return String.format("%s%0" + digits + "d", prefix, rs.getInt(1));
            }
        } catch (Exception e) {
            System.out.println("ID generation fallback: " + e.getMessage());
        }
        return String.format("%s%0" + digits + "d", prefix, minBase + 1);
    }

    private void loadOwnersIntoCombo(ComboBox<String> combo) {
        combo.getItems().clear();
        String sql = "SELECT \"ssn\", \"firstName\", \"lastName\" FROM unistay.\"OWNER\" ORDER BY \"firstName\"";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                combo.getItems().add(rs.getString("ssn") + " - " + rs.getString("firstName") + " " + rs.getString("lastName"));
            }
            if (!combo.getItems().isEmpty()) combo.getSelectionModel().selectFirst();
        } catch (Exception e) {
            System.out.println("Error loading owners: " + e.getMessage());
        }
    }

    private void loadAgreementsIntoCombo(ComboBox<String> combo) {
        combo.getItems().clear();
        String sql = "SELECT ma.\"agreementId\", ma.\"agreementNumber\", o.\"firstName\", o.\"lastName\" " +
                     "FROM unistay.\"MANAGEMENT_AGREEMENT\" ma JOIN unistay.\"OWNER\" o ON ma.\"ownerSsn\" = o.\"ssn\" " +
                     "ORDER BY ma.\"agreementId\"";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                combo.getItems().add(rs.getString("agreementId") + " - " + rs.getString("agreementNumber")
                        + " (" + rs.getString("firstName") + " " + rs.getString("lastName") + ")");
            }
            if (!combo.getItems().isEmpty()) combo.getSelectionModel().selectFirst();
        } catch (Exception e) {
            System.out.println("Error loading agreements: " + e.getMessage());
        }
    }

    private void loadStaffIntoCombo(ComboBox<String> combo) {
        combo.getItems().clear();
        String sql = "SELECT \"staffId\", \"firstName\", \"lastName\", \"position\" FROM unistay.\"STAFF\" ORDER BY \"staffId\"";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                combo.getItems().add(rs.getString("staffId") + " - " + rs.getString("firstName") + " " + rs.getString("lastName") + " (" + rs.getString("position") + ")");
            }
            if (!combo.getItems().isEmpty()) combo.getSelectionModel().selectFirst();
        } catch (Exception e) {
            System.out.println("Error loading staff: " + e.getMessage());
        }
    }

    private Button createBtn(String text, String bg, String fg) {
        Button b = new Button(text);
        b.setStyle("-fx-font-family: 'Montserrat'; -fx-font-size: 12px; -fx-font-weight: bold; " +
                   "-fx-background-color: " + bg + "; -fx-text-fill: " + fg + "; " +
                   "-fx-padding: 8 14; -fx-background-radius: 8; -fx-cursor: hand;");
        return b;
    }

    private void styleCombo(ComboBox<String> c, boolean isSearchSelector) {
        c.setStyle("-fx-font-family: 'Montserrat'; -fx-font-size: 12px; " +
                   (isSearchSelector ? "-fx-font-weight: bold; -fx-background-color: #F7F9FC;" : "-fx-background-color: white;") +
                   "-fx-padding: 4 8; -fx-background-radius: 8; -fx-border-radius: 8; -fx-border-color: #DCE1E7;");
    }

    private void styleTextField(TextField tf) {
        tf.setStyle("-fx-font-family: 'Montserrat'; -fx-font-size: 13px; -fx-padding: 7 12; -fx-background-radius: 8; -fx-border-radius: 8; -fx-border-color: #DCE1E7;");
    }

    private void addRow(GridPane g, int r, String k, String v) {
        Label lk = new Label(k);
        lk.setStyle("-fx-font-weight: bold; -fx-text-fill: #555555;");
        Label lv = new Label(v);
        lv.setStyle("-fx-text-fill: #092F50;");
        g.addRow(r, lk, lv);
    }

    private String emptyToNull(String s) { return (s == null || s.trim().isEmpty()) ? null : s.trim(); }
    private String safe(String s) { return (s == null || s.isEmpty()) ? "-" : s; }
    private String raw(String s) { return s == null ? "" : s; }
    private String yesNo(boolean b) { return b ? "Yes" : "No"; }

    private void showAlert(Alert.AlertType type, String title, String msg) {
        Alert a = new Alert(type);
        a.setTitle(title);
        a.setHeaderText(null);
        a.setContentText(msg);
        a.showAndWait();
    }

    // =========================================================================
    // كلاسات تمثيل البيانات (Record Models)
    // =========================================================================
    public static class BuildingRecord {
        private final SimpleStringProperty buildingId, buildingName, city, area, street, landmark, nearestCampus, studentCategory, securityPhone, nearestGate, ownerSsn, ownerName, ownerPhone;
        private final SimpleIntegerProperty totalFloors, distanceMeters, walkMinutes;
        private final SimpleBooleanProperty hasPhoto;
        private final boolean hasFamily, hasElevator, hasParking;
        private final String imageUrl;

        public BuildingRecord(String buildingId, String buildingName, String city, String area, String street, String landmark,
                              String nearestCampus, String studentCategory, int totalFloors, boolean hasFamily,
                              String securityPhone, boolean hasElevator, String nearestGate, int distanceMeters,
                              String imageUrl, boolean hasParking, int walkMinutes, String ownerSsn, String ownerName, String ownerPhone) {
            this.buildingId = new SimpleStringProperty(buildingId);
            this.buildingName = new SimpleStringProperty(buildingName);
            this.city = new SimpleStringProperty(city);
            this.area = new SimpleStringProperty(area != null ? area : "-");
            this.street = new SimpleStringProperty(street);
            this.landmark = new SimpleStringProperty(landmark);
            this.nearestCampus = new SimpleStringProperty(nearestCampus);
            this.studentCategory = new SimpleStringProperty(studentCategory);
            this.totalFloors = new SimpleIntegerProperty(totalFloors);
            this.hasFamily = hasFamily;
            this.securityPhone = new SimpleStringProperty(securityPhone);
            this.hasElevator = hasElevator;
            this.nearestGate = new SimpleStringProperty(nearestGate);
            this.distanceMeters = new SimpleIntegerProperty(distanceMeters);
            this.imageUrl = imageUrl;
            this.hasPhoto = new SimpleBooleanProperty(imageUrl != null && !imageUrl.trim().isEmpty());
            this.hasParking = hasParking;
            this.walkMinutes = new SimpleIntegerProperty(walkMinutes);
            this.ownerSsn = new SimpleStringProperty(ownerSsn);
            this.ownerName = new SimpleStringProperty(ownerName);
            this.ownerPhone = new SimpleStringProperty(ownerPhone);
        }

        public String getBuildingId() { return buildingId.get(); }
        public SimpleStringProperty buildingIdProperty() { return buildingId; }
        public String getBuildingName() { return buildingName.get(); }
        public SimpleStringProperty buildingNameProperty() { return buildingName; }
        public String getCity() { return city.get(); }
        public String getArea() { return area.get(); }
        public SimpleStringProperty areaProperty() { return area; }
        public String getStreet() { return street.get(); }
        public String getLandmark() { return landmark.get(); }
        public String getNearestCampus() { return nearestCampus.get(); }
        public SimpleStringProperty nearestCampusProperty() { return nearestCampus; }
        public String getStudentCategory() { return studentCategory.get(); }
        public SimpleStringProperty studentCategoryProperty() { return studentCategory; }
        public int getTotalFloors() { return totalFloors.get(); }
        public SimpleIntegerProperty totalFloorsProperty() { return totalFloors; }
        public boolean isHasFamily() { return hasFamily; }
        public String getSecurityPhone() { return securityPhone.get(); }
        public boolean isHasElevator() { return hasElevator; }
        public String getNearestGate() { return nearestGate.get(); }
        public int getDistanceMeters() { return distanceMeters.get(); }
        public String getImageUrl() { return imageUrl; }
        public SimpleBooleanProperty hasPhotoProperty() { return hasPhoto; }
        public boolean isHasParking() { return hasParking; }
        public int getWalkMinutes() { return walkMinutes.get(); }
        public String getOwnerSsn() { return ownerSsn.get(); }
        public String getOwnerName() { return ownerName.get(); }
        public SimpleStringProperty ownerNameProperty() { return ownerName; }
        public String getOwnerPhone() { return ownerPhone.get(); }
    }

    public static class UnitRecord {
        private final SimpleStringProperty unitId, unitNumber, unitType, rentalBasis, currency, paymentPeriod, rentDisplay, buildingId, buildingName, agreementId, agreementNumber;
        private final SimpleIntegerProperty floor, approvedCapacity;
        private final SimpleBooleanProperty isAvailable, hasPhoto;
        private final BigDecimal areaSqm, rentAmount;
        private final int roomCount, bathroomCount, waterTankCount;
        private final String waterMeterNo, electricityMeterNo, internetSubNo, internetSpeed, approvalStatus, imageUrl, readinessStatus;
        private final boolean hasInternet, hasGeneralBalcony, allowsSmoking, allowsPets;

        public UnitRecord(String unitId, String unitNumber, int floor, String unitType, BigDecimal areaSqm,
                          int roomCount, int bathroomCount, int approvedCapacity, String rentalBasis,
                          BigDecimal rentAmount, String currency, String paymentPeriod, String waterMeterNo,
                          String electricityMeterNo, int waterTankCount, boolean hasInternet,
                          String internetSubNo, String internetSpeed, boolean hasGeneralBalcony,
                          boolean isAvailable, String approvalStatus, String imageUrl, String readinessStatus,
                          boolean allowsSmoking, boolean allowsPets, String buildingId, String buildingName,
                          String agreementId, String agreementNumber) {
            this.unitId = new SimpleStringProperty(unitId);
            this.unitNumber = new SimpleStringProperty(unitNumber);
            this.floor = new SimpleIntegerProperty(floor);
            this.unitType = new SimpleStringProperty(unitType);
            this.areaSqm = areaSqm;
            this.roomCount = roomCount;
            this.bathroomCount = bathroomCount;
            this.approvedCapacity = new SimpleIntegerProperty(approvedCapacity);
            this.rentalBasis = new SimpleStringProperty(rentalBasis);
            this.rentAmount = rentAmount;
            this.currency = new SimpleStringProperty(currency);
            this.paymentPeriod = new SimpleStringProperty(paymentPeriod);
            this.rentDisplay = new SimpleStringProperty((rentAmount != null ? rentAmount.toPlainString() : "-") + " " + currency + " / " + paymentPeriod);
            this.waterMeterNo = waterMeterNo;
            this.electricityMeterNo = electricityMeterNo;
            this.waterTankCount = waterTankCount;
            this.hasInternet = hasInternet;
            this.internetSubNo = internetSubNo;
            this.internetSpeed = internetSpeed;
            this.hasGeneralBalcony = hasGeneralBalcony;
            this.isAvailable = new SimpleBooleanProperty(isAvailable);
            this.approvalStatus = approvalStatus;
            this.imageUrl = imageUrl;
            this.hasPhoto = new SimpleBooleanProperty(imageUrl != null && !imageUrl.trim().isEmpty());
            this.readinessStatus = readinessStatus;
            this.allowsSmoking = allowsSmoking;
            this.allowsPets = allowsPets;
            this.buildingId = new SimpleStringProperty(buildingId);
            this.buildingName = new SimpleStringProperty(buildingName);
            this.agreementId = new SimpleStringProperty(agreementId);
            this.agreementNumber = new SimpleStringProperty(agreementNumber);
        }

        public String getUnitId() { return unitId.get(); }
        public SimpleStringProperty unitIdProperty() { return unitId; }
        public String getUnitNumber() { return unitNumber.get(); }
        public SimpleStringProperty unitNumberProperty() { return unitNumber; }
        public int getFloor() { return floor.get(); }
        public SimpleIntegerProperty floorProperty() { return floor; }
        public String getUnitType() { return unitType.get(); }
        public SimpleStringProperty unitTypeProperty() { return unitType; }
        public BigDecimal getAreaSqm() { return areaSqm; }
        public int getRoomCount() { return roomCount; }
        public int getBathroomCount() { return bathroomCount; }
        public int getApprovedCapacity() { return approvedCapacity.get(); }
        public String getRentalBasis() { return rentalBasis.get(); }
        public SimpleStringProperty rentalBasisProperty() { return rentalBasis; }
        public BigDecimal getRentAmount() { return rentAmount; }
        public String getCurrency() { return currency.get(); }
        public String getPaymentPeriod() { return paymentPeriod.get(); }
        public String getRentDisplay() { return rentDisplay.get(); }
        public SimpleStringProperty rentDisplayProperty() { return rentDisplay; }
        public String getWaterMeterNo() { return waterMeterNo; }
        public String getElectricityMeterNo() { return electricityMeterNo; }
        public int getWaterTankCount() { return waterTankCount; }
        public boolean isHasInternet() { return hasInternet; }
        public String getInternetSubNo() { return internetSubNo; }
        public String getInternetSpeed() { return internetSpeed; }
        public boolean isHasGeneralBalcony() { return hasGeneralBalcony; }
        public boolean isAvailable() { return isAvailable.get(); }
        public SimpleBooleanProperty isAvailableProperty() { return isAvailable; }
        public String getApprovalStatus() { return approvalStatus; }
        public String getImageUrl() { return imageUrl; }
        public SimpleBooleanProperty hasPhotoProperty() { return hasPhoto; }
        public String getReadinessStatus() { return readinessStatus; }
        public boolean isAllowsSmoking() { return allowsSmoking; }
        public boolean isAllowsPets() { return allowsPets; }
        public String getBuildingId() { return buildingId.get(); }
        public String getBuildingName() { return buildingName.get(); }
        public SimpleStringProperty buildingNameProperty() { return buildingName; }
        public String getAgreementId() { return agreementId.get(); }
        public String getAgreementNumber() { return agreementNumber.get(); }
    }

    public static class RoomRecord {
        private final SimpleStringProperty roomId, roomNumber, occupancyDisplay, areaDisplay, placeRentDisplay, viewType, unitId, unitNumber, buildingName;
        private final SimpleBooleanProperty isAvailable, hasPhoto;
        private final int approvedCapacity, currentOccupants;
        private final BigDecimal areaSqm, placeRent;
        private final boolean hasPrivateBathroom, hasPrivateBalcony;
        private final String imageUrl, readinessStatus;

        public RoomRecord(String roomId, String roomNumber, int approvedCapacity, int currentOccupants,
                          BigDecimal areaSqm, boolean hasPrivateBathroom, boolean hasPrivateBalcony,
                          String viewType, String imageUrl, boolean isAvailable, String readinessStatus,
                          BigDecimal placeRent, String unitId, String unitNumber, String buildingName) {
            this.roomId = new SimpleStringProperty(roomId);
            this.roomNumber = new SimpleStringProperty(roomNumber);
            this.approvedCapacity = approvedCapacity;
            this.currentOccupants = currentOccupants;
            this.occupancyDisplay = new SimpleStringProperty(currentOccupants + " / " + approvedCapacity);
            this.areaSqm = areaSqm;
            this.areaDisplay = new SimpleStringProperty(areaSqm.toPlainString() + " sqm");
            this.hasPrivateBathroom = hasPrivateBathroom;
            this.hasPrivateBalcony = hasPrivateBalcony;
            this.viewType = new SimpleStringProperty(viewType != null ? viewType : "-");
            this.imageUrl = imageUrl;
            this.hasPhoto = new SimpleBooleanProperty(imageUrl != null && !imageUrl.trim().isEmpty());
            this.isAvailable = new SimpleBooleanProperty(isAvailable);
            this.readinessStatus = readinessStatus;
            this.placeRent = placeRent;
            this.placeRentDisplay = new SimpleStringProperty(placeRent != null ? placeRent.toPlainString() + " / place" : "Whole Unit");
            this.unitId = new SimpleStringProperty(unitId);
            this.unitNumber = new SimpleStringProperty(unitNumber);
            this.buildingName = new SimpleStringProperty(buildingName);
        }

        public String getRoomId() { return roomId.get(); }
        public SimpleStringProperty roomIdProperty() { return roomId; }
        public String getRoomNumber() { return roomNumber.get(); }
        public SimpleStringProperty roomNumberProperty() { return roomNumber; }
        public SimpleStringProperty occupancyDisplayProperty() { return occupancyDisplay; }
        public SimpleStringProperty areaDisplayProperty() { return areaDisplay; }
        public SimpleStringProperty placeRentDisplayProperty() { return placeRentDisplay; }
        public String getViewType() { return viewType.get(); }
        public boolean isAvailable() { return isAvailable.get(); }
        public SimpleBooleanProperty isAvailableProperty() { return isAvailable; }
        public SimpleBooleanProperty hasPhotoProperty() { return hasPhoto; }
        public int getApprovedCapacity() { return approvedCapacity; }
        public int getCurrentOccupants() { return currentOccupants; }
        public BigDecimal getAreaSqm() { return areaSqm; }
        public BigDecimal getPlaceRent() { return placeRent; }
        public boolean isHasPrivateBathroom() { return hasPrivateBathroom; }
        public boolean isHasPrivateBalcony() { return hasPrivateBalcony; }
        public String getImageUrl() { return imageUrl; }
        public String getReadinessStatus() { return readinessStatus; }
        public String getUnitId() { return unitId.get(); }
        public String getUnitNumber() { return unitNumber.get(); }
        public SimpleStringProperty unitNumberProperty() { return unitNumber; }
        public String getBuildingName() { return buildingName.get(); }
        public SimpleStringProperty buildingNameProperty() { return buildingName; }
    }

    public static class FacilityRecord {
        private final SimpleStringProperty facilityId, title, category, itemCondition, penaltyDisplay, unitId, unitNumber, buildingName, staffId, staffName;
        private final SimpleIntegerProperty quantity;
        private final boolean isMandatoryRule;
        private final BigDecimal violationPenalty;
        private final String description;

        public FacilityRecord(String facilityId, String title, String category, int quantity, String itemCondition,
                              boolean isMandatoryRule, BigDecimal violationPenalty, String description,
                              String unitId, String unitNumber, String buildingName, String staffId, String staffName) {
            this.facilityId = new SimpleStringProperty(facilityId);
            this.title = new SimpleStringProperty(title);
            this.category = new SimpleStringProperty(category);
            this.quantity = new SimpleIntegerProperty(quantity);
            this.itemCondition = new SimpleStringProperty(itemCondition);
            this.isMandatoryRule = isMandatoryRule;
            this.violationPenalty = violationPenalty;
            this.penaltyDisplay = new SimpleStringProperty(violationPenalty != null ? violationPenalty.toPlainString() : "-");
            this.description = description;
            this.unitId = new SimpleStringProperty(unitId);
            this.unitNumber = new SimpleStringProperty(unitNumber);
            this.buildingName = new SimpleStringProperty(buildingName);
            this.staffId = new SimpleStringProperty(staffId);
            this.staffName = new SimpleStringProperty(staffName);
        }

        public String getFacilityId() { return facilityId.get(); }
        public SimpleStringProperty facilityIdProperty() { return facilityId; }
        public String getTitle() { return title.get(); }
        public SimpleStringProperty titleProperty() { return title; }
        public String getCategory() { return category.get(); }
        public SimpleStringProperty categoryProperty() { return category; }
        public int getQuantity() { return quantity.get(); }
        public SimpleIntegerProperty quantityProperty() { return quantity; }
        public String getItemCondition() { return itemCondition.get(); }
        public SimpleStringProperty itemConditionProperty() { return itemCondition; }
        public SimpleStringProperty penaltyDisplayProperty() { return penaltyDisplay; }
        public boolean isMandatoryRule() { return isMandatoryRule; }
        public BigDecimal getViolationPenalty() { return violationPenalty; }
        public String getDescription() { return description; }
        public String getUnitId() { return unitId.get(); }
        public String getUnitNumber() { return unitNumber.get(); }
        public SimpleStringProperty unitNumberProperty() { return unitNumber; }
        public String getBuildingName() { return buildingName.get(); }
        public SimpleStringProperty buildingNameProperty() { return buildingName; }
        public String getStaffId() { return staffId.get(); }
        public String getStaffName() { return staffName.get(); }
        public SimpleStringProperty staffNameProperty() { return staffName; }
    }
}