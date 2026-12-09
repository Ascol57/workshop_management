package fr.insa.crusche.webui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.checkbox.CheckboxGroup;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.NumberField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouteAlias;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import fr.ascol.database.DatabaseManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Route(value = "machine", layout = MainLayout.class)
@RouteAlias(value = "equipement", layout = MainLayout.class)
public class MachineView extends VerticalLayout {

    private final Grid<Map<String, Object>> grid = new Grid<>();

    public MachineView() {
        setSizeFull();
        setPadding(true);
        setSpacing(true);

        H2 title = new H2(I18n.t("Machines"));
        title.getStyle().set("margin", "0");

        HorizontalLayout toolbar = new HorizontalLayout();
        toolbar.setWidthFull();
        toolbar.setSpacing(true);
        toolbar.setDefaultVerticalComponentAlignment(Alignment.END);

        Button addButton = new Button(I18n.t("Ajouter"), e -> openDialog(null));
        addButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        addButton.setEnabled(SessionService.getInstance().canManageWorkshop());
        Button refreshButton = new Button(I18n.t("Actualiser"), e -> loadData());
        refreshButton.addThemeVariants(ButtonVariant.LUMO_SMALL);
        toolbar.add(addButton, refreshButton);

        grid.setSizeFull();
        grid.addColumn(r -> r.get("machine_ref")).setHeader(I18n.t("Référence")).setAutoWidth(true);
        grid.addColumn(r -> r.get("type")).setHeader(I18n.t("Type")).setAutoWidth(true);
        grid.addColumn(r -> r.get("description")).setHeader(I18n.t("Description")).setFlexGrow(1);
        grid.addColumn(r -> r.get("workshop_name")).setHeader(I18n.t("Atelier")).setAutoWidth(true);
        grid.addColumn(r -> r.get("hourly_cost")).setHeader(I18n.t("Coût/h")).setAutoWidth(true);
        grid.addColumn(r -> r.get("capabilities")).setHeader(I18n.t("Capacités")).setAutoWidth(true);
        grid.addColumn(r -> r.get("status")).setHeader(I18n.t("Statut")).setAutoWidth(true);
        grid.addComponentColumn(row -> new HorizontalLayout(
            new Button(I18n.t("Modifier"), e -> openDialog(row)),
            new Button(I18n.t("Supprimer"), e -> delete(row))
        )).setHeader(I18n.t("Actions")).setAutoWidth(true);

        add(title, toolbar, grid);
        setFlexGrow(1, grid);
        loadData();
    }

    private void loadData() {
        List<Map<String, Object>> rows = DatabaseManager.query("""
            SELECT m.id, m.machine_ref, m.type, m.description, m.workshop_id,
                   m.hourly_cost, m.x, m.y, m.status,
                   w.name AS workshop_name,
                   GROUP_CONCAT(c.name ORDER BY c.name SEPARATOR ', ') AS capabilities
            FROM machine m
            JOIN workshop w ON w.id = m.workshop_id
            LEFT JOIN machine_capability mc ON mc.machine_id = m.id
            LEFT JOIN capability c ON c.id = mc.capability_id
            GROUP BY m.id, m.machine_ref, m.type, m.description, m.workshop_id,
                     m.hourly_cost, m.x, m.y, m.status, w.name
            ORDER BY w.name, m.machine_ref
            """);
        grid.setItems(rows);
    }

    private void openDialog(Map<String, Object> row) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(row == null ? I18n.t("Ajouter une machine") : I18n.t("Modifier la machine"));
        TextField reference = new TextField(I18n.t("Référence"));
        TextField description = new TextField(I18n.t("Description"));
        ComboBox<Map<String, Object>> workshop = new ComboBox<>(I18n.t("Atelier"));
        List<Map<String, Object>> workshops = DatabaseManager.query(
            "SELECT id, name FROM workshop ORDER BY name");
        workshop.setItems(workshops);
        workshop.setItemLabelGenerator(item -> String.valueOf(item.get("name")));
        TextField type = new TextField(I18n.t("Type"));
        NumberField hourlyCost = new NumberField(I18n.t("Coût horaire"));
        NumberField x = new NumberField("X");
        NumberField y = new NumberField("Y");
        TextField status = new TextField(I18n.t("Statut"));
        CheckboxGroup<Map<String, Object>> capabilities = new CheckboxGroup<>(I18n.t("Capacités"));
        reference.setWidthFull();
        description.setWidthFull();
        workshop.setWidthFull();
        type.setWidthFull();
        hourlyCost.setWidthFull();
        x.setWidthFull();
        y.setWidthFull();
        status.setWidthFull();
        hourlyCost.setMin(0);
        hourlyCost.setRequiredIndicatorVisible(true);
        x.setMin(0);
        y.setMin(0);
        List<Map<String, Object>> capabilityRows = DatabaseManager.query(
            "SELECT id, name FROM capability ORDER BY name");
        capabilities.setItems(capabilityRows);
        capabilities.setItemLabelGenerator(item -> String.valueOf(item.get("name")));
        capabilities.setWidthFull();
        if (row != null) {
            reference.setValue(String.valueOf(row.get("machine_ref")));
            description.setValue(String.valueOf(row.get("description")));
            workshops.stream()
                .filter(item -> item.get("id").toString().equals(String.valueOf(row.get("workshop_id"))))
                .findFirst().ifPresent(workshop::setValue);
            type.setValue(String.valueOf(row.get("type")));
            hourlyCost.setValue(((Number) row.get("hourly_cost")).doubleValue());
            x.setValue(((Number) row.get("x")).doubleValue());
            y.setValue(((Number) row.get("y")).doubleValue());
            status.setValue(String.valueOf(row.get("status")));
            capabilities.setValue(capabilityRows.stream()
                .filter(capability -> DatabaseManager.query(
                    "SELECT capability_id FROM machine_capability WHERE machine_id = ? AND capability_id = ?",
                    row.get("id"), capability.get("id")).size() > 0)
                .collect(java.util.stream.Collectors.toSet()));
        } else {
            status.setValue("AVAILABLE");
            hourlyCost.setValue(0.0);
            x.setValue(40.0);
            y.setValue(40.0);
        }
        Button cancel = new Button(I18n.t("Annuler"), e -> dialog.close());
        Button save = new Button(I18n.t("Enregistrer"), e -> {
            try {
                if (reference.getValue().isBlank() || description.getValue().isBlank()
                        || workshop.getValue() == null || hourlyCost.getValue() == null
                        || x.getValue() == null || y.getValue() == null) {
                    throw new IllegalArgumentException(I18n.t("Informations invalides"));
                }
                saveMachine(row, reference.getValue().trim(), description.getValue().trim(),
                    workshop.getValue().get("id"), type.getValue().trim(), hourlyCost.getValue(),
                    x.getValue(), y.getValue(), status.getValue().trim().toUpperCase(),
                    capabilities.getValue());
                dialog.close();
                loadData();
            } catch (SQLException | RuntimeException ex) {
                Notification.show(I18n.t("Impossible d'enregistrer la machine")
                    + " : " + ex.getMessage());
            }
        });
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        dialog.add(new VerticalLayout(reference, description, workshop, type,
            hourlyCost, x, y, status, capabilities,
            new HorizontalLayout(cancel, save)));
        dialog.open();
    }

    private void saveMachine(Map<String, Object> row, String reference, String description,
                             Object workshopId, String type, double hourlyCost, double x, double y,
                             String status,
                             Set<Map<String, Object>> selectedCapabilities)
            throws SQLException {
        try (Connection connection = DatabaseManager.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int machineId;
                if (row == null) {
                    try (PreparedStatement insert = connection.prepareStatement("""
                            INSERT INTO machine
                                (machine_ref, description, workshop_id, type,
                                 hourly_cost, x, y, status)
                            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                            """, PreparedStatement.RETURN_GENERATED_KEYS)) {
                        insert.setString(1, reference);
                        insert.setString(2, description);
                        insert.setObject(3, workshopId);
                        insert.setString(4, type);
                        insert.setDouble(5, hourlyCost);
                        insert.setDouble(6, x);
                        insert.setDouble(7, y);
                        insert.setString(8, status);
                        insert.executeUpdate();
                        try (ResultSet keys = insert.getGeneratedKeys()) {
                            if (!keys.next()) {
                                throw new SQLException("No machine id was generated");
                            }
                            machineId = keys.getInt(1);
                        }
                    }
                } else {
                    machineId = ((Number) row.get("id")).intValue();
                    try (PreparedStatement update = connection.prepareStatement("""
                            UPDATE machine
                            SET machine_ref = ?, description = ?, workshop_id = ?, type = ?,
                                hourly_cost = ?, x = ?, y = ?, status = ?
                            WHERE id = ?
                            """)) {
                        update.setString(1, reference);
                        update.setString(2, description);
                        update.setObject(3, workshopId);
                        update.setString(4, type);
                        update.setDouble(5, hourlyCost);
                        update.setDouble(6, x);
                        update.setDouble(7, y);
                        update.setString(8, status);
                        update.setInt(9, machineId);
                        if (update.executeUpdate() != 1) {
                            throw new IllegalStateException(I18n.t("Machine introuvable"));
                        }
                    }
                }
                try (PreparedStatement delete = connection.prepareStatement(
                        "DELETE FROM machine_capability WHERE machine_id = ?")) {
                    delete.setInt(1, machineId);
                    delete.executeUpdate();
                }
                try (PreparedStatement insert = connection.prepareStatement("""
                        INSERT INTO machine_capability (machine_id, capability_id)
                        VALUES (?, ?)
                        """)) {
                    for (Map<String, Object> capability : selectedCapabilities) {
                        insert.setInt(1, machineId);
                        insert.setObject(2, capability.get("id"));
                        insert.addBatch();
                    }
                    insert.executeBatch();
                }
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            }
        }
    }

    private void delete(Map<String, Object> row) {
        try {
            DatabaseManager.update("DELETE FROM machine WHERE id = ?", row.get("id"));
            loadData();
        } catch (RuntimeException ex) {
            Notification.show(I18n.t("Impossible de supprimer cette machine"));
        }
    }
}