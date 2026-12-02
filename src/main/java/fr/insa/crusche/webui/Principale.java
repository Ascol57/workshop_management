package fr.insa.crusche.webui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.card.Card;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import fr.ascol.database.DatabaseManager;

import java.util.List;
import java.util.Map;

@Route(value = "", layout = MainLayout.class)
@PageTitle("Workshop Management")
@AnonymousAllowed
public class Principale extends VerticalLayout implements BeforeEnterObserver {

    private final SessionService sessionService = SessionService.getInstance();

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        List<Map<String, Object>> users = DatabaseManager.query(
            "SELECT COUNT(*) AS cnt FROM app_user");
        long count = users.isEmpty() ? 0 : ((Number) users.get(0).get("cnt")).longValue();
        if (count == 0) {
            event.forwardTo("setup");
        } else if (!sessionService.isLoggedIn()) {
            event.forwardTo("login");
        } else if (!sessionService.canManageWorkshop()) {
            event.forwardTo("tache");
        }
    }

    public Principale() {
        setSizeFull();
        setPadding(true);
        setSpacing(true);

        H1 title = new H1(I18n.t("Bonjour") + ", "
            + sessionService.getCurrentUserPrenom());
        Paragraph subtitle = new Paragraph(I18n.t(
            "Voici les points qui demandent votre attention dans l'atelier."));
        subtitle.getStyle().set("color", "var(--lumo-secondary-text-color)");

        HorizontalLayout metrics = new HorizontalLayout(
            metric(I18n.t("Ordres actifs"), count("""
                SELECT COUNT(*) AS count FROM general_goal WHERE status = 'IN_PROGRESS'
                """), "production"),
            metric(I18n.t("Tâches en cours"), count("""
                SELECT COUNT(*) AS count FROM task WHERE status IN ('PENDING', 'IN_PROGRESS')
                """), "production"),
            metric(I18n.t("Machines à vérifier"), count("""
                SELECT COUNT(*) AS count FROM machine
                WHERE status IN ('BROKEN', 'UNDER_MAINTENANCE')
                """), "atelier"),
            metric(I18n.t("Matières à réapprovisionner"), count("""
                SELECT COUNT(*) AS count FROM (
                    SELECT p.id
                    FROM product p
                    LEFT JOIN stock_movement_detail sm ON sm.product_id = p.id
                    WHERE p.product_type = 'RAW'
                    GROUP BY p.id HAVING COALESCE(SUM(sm.quantity), 0) = 0
                ) low_stock
                """), "stocks"));
        metrics.setWidthFull();
        metrics.setSpacing(true);
        metrics.getStyle().set("flex-wrap", "wrap");

        H3 actionsTitle = new H3(I18n.t("Accès rapides"));
        Button production = new Button(I18n.t("Suivre la production"),
            event -> getUI().ifPresent(ui -> ui.navigate("production")));
        Button products = new Button(I18n.t("Gérer les produits"),
            event -> getUI().ifPresent(ui -> ui.navigate("produits")));
        Button stocks = new Button(I18n.t("Voir stocks et commandes"),
            event -> getUI().ifPresent(ui -> ui.navigate("stocks")));
        Button workshop = new Button(I18n.t("Voir l'atelier"),
            event -> getUI().ifPresent(ui -> ui.navigate("atelier")));
        production.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        add(title, subtitle, metrics, actionsTitle,
            new HorizontalLayout(production, products, stocks, workshop));
    }

    private long count(String sql) {
        return DatabaseManager.query(sql).stream()
            .map(row -> row.get("count"))
            .filter(Number.class::isInstance)
            .map(Number.class::cast)
            .mapToLong(Number::longValue)
            .sum();
    }

    private Card metric(String title, long value, String route) {
        Card card = new Card();
        card.setWidth("100%");
        card.getStyle().set("flex", "1 1 200px");
        Span number = new Span(String.valueOf(value));
        number.getStyle().set("font-size", "var(--lumo-font-size-xxxlarge)");
        number.getStyle().set("font-weight", "700");
        Button open = new Button(I18n.t("Ouvrir"), event ->
            getUI().ifPresent(ui -> ui.navigate(route)));
        VerticalLayout content = new VerticalLayout(number, new Span(title), open);
        content.setPadding(true);
        content.setSpacing(true);
        card.add(content);
        return card;
    }
}
