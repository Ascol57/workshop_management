package fr.insa.crusche.webui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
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
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import fr.insa.crusche.model.Workshop;
import fr.ascol.database.DatabaseManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Route(value = "atelier", layout = MainLayout.class)
public class AtelierView extends VerticalLayout implements BeforeEnterObserver {

    private final Grid<Workshop> grid = new Grid<>(Workshop.class, false);
    private final Grid<Map<String, Object>> machineGrid = new Grid<>();
    private final Div tabContent = new Div();
    private final Tab overviewTab = new Tab(I18n.t("Vue d'ensemble"));
    private final Tab machinesTab = new Tab(I18n.t("Machines"));
    private final Tab equipmentTab = new Tab(I18n.t("Équipements"));
    private final Tab capabilitiesTab = new Tab(I18n.t("Capacités"));
    private final Tab floorPlanTab = new Tab(I18n.t("Plan de l'atelier"));

    public AtelierView() {
        setSizeFull();
        setPadding(true);
        setSpacing(true);

        H2 title = new H2(I18n.t("Atelier"));
        title.getStyle().set("margin", "0");

        HorizontalLayout toolbar = new HorizontalLayout();
        toolbar.setWidthFull();
        toolbar.setSpacing(true);
        toolbar.setDefaultVerticalComponentAlignment(Alignment.END);

        Button addButton = new Button(I18n.t("Ajouter"), e -> openWorkshopDialog(null));
        addButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        addButton.setEnabled(SessionService.getInstance().canManageWorkshop());
        Button refreshButton = new Button(I18n.t("Actualiser"), e -> loadData());
        refreshButton.addThemeVariants(ButtonVariant.LUMO_SMALL);
        toolbar.add(addButton, refreshButton);
        toolbar.expand(refreshButton);

        machineGrid.setHeight("260px");
        machineGrid.addColumn(row -> row.get("type")).setHeader(I18n.t("Machine")).setAutoWidth(true);
        machineGrid.addColumn(row -> row.get("equipment_ref"))
            .setHeader(I18n.t("Équipement")).setAutoWidth(true);
        machineGrid.addColumn(row -> row.get("status")).setHeader(I18n.t("Statut")).setAutoWidth(true);
        machineGrid.addColumn(row -> row.get("capabilities"))
            .setHeader(I18n.t("Capacités")).setFlexGrow(1);

        grid.setSizeFull();
        grid.addColumn(Workshop::getId).setHeader("ID").setWidth("80px").setFlexGrow(0);
        grid.addColumn(Workshop::getName).setHeader(I18n.t("Nom")).setAutoWidth(true);
        grid.addComponentColumn(workshop -> new HorizontalLayout(
            new Button(I18n.t("Modifier"), e -> openWorkshopDialog(workshop)),
            new Button(I18n.t("Supprimer"), e -> deleteWorkshop(workshop))
        )).setHeader(I18n.t("Actions")).setAutoWidth(true);

        Tabs tabs = new Tabs(overviewTab, machinesTab, equipmentTab, capabilitiesTab, floorPlanTab);
        tabs.setWidthFull();
        tabContent.setSizeFull();
        tabs.addSelectedChangeListener(event -> showTab(event.getSelectedTab(), toolbar));
        add(title, tabs, tabContent);
        setFlexGrow(1, tabContent);
        loadData();
        showTab(overviewTab, toolbar);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (!SessionService.getInstance().canManageWorkshop()) {
            event.forwardTo("tache");
        }
    }

    private void showTab(Tab selected, HorizontalLayout workshopToolbar) {
        tabContent.removeAll();
        if (selected == overviewTab) {
            VerticalLayout overview = new VerticalLayout(
                new H3(I18n.t("État des machines")), machineGrid,
                new H3(I18n.t("Ateliers configurés")), workshopToolbar, grid);
            overview.setSizeFull();
            overview.setPadding(false);
            tabContent.add(overview);
        } else if (selected == machinesTab) {
            tabContent.add(new MachineView());
        } else if (selected == equipmentTab) {
            tabContent.add(new EquipementView());
        } else if (selected == capabilitiesTab) {
            tabContent.add(new CapabilityView());
        } else if (selected == floorPlanTab) {
            tabContent.add(new WorkshopMapView());
        }
    }

    private void loadData() {
        String sql = "SELECT id, name FROM workshop";
        List<Map<String, Object>> rows = DatabaseManager.query(sql);
        List<Workshop> workshops = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Workshop w = new Workshop();
            w.setId(((Number) row.get("id")).intValue());
            w.setName((String) row.get("name"));
            workshops.add(w);
        }
        grid.setItems(workshops);
        machineGrid.setItems(DatabaseManager.query("""
            SELECT m.id, m.type, m.status, e.equipment_ref,
                   GROUP_CONCAT(c.name ORDER BY c.name SEPARATOR ', ') AS capabilities
            FROM machine m
            JOIN equipment e ON e.id = m.equipment_id
            LEFT JOIN machine_capability mc ON mc.machine_id = m.id
            LEFT JOIN capability c ON c.id = mc.capability_id
            GROUP BY m.id, m.type, m.status, e.equipment_ref
            ORDER BY m.status, e.equipment_ref
            """));
    }

    private void openWorkshopDialog(Workshop workshop) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(workshop == null ? I18n.t("Ajouter un atelier") : I18n.t("Modifier l'atelier"));
        TextField name = new TextField(I18n.t("Nom"));
        name.setWidthFull();
        if (workshop != null) {
            name.setValue(workshop.getName());
        }
        Button cancel = new Button(I18n.t("Annuler"), e -> dialog.close());
        Button save = new Button(I18n.t("Enregistrer"), e -> {
            if (name.getValue().isBlank()) {
                name.setInvalid(true);
                name.setErrorMessage(I18n.t("Le nom est obligatoire"));
                return;
            }
            if (workshop == null) {
                DatabaseManager.update("INSERT INTO workshop (name) VALUES (?)", name.getValue().trim());
            } else {
                DatabaseManager.update("UPDATE workshop SET name = ? WHERE id = ?",
                    name.getValue().trim(), workshop.getId());
            }
            dialog.close();
            loadData();
        });
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        dialog.add(new VerticalLayout(name, new HorizontalLayout(cancel, save)));
        dialog.open();
    }

    private void deleteWorkshop(Workshop workshop) {
        try {
            DatabaseManager.update("DELETE FROM workshop WHERE id = ?", workshop.getId());
            loadData();
        } catch (RuntimeException ex) {
            Notification.show(I18n.t("Impossible de supprimer cet atelier"));
        }
    }
}