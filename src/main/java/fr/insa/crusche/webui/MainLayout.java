package fr.insa.crusche.webui;

import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.avatar.Avatar;
import com.vaadin.flow.component.contextmenu.MenuItem;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Hr;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.menubar.MenuBar;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.RouterLink;

import java.util.Map;

public class MainLayout extends AppLayout implements BeforeEnterObserver {

    private final HorizontalLayout header = new HorizontalLayout();
    private final VerticalLayout drawer = new VerticalLayout();

    public MainLayout() {
        header.setWidthFull();
        header.setDefaultVerticalComponentAlignment(FlexComponent.Alignment.CENTER);
        header.getStyle().set("padding", "var(--lumo-space-s) var(--lumo-space-l)");
        addToNavbar(header);

        drawer.setPadding(true);
        drawer.setSpacing(true);
        drawer.setWidthFull();
        addToDrawer(drawer);
        updateChrome();
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        SessionService session = SessionService.getInstance();
        String path = event.getLocation().getPath();
        if (!session.isLoggedIn()) {
            event.forwardTo("login");
            return;
        }
        if (!session.canManageWorkshop() && !path.equals("tache") && !path.equals("profil")) {
            event.forwardTo("tache");
            return;
        }
        Map<String, String> legacyRoutes = Map.of(
            "objectif-general", "production",
            "decomposition", "production"
        );
        String replacement = legacyRoutes.get(path);
        if (session.canManageWorkshop() && replacement != null) {
            event.forwardTo(replacement);
            return;
        }
        updateChrome();
    }

    private void updateChrome() {
        header.removeAll();
        drawer.removeAll();

        SessionService session = SessionService.getInstance();
        DrawerToggle toggle = new DrawerToggle();
        H1 brand = new H1("Workshop");
        brand.getStyle().set("font-size", "var(--lumo-font-size-l)");
        brand.getStyle().set("margin", "0");
        header.add(toggle, brand);
        header.expand(brand);

        MenuBar controls = new MenuBar();
        MenuItem locale = controls.addItem(I18n.isFrench() ? "FR" : "EN");
        locale.getSubMenu().addItem("Français", event -> changeLanguage("fr"));
        locale.getSubMenu().addItem("English", event -> changeLanguage("en"));
        if (session.isLoggedIn()) {
            MenuItem account = controls.addItem("");
            HorizontalLayout user = new HorizontalLayout(
                new Avatar(session.getCurrentUserPrenom() + " " + session.getCurrentUserNom()),
                new Span(session.getCurrentUserPrenom() + " " + session.getCurrentUserNom()));
            user.setAlignItems(FlexComponent.Alignment.CENTER);
            account.add(user);
            account.getSubMenu().addItem(I18n.t("Mon profil"),
                event -> getUI().ifPresent(ui -> ui.navigate("profil")));
            account.getSubMenu().addItem(I18n.t("Déconnexion"), event -> {
                session.logout();
                getUI().ifPresent(ui -> ui.navigate("login"));
            });
        } else {
            controls.addItem(I18n.t("Connexion"),
                event -> getUI().ifPresent(ui -> ui.navigate("login")));
        }
        header.add(controls);

        if (!session.isLoggedIn()) {
            return;
        }
        if (!session.canManageWorkshop()) {
            addLink(I18n.t("Mon travail"), TaskView.class);
            addLink(I18n.t("Mon profil"), ProfilView.class);
            return;
        }

        addSection(I18n.t("PILOTAGE"));
        addLink(I18n.t("Accueil"), Principale.class);
        addLink(I18n.t("Production"), GeneralGoalView.class);

        addSection(I18n.t("RESSOURCES"));
        addLink(I18n.t("Produits"), ProduitView.class);
        addLink(I18n.t("Stocks & approvisionnement"), StorageView.class);
        addLink(I18n.t("Atelier"), AtelierView.class);
        addLink(I18n.t("Équipe"), OperatorView.class);

        if (session.isAdmin()) {
            drawer.add(new Hr());
            addLink(I18n.t("Administration"), AdminView.class);
        }
    }

    private void addSection(String title) {
        Span heading = new Span(title);
        heading.getStyle().set("font-size", "var(--lumo-font-size-xs)");
        heading.getStyle().set("font-weight", "700");
        heading.getStyle().set("color", "var(--lumo-secondary-text-color)");
        heading.getStyle().set("margin-top", "var(--lumo-space-m)");
        drawer.add(heading);
    }

    private void addLink(String label, Class<? extends com.vaadin.flow.component.Component> view) {
        RouterLink link = new RouterLink(label, view);
        link.getStyle().set("display", "block");
        link.getStyle().set("color", "var(--lumo-body-text-color)");
        link.getStyle().set("text-decoration", "none");
        drawer.add(link);
    }

    private void changeLanguage(String locale) {
        I18n.setLocale(locale);
        getUI().ifPresent(ui -> ui.getPage().reload());
    }
}
