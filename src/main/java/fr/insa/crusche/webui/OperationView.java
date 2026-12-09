package fr.insa.crusche.webui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.NumberField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Route;
import fr.ascol.database.DatabaseManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Route(value = "operations", layout = MainLayout.class)
public class OperationView extends VerticalLayout implements BeforeEnterObserver {

    private final ComboBox<Map<String, Object>> routing = new ComboBox<>();
    private final Grid<Map<String, Object>> grid = new Grid<>();
    private final List<Map<String, Object>> products = DatabaseManager.query("""
        SELECT id, code, description, unit
        FROM product
        ORDER BY code
        """);
    private final List<Map<String, Object>> outputProducts = DatabaseManager.query("""
        SELECT id, code, description, unit
        FROM product
        WHERE product_type IN ('INTERMEDIATE', 'FINISHED')
        ORDER BY code
        """);

    public OperationView() {
        this(null);
    }

    public OperationView(Integer productId) {
        setSizeFull();
        setPadding(true);
        setSpacing(true);

        H2 title = new H2(I18n.t("Étapes de fabrication"));
        routing.setLabel(I18n.t("Gamme"));
        routing.setItemLabelGenerator(row -> String.valueOf(row.get("routing_ref")));
        if (productId == null) {
            routing.setItems(DatabaseManager.query(
                "SELECT id, routing_ref FROM routing ORDER BY routing_ref"));
        } else {
            routing.setItems(DatabaseManager.query(
                "SELECT id, routing_ref FROM routing WHERE product_id = ? ORDER BY routing_ref",
                productId));
        }
        routing.addValueChangeListener(event -> loadData());

        Button add = new Button(I18n.t("Ajouter une étape"), event -> openDialog(null));
        add.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        add.setEnabled(SessionService.getInstance().canManageWorkshop());

        grid.addColumn(row -> row.get("sequence_order"))
            .setHeader(I18n.t("Ordre")).setAutoWidth(true);
        grid.addColumn(row -> row.get("description"))
            .setHeader(I18n.t("Opération")).setFlexGrow(1);
        grid.addColumn(row -> row.get("input_summary"))
            .setHeader(I18n.t("Entrées par cycle")).setFlexGrow(1);
        grid.addColumn(row -> row.get("output_summary"))
            .setHeader(I18n.t("Résultats par cycle")).setFlexGrow(1);
        grid.addColumn(row -> row.get("capability_name"))
            .setHeader(I18n.t("Compétence requise")).setAutoWidth(true);
        grid.addColumn(row -> row.get("machine_options"))
            .setHeader(I18n.t("Machines compatibles")).setFlexGrow(1);
        grid.addColumn(row -> row.get("duration"))
            .setHeader(I18n.t("Durée")).setAutoWidth(true);
        grid.addComponentColumn(row -> new HorizontalLayout(
            new Button("↑", event -> move(row, -1)),
            new Button("↓", event -> move(row, 1)),
            new Button(I18n.t("Modifier"), event -> openDialog(row)),
            new Button(I18n.t("Supprimer"), event -> delete(row))
        )).setHeader(I18n.t("Actions")).setAutoWidth(true);
        grid.setSizeFull();

        add(title, new HorizontalLayout(routing, add), grid);
        setFlexGrow(1, grid);
        if (!routing.getListDataView().getItems().toList().isEmpty()) {
            routing.setValue(routing.getListDataView().getItems().toList().get(0));
        }
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        String routingId = event.getLocation().getQueryParameters().getParameters()
            .getOrDefault("routing", List.of()).stream().findFirst().orElse(null);
        if (routingId == null) {
            return;
        }
        routing.getListDataView().getItems().filter(row ->
            String.valueOf(row.get("id")).equals(routingId))
            .findFirst().ifPresent(routing::setValue);
    }

    public void selectRouting(int routingId) {
        routing.getListDataView().getItems()
            .filter(row -> ((Number) row.get("id")).intValue() == routingId)
            .findFirst().ifPresent(routing::setValue);
    }

    private void loadData() {
        if (routing.getValue() == null) {
            grid.setItems(List.of());
            return;
        }
        grid.setItems(DatabaseManager.query("""
            SELECT o.id, o.sequence_order, o.description, o.duration,
                   c.name AS capability_name,
                   (SELECT GROUP_CONCAT(
                       CONCAT(p.code, ' × ', oi.quantity_per_run, ' ', p.unit)
                       ORDER BY p.code SEPARATOR ', ')
                    FROM operation_input oi
                    JOIN product p ON p.id = oi.product_id
                    WHERE oi.operation_id = o.id) AS input_summary,
                   (SELECT GROUP_CONCAT(
                       CONCAT(p.code, ' × ', oo.quantity_per_run, ' ', p.unit)
                       ORDER BY p.code SEPARATOR ', ')
                    FROM operation_output oo
                    JOIN product p ON p.id = oo.product_id
                    WHERE oo.operation_id = o.id) AS output_summary,
                   (SELECT GROUP_CONCAT(
                       CONCAT(m.type, ' (#', m.id, ')')
                       ORDER BY m.hourly_cost, m.id SEPARATOR ', ')
                    FROM machine_capability mc
                    JOIN machine m ON m.id = mc.machine_id
                    WHERE mc.capability_id = o.capability_id
                      AND m.workshop_id = (
                          SELECT p.workshop_id
                          FROM routing r
                          JOIN product p ON p.id = r.product_id
                          WHERE r.id = o.routing_id
                      )
                    ) AS machine_options
            FROM operation o
            LEFT JOIN capability c ON c.id = o.capability_id
            WHERE o.routing_id = ?
            ORDER BY o.sequence_order, o.id
            """, routing.getValue().get("id")));
    }

    private void openDialog(Map<String, Object> row) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(row == null ? I18n.t("Ajouter une étape")
            : I18n.t("Modifier l'opération"));
        dialog.setWidth("min(900px, 95vw)");

        TextField reference = new TextField(I18n.t("Référence"));
        TextField description = new TextField(I18n.t("Opération"));
        NumberField order = new NumberField(I18n.t("Ordre"));
        NumberField duration = new NumberField(I18n.t("Durée"));
        ComboBox<Map<String, Object>> capability = new ComboBox<>(I18n.t("Compétence requise"));
        List<Map<String, Object>> capabilities = DatabaseManager.query(
            "SELECT id, name FROM capability ORDER BY name");
        capability.setItems(capabilities);
        capability.setItemLabelGenerator(item -> String.valueOf(item.get("name")));

        reference.setReadOnly(true);
        reference.setWidthFull();
        description.setWidthFull();
        order.setMin(1);
        order.setStep(1);
        duration.setMin(0);
        duration.setWidthFull();
        capability.setWidthFull();

        List<Map<String, Object>> inputLines = new ArrayList<>();
        List<Map<String, Object>> outputLines = new ArrayList<>();
        Grid<Map<String, Object>> inputs = createFlowGrid(
            I18n.t("Entrées par cycle"), inputLines);
        Grid<Map<String, Object>> outputs = createFlowGrid(
            I18n.t("Résultats par cycle"), outputLines);

        if (row != null) {
            reference.setValue("OP-" + String.format("%03d",
                ((Number) row.get("id")).intValue()));
            description.setValue(String.valueOf(row.get("description")));
            order.setValue(((Number) row.get("sequence_order")).doubleValue());
            duration.setValue(((Number) row.get("duration")).doubleValue());
            capabilities.stream()
                .filter(item -> item.get("name").equals(row.get("capability_name")))
                .findFirst().ifPresent(capability::setValue);
            inputLines.addAll(loadFlowLines("operation_input", row.get("id")));
            outputLines.addAll(loadFlowLines("operation_output", row.get("id")));
        } else {
            reference.setValue(generateReference());
            order.setValue((double) (grid.getListDataView().getItemCount() + 1));
            duration.setValue(0.0);
        }
        inputs.setItems(inputLines);
        outputs.setItems(outputLines);

        ComboBox<Map<String, Object>> inputProduct = createProductSelector(products);
        NumberField inputQuantity = createQuantityField(I18n.t("Quantité consommée par cycle"));
        Button addInput = new Button(I18n.t("Ajouter une entrée"),
            event -> addFlowLine(inputs, inputLines, inputProduct, inputQuantity));
        ComboBox<Map<String, Object>> outputProduct = createProductSelector(outputProducts);
        NumberField outputQuantity = createQuantityField(I18n.t("Quantité produite par cycle"));
        Button addOutput = new Button(I18n.t("Ajouter un résultat"),
            event -> addFlowLine(outputs, outputLines, outputProduct, outputQuantity));

        Button save = new Button(I18n.t("Enregistrer"), event -> {
            try {
                if (routing.getValue() == null || description.getValue().isBlank()
                        || capability.getValue() == null || order.getValue() == null
                        || duration.getValue() == null || inputLines.isEmpty()
                        || outputLines.isEmpty()) {
                    throw new IllegalArgumentException(I18n.t(
                        "Chaque étape doit avoir une compétence, au moins une entrée et un résultat."));
                }
                saveOperation(row, reference.getValue(), description.getValue().trim(),
                    order.getValue().intValue(), duration.getValue(),
                    capability.getValue().get("id"), inputLines, outputLines);
                dialog.close();
                loadData();
            } catch (RuntimeException exception) {
                Notification.show(exception.getMessage() == null
                    ? I18n.t("Données invalides") : exception.getMessage());
            }
        });
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        VerticalLayout content = new VerticalLayout(reference, description, order, duration,
            capability, new H3(I18n.t("Matières utilisées")), inputs,
            new HorizontalLayout(inputProduct, inputQuantity, addInput),
            new H3(I18n.t("Produits obtenus")), outputs,
            new HorizontalLayout(outputProduct, outputQuantity, addOutput),
            new HorizontalLayout(new Button(I18n.t("Annuler"), event -> dialog.close()), save));
        content.setPadding(false);
        content.setWidthFull();
        dialog.add(content);
        dialog.open();
    }

    private Grid<Map<String, Object>> createFlowGrid(String label, List<Map<String, Object>> lines) {
        Grid<Map<String, Object>> flowGrid = new Grid<>();
        flowGrid.setWidthFull();
        flowGrid.addColumn(row -> row.get("code")).setHeader(I18n.t("Produit")).setAutoWidth(true);
        flowGrid.addColumn(row -> row.get("quantity")).setHeader(label).setAutoWidth(true);
        flowGrid.addColumn(row -> row.get("unit")).setHeader(I18n.t("Unité")).setAutoWidth(true);
        flowGrid.addComponentColumn(row -> new Button(I18n.t("Retirer"),
            event -> {
                lines.remove(row);
                flowGrid.setItems(lines);
            })).setHeader(I18n.t("Actions")).setAutoWidth(true);
        return flowGrid;
    }

    private ComboBox<Map<String, Object>> createProductSelector(List<Map<String, Object>> options) {
        ComboBox<Map<String, Object>> selector = new ComboBox<>(I18n.t("Produit"));
        selector.setItems(options);
        selector.setItemLabelGenerator(item -> item.get("code") + " — "
            + item.get("description") + " (" + item.get("unit") + ")");
        selector.setWidth("360px");
        return selector;
    }

    private NumberField createQuantityField(String label) {
        NumberField quantity = new NumberField(label);
        quantity.setMin(0.001);
        quantity.setStep(0.1);
        quantity.setWidth("220px");
        return quantity;
    }

    private void addFlowLine(Grid<Map<String, Object>> flowGrid, List<Map<String, Object>> lines,
                             ComboBox<Map<String, Object>> product, NumberField quantity) {
        if (product.getValue() == null || quantity.getValue() == null || quantity.getValue() <= 0) {
            Notification.show(I18n.t("Sélectionnez un produit et une quantité positive."));
            return;
        }
        Map<String, Object> selected = product.getValue();
        if ("piece".equals(selected.get("unit"))
                && quantity.getValue() != Math.rint(quantity.getValue())) {
            Notification.show(I18n.t("Les quantités en pièces doivent être des nombres entiers."));
            return;
        }
        int productId = ((Number) selected.get("id")).intValue();
        Map<String, Object> line = new HashMap<>();
        line.put("product_id", productId);
        line.put("code", selected.get("code"));
        line.put("unit", selected.get("unit"));
        line.put("quantity", quantity.getValue());
        lines.removeIf(existing -> ((Number) existing.get("product_id")).intValue() == productId);
        lines.add(line);
        flowGrid.setItems(lines);
        product.clear();
        quantity.clear();
    }

    private List<Map<String, Object>> loadFlowLines(String table, Object operationId) {
        if (!"operation_input".equals(table) && !"operation_output".equals(table)) {
            throw new IllegalArgumentException("Unsupported operation flow table");
        }
        return DatabaseManager.query("""
            SELECT f.product_id, p.code, p.unit, f.quantity_per_run AS quantity
            FROM %s f
            JOIN product p ON p.id = f.product_id
            WHERE f.operation_id = ?
            ORDER BY p.code
            """.formatted(table), operationId);
    }

    private void saveOperation(Map<String, Object> row, String reference, String description,
                               int sequenceOrder, double duration, Object capabilityId,
                               List<Map<String, Object>> inputs, List<Map<String, Object>> outputs) {
        try (Connection connection = DatabaseManager.getConnection()) {
            connection.setAutoCommit(false);
            try {
                ensureRoutingEditable(connection,
                    ((Number) routing.getValue().get("id")).intValue());
                int operationId;
                if (row == null) {
                    try (PreparedStatement insert = connection.prepareStatement("""
                            INSERT INTO operation
                                (operation_ref, description, equipment_id, duration, routing_id,
                                 capability_id, machine_id, sequence_order, required_product_id)
                            VALUES (?, ?, NULL, ?, ?, ?, NULL, ?, NULL)
                            """, PreparedStatement.RETURN_GENERATED_KEYS)) {
                        insert.setString(1, reference);
                        insert.setString(2, description);
                        insert.setDouble(3, duration);
                        insert.setObject(4, routing.getValue().get("id"));
                        insert.setObject(5, capabilityId);
                        insert.setInt(6, sequenceOrder);
                        insert.executeUpdate();
                        try (ResultSet keys = insert.getGeneratedKeys()) {
                            if (!keys.next()) {
                                throw new SQLException("No operation id was generated");
                            }
                            operationId = keys.getInt(1);
                        }
                    }
                } else {
                    operationId = ((Number) row.get("id")).intValue();
                    try (PreparedStatement update = connection.prepareStatement("""
                            UPDATE operation
                            SET description = ?, duration = ?, capability_id = ?,
                                machine_id = NULL, equipment_id = NULL, required_product_id = NULL,
                                sequence_order = ?
                            WHERE id = ? AND routing_id = ?
                            """)) {
                        update.setString(1, description);
                        update.setDouble(2, duration);
                        update.setObject(3, capabilityId);
                        update.setInt(4, sequenceOrder);
                        update.setInt(5, operationId);
                        update.setObject(6, routing.getValue().get("id"));
                        if (update.executeUpdate() != 1) {
                            throw new IllegalStateException(I18n.t("Opération introuvable"));
                        }
                    }
                }

                execute(connection, "DELETE FROM operation_input WHERE operation_id = ?", operationId);
                execute(connection, "DELETE FROM operation_output WHERE operation_id = ?", operationId);
                insertFlowLines(connection, "operation_input", operationId, inputs);
                insertFlowLines(connection, "operation_output", operationId, outputs);
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException(I18n.t("Impossible d'enregistrer l'étape"), exception);
        }
    }

    private void insertFlowLines(Connection connection, String table, int operationId,
                                 List<Map<String, Object>> lines) throws SQLException {
        if (!"operation_input".equals(table) && !"operation_output".equals(table)) {
            throw new IllegalArgumentException("Unsupported operation flow table");
        }
        try (PreparedStatement insert = connection.prepareStatement("""
                INSERT INTO %s (operation_id, product_id, quantity_per_run)
                VALUES (?, ?, ?)
                """.formatted(table))) {
            for (Map<String, Object> line : lines) {
                insert.setInt(1, operationId);
                insert.setObject(2, line.get("product_id"));
                insert.setDouble(3, ((Number) line.get("quantity")).doubleValue());
                insert.addBatch();
            }
            insert.executeBatch();
        }
    }

    private void execute(Connection connection, String sql, Object value) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, value);
            statement.executeUpdate();
        }
    }

    private String generateReference() {
        int next = DatabaseManager.query(
            "SELECT COALESCE(MAX(id), 0) + 1 AS next_ref FROM operation").get(0)
            .get("next_ref") instanceof Number number ? number.intValue() : 1;
        return "OP-" + String.format("%03d", next);
    }

    private void move(Map<String, Object> row, int direction) {
        List<Map<String, Object>> operations = grid.getListDataView().getItems().toList();
        int index = operations.indexOf(row);
        int targetIndex = index + direction;
        if (index < 0 || targetIndex < 0 || targetIndex >= operations.size()) {
            return;
        }
        Map<String, Object> neighbor = operations.get(targetIndex);
        int currentOrder = ((Number) row.get("sequence_order")).intValue();
        int neighborOrder = ((Number) neighbor.get("sequence_order")).intValue();
        try (Connection connection = DatabaseManager.getConnection()) {
            connection.setAutoCommit(false);
            try {
                ensureRoutingEditable(connection,
                    ((Number) routing.getValue().get("id")).intValue());
                updateOrder(connection, row.get("id"), neighborOrder);
                updateOrder(connection, neighbor.get("id"), currentOrder);
                connection.commit();
                loadData();
            } catch (SQLException exception) {
                connection.rollback();
                throw exception;
            }
        } catch (SQLException exception) {
            Notification.show(I18n.t("Impossible de réordonner les étapes"));
        }
    }

    private void updateOrder(Connection connection, Object operationId, int sequenceOrder)
            throws SQLException {
        try (PreparedStatement update = connection.prepareStatement(
                "UPDATE operation SET sequence_order = ? WHERE id = ?")) {
            update.setInt(1, sequenceOrder);
            update.setObject(2, operationId);
            update.executeUpdate();
        }
    }

    private void ensureRoutingEditable(Connection connection, int routingId) throws SQLException {
        try (PreparedStatement query = connection.prepareStatement("""
                SELECT id
                FROM general_goal g
                WHERE routing_id = ? AND (
                    status = 'IN_PROGRESS'
                    OR EXISTS (
                        SELECT 1
                        FROM specialized_goal sg
                        JOIN task t ON t.specialized_goal_id = sg.id
                        WHERE sg.general_goal_id = g.id
                          AND t.status IN ('PENDING', 'IN_PROGRESS', 'SUSPENDED')
                    )
                )
                LIMIT 1
                FOR UPDATE
                """)) {
            query.setInt(1, routingId);
            try (ResultSet result = query.executeQuery()) {
                if (result.next()) {
                    throw new IllegalStateException(I18n.t(
                        "Terminez ou annulez les ordres actifs avant de modifier cette gamme."));
                }
            }
        }
    }

    private void delete(Map<String, Object> row) {
        try {
            List<Map<String, Object>> dependencies = DatabaseManager.query("""
                SELECT
                    (SELECT COUNT(*) FROM specialized_goal WHERE operation_id = ?) AS goals,
                    (SELECT COUNT(*) FROM task WHERE operation_id = ?) AS tasks,
                    (SELECT COUNT(*) FROM piece WHERE current_operation_id = ?) AS pieces
                """, row.get("id"), row.get("id"), row.get("id"));
            Map<String, Object> dependency = dependencies.get(0);
            long goals = ((Number) dependency.get("goals")).longValue();
            long tasks = ((Number) dependency.get("tasks")).longValue();
            long pieces = ((Number) dependency.get("pieces")).longValue();
            if (goals > 0 || tasks > 0 || pieces > 0) {
                Notification.show(I18n.t("Impossible de supprimer une opération utilisée"));
                return;
            }
            DatabaseManager.update("DELETE FROM operation WHERE id = ?", row.get("id"));
            loadData();
        } catch (RuntimeException exception) {
            Notification.show(I18n.t("Impossible de supprimer cette opération"));
        }
    }
}
