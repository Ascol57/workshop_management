package fr.insa.crusche.webui;

import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Route;
import fr.ascol.database.DatabaseManager;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Route(value = "plan-atelier", layout = MainLayout.class)
public class WorkshopMapView extends VerticalLayout {

    private final Div mapCanvas = new Div();
    private final ComboBox<Map<String, Object>> workshopSelector = new ComboBox<>();

    public WorkshopMapView() {
        setSizeFull();
        setPadding(true);
        setSpacing(true);

        H2 title = new H2(I18n.t("Plan de l'atelier"));
        title.getStyle().set("margin", "0");

        workshopSelector.setLabel(I18n.t("Atelier"));
        workshopSelector.setItemLabelGenerator(row -> String.valueOf(row.get("name")));
        workshopSelector.setItems(DatabaseManager.query("SELECT id, name FROM workshop ORDER BY name"));
        workshopSelector.addValueChangeListener(event -> loadLayout());

        mapCanvas.setWidthFull();
        mapCanvas.setHeight("750px");
        mapCanvas.getStyle().set("position", "relative");
        mapCanvas.getStyle().set("background-color", "#f8f9fa");
        mapCanvas.getStyle().set("border", "2px solid #ccc");
        mapCanvas.getStyle().set("border-radius", "var(--lumo-border-radius-l)");
        mapCanvas.getStyle().set("overflow", "auto");

        add(new HorizontalLayout(title, workshopSelector), mapCanvas);
        setFlexGrow(1, mapCanvas);

        List<Map<String, Object>> workshops = DatabaseManager.query(
            "SELECT id, name FROM workshop ORDER BY name");
        if (!workshops.isEmpty()) {
            workshopSelector.setValue(workshops.get(0));
        }
    }

    private void loadLayout() {
        mapCanvas.removeAll();
        Map<String, Object> workshop = workshopSelector.getValue();
        if (workshop == null) {
            return;
        }

        List<Map<String, Object>> machines = DatabaseManager.query(
            "SELECT m.id, m.machine_ref, m.type, m.x, m.y, m.width, m.height, m.status "
                + "FROM machine m WHERE m.workshop_id = ? ORDER BY m.id", workshop.get("id"));
        for (Map<String, Object> machine : machines) {
            addMachine(machine);
        }

        List<Map<String, Object>> locations = DatabaseManager.query(
            "SELECT id, name, x, y, width, height FROM storage_location "
                + "WHERE workshop_id = ? ORDER BY id", workshop.get("id"));
        Map<Integer, List<Map<String, Object>>> stockByLocation = new HashMap<>();
        for (Map<String, Object> stock : DatabaseManager.query("""
                SELECT sl.id AS location_id, p.code, p.unit, SUM(smd.quantity) AS quantity
                FROM storage_location sl
                JOIN product p ON p.workshop_id = sl.workshop_id
                JOIN stock_movement_detail smd
                    ON smd.product_id = p.id AND smd.storage_location_id = sl.id
                WHERE sl.workshop_id = ?
                GROUP BY sl.id, p.id, p.code, p.unit
                HAVING SUM(smd.quantity) <> 0
                ORDER BY sl.id, p.code
                """, workshop.get("id"))) {
            int locationId = ((Number) stock.get("location_id")).intValue();
            stockByLocation.computeIfAbsent(locationId, ignored -> new ArrayList<>()).add(stock);
        }

        for (int index = 0; index < locations.size(); index++) {
            Map<String, Object> location = locations.get(index);
            int locationId = ((Number) location.get("id")).intValue();
            addStorageLocation(location, stockByLocation.getOrDefault(locationId, List.of()), index);
        }
    }

    private void addMachine(Map<String, Object> machine) {
        int id = ((Number) machine.get("id")).intValue();
        Div machineDiv = new Div();
        machineDiv.setText(machine.get("machine_ref") + " — " + machine.get("type"));
        machineDiv.getStyle().set("left", number(machine.get("x")) + "px");
        machineDiv.getStyle().set("top", number(machine.get("y")) + "px");
        machineDiv.getStyle().set("width", numberOrDefault(machine.get("width"), 140) + "px");
        machineDiv.getStyle().set("height", numberOrDefault(machine.get("height"), 60) + "px");
        machineDiv.getStyle().set("box-sizing", "border-box");
        machineDiv.getStyle().set("padding", "12px");
        machineDiv.getStyle().set("border", "1px solid #333");
        machineDiv.getStyle().set("border-radius", "8px");
        machineDiv.getStyle().set("background-color", color(String.valueOf(machine.get("status"))));
        configurePositionable(machineDiv, id,
            "UPDATE machine SET x = ?, y = ?, width = ?, height = ? WHERE id = ?",
            I18n.t("Plan de la machine enregistré"));
        mapCanvas.add(machineDiv);
    }

    private void addStorageLocation(Map<String, Object> location,
                                    List<Map<String, Object>> stocks, int index) {
        int id = ((Number) location.get("id")).intValue();
        Div locationDiv = new Div();
        Div title = new Div();
        title.setText(I18n.t("Emplacement") + ": " + location.get("name"));
        title.getStyle().set("font-weight", "bold");
        Div stockList = new Div();
        if (stocks.isEmpty()) {
            stockList.setText(I18n.t("Aucun stock dans cet emplacement"));
        } else {
            for (Map<String, Object> stock : stocks) {
                Div stockLine = new Div();
                stockLine.setText(stock.get("code") + ": "
                    + formatQuantity(stock.get("quantity")) + " " + stock.get("unit"));
                stockList.add(stockLine);
            }
        }
        locationDiv.add(title, stockList);
        locationDiv.getStyle().set("left", numberOrDefault(location.get("x"), defaultLocationX(index)) + "px");
        locationDiv.getStyle().set("top", numberOrDefault(location.get("y"), defaultLocationY(index)) + "px");
        locationDiv.getStyle().set("width", numberOrDefault(location.get("width"), 220) + "px");
        locationDiv.getStyle().set("height", numberOrDefault(location.get("height"), 130) + "px");
        locationDiv.getStyle().set("box-sizing", "border-box");
        locationDiv.getStyle().set("padding", "12px");
        locationDiv.getStyle().set("border", "1px solid #2563eb");
        locationDiv.getStyle().set("border-radius", "8px");
        locationDiv.getStyle().set("background-color", "#dbeafe");
        locationDiv.getStyle().set("overflow", "auto");
        configurePositionable(locationDiv, id,
            "UPDATE storage_location SET x = ?, y = ?, width = ?, height = ? WHERE id = ?",
            I18n.t("Position de l'emplacement enregistrée"));
        mapCanvas.add(locationDiv);
    }

    private void configurePositionable(Div box, int id, String updateSql, String savedMessage) {
        boolean canEdit = SessionService.getInstance().canManageWorkshop();
        box.getElement().setAttribute("draggable", Boolean.toString(canEdit));
        box.getStyle().set("position", "absolute");
        box.getStyle().set("cursor", canEdit ? "move" : "default");
        if (!canEdit) {
            return;
        }

        Div resizeHandle = new Div();
        resizeHandle.getStyle().set("position", "absolute");
        resizeHandle.getStyle().set("right", "0");
        resizeHandle.getStyle().set("bottom", "0");
        resizeHandle.getStyle().set("width", "14px");
        resizeHandle.getStyle().set("height", "14px");
        resizeHandle.getStyle().set("cursor", "nwse-resize");
        resizeHandle.getStyle().set("background", "rgba(0,0,0,0.25)");
        box.add(resizeHandle);

        box.getElement().executeJs("""
            const box = $0;
            const handle = box.lastElementChild;
            let mode = null;
            let startX = 0;
            let startY = 0;
            let startLeft = 0;
            let startTop = 0;
            let startWidth = 0;
            let startHeight = 0;
            const begin = (event, resize) => {
                event.preventDefault();
                event.stopPropagation();
                mode = resize ? 'resize' : 'move';
                startX = event.clientX;
                startY = event.clientY;
                startLeft = box.offsetLeft;
                startTop = box.offsetTop;
                startWidth = box.offsetWidth;
                startHeight = box.offsetHeight;
                document.addEventListener('pointermove', move);
                document.addEventListener('pointerup', end, {once: true});
            };
            const move = event => {
                if (mode === 'move') {
                    box.style.left = Math.max(0, startLeft + event.clientX - startX) + 'px';
                    box.style.top = Math.max(0, startTop + event.clientY - startY) + 'px';
                } else if (mode === 'resize') {
                    box.style.width = Math.max(80, startWidth + event.clientX - startX) + 'px';
                    box.style.height = Math.max(40, startHeight + event.clientY - startY) + 'px';
                }
            };
            const end = () => {
                document.removeEventListener('pointermove', move);
                box.dispatchEvent(new CustomEvent('map-element-layout-changed', {
                    bubbles: true,
                    detail: {
                        x: box.offsetLeft,
                        y: box.offsetTop,
                        width: box.offsetWidth,
                        height: box.offsetHeight
                    }
                }));
                mode = null;
            };
            box.addEventListener('pointerdown', event => begin(event, false));
            handle.addEventListener('pointerdown', event => begin(event, true));
            """);
        box.getElement().addEventListener("map-element-layout-changed", event -> {
            var data = event.getEventData();
            DatabaseManager.update(updateSql,
                data.get("event.detail.x").asDouble(),
                data.get("event.detail.y").asDouble(),
                data.get("event.detail.width").asDouble(),
                data.get("event.detail.height").asDouble(), id);
            Notification.show(savedMessage);
        }).addEventData("event.detail.x")
          .addEventData("event.detail.y")
          .addEventData("event.detail.width")
          .addEventData("event.detail.height");
    }

    private static float defaultLocationX(int index) {
        return 20 + index % 3 * 240;
    }

    private static float defaultLocationY(int index) {
        return 430 + index / 3 * 150;
    }

    private static String formatQuantity(Object value) {
        if (value instanceof BigDecimal quantity) {
            return quantity.stripTrailingZeros().toPlainString();
        }
        return String.valueOf(value);
    }

    private static float number(Object value) {
        return value instanceof Number ? ((Number) value).floatValue() : 0;
    }

    private static float numberOrDefault(Object value, float defaultValue) {
        return value instanceof Number ? ((Number) value).floatValue() : defaultValue;
    }

    private static String color(String status) {
        return switch (status) {
            case "OPERATIONAL", "AVAILABLE" -> "#d9f7df";
            case "BROKEN" -> "#ffd9d9";
            case "UNDER_MAINTENANCE" -> "#fff1c7";
            default -> "#e5e7eb";
        };
    }
}
