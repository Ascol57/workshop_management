package fr.insa.crusche.webui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.NumberField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouteAlias;
import fr.ascol.database.DatabaseManager;

import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;

@Route(value = "produits", layout = MainLayout.class)
@RouteAlias(value = "produit", layout = MainLayout.class)
public class ProduitView extends VerticalLayout implements BeforeEnterObserver {

    private static final List<String> PRODUCT_TYPES = List.of("RAW", "INTERMEDIATE", "FINISHED");
    private static final List<String> UNITS = List.of("piece", "kg", "g", "L", "m");

    private final Grid<Map<String, Object>> productsGrid = new Grid<>();
    private final Grid<Map<String, Object>> componentsGrid = new Grid<>();
    private final Grid<Map<String, Object>> routingsGrid = new Grid<>();
    private final ComboBox<String> typeFilter = new ComboBox<>();
    private final TextField search = new TextField();
    private final H3 selectedProductTitle = new H3(I18n.t("Sélectionnez un produit"));
    private final VerticalLayout productDetails = new VerticalLayout();
    private Integer selectedProductId;
    private String selectedProductType;

    public ProduitView() {
        setSizeFull();
        setPadding(true);
        setSpacing(true);

        H2 title = new H2(I18n.t("Produits & stocks"));
        title.getStyle().set("margin", "0");

        typeFilter.setLabel(I18n.t("Type de produit"));
        typeFilter.setItems(I18n.t("Tous les types"), I18n.t("Matières premières"),
            I18n.t("Produits intermédiaires"), I18n.t("Produits finis"), I18n.t("À classer"));
        typeFilter.setValue(I18n.t("Tous les types"));
        typeFilter.addValueChangeListener(event -> loadProducts());
        search.setPlaceholder(I18n.t("Rechercher par code ou description"));
        search.setClearButtonVisible(true);
        search.addValueChangeListener(event -> loadProducts());

        Button add = new Button(I18n.t("Créer un produit"), event -> openProductDialog(null));
        add.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        add.setEnabled(SessionService.getInstance().canManageWorkshop());
        Button refresh = new Button(I18n.t("Actualiser"), event -> loadProducts());
        HorizontalLayout toolbar = new HorizontalLayout(typeFilter, search, add, refresh);
        toolbar.setWidthFull();
        toolbar.setDefaultVerticalComponentAlignment(Alignment.END);
        toolbar.expand(search);

        productsGrid.setSizeFull();
        productsGrid.setSelectionMode(Grid.SelectionMode.SINGLE);
        productsGrid.addColumn(row -> row.get("code")).setHeader(I18n.t("Code")).setAutoWidth(true);
        productsGrid.addColumn(row -> row.get("description")).setHeader(I18n.t("Description")).setFlexGrow(1);
        productsGrid.addColumn(row -> productTypeLabel(row.get("product_type")))
            .setHeader(I18n.t("Catégorie")).setAutoWidth(true);
        productsGrid.addColumn(row -> row.get("unit")).setHeader(I18n.t("Unité")).setAutoWidth(true);
        productsGrid.addColumn(row -> row.get("stock_quantity"))
            .setHeader(I18n.t("Stock total")).setAutoWidth(true);
        productsGrid.addComponentColumn(row -> new Button(I18n.t("Modifier"),
            event -> openProductDialog(row))).setHeader(I18n.t("Actions")).setAutoWidth(true);
        productsGrid.asSingleSelect().addValueChangeListener(event -> selectProduct(event.getValue()));

        selectedProductTitle.getStyle().set("margin", "0");
        componentsGrid.addColumn(row -> row.get("component_code"))
            .setHeader(I18n.t("Composant")).setAutoWidth(true);
        componentsGrid.addColumn(row -> row.get("description"))
            .setHeader(I18n.t("Description")).setFlexGrow(1);
        componentsGrid.addColumn(row -> row.get("quantity"))
            .setHeader(I18n.t("Quantité par unité")).setAutoWidth(true);
        componentsGrid.addColumn(row -> row.get("unit")).setHeader(I18n.t("Unité")).setAutoWidth(true);
        componentsGrid.addComponentColumn(row -> new Button(I18n.t("Retirer"),
            event -> removeComponent(row))).setHeader(I18n.t("Actions")).setAutoWidth(true);

        routingsGrid.addColumn(row -> row.get("routing_ref"))
            .setHeader(I18n.t("Gamme")).setAutoWidth(true);
        routingsGrid.addComponentColumn(row -> new Button(I18n.t("Configurer les étapes"),
            event -> openRoutingEditor(row))).setHeader(I18n.t("Fabrication")).setAutoWidth(true);

        productDetails.setPadding(false);
        productDetails.add(selectedProductTitle);
        productDetails.setVisible(false);

        add(title, toolbar, productsGrid, productDetails);
        setFlexGrow(1, productsGrid);
        loadProducts();
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (!SessionService.getInstance().canManageWorkshop()) {
            event.forwardTo("tache");
        }
    }

    private void loadProducts() {
        StringBuilder sql = new StringBuilder("""
            SELECT p.id, p.code, p.description, p.product_type, p.unit, p.workshop_id,
                   COALESCE(sb.quantity, 0) AS stock_quantity
            FROM product p
            LEFT JOIN (
                SELECT product_id, SUM(quantity) AS quantity
                FROM stock_movement_detail
                GROUP BY product_id
            ) sb ON sb.product_id = p.id
            WHERE (LOWER(p.code) LIKE ? OR LOWER(p.description) LIKE ?)
            """);
        String selectedType = typeFilter.getValue();
        if (I18n.t("Matières premières").equals(selectedType)) {
            sql.append(" AND p.product_type = 'RAW'");
        } else if (I18n.t("Produits intermédiaires").equals(selectedType)) {
            sql.append(" AND p.product_type = 'INTERMEDIATE'");
        } else if (I18n.t("Produits finis").equals(selectedType)) {
            sql.append(" AND p.product_type = 'FINISHED'");
        } else if (I18n.t("À classer").equals(selectedType)) {
            sql.append(" AND p.product_type IS NULL");
        }
        sql.append("""
            ORDER BY p.code
            """);
        String term = "%" + search.getValue().trim().toLowerCase() + "%";
        productsGrid.setItems(DatabaseManager.query(sql.toString(), term, term));
    }

    private void selectProduct(Map<String, Object> row) {
        if (row == null) {
            selectedProductId = null;
            selectedProductType = null;
            productDetails.setVisible(false);
            return;
        }
        selectedProductId = ((Number) row.get("id")).intValue();
        selectedProductType = (String) row.get("product_type");
        selectedProductTitle.setText(row.get("code") + " — " + row.get("description")
            + " · " + productTypeLabel(selectedProductType));
        productDetails.removeAll();
        productDetails.add(selectedProductTitle);
        if ("INTERMEDIATE".equals(selectedProductType) || "FINISHED".equals(selectedProductType)) {
            Button addComponent = new Button(I18n.t("Ajouter un composant"),
                event -> openComponentDialog());
            addComponent.setEnabled(SessionService.getInstance().canManageWorkshop());
            Button addRouting = new Button(I18n.t("Ajouter une gamme"),
                event -> openRoutingDialog());
            addRouting.setEnabled(SessionService.getInstance().canManageWorkshop());
            productDetails.add(new H3(I18n.t("Nomenclature")), addComponent, componentsGrid,
                new H3(I18n.t("Fabrication")), addRouting, routingsGrid);
            loadComponents();
            loadRoutings();
        } else if (selectedProductType == null) {
            productDetails.add(new Paragraph(I18n.t(
                "Ce produit existait avant la nouvelle classification. Modifiez-le pour choisir son type.")));
        } else {
            productDetails.add(new Paragraph(I18n.t(
                "Les matières premières sont approvisionnées depuis la page Stocks.")));
        }
        productDetails.setVisible(true);
    }

    private void loadComponents() {
        if (selectedProductId == null) {
            componentsGrid.setItems(List.of());
            return;
        }
        componentsGrid.setItems(DatabaseManager.query("""
            SELECT pc.component_product_id, cp.code AS component_code, cp.description,
                   pc.quantity, cp.unit
            FROM product_component pc
            JOIN product cp ON cp.id = pc.component_product_id
            WHERE pc.product_id = ?
            ORDER BY cp.code
            """, selectedProductId));
    }

    private void loadRoutings() {
        if (selectedProductId == null) {
            routingsGrid.setItems(List.of());
            return;
        }
        routingsGrid.setItems(DatabaseManager.query(
            "SELECT id, routing_ref FROM routing WHERE product_id = ? ORDER BY routing_ref",
            selectedProductId));
    }

    private void openProductDialog(Map<String, Object> row) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(I18n.t(row == null ? "Créer un produit" : "Modifier le produit"));
        TextField code = new TextField(I18n.t("Code"));
        TextField description = new TextField(I18n.t("Description"));
        ComboBox<String> type = new ComboBox<>(I18n.t("Catégorie"));
        type.setItems(PRODUCT_TYPES);
        type.setItemLabelGenerator(this::productTypeLabel);
        ComboBox<String> unit = new ComboBox<>(I18n.t("Unité"));
        unit.setItems(UNITS);
        ComboBox<Map<String, Object>> workshop = new ComboBox<>(I18n.t("Atelier"));
        List<Map<String, Object>> workshops = DatabaseManager.query(
            "SELECT id, name FROM workshop ORDER BY name");
        workshop.setItems(workshops);
        workshop.setItemLabelGenerator(item -> String.valueOf(item.get("name")));
        List.of(code, description).forEach(field -> field.setWidthFull());
        type.setWidthFull();
        unit.setWidthFull();
        workshop.setWidthFull();

        if (row != null) {
            code.setValue(String.valueOf(row.get("code")));
            description.setValue(String.valueOf(row.get("description")));
            type.setValue((String) row.get("product_type"));
            unit.setValue(String.valueOf(row.get("unit")));
            workshops.stream()
                .filter(item -> item.get("id").toString().equals(String.valueOf(row.get("workshop_id"))))
                .findFirst().ifPresent(workshop::setValue);
        } else {
            unit.setValue("piece");
        }
        Button save = new Button(I18n.t("Enregistrer"), event -> {
            try {
                if (code.getValue().isBlank() || description.getValue().isBlank()
                        || type.getValue() == null || unit.getValue() == null
                        || workshop.getValue() == null) {
                    throw new IllegalArgumentException();
                }
                if (row != null && !unit.getValue().equals(row.get("unit"))) {
                    List<Map<String, Object>> stockHistory = DatabaseManager.query("""
                        SELECT COUNT(*) AS count
                        FROM stock_movement_detail WHERE product_id = ?
                        """, row.get("id"));
                    if (((Number) stockHistory.get(0).get("count")).intValue() > 0) {
                        throw new IllegalArgumentException(I18n.t(
                            "L'unité ne peut pas changer après les premiers mouvements de stock."));
                    }
                }
                if ("RAW".equals(type.getValue()) && row != null) {
                    List<Map<String, Object>> manufacturingData = DatabaseManager.query("""
                        SELECT
                            (SELECT COUNT(*) FROM product_component WHERE product_id = ?) AS components,
                            (SELECT COUNT(*) FROM routing WHERE product_id = ?) AS routings
                        """, row.get("id"), row.get("id"));
                    Map<String, Object> counts = manufacturingData.get(0);
                    if (((Number) counts.get("components")).intValue() > 0
                            || ((Number) counts.get("routings")).intValue() > 0) {
                        throw new IllegalArgumentException(I18n.t(
                            "Retirez la nomenclature et les gammes avant de classer ce produit comme matière première."));
                    }
                }
                if (row == null) {
                    DatabaseManager.update("""
                        INSERT INTO product (code, description, workshop_id, product_type, unit)
                        VALUES (?, ?, ?, ?, ?)
                        """, code.getValue().trim(), description.getValue().trim(),
                        workshop.getValue().get("id"), type.getValue(), unit.getValue());
                } else {
                    DatabaseManager.update("""
                        UPDATE product SET code = ?, description = ?, workshop_id = ?,
                            product_type = ?, unit = ? WHERE id = ?
                        """, code.getValue().trim(), description.getValue().trim(),
                        workshop.getValue().get("id"), type.getValue(), unit.getValue(), row.get("id"));
                }
                dialog.close();
                loadProducts();
            } catch (RuntimeException exception) {
                Notification.show(I18n.t("Données invalides"));
            }
        });
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        dialog.add(new VerticalLayout(code, description, type, unit, workshop,
            new HorizontalLayout(new Button(I18n.t("Annuler"), event -> dialog.close()), save)));
        dialog.open();
    }

    private void openComponentDialog() {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(I18n.t("Ajouter un composant"));
        ComboBox<Map<String, Object>> component = new ComboBox<>(I18n.t("Composant"));
        component.setItems(DatabaseManager.query("""
            SELECT id, code, description, product_type, unit
            FROM product
            WHERE product_type IN ('RAW', 'INTERMEDIATE') AND id <> ?
            ORDER BY code
            """, selectedProductId));
        component.setItemLabelGenerator(item -> item.get("code") + " — "
            + item.get("description") + " (" + item.get("unit") + ")");
        NumberField quantity = new NumberField(I18n.t("Quantité par unité fabriquée"));
        quantity.setMin(0.001);
        quantity.setStep(0.1);
        Button save = new Button(I18n.t("Ajouter"), event -> {
            try {
                if (component.getValue() == null || quantity.getValue() == null
                        || quantity.getValue() <= 0) {
                    throw new IllegalArgumentException();
                }
                if ("piece".equals(component.getValue().get("unit"))
                        && quantity.getValue() != Math.rint(quantity.getValue())) {
                    throw new IllegalArgumentException(I18n.t(
                        "Les quantités en pièces doivent être des nombres entiers."));
                }
                int componentId = ((Number) component.getValue().get("id")).intValue();
                if (wouldCreateCycle(selectedProductId, componentId)) {
                    throw new IllegalArgumentException(I18n.t(
                        "Un produit ne peut pas dépendre de lui-même, directement ou indirectement."));
                }
                DatabaseManager.update("""
                    INSERT INTO product_component (product_id, component_product_id, quantity)
                    VALUES (?, ?, ?)
                    ON DUPLICATE KEY UPDATE quantity = VALUES(quantity)
                    """, selectedProductId, componentId, quantity.getValue());
                dialog.close();
                loadComponents();
            } catch (RuntimeException exception) {
                Notification.show(I18n.t("Données invalides"));
            }
        });
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        dialog.add(new VerticalLayout(component, quantity,
            new HorizontalLayout(new Button(I18n.t("Annuler"), event -> dialog.close()), save)));
        dialog.open();
    }

    private void removeComponent(Map<String, Object> row) {
        DatabaseManager.update("""
            DELETE FROM product_component
            WHERE product_id = ? AND component_product_id = ?
            """, selectedProductId, row.get("component_product_id"));
        loadComponents();
    }

    private boolean wouldCreateCycle(int productId, int componentId) {
        Map<Integer, List<Integer>> graph = new HashMap<>();
        for (Map<String, Object> row : DatabaseManager.query("""
            SELECT product_id, component_product_id FROM product_component
            """)) {
            int parent = ((Number) row.get("product_id")).intValue();
            int child = ((Number) row.get("component_product_id")).intValue();
            graph.computeIfAbsent(parent, ignored -> new ArrayList<>()).add(child);
        }
        return hasPath(componentId, productId, graph, new HashSet<>());
    }

    private boolean hasPath(int current, int target, Map<Integer, List<Integer>> graph,
                            Set<Integer> visited) {
        if (current == target) {
            return true;
        }
        if (!visited.add(current)) {
            return false;
        }
        return graph.getOrDefault(current, List.of()).stream()
            .anyMatch(child -> hasPath(child, target, graph, visited));
    }

    private void openRoutingDialog() {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(I18n.t("Ajouter une gamme"));
        TextField reference = new TextField(I18n.t("Référence de gamme"));
        reference.setWidthFull();
        Button save = new Button(I18n.t("Enregistrer"), event -> {
            if (reference.getValue().isBlank()) {
                reference.setInvalid(true);
                return;
            }
            try {
                DatabaseManager.update(
                    "INSERT INTO routing (routing_ref, product_id) VALUES (?, ?)",
                    reference.getValue().trim(), selectedProductId);
                dialog.close();
                loadRoutings();
            } catch (RuntimeException exception) {
                Notification.show(I18n.t("Données invalides"));
            }
        });
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        dialog.add(new VerticalLayout(reference,
            new HorizontalLayout(new Button(I18n.t("Annuler"), event -> dialog.close()), save)));
        dialog.open();
    }

    private void openRoutingEditor(Map<String, Object> row) {
        OperationView operations = new OperationView();
        operations.selectRouting(((Number) row.get("id")).intValue());
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(I18n.t("Étapes de fabrication") + " — " + row.get("routing_ref"));
        dialog.setWidth("90vw");
        dialog.setHeight("85vh");
        dialog.add(operations);
        dialog.open();
    }

    private String productTypeLabel(Object type) {
        if (type == null) {
            return I18n.t("À classer");
        }
        return switch (String.valueOf(type)) {
            case "RAW" -> I18n.t("Matière première");
            case "INTERMEDIATE" -> I18n.t("Produit intermédiaire");
            case "FINISHED" -> I18n.t("Produit fini");
            default -> String.valueOf(type);
        };
    }
}
