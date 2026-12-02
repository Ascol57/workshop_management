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
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.component.textfield.NumberField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouteAlias;
import fr.ascol.database.DatabaseManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Route(value = "stocks", layout = MainLayout.class)
@RouteAlias(value = "stockage", layout = MainLayout.class)
public class StorageView extends VerticalLayout implements BeforeEnterObserver {

    private final Grid<Map<String, Object>> stockGrid = new Grid<>();
    private final Grid<Map<String, Object>> movementsGrid = new Grid<>();
    private final Grid<Map<String, Object>> suggestionGrid = new Grid<>();
    private final Grid<Map<String, Object>> ordersGrid = new Grid<>();
    private final VerticalLayout content = new VerticalLayout();
    private final Tab stockTab = new Tab(I18n.t("Stock"));
    private final Tab purchasingTab = new Tab(I18n.t("Approvisionnement"));

    public StorageView() {
        setSizeFull();
        setPadding(true);
        setSpacing(true);

        H2 title = new H2(I18n.t("Stocks & approvisionnement"));
        title.getStyle().set("margin", "0");

        Tabs tabs = new Tabs(stockTab, purchasingTab);
        tabs.setWidthFull();
        tabs.addSelectedChangeListener(event -> showTab(event.getSelectedTab()));
        content.setPadding(false);
        content.setSizeFull();

        configureStockGrid();
        configurePurchasingGrids();
        add(title, tabs, content);
        setFlexGrow(1, content);
        showTab(stockTab);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (!SessionService.getInstance().canManageWorkshop()) {
            event.forwardTo("tache");
        }
    }

    private void configureStockGrid() {
        stockGrid.setSizeFull();
        stockGrid.addColumn(row -> row.get("code")).setHeader(I18n.t("Produit")).setAutoWidth(true);
        stockGrid.addColumn(row -> row.get("description")).setHeader(I18n.t("Description")).setFlexGrow(1);
        stockGrid.addColumn(row -> row.get("quantity")).setHeader(I18n.t("Quantité")).setAutoWidth(true);
        stockGrid.addColumn(row -> row.get("unit")).setHeader(I18n.t("Unité")).setAutoWidth(true);
        stockGrid.addColumn(row -> row.get("location_name"))
            .setHeader(I18n.t("Emplacement")).setAutoWidth(true);
        stockGrid.addComponentColumn(row -> new Button(I18n.t("Ajuster"),
            event -> openAdjustmentDialog(row))).setHeader(I18n.t("Actions")).setAutoWidth(true);
        movementsGrid.addColumn(row -> row.get("created_at"))
            .setHeader(I18n.t("Date")).setAutoWidth(true);
        movementsGrid.addColumn(row -> row.get("code"))
            .setHeader(I18n.t("Produit")).setAutoWidth(true);
        movementsGrid.addColumn(row -> row.get("location_name"))
            .setHeader(I18n.t("Emplacement")).setAutoWidth(true);
        movementsGrid.addColumn(row -> row.get("movement_type"))
            .setHeader(I18n.t("Mouvement")).setAutoWidth(true);
        movementsGrid.addColumn(row -> row.get("quantity"))
            .setHeader(I18n.t("Variation")).setAutoWidth(true);
        movementsGrid.addColumn(row -> row.get("reference"))
            .setHeader(I18n.t("Référence")).setFlexGrow(1);
    }

    private void configurePurchasingGrids() {
        suggestionGrid.addColumn(row -> row.get("code"))
            .setHeader(I18n.t("Matière première")).setAutoWidth(true);
        suggestionGrid.addColumn(row -> row.get("gross_need"))
            .setHeader(I18n.t("Besoin estimé")).setAutoWidth(true);
        suggestionGrid.addColumn(row -> row.get("available"))
            .setHeader(I18n.t("Stock disponible")).setAutoWidth(true);
        suggestionGrid.addColumn(row -> row.get("to_order"))
            .setHeader(I18n.t("À commander")).setAutoWidth(true);
        suggestionGrid.addComponentColumn(row -> new Button(I18n.t("Créer une commande"),
            event -> openOrderDialog(row))).setHeader(I18n.t("Actions")).setAutoWidth(true);

        ordersGrid.addColumn(row -> row.get("order_ref"))
            .setHeader(I18n.t("Commande")).setAutoWidth(true);
        ordersGrid.addColumn(row -> row.get("code"))
            .setHeader(I18n.t("Matière première")).setAutoWidth(true);
        ordersGrid.addColumn(row -> row.get("ordered_quantity"))
            .setHeader(I18n.t("Commandé")).setAutoWidth(true);
        ordersGrid.addColumn(row -> row.get("received_quantity"))
            .setHeader(I18n.t("Reçu")).setAutoWidth(true);
        ordersGrid.addColumn(row -> row.get("status")).setHeader(I18n.t("Statut")).setAutoWidth(true);
        ordersGrid.addComponentColumn(row -> {
            Button receive = new Button(I18n.t("Réceptionner"),
                event -> openReceiptDialog(row));
            receive.setEnabled(!"RECEIVED".equals(row.get("status"))
                && !"CANCELLED".equals(row.get("status")));
            return receive;
        }).setHeader(I18n.t("Actions")).setAutoWidth(true);
    }

    private void showTab(Tab tab) {
        content.removeAll();
        if (tab == stockTab) {
            Button addLocation = new Button(I18n.t("Ajouter un emplacement"),
                event -> openLocationDialog());
            Button refresh = new Button(I18n.t("Actualiser"), event -> loadStock());
            content.add(new HorizontalLayout(addLocation, refresh),
                new H3(I18n.t("Niveaux de stock")), stockGrid,
                new H3(I18n.t("Historique des mouvements")), movementsGrid);
            loadStock();
        } else {
            Button newOrder = new Button(I18n.t("Nouvelle commande"),
                event -> openOrderDialog(null));
            newOrder.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            Button refresh = new Button(I18n.t("Actualiser"), event -> loadPurchasing());
            content.add(new HorizontalLayout(newOrder, refresh),
                new H3(I18n.t("Suggestions calculées depuis les ordres actifs")),
                suggestionGrid, new H3(I18n.t("Commandes en cours")), ordersGrid);
            loadPurchasing();
        }
    }

    private void loadStock() {
        stockGrid.setItems(DatabaseManager.query("""
            SELECT p.id AS product_id, p.code, p.description, p.unit,
                   SUM(sm.quantity) AS quantity, sl.id AS location_id, sl.name AS location_name
            FROM product p
            JOIN storage_location sl ON sl.workshop_id = p.workshop_id
            JOIN stock_movement_detail sm
                ON sm.product_id = p.id AND sm.storage_location_id = sl.id
            GROUP BY p.id, p.code, p.description, p.unit, sl.id, sl.name
            HAVING SUM(sm.quantity) <> 0
            ORDER BY p.code, sl.name
            """));
        movementsGrid.setItems(DatabaseManager.query("""
            SELECT sm.created_at, sm.movement_type, sm.quantity,
                   COALESCE(sm.reference, po.order_ref) AS reference,
                   p.code, sl.name AS location_name
            FROM stock_movement_detail sm
            LEFT JOIN purchase_order_line pol ON pol.id = sm.purchase_order_line_id
            LEFT JOIN purchase_order po ON po.id = pol.purchase_order_id
            JOIN product p ON p.id = sm.product_id
            JOIN storage_location sl ON sl.id = sm.storage_location_id
            ORDER BY sm.created_at DESC, sm.id DESC
            LIMIT 100
            """));
    }

    private void loadPurchasing() {
        suggestionGrid.setItems(calculateSuggestions());
        ordersGrid.setItems(DatabaseManager.query("""
            SELECT po.id AS order_id, po.order_ref,
                   CASE
                       WHEN COALESCE(SUM(sm.quantity), 0) >= pol.ordered_quantity THEN 'RECEIVED'
                       WHEN COALESCE(SUM(sm.quantity), 0) > 0 THEN 'PARTIAL'
                       ELSE 'ORDERED'
                   END AS status,
                   pol.id AS line_id, pol.ordered_quantity,
                   COALESCE(SUM(sm.quantity), 0) AS received_quantity,
                   p.id AS product_id, p.code, p.unit
            FROM purchase_order po
            JOIN purchase_order_line pol ON pol.purchase_order_id = po.id
            JOIN product p ON p.id = pol.product_id
            LEFT JOIN stock_movement sm ON sm.purchase_order_line_id = pol.id
            WHERE po.cancelled_at IS NULL
            GROUP BY po.id, po.order_ref, pol.id, pol.ordered_quantity, p.id, p.code, p.unit
            HAVING COALESCE(SUM(sm.quantity), 0) < pol.ordered_quantity
            ORDER BY po.created_at DESC, po.id DESC
            """));
    }

    private List<Map<String, Object>> calculateSuggestions() {
        List<Map<String, Object>> goals = DatabaseManager.query("""
            SELECT g.product_id, GREATEST(g.target_quantity - COALESCE(
                CASE WHEN g.output_storage_location_id IS NOT NULL THEN (
                    SELECT COUNT(*)
                    FROM task t
                    JOIN specialized_goal sg ON sg.id = t.specialized_goal_id
                    JOIN operation op ON op.id = sg.operation_id
                    WHERE sg.general_goal_id = g.id
                      AND op.sequence_order = (
                          SELECT MIN(first_op.sequence_order)
                          FROM operation first_op WHERE first_op.routing_id = g.routing_id
                      )
                      AND t.status IN ('PENDING', 'IN_PROGRESS', 'COMPLETED')
                ) ELSE (
                    SELECT COUNT(*)
                    FROM task t
                    JOIN specialized_goal sg ON sg.id = t.specialized_goal_id
                    JOIN operation op ON op.id = sg.operation_id
                    WHERE sg.general_goal_id = g.id
                      AND op.sequence_order = (
                          SELECT MAX(last_op.sequence_order)
                          FROM operation last_op WHERE last_op.routing_id = g.routing_id
                      )
                      AND t.status = 'COMPLETED'
                ) END, 0), 0) AS remaining_quantity
            FROM general_goal g
            WHERE g.status = 'IN_PROGRESS' AND g.product_id IS NOT NULL
            """);
        Map<Integer, Map<Integer, Double>> components = new HashMap<>();
        for (Map<String, Object> row : DatabaseManager.query("""
            SELECT product_id, component_product_id, quantity
            FROM product_component
            """)) {
            int parentId = ((Number) row.get("product_id")).intValue();
            int componentId = ((Number) row.get("component_product_id")).intValue();
            double quantity = ((Number) row.get("quantity")).doubleValue();
            components.computeIfAbsent(parentId, ignored -> new HashMap<>())
                .put(componentId, quantity);
        }
        Map<Integer, Double> availableIntermediates = new HashMap<>();
        for (Map<String, Object> row : DatabaseManager.query("""
            SELECT p.id, COALESCE(SUM(sm.quantity), 0) AS quantity
            FROM product p
            LEFT JOIN stock_movement_detail sm ON sm.product_id = p.id
            WHERE p.product_type = 'INTERMEDIATE'
            GROUP BY p.id
            """)) {
            availableIntermediates.put(((Number) row.get("id")).intValue(),
                ((Number) row.get("quantity")).doubleValue());
        }
        Map<Integer, Double> grossNeeds = new HashMap<>();
        for (Map<String, Object> goal : goals) {
            int productId = ((Number) goal.get("product_id")).intValue();
            double quantity = ((Number) goal.get("remaining_quantity")).doubleValue();
            explodeRequirements(productId, quantity, true, components,
                availableIntermediates, new ArrayList<>(), grossNeeds);
        }

        List<Map<String, Object>> suggestions = new ArrayList<>();
        for (Map<String, Object> raw : DatabaseManager.query("""
            SELECT p.id, p.code, p.unit, COALESCE(SUM(sm.quantity), 0) AS available
            FROM product p
            LEFT JOIN stock_movement_detail sm ON sm.product_id = p.id
            WHERE p.product_type = 'RAW'
            GROUP BY p.id, p.code, p.unit
            ORDER BY p.code
            """)) {
            int productId = ((Number) raw.get("id")).intValue();
            double gross = grossNeeds.getOrDefault(productId, 0.0);
            double available = ((Number) raw.get("available")).doubleValue();
            double toOrder = Math.max(0, gross - available);
            if (toOrder > 0) {
                Map<String, Object> suggestion = new HashMap<>(raw);
                suggestion.put("gross_need", gross);
                suggestion.put("to_order", toOrder);
                suggestions.add(suggestion);
            }
        }
        return suggestions;
    }

    private void explodeRequirements(int productId, double quantity,
                                     boolean root,
                                     Map<Integer, Map<Integer, Double>> components,
                                     Map<Integer, Double> availableIntermediates,
                                     List<Integer> path, Map<Integer, Double> grossNeeds) {
        if (path.contains(productId)) {
            throw new IllegalStateException(I18n.t("Cycle détecté dans les nomenclatures"));
        }
        List<Integer> nextPath = new ArrayList<>(path);
        nextPath.add(productId);
        List<Map<String, Object>> product = DatabaseManager.query(
            "SELECT product_type FROM product WHERE id = ?", productId);
        String type = product.isEmpty() ? null : (String) product.get(0).get("product_type");
        if (!root && "RAW".equals(type)) {
            grossNeeds.merge(productId, quantity, Double::sum);
            return;
        }
        if (!root && "INTERMEDIATE".equals(type)) {
            double available = availableIntermediates.getOrDefault(productId, 0.0);
            double used = Math.min(available, quantity);
            availableIntermediates.put(productId, available - used);
            quantity -= used;
            if (quantity <= 0.0001) {
                return;
            }
        }
        Map<Integer, Double> children = components.getOrDefault(productId, Map.of());
        if (children.isEmpty()) {
            return;
        }
        for (Map.Entry<Integer, Double> child : children.entrySet()) {
            explodeRequirements(child.getKey(), quantity * child.getValue(), false,
                components, availableIntermediates, nextPath, grossNeeds);
        }
    }

    private void openAdjustmentDialog(Map<String, Object> row) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(I18n.t("Ajuster le stock"));
        double current = ((Number) row.get("quantity")).doubleValue();
        NumberField quantity = new NumberField(I18n.t("Nouvelle quantité"));
        quantity.setMin(0);
        quantity.setStep("piece".equals(row.get("unit")) ? 1 : 0.1);
        quantity.setValue(current);
        TextField reason = new TextField(I18n.t("Motif"));
        Button save = new Button(I18n.t("Enregistrer"), event -> {
            try {
                double target = requiredQuantity(quantity.getValue(), row.get("unit"));
                double delta = target - current;
                if (Math.abs(delta) > 0.0001) {
                    changeStock(((Number) row.get("product_id")).intValue(),
                        ((Number) row.get("location_id")).intValue(), delta,
                        "ADJUSTMENT", reason.getValue().trim());
                }
                dialog.close();
                loadStock();
            } catch (RuntimeException exception) {
                Notification.show(messageFor(exception));
            }
        });
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        dialog.add(new VerticalLayout(new H3(String.valueOf(row.get("code"))),
            quantity, reason, new HorizontalLayout(new Button(I18n.t("Annuler"),
                event -> dialog.close()), save)));
        dialog.open();
    }

    private void openOrderDialog(Map<String, Object> suggested) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(I18n.t("Créer une commande"));
        ComboBox<Map<String, Object>> product = new ComboBox<>(I18n.t("Matière première"));
        List<Map<String, Object>> rawProducts = DatabaseManager.query("""
            SELECT id, code, description, unit FROM product
            WHERE product_type = 'RAW' ORDER BY code
            """);
        product.setItems(rawProducts);
        product.setItemLabelGenerator(row -> row.get("code") + " — "
            + row.get("description") + " (" + row.get("unit") + ")");
        NumberField quantity = new NumberField(I18n.t("Quantité à commander"));
        quantity.setMin(0.001);
        quantity.setStep(0.1);
        if (suggested != null) {
            rawProducts.stream().filter(row -> row.get("id").toString()
                .equals(String.valueOf(suggested.get("id"))))
                .findFirst().ifPresent(product::setValue);
            quantity.setValue(((Number) suggested.get("to_order")).doubleValue());
        }
        product.addValueChangeListener(event -> {
            if (event.getValue() != null) {
                quantity.setStep("piece".equals(event.getValue().get("unit")) ? 1 : 0.1);
            }
        });
        Button save = new Button(I18n.t("Commander"), event -> {
            try {
                if (product.getValue() == null) {
                    throw new IllegalArgumentException(I18n.t("Sélectionnez une matière première"));
                }
                double amount = requiredQuantity(quantity.getValue(), product.getValue().get("unit"));
                createPurchaseOrder(((Number) product.getValue().get("id")).intValue(), amount);
                dialog.close();
                loadPurchasing();
                Notification.show(I18n.t("Commande enregistrée"));
            } catch (RuntimeException exception) {
                Notification.show(messageFor(exception));
            }
        });
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        dialog.add(new VerticalLayout(product, quantity,
            new HorizontalLayout(new Button(I18n.t("Annuler"), event -> dialog.close()), save)));
        dialog.open();
    }

    private void createPurchaseOrder(int productId, double amount) {
        String reference = "PO-" + UUID.randomUUID().toString().toUpperCase();
        try (Connection connection = DatabaseManager.getConnection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement product = connection.prepareStatement(
                        "SELECT product_type FROM product WHERE id = ? FOR UPDATE")) {
                    product.setInt(1, productId);
                    try (ResultSet result = product.executeQuery()) {
                        if (!result.next() || !"RAW".equals(result.getString("product_type"))) {
                            throw new IllegalArgumentException(
                                I18n.t("Seules les matières premières peuvent être commandées"));
                        }
                    }
                }
                int orderId;
                try (PreparedStatement insert = connection.prepareStatement(
                        "INSERT INTO purchase_order (order_ref) VALUES (?)",
                        PreparedStatement.RETURN_GENERATED_KEYS)) {
                    insert.setString(1, reference);
                    insert.executeUpdate();
                    try (ResultSet keys = insert.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("No purchase order id was generated");
                        }
                        orderId = keys.getInt(1);
                    }
                }
                try (PreparedStatement line = connection.prepareStatement("""
                        INSERT INTO purchase_order_line
                            (purchase_order_id, product_id, ordered_quantity)
                        VALUES (?, ?, ?)
                        """)) {
                    line.setInt(1, orderId);
                    line.setInt(2, productId);
                    line.setDouble(3, amount);
                    line.executeUpdate();
                }
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException(I18n.t("Impossible de créer la commande"), exception);
        }
    }

    private void openReceiptDialog(Map<String, Object> row) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(I18n.t("Réceptionner la commande"));
        double remaining = ((Number) row.get("ordered_quantity")).doubleValue()
            - ((Number) row.get("received_quantity")).doubleValue();
        NumberField amount = new NumberField(I18n.t("Quantité reçue"));
        amount.setMin(0.001);
        amount.setStep("piece".equals(row.get("unit")) ? 1 : 0.1);
        amount.setValue(remaining);
        ComboBox<Map<String, Object>> location = new ComboBox<>(I18n.t("Emplacement"));
        List<Map<String, Object>> locations = DatabaseManager.query(
            "SELECT id, name FROM storage_location ORDER BY name");
        location.setItems(locations);
        location.setItemLabelGenerator(item -> String.valueOf(item.get("name")));
        Button receive = new Button(I18n.t("Réceptionner"), event -> {
            try {
                if (location.getValue() == null) {
                    throw new IllegalArgumentException(I18n.t("Sélectionnez un emplacement"));
                }
                double received = requiredQuantity(amount.getValue(), row.get("unit"));
                if (received > remaining) {
                    throw new IllegalArgumentException(I18n.t(
                        "La quantité reçue dépasse le reste à recevoir"));
                }
                receiveOrderLine(((Number) row.get("line_id")).intValue(),
                    ((Number) row.get("order_id")).intValue(),
                    ((Number) location.getValue().get("id")).intValue(), received);
                dialog.close();
                loadPurchasing();
                loadStock();
            } catch (RuntimeException exception) {
                Notification.show(messageFor(exception));
            }
        });
        receive.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        dialog.add(new VerticalLayout(new H3(String.valueOf(row.get("code"))),
            amount, location, new HorizontalLayout(new Button(I18n.t("Annuler"),
                event -> dialog.close()), receive)));
        dialog.open();
    }

    private void receiveOrderLine(int lineId, int orderId, int locationId, double amount) {
        try (Connection connection = DatabaseManager.getConnection()) {
            connection.setAutoCommit(false);
            try {
                double ordered;
                int productId;
                try (PreparedStatement line = connection.prepareStatement("""
                        SELECT pol.product_id, pol.ordered_quantity
                        FROM purchase_order_line pol
                        JOIN purchase_order po ON po.id = pol.purchase_order_id
                        WHERE pol.id = ? AND pol.purchase_order_id = ?
                          AND po.cancelled_at IS NULL
                        FOR UPDATE
                        """)) {
                    line.setInt(1, lineId);
                    line.setInt(2, orderId);
                    try (ResultSet result = line.executeQuery()) {
                        if (!result.next()) {
                            throw new IllegalArgumentException(I18n.t("Commande introuvable"));
                        }
                        productId = result.getInt("product_id");
                        ordered = result.getDouble("ordered_quantity");
                    }
                }
                double received;
                try (PreparedStatement total = connection.prepareStatement("""
                        SELECT COALESCE(SUM(quantity), 0)
                        FROM stock_movement WHERE purchase_order_line_id = ?
                        """)) {
                    total.setInt(1, lineId);
                    try (ResultSet result = total.executeQuery()) {
                        result.next();
                        received = result.getDouble(1);
                    }
                }
                if (received + amount > ordered + 0.0001) {
                    throw new IllegalArgumentException(I18n.t(
                        "La quantité reçue dépasse le reste à recevoir"));
                }
                InventoryService.changeStock(connection, productId, locationId, amount,
                    "PURCHASE", null, lineId);
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException(I18n.t("Impossible d'enregistrer la réception"), exception);
        }
    }

    private void changeStock(int productId, int locationId, double delta,
                             String movementType, String reference) {
        try (Connection connection = DatabaseManager.getConnection()) {
            connection.setAutoCommit(false);
            try {
                updateStock(connection, productId, locationId, delta, movementType, reference);
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException(I18n.t("Impossible de mettre à jour le stock"), exception);
        }
    }

    private void updateStock(Connection connection, int productId, int locationId,
                             double delta, String movementType, String reference)
            throws SQLException {
        InventoryService.changeStock(connection, productId, locationId,
            delta, movementType, reference);
    }

    private void openLocationDialog() {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(I18n.t("Ajouter un emplacement"));
        TextField name = new TextField(I18n.t("Nom"));
        ComboBox<Map<String, Object>> workshop = new ComboBox<>(I18n.t("Atelier"));
        List<Map<String, Object>> workshops = DatabaseManager.query(
            "SELECT id, name FROM workshop ORDER BY name");
        workshop.setItems(workshops);
        workshop.setItemLabelGenerator(row -> String.valueOf(row.get("name")));
        Button save = new Button(I18n.t("Enregistrer"), event -> {
            try {
                if (name.getValue().isBlank() || workshop.getValue() == null) {
                    throw new IllegalArgumentException(I18n.t("Données invalides"));
                }
                DatabaseManager.update(
                    "INSERT INTO storage_location (name, workshop_id) VALUES (?, ?)",
                    name.getValue().trim(), workshop.getValue().get("id"));
                dialog.close();
            } catch (RuntimeException exception) {
                Notification.show(messageFor(exception));
            }
        });
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        dialog.add(new VerticalLayout(name, workshop,
            new HorizontalLayout(new Button(I18n.t("Annuler"), event -> dialog.close()), save)));
        dialog.open();
    }

    private double requiredQuantity(Double value, Object unit) {
        if (value == null || value <= 0 || !Double.isFinite(value)
                || ("piece".equals(unit) && value != Math.rint(value))) {
            throw new IllegalArgumentException(I18n.t("Données invalides"));
        }
        return value;
    }

    private String messageFor(RuntimeException exception) {
        return exception.getMessage() == null
            ? I18n.t("Une erreur est survenue pendant l'opération") : exception.getMessage();
    }
}
