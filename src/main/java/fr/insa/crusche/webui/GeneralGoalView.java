package fr.insa.crusche.webui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouteAlias;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import fr.ascol.database.DatabaseManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Route(value = "production", layout = MainLayout.class)
@RouteAlias(value = "objectif-general", layout = MainLayout.class)
public class GeneralGoalView extends VerticalLayout implements BeforeEnterObserver {

    private final Grid<Map<String, Object>> grid = new Grid<>();
    private final Grid<Map<String, Object>> tasksGrid = new Grid<>();
    private final Div pageContent = new Div();
    private final Tab ordersTab = new Tab(I18n.t("Ordres de production"));
    private final Tab floorTab = new Tab(I18n.t("Suivi atelier"));

    public GeneralGoalView() {
        setSizeFull();
        setPadding(true);
        setSpacing(true);

        H2 title = new H2(I18n.t("Production"));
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
        grid.addColumn(r -> r.get("id")).setHeader("ID").setWidth("80px").setFlexGrow(0);
        grid.addColumn(r -> r.get("target_quantity")).setHeader(I18n.t("Quantité à produire")).setAutoWidth(true);
        grid.addColumn(r -> r.get("product_code")).setHeader(I18n.t("Produit")).setAutoWidth(true);
        grid.addColumn(r -> r.get("routing_ref")).setHeader(I18n.t("Gamme")).setAutoWidth(true);
        grid.addColumn(r -> r.get("status")).setHeader("Statut").setAutoWidth(true);
        grid.addColumn(r -> r.get("output_location")).setHeader(I18n.t("Stock de sortie")).setAutoWidth(true);
        grid.addComponentColumn(row -> new HorizontalLayout(
            new Button(I18n.t("Progression"), e -> openProgress(row)),
            new Button(I18n.t("Modifier"), e -> openDialog(row)),
            new Button(I18n.t("Supprimer"), e -> delete(row))
        )).setHeader(I18n.t("Actions")).setAutoWidth(true);

        Tabs tabs = new Tabs(ordersTab, floorTab);
        tabs.setWidthFull();
        pageContent.setSizeFull();
        tabs.addSelectedChangeListener(event -> showTab(event.getSelectedTab()));
        configureTasksGrid();
        add(title, toolbar, tabs, pageContent);
        setFlexGrow(1, pageContent);
        loadData();
        showTab(ordersTab);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (!SessionService.getInstance().canManageWorkshop()) {
            event.forwardTo("tache");
        }
    }

    private void configureTasksGrid() {
        tasksGrid.setSizeFull();
        tasksGrid.addColumn(row -> row.get("task_id")).setHeader(I18n.t("Tâche")).setAutoWidth(true);
        tasksGrid.addColumn(row -> row.get("product_code"))
            .setHeader(I18n.t("Produit")).setAutoWidth(true);
        tasksGrid.addColumn(row -> row.get("operation_description"))
            .setHeader(I18n.t("Opération")).setFlexGrow(1);
        tasksGrid.addColumn(row -> row.get("operator_name"))
            .setHeader(I18n.t("Opérateur")).setAutoWidth(true);
        tasksGrid.addColumn(row -> row.get("machine_name"))
            .setHeader(I18n.t("Machine")).setAutoWidth(true);
        tasksGrid.addColumn(row -> row.get("status")).setHeader(I18n.t("Statut")).setAutoWidth(true);
    }

    private void showTab(Tab tab) {
        pageContent.removeAll();
        if (tab == ordersTab) {
            pageContent.add(new H3(I18n.t("Planifier et suivre les ordres")), grid);
        } else {
            pageContent.add(new H3(I18n.t("Activité de l'atelier")), tasksGrid);
            loadTasks();
        }
    }

    private void loadData() {
        String sql = """
            SELECT g.id, g.target_quantity, g.status, g.workshop_id, g.product_id, g.routing_id,
                   g.output_storage_location_id, p.code AS product_code, p.unit,
                   r.routing_ref, sl.name AS output_location
            FROM general_goal g
            LEFT JOIN product p ON p.id = g.product_id
            LEFT JOIN routing r ON r.id = g.routing_id
            LEFT JOIN storage_location sl ON sl.id = g.output_storage_location_id
            ORDER BY g.id
            """;
        List<Map<String, Object>> rows = DatabaseManager.query(sql);
        grid.setItems(rows);
    }

    private void openDialog(Map<String, Object> row) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(row == null ? I18n.t("Ajouter un ordre de production")
            : I18n.t("Modifier l'ordre de production"));
        TextField quantity = new TextField(I18n.t("Quantité cible"));
        ComboBox<Map<String, Object>> workshop = new ComboBox<>(I18n.t("Atelier"));
        List<Map<String, Object>> workshops = DatabaseManager.query(
            "SELECT id, name FROM workshop ORDER BY name");
        workshop.setItems(workshops);
        workshop.setItemLabelGenerator(item -> String.valueOf(item.get("name")));
        ComboBox<Map<String, Object>> product = new ComboBox<>(I18n.t("Produit à fabriquer"));
        List<Map<String, Object>> products = DatabaseManager.query("""
            SELECT id, code, description, workshop_id FROM product
            WHERE product_type IN ('INTERMEDIATE', 'FINISHED') OR product_type IS NULL
            ORDER BY code
            """);
        product.setItems(products);
        product.setItemLabelGenerator(item -> item.get("code") + " - " + item.get("description"));
        ComboBox<Map<String, Object>> routing = new ComboBox<>(I18n.t("Gamme de fabrication"));
        routing.setItemLabelGenerator(item -> item.get("routing_ref") + " (#" + item.get("id") + ")");
        ComboBox<Map<String, Object>> outputLocation = new ComboBox<>(I18n.t("Stock de sortie"));
        outputLocation.setItemLabelGenerator(item -> String.valueOf(item.get("name")));
        quantity.setWidthFull();
        workshop.setWidthFull();
        product.setWidthFull();
        routing.setWidthFull();
        outputLocation.setWidthFull();
        workshop.addValueChangeListener(event -> {
            outputLocation.clear();
            if (event.getValue() == null) {
                outputLocation.setItems(List.of());
                return;
            }
            outputLocation.setItems(DatabaseManager.query(
                "SELECT id, name FROM storage_location WHERE workshop_id = ? ORDER BY name",
                event.getValue().get("id")));
        });
        product.addValueChangeListener(event -> {
            routing.clear();
            if (event.getValue() == null) {
                routing.setItems(List.of());
                return;
            }
            List<Map<String, Object>> routings = DatabaseManager.query(
                "SELECT id, routing_ref FROM routing WHERE product_id = ? ORDER BY routing_ref",
                event.getValue().get("id"));
            routing.setItems(routings);
            if (routings.size() == 1) {
                routing.setValue(routings.get(0));
            }
        });
        if (row != null) {
            quantity.setValue(String.valueOf(row.get("target_quantity")));
            workshops.stream()
                .filter(item -> item.get("id").toString().equals(row.get("workshop_id").toString()))
                .findFirst()
                .ifPresent(workshop::setValue);
            products.stream()
                .filter(item -> item.get("id").toString().equals(String.valueOf(row.get("product_id"))))
                .findFirst()
                .ifPresent(product::setValue);
            outputLocation.setItems(DatabaseManager.query(
                "SELECT id, name FROM storage_location WHERE workshop_id = ? ORDER BY name",
                row.get("workshop_id")));
            outputLocation.getListDataView().getItems()
                .filter(item -> item.get("id").toString()
                    .equals(String.valueOf(row.get("output_storage_location_id"))))
                .findFirst().ifPresent(outputLocation::setValue);
            List<Map<String, Object>> routings = DatabaseManager.query(
                "SELECT id, routing_ref FROM routing WHERE product_id = ? ORDER BY routing_ref",
                row.get("product_id"));
            routing.setItems(routings);
            routings.stream()
                .filter(item -> item.get("id").toString().equals(String.valueOf(row.get("routing_id"))))
                .findFirst()
                .ifPresent(routing::setValue);
        }
        product.addValueChangeListener(event -> {
            if (event.getValue() != null) {
                workshops.stream()
                    .filter(item -> item.get("id").toString()
                        .equals(String.valueOf(event.getValue().get("workshop_id"))))
                    .findFirst()
                    .ifPresent(workshop::setValue);
            }
        });
        Button save = new Button(I18n.t("Enregistrer"), e -> {
            try {
                int target = Integer.parseInt(quantity.getValue().trim());
                if (target < 1 || product.getValue() == null || workshop.getValue() == null
                        || routing.getValue() == null || outputLocation.getValue() == null) {
                    throw new IllegalArgumentException();
                }
                saveProductionOrder(row, target, workshop.getValue().get("id"),
                    product.getValue().get("id"), routing.getValue().get("id"),
                    outputLocation.getValue().get("id"));
                dialog.close();
                loadData();
            } catch (RuntimeException ex) {
                Notification.show(ex.getMessage() == null
                    ? I18n.t("Données invalides") : ex.getMessage());
            } catch (SQLException ex) {
                Notification.show(I18n.t("Impossible d'enregistrer l'ordre de production"));
            }
        });
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        dialog.add(new VerticalLayout(quantity, product, routing, workshop, outputLocation,
            new HorizontalLayout(new Button(I18n.t("Annuler"), e -> dialog.close()), save)));
        dialog.open();
    }

    private void saveProductionOrder(Map<String, Object> row, int target,
                                     Object workshopId, Object productId,
                                     Object routingId, Object outputLocationId)
            throws SQLException {
        try (Connection connection = DatabaseManager.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int goalId;
                if (row == null) {
                    try (PreparedStatement insert = connection.prepareStatement("""
                            INSERT INTO general_goal
                                (target_quantity, status, workshop_id, product_id, routing_id,
                                 output_storage_location_id)
                            VALUES (?, 'IN_PROGRESS', ?, ?, ?, ?)
                            """, PreparedStatement.RETURN_GENERATED_KEYS)) {
                        insert.setInt(1, target);
                        insert.setObject(2, workshopId);
                        insert.setObject(3, productId);
                        insert.setObject(4, routingId);
                        insert.setObject(5, outputLocationId);
                        insert.executeUpdate();
                        try (ResultSet keys = insert.getGeneratedKeys()) {
                            if (!keys.next()) {
                                throw new SQLException("No production order id was generated");
                            }
                            goalId = keys.getInt(1);
                        }
                    }
                } else {
                    goalId = ((Number) row.get("id")).intValue();
                    try (PreparedStatement tasks = connection.prepareStatement("""
                            SELECT COUNT(*)
                            FROM task t
                            JOIN specialized_goal sg ON sg.id = t.specialized_goal_id
                            WHERE sg.general_goal_id = ?
                            """)) {
                        tasks.setInt(1, goalId);
                        try (ResultSet result = tasks.executeQuery()) {
                            result.next();
                            if (result.getLong(1) > 0) {
                                throw new IllegalStateException(I18n.t(
                                    "Un ordre ne peut plus être modifié après la création de tâches."));
                            }
                        }
                    }
                    try (PreparedStatement update = connection.prepareStatement("""
                            UPDATE general_goal
                            SET target_quantity = ?, workshop_id = ?, product_id = ?,
                                routing_id = ?, output_storage_location_id = ?
                            WHERE id = ?
                            """)) {
                        update.setInt(1, target);
                        update.setObject(2, workshopId);
                        update.setObject(3, productId);
                        update.setObject(4, routingId);
                        update.setObject(5, outputLocationId);
                        update.setInt(6, goalId);
                        if (update.executeUpdate() != 1) {
                            throw new IllegalStateException(I18n.t("Ordre de production introuvable"));
                        }
                    }
                }
                Map<Integer, Integer> plannedRuns = RoutingPlanService.calculateTaskRuns(
                    connection, ((Number) routingId).intValue(), ((Number) productId).intValue(), target);
                ensureSpecializedGoals(connection, goalId, routingId, plannedRuns);
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            }
        }
    }

    private void ensureSpecializedGoals(Connection connection, int generalGoalId, Object routingId,
                                        Map<Integer, Integer> plannedRuns) throws SQLException {
        try (PreparedStatement delete = connection.prepareStatement("""
                DELETE sg
                FROM specialized_goal sg
                LEFT JOIN operation old_operation ON old_operation.id = sg.operation_id
                WHERE sg.general_goal_id = ?
                  AND (old_operation.id IS NULL OR old_operation.routing_id <> ?)
                  AND NOT EXISTS (
                      SELECT 1 FROM task existing_task
                      WHERE existing_task.specialized_goal_id = sg.id
                  )
                """)) {
            delete.setInt(1, generalGoalId);
            delete.setObject(2, routingId);
            delete.executeUpdate();
        }
        try (PreparedStatement operations = connection.prepareStatement("""
                SELECT op.id, op.description
                FROM operation op
                WHERE op.routing_id = ?
                ORDER BY op.sequence_order, op.id
                """)) {
            operations.setObject(1, routingId);
            try (ResultSet result = operations.executeQuery()) {
                while (result.next()) {
                    int operationId = result.getInt("id");
                    int targetRuns = plannedRuns.getOrDefault(operationId, 0);
                    String status = targetRuns == 0 ? "ACHIEVED" : "IN_PROGRESS";
                    try (PreparedStatement existing = connection.prepareStatement("""
                            SELECT id FROM specialized_goal
                            WHERE general_goal_id = ? AND operation_id = ?
                            """)) {
                        existing.setInt(1, generalGoalId);
                        existing.setInt(2, operationId);
                        try (ResultSet existingResult = existing.executeQuery()) {
                            if (existingResult.next()) {
                                try (PreparedStatement update = connection.prepareStatement("""
                                        UPDATE specialized_goal
                                        SET step = ?, status = ?, target_runs = ?
                                        WHERE id = ?
                                        """)) {
                                    update.setString(1, result.getString("description"));
                                    update.setString(2, status);
                                    update.setInt(3, targetRuns);
                                    update.setInt(4, existingResult.getInt("id"));
                                    update.executeUpdate();
                                }
                            } else {
                                try (PreparedStatement insert = connection.prepareStatement("""
                                        INSERT INTO specialized_goal
                                            (step, status, general_goal_id, operation_id, target_runs)
                                        VALUES (?, ?, ?, ?, ?)
                                        """)) {
                                    insert.setString(1, result.getString("description"));
                                    insert.setString(2, status);
                                    insert.setInt(3, generalGoalId);
                                    insert.setInt(4, operationId);
                                    insert.setInt(5, targetRuns);
                                    insert.executeUpdate();
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private void delete(Map<String, Object> row) {
        try {
            DatabaseManager.update("DELETE FROM general_goal WHERE id = ?", row.get("id"));
            loadData();
        } catch (RuntimeException ex) {
            Notification.show(I18n.t("Impossible de supprimer cet objectif"));
        }
    }

    private void openProgress(Map<String, Object> row) {
            Grid<Map<String, Object>> steps = new Grid<>();
            steps.setWidthFull();
            steps.addColumn(item -> item.get("sequence_order")).setHeader(I18n.t("Ordre"));
            steps.addColumn(item -> item.get("step")).setHeader(I18n.t("Étape")).setFlexGrow(1);
            steps.addColumn(item -> item.get("completed")).setHeader(I18n.t("Cycles terminés"));
            steps.addColumn(item -> item.get("remaining")).setHeader(I18n.t("Cycles restants"));
            steps.addColumn(item -> item.get("status")).setHeader(I18n.t("Statut"));
            steps.setItems(DatabaseManager.query("""
                SELECT op.sequence_order, op.description AS step, sg.status,
                       COUNT(CASE WHEN t.status = 'COMPLETED' THEN 1 END) AS completed,
                       GREATEST(sg.target_runs -
                           COUNT(CASE WHEN t.status = 'COMPLETED' THEN 1 END), 0) AS remaining
                FROM specialized_goal sg
                JOIN operation op ON op.id = sg.operation_id
                JOIN general_goal g ON g.id = sg.general_goal_id
                LEFT JOIN task t ON t.specialized_goal_id = sg.id
                WHERE g.id = ?
                GROUP BY op.sequence_order, op.description, sg.status, sg.target_runs
                ORDER BY op.sequence_order
                """, row.get("id")));
            Dialog dialog = new Dialog();
            dialog.setHeaderTitle(I18n.t("Progression de l'ordre") + " #"
                + row.get("id") + " — " + row.get("product_code"));
            dialog.setWidth("80vw");
            dialog.add(new VerticalLayout(
                new H3(row.get("target_quantity") + " " + row.get("unit")
                    + " " + I18n.t("à produire")), steps));
            dialog.open();
        }

    private void loadTasks() {
        tasksGrid.setItems(DatabaseManager.query("""
            SELECT t.task_id, t.status, p.code AS product_code,
                   op.description AS operation_description,
                   CONCAT(u.first_name, ' ', u.name) AS operator_name,
                   CONCAT(m.type, ' (#', m.id, ')') AS machine_name
            FROM task t
            JOIN specialized_goal sg ON sg.id = t.specialized_goal_id
            JOIN general_goal g ON g.id = sg.general_goal_id
            LEFT JOIN product p ON p.id = g.product_id
            JOIN operation op ON op.id = t.operation_id
            JOIN operator o ON o.id = t.operator_id
            JOIN app_user u ON u.id = o.user_id
            JOIN machine m ON m.id = t.machine_id
            WHERE t.status IN ('PENDING', 'IN_PROGRESS')
            ORDER BY CASE t.status WHEN 'IN_PROGRESS' THEN 0 ELSE 1 END, t.id
            """));
    }
}