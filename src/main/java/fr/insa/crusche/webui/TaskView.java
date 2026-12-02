package fr.insa.crusche.webui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Route;
import fr.ascol.database.DatabaseManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Route(value = "tache", layout = MainLayout.class)
public class TaskView extends VerticalLayout implements BeforeEnterObserver {

    private final Grid<Map<String, Object>> grid = new Grid<>();
    private final SessionService sessionService = SessionService.getInstance();
    private Button requestTaskButton;
    private Button pauseButton;
    private Button resumeButton;
    private List<Map<String, Object>> loadedRows = List.of();
    private Tab activeTab;
    private Tab historyTab;

    public TaskView() {
        setSizeFull();
        setPadding(true);
        setSpacing(true);

        H2 title = new H2(I18n.t(sessionService.canManageWorkshop() ? "Tâches" : "Mon travail"));
        title.getStyle().set("margin", "0");

        Button refreshButton = new Button(I18n.t("Actualiser"), e -> loadData());
        refreshButton.addThemeVariants(ButtonVariant.LUMO_SMALL);
        HorizontalLayout toolbar = new HorizontalLayout(refreshButton);
        if (!sessionService.canManageWorkshop()) {
            requestTaskButton = new Button(I18n.t("Demander une tâche"), e -> requestNextTask());
            requestTaskButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            pauseButton = new Button(I18n.t("Partir en pause"), e -> pauseOperator());
            resumeButton = new Button(I18n.t("Reprendre le travail"), e -> resumeOperator());
            resumeButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            toolbar.add(requestTaskButton, pauseButton, resumeButton);
            refreshWorkerActions();
        }
        if (sessionService.canManageWorkshop()) {
            add(title, toolbar, grid);
        } else {
            activeTab = new Tab(I18n.t("À faire"));
            historyTab = new Tab(I18n.t("Historique"));
            Tabs tabs = new Tabs(activeTab, historyTab);
            tabs.addSelectedChangeListener(event -> applyTaskFilter(event.getSelectedTab()));
            add(title, new H3(I18n.t("Vos tâches et votre prochaine action")), toolbar, tabs, grid);
        }
        setFlexGrow(1, grid);
        configureGrid();
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        loadData();
    }

    private void configureGrid() {
        grid.setSizeFull();
        Grid.Column<Map<String, Object>> taskIdColumn = grid.addColumn(row -> row.get("task_id"))
            .setHeader(I18n.t("Tâche")).setAutoWidth(true);
        grid.addColumn(row -> row.get("product_code")).setHeader(I18n.t("Produit")).setAutoWidth(true);
        grid.addColumn(row -> row.get("step")).setHeader(I18n.t("Étape")).setAutoWidth(true);
        grid.addColumn(row -> row.get("operation_description"))
                .setHeader(I18n.t("Opération")).setAutoWidth(true);
        Grid.Column<Map<String, Object>> pieceColumn = grid.addColumn(row -> row.get("piece_ref"))
                .setHeader(I18n.t("Pièce")).setAutoWidth(true);
        Grid.Column<Map<String, Object>> locationColumn = grid.addColumn(row -> row.get("storage_name"))
                .setHeader(I18n.t("Emplacement")).setAutoWidth(true);
        grid.addColumn(row -> row.get("machine_name")).setHeader(I18n.t("Machine")).setAutoWidth(true);
        grid.addColumn(row -> row.get("status")).setHeader(I18n.t("Statut")).setAutoWidth(true);
        if (sessionService.canManageWorkshop()) {
            grid.addColumn(row -> row.get("operator_name"))
                    .setHeader(I18n.t("Opérateur")).setAutoWidth(true);
        } else {
            taskIdColumn.setVisible(false);
            pieceColumn.setVisible(false);
            locationColumn.setVisible(false);
        }
        grid.addComponentColumn(this::createActions)
                .setHeader(I18n.t("Actions")).setAutoWidth(true);
    }

    private HorizontalLayout createActions(Map<String, Object> row) {
        int id = ((Number) row.get("id")).intValue();
        String status = String.valueOf(row.get("status"));
        Button start = new Button(I18n.t("Démarrer"), e -> updateStatus(id, "IN_PROGRESS"));
        start.setEnabled(sessionService.canManageWorkshop() && "PENDING".equals(status));
        Button finish = new Button(I18n.t("Terminer"), e -> updateStatus(id, "COMPLETED"));
        finish.setEnabled("IN_PROGRESS".equals(status));
        finish.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        return new HorizontalLayout(start, finish);
    }

    private void updateStatus(int id, String status) {
        if (!"IN_PROGRESS".equals(status) && !"COMPLETED".equals(status)) {
            throw new IllegalArgumentException("Unsupported task status: " + status);
        }
        if ("IN_PROGRESS".equals(status)
                && !"AVAILABLE".equals(getCurrentOperatorStatus())) {
            Notification.show(I18n.t("Reprenez le travail avant de démarrer une tâche"));
            return;
        }

        try (Connection connection = DatabaseManager.getConnection()) {
            connection.setAutoCommit(false);
            try {
                Map<String, Object> assignment = lockTask(connection, id);
                if (assignment == null) {
                    connection.rollback();
                    Notification.show(I18n.t("Tâche introuvable"));
                    return;
                }
                String previousStatus = String.valueOf(assignment.get("status"));
                if (("IN_PROGRESS".equals(status) && !"PENDING".equals(previousStatus))
                        || ("COMPLETED".equals(status) && !"IN_PROGRESS".equals(previousStatus))) {
                    connection.rollback();
                    Notification.show(I18n.t("Le statut de cette tâche a changé. Actualisez la page."));
                    loadData();
                    return;
                }
                if ("COMPLETED".equals(status) && !sessionService.canManageWorkshop()
                        && ((Number) assignment.get("operator_id")).intValue()
                            != sessionService.getCurrentUserId()) {
                    connection.rollback();
                    Notification.show(I18n.t("Vous ne pouvez pas terminer cette tâche."));
                    return;
                }

                Timestamp now = new Timestamp(System.currentTimeMillis());
                if ("IN_PROGRESS".equals(status)) {
                    updateWithinTransaction(connection, """
                        UPDATE task SET status = 'IN_PROGRESS', start_date = COALESCE(start_date, ?)
                        WHERE id = ?
                        """, now, id);
                    updateWithinTransaction(connection,
                        "UPDATE machine SET status = 'OCCUPIED' WHERE id = ?",
                        assignment.get("machine_id"));
                    updateWithinTransaction(connection,
                        "UPDATE operator SET status = 'OCCUPIED' WHERE id = ?",
                        assignment.get("operator_id"));
                } else {
                    updateWithinTransaction(connection, """
                        UPDATE task SET status = 'COMPLETED', end_date = ? WHERE id = ?
                        """, now, id);
                    updateWithinTransaction(connection,
                        "UPDATE machine SET status = 'AVAILABLE' WHERE id = ?",
                        assignment.get("machine_id"));
                    updateWithinTransaction(connection,
                        "UPDATE operator SET status = 'AVAILABLE' WHERE id = ?",
                        assignment.get("operator_id"));
                    advancePiece(connection, assignment);
                    updateWithinTransaction(connection, """
                        UPDATE specialized_goal sg
                        JOIN general_goal g ON g.id = sg.general_goal_id
                        SET sg.status = 'ACHIEVED'
                        WHERE sg.id = ? AND (
                            SELECT COUNT(*) FROM task completed_tasks
                            WHERE completed_tasks.specialized_goal_id = sg.id
                              AND completed_tasks.status = 'COMPLETED'
                        ) >= g.target_quantity
                        """, assignment.get("specialized_goal_id"));
                    recordProducedStock(connection, assignment, id);
                    updateWithinTransaction(connection, """
                        UPDATE general_goal g
                        SET g.status = 'ACHIEVED'
                        WHERE g.id = ? AND NOT EXISTS (
                            SELECT 1 FROM specialized_goal sg
                            WHERE sg.general_goal_id = g.id AND sg.status <> 'ACHIEVED'
                        )
                        """, assignment.get("general_goal_id"));
                }
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            }
        } catch (SQLException | RuntimeException exception) {
            Notification.show(exception.getMessage() == null
                ? I18n.t("Impossible de mettre à jour la tâche") : exception.getMessage());
            return;
        }
        refreshWorkerActions();
        loadData();
    }

    private Map<String, Object> lockTask(Connection connection, int taskId) throws SQLException {
        try (PreparedStatement query = connection.prepareStatement("""
                SELECT t.status, t.operator_id, t.machine_id, t.piece_id, t.operation_id,
                       t.specialized_goal_id, sg.general_goal_id, g.product_id,
                       g.output_storage_location_id, op.routing_id, op.sequence_order
                       , g.workshop_id, pce.storage_location_id AS piece_storage_location_id,
                       pce.current_operation_id AS piece_current_operation_id,
                       pce.product_id AS piece_product_id
                FROM task t
                JOIN specialized_goal sg ON sg.id = t.specialized_goal_id
                JOIN general_goal g ON g.id = sg.general_goal_id
                JOIN operation op ON op.id = t.operation_id
                LEFT JOIN piece pce ON pce.id = t.piece_id
                WHERE t.id = ? FOR UPDATE
                """)) {
            query.setInt(1, taskId);
            try (ResultSet result = query.executeQuery()) {
                if (!result.next()) {
                    return null;
                }
                Map<String, Object> assignment = new java.util.HashMap<>();
                for (String column : List.of("status", "operator_id", "machine_id", "piece_id",
                        "operation_id", "specialized_goal_id", "general_goal_id", "product_id",
                        "output_storage_location_id", "routing_id", "sequence_order", "workshop_id",
                        "piece_storage_location_id", "piece_current_operation_id", "piece_product_id")) {
                    assignment.put(column, result.getObject(column));
                }
                return assignment;
            }
        }
    }

    private void recordProducedStock(Connection connection, Map<String, Object> assignment,
                                     int taskId) throws SQLException {
        int routingId = ((Number) assignment.get("routing_id")).intValue();
        List<Map<String, Object>> lastOperations = DatabaseManager.query("""
            SELECT MAX(sequence_order) AS last_order FROM operation WHERE routing_id = ?
            """, routingId);
        Object lastOrder = lastOperations.get(0).get("last_order");
        if (lastOrder == null || ((Number) lastOrder).intValue()
                != ((Number) assignment.get("sequence_order")).intValue()) {
            return;
        }
        int locationId;
        if (assignment.get("output_storage_location_id") != null) {
            locationId = ((Number) assignment.get("output_storage_location_id")).intValue();
        } else {
            try (PreparedStatement location = connection.prepareStatement("""
                    SELECT MIN(id) FROM storage_location WHERE workshop_id = ?
                    """)) {
                location.setObject(1, assignment.get("workshop_id"));
                try (ResultSet result = location.executeQuery()) {
                    result.next();
                    int defaultLocation = result.getInt(1);
                    if (result.wasNull()) {
                        throw new IllegalStateException(
                            I18n.t("Aucun emplacement n'est configuré pour le stock de sortie"));
                    }
                    locationId = defaultLocation;
                }
            }
        }
        String reference = "Task " + taskId;
        try (PreparedStatement existing = connection.prepareStatement("""
                SELECT id FROM stock_movement
                WHERE movement_type = 'PRODUCTION' AND reference = ?
                """)) {
            existing.setString(1, reference);
            try (ResultSet result = existing.executeQuery()) {
                if (result.next()) {
                    return;
                }
            }
        }
        InventoryService.changeStock(connection,
            ((Number) assignment.get("product_id")).intValue(),
            locationId,
            1, "PRODUCTION", reference);
    }

    private void addWorkerStatusAction(HorizontalLayout toolbar) {
        refreshWorkerActions();
    }

    private void refreshWorkerActions() {
        if (requestTaskButton == null) {
            return;
        }
        String status = getCurrentOperatorStatus();
        requestTaskButton.setEnabled("AVAILABLE".equals(status));
        pauseButton.setEnabled("AVAILABLE".equals(status));
        resumeButton.setVisible("PAUSED".equals(status));
        resumeButton.setEnabled("PAUSED".equals(status));
    }

    private String getCurrentOperatorStatus() {
        List<Map<String, Object>> rows = DatabaseManager.query("""
            SELECT o.status
            FROM operator o
            WHERE o.user_id = ?
            """, sessionService.getCurrentUserId());
        return rows.isEmpty() ? "OFFLINE" : String.valueOf(rows.get(0).get("status"));
    }

    private void pauseOperator() {
        List<Map<String, Object>> activeTasks = DatabaseManager.query("""
            SELECT t.id
            FROM task t
            JOIN operator o ON o.id = t.operator_id
            WHERE o.user_id = ? AND t.status = 'IN_PROGRESS'
            """, sessionService.getCurrentUserId());
        if (!activeTasks.isEmpty()) {
            Notification.show(I18n.t("Terminez la tâche en cours avant la pause"));
            return;
        }
        updateOperatorStatus("PAUSED");
        refreshWorkerActions();
        loadData();
    }

    private void resumeOperator() {
        if (!"PAUSED".equals(getCurrentOperatorStatus())) {
            return;
        }
        updateOperatorStatus("AVAILABLE");
        refreshWorkerActions();
        loadData();
    }

    private void requestNextTask() {
        if (!"AVAILABLE".equals(getCurrentOperatorStatus())) {
            Notification.show(I18n.t("Reprenez le travail avant de demander une tâche"));
            return;
        }

        String taskId = "TASK-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        Timestamp now = new Timestamp(System.currentTimeMillis());
        try (Connection connection = DatabaseManager.getConnection()) {
            connection.setAutoCommit(false);
            try {
                String selectionSql = """
                    SELECT sg.id AS specialized_goal_id, op.id AS operation_id, m.id AS machine_id,
                           o.id AS operator_id,
                           CASE WHEN g.output_storage_location_id IS NULL THEN p.id ELSE NULL END AS piece_id,
                           p.product_id AS piece_product_id,
                           p.storage_location_id AS piece_storage_location_id,
                           p.current_operation_id AS piece_current_operation_id,
                           g.routing_id, g.product_id, g.id AS general_goal_id,
                           g.output_storage_location_id,
                           (op.sequence_order = (
                               SELECT MIN(first_operation.sequence_order)
                               FROM operation first_operation
                               WHERE first_operation.routing_id = g.routing_id
                           )) AS is_first_operation
                    FROM specialized_goal sg
                    JOIN general_goal g ON g.id = sg.general_goal_id
                    JOIN operation op ON op.id = sg.operation_id
                    JOIN machine_capability mc ON mc.capability_id = op.capability_id
                    JOIN machine m ON m.id = mc.machine_id
                    LEFT JOIN piece p ON g.output_storage_location_id IS NULL
                        AND p.product_id = COALESCE(op.required_product_id, g.product_id)
                        AND p.status = 'AVAILABLE'
                        AND p.storage_location_id IS NOT NULL
                        AND (p.routing_id = g.routing_id OR p.routing_id IS NULL)
                        AND (p.current_operation_id = op.id OR (
                            p.current_operation_id IS NULL
                            AND op.sequence_order = (
                                SELECT MIN(first_operation.sequence_order)
                                FROM operation first_operation
                                WHERE first_operation.routing_id = g.routing_id
                            )
                        ))
                    JOIN operator_machine om ON om.machine_id = m.id
                    JOIN operator o ON o.id = om.operator_id
                    JOIN app_user u ON u.id = o.user_id
                    WHERE u.id = ?
                      AND o.status = 'AVAILABLE'
                      AND g.status = 'IN_PROGRESS'
                      AND sg.status = 'IN_PROGRESS'
                      AND (
                          SELECT COUNT(*) FROM task sg_tasks
                          WHERE sg_tasks.specialized_goal_id = sg.id
                      ) < g.target_quantity
                      AND (g.output_storage_location_id IS NOT NULL OR p.id IS NOT NULL)
                      AND NOT EXISTS (
                          SELECT 1
                          FROM specialized_goal previous_goal
                          JOIN operation previous_operation
                              ON previous_operation.id = previous_goal.operation_id
                          WHERE previous_goal.general_goal_id = sg.general_goal_id
                            AND previous_operation.sequence_order < op.sequence_order
                            AND (
                                SELECT COUNT(*) FROM task previous_tasks
                                WHERE previous_tasks.specialized_goal_id = previous_goal.id
                                  AND previous_tasks.status = 'COMPLETED'
                            ) < g.target_quantity
                      )
                      AND (p.id IS NULL OR NOT EXISTS (
                          SELECT 1 FROM task piece_task
                          WHERE piece_task.piece_id = p.id
                            AND piece_task.status IN ('PENDING', 'IN_PROGRESS')
                      ))
                      AND m.status IN ('AVAILABLE', 'OPERATIONAL')
                      AND NOT EXISTS (
                          SELECT 1 FROM task active_task
                          WHERE active_task.machine_id = m.id
                            AND active_task.status IN ('PENDING', 'IN_PROGRESS')
                      )
                    ORDER BY m.hourly_cost ASC, m.id ASC, sg.id ASC
                    LIMIT 1
                    FOR UPDATE
                    """;
                Map<String, Object> assignment;
                try (PreparedStatement selection = connection.prepareStatement(selectionSql)) {
                    selection.setInt(1, sessionService.getCurrentUserId());
                    try (ResultSet result = selection.executeQuery()) {
                        if (!result.next()) {
                            connection.rollback();
                            Notification.show(I18n.t("Aucune tâche disponible pour le moment"));
                            return;
                        }
                        assignment = new java.util.HashMap<>();
                        for (String column : List.of("specialized_goal_id", "operation_id",
                                "machine_id", "operator_id", "piece_id", "routing_id",
                                "product_id", "general_goal_id", "output_storage_location_id",
                                "piece_product_id", "piece_storage_location_id",
                                "piece_current_operation_id")) {
                            assignment.put(column, result.getObject(column));
                        }
                        assignment.put("is_first_operation", result.getBoolean("is_first_operation"));
                    }
                }

                if (Boolean.TRUE.equals(assignment.get("is_first_operation"))
                        && assignment.get("output_storage_location_id") != null) {
                    InventoryService.consumeBillOfMaterials(connection,
                        ((Number) assignment.get("product_id")).intValue(), 1,
                        "Production order " + assignment.get("general_goal_id"));
                } else if (assignment.get("piece_id") != null
                        && assignment.get("piece_current_operation_id") == null
                        && assignment.get("piece_storage_location_id") != null) {
                    InventoryService.changeStock(connection,
                        ((Number) assignment.get("piece_product_id")).intValue(),
                        ((Number) assignment.get("piece_storage_location_id")).intValue(),
                        -1, "CONSUMPTION", "Task " + taskId);
                }

                try (PreparedStatement insert = connection.prepareStatement("""
                    INSERT INTO task
                        (task_id, start_date, status, operator_id, machine_id, operation_id,
                         specialized_goal_id, piece_id)
                    VALUES (?, ?, 'IN_PROGRESS', ?, ?, ?, ?, ?)
                    """)) {
                    insert.setString(1, taskId);
                    insert.setTimestamp(2, now);
                    insert.setInt(3, ((Number) assignment.get("operator_id")).intValue());
                    insert.setInt(4, ((Number) assignment.get("machine_id")).intValue());
                    insert.setInt(5, ((Number) assignment.get("operation_id")).intValue());
                    insert.setInt(6, ((Number) assignment.get("specialized_goal_id")).intValue());
                    insert.setObject(7, assignment.get("piece_id"));
                    insert.executeUpdate();
                }
                if (assignment.get("piece_id") != null) {
                    updateWithinTransaction(connection,
                        "UPDATE piece SET status = 'IN_TRANSFORMATION', routing_id = ?, "
                            + "current_operation_id = ? WHERE id = ?",
                        assignment.get("routing_id"), assignment.get("operation_id"),
                        assignment.get("piece_id"));
                }
                updateWithinTransaction(connection, "UPDATE machine SET status = 'OCCUPIED' WHERE id = ?",
                    assignment.get("machine_id"));
                updateWithinTransaction(connection, "UPDATE operator SET status = 'OCCUPIED' WHERE id = ?",
                    assignment.get("operator_id"));
                connection.commit();
                Notification.show(I18n.t("Tâche attribuée"));
                refreshWorkerActions();
                loadData();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                if (exception instanceof IllegalStateException
                        || exception instanceof IllegalArgumentException) {
                    Notification.show(exception.getMessage());
                    return;
                }
                throw exception;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException(I18n.t("Impossible de demander une tâche"), exception);
        }
    }

    private void updateWithinTransaction(Connection connection, String sql, Object... values)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int index = 0; index < values.length; index++) {
                statement.setObject(index + 1, values[index]);
            }
            statement.executeUpdate();
        }
    }

    private void advancePiece(Connection connection, Map<String, Object> assignment)
            throws SQLException {
        if (assignment.get("piece_id") == null) {
            return;
        }
        Object nextOperationId = null;
        try (PreparedStatement query = connection.prepareStatement("""
                SELECT next_operation.id
                FROM piece current_piece
                JOIN operation current_operation
                    ON current_operation.id = current_piece.current_operation_id
                JOIN operation next_operation
                    ON next_operation.routing_id = current_operation.routing_id
                   AND next_operation.sequence_order > current_operation.sequence_order
                WHERE current_piece.id = ?
                ORDER BY next_operation.sequence_order, next_operation.id
                LIMIT 1
                """)) {
            query.setObject(1, assignment.get("piece_id"));
            try (ResultSet result = query.executeQuery()) {
                if (result.next()) {
                    nextOperationId = result.getObject("id");
                }
            }
        }
        if (nextOperationId == null) {
            updateWithinTransaction(connection, """
                UPDATE piece SET status = 'COMPLETED', current_operation_id = NULL WHERE id = ?
                """, assignment.get("piece_id"));
        } else {
            updateWithinTransaction(connection, """
                UPDATE piece SET status = 'AVAILABLE', current_operation_id = ? WHERE id = ?
                """, nextOperationId, assignment.get("piece_id"));
        }
    }

    private void updateOperatorStatus(String status) {
        DatabaseManager.update("""
            UPDATE operator SET status = ?
            WHERE user_id = ?
            """, status, sessionService.getCurrentUserId());
    }

    private void loadData() {
        String baseSql = """
            SELECT t.id, t.task_id, t.status, t.start_date, t.end_date,
                   sg.step, p.code AS product_code,
                   op.description AS operation_description,
                   pce.piece_ref,
                   sl.name AS storage_name,
                   CONCAT(m.type, ' (#', m.id, ')') AS machine_name,
                   CONCAT(u.first_name, ' ', u.name) AS operator_name
            FROM task t
            JOIN specialized_goal sg ON sg.id = t.specialized_goal_id
            JOIN general_goal g ON g.id = sg.general_goal_id
            LEFT JOIN product p ON p.id = g.product_id
            JOIN operation op ON op.id = t.operation_id
            LEFT JOIN piece pce ON pce.id = t.piece_id
            LEFT JOIN storage_location sl ON sl.id = pce.storage_location_id
            JOIN machine m ON m.id = t.machine_id
            JOIN operator o ON o.id = t.operator_id
            JOIN app_user u ON u.id = o.user_id
            """;
        List<Map<String, Object>> rows;
        if (sessionService.canManageWorkshop()) {
            rows = DatabaseManager.query(baseSql + " ORDER BY t.status, t.id");
        } else {
            rows = DatabaseManager.query(baseSql
                    + " WHERE o.user_id = ? ORDER BY t.status, t.id",
                    sessionService.getCurrentUserId());
        }
        loadedRows = rows;
        if (sessionService.canManageWorkshop()) {
            grid.setItems(loadedRows);
        } else {
            applyTaskFilter(activeTab);
        }
    }

    private void applyTaskFilter(Tab selectedTab) {
        if (selectedTab == historyTab) {
            grid.setItems(loadedRows.stream()
                .filter(row -> "COMPLETED".equals(row.get("status"))).toList());
        } else {
            grid.setItems(loadedRows.stream()
                .filter(row -> !"COMPLETED".equals(row.get("status"))).toList());
        }
    }
}
