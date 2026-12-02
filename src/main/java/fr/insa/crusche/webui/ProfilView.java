package fr.insa.crusche.webui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import fr.ascol.database.DatabaseManager;

import java.util.List;
import java.util.Map;

@Route(value = "profil", layout = MainLayout.class)
@PageTitle("Mon Profil")
@AnonymousAllowed
public class ProfilView extends VerticalLayout implements BeforeEnterObserver {

    private final SessionService session = SessionService.getInstance();

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (!session.isLoggedIn()) {
            event.forwardTo("login");
        }
    }

    public ProfilView() {
        setWidthFull();
        setMaxWidth("640px");
        setPadding(true);
        setSpacing(true);

        H2 title = new H2(I18n.t("Mon profil"));
        List<Map<String, Object>> rows = DatabaseManager.query("""
            SELECT u.name, u.first_name, u.login, u.role, w.name AS workshop_name
            FROM app_user u
            JOIN workshop w ON w.id = u.workshop_id
            WHERE u.id = ?
            """, session.getCurrentUserId());
        if (rows.isEmpty()) {
            add(title, new TextField(I18n.t("Identifiant")));
            return;
        }
        Map<String, Object> user = rows.get(0);
        TextField firstName = new TextField(I18n.t("Prénom"));
        firstName.setValue(String.valueOf(user.get("first_name")));
        firstName.setRequired(true);
        firstName.setWidthFull();
        TextField lastName = new TextField(I18n.t("Nom"));
        lastName.setValue(String.valueOf(user.get("name")));
        lastName.setRequired(true);
        lastName.setWidthFull();
        TextField login = readOnlyField(I18n.t("Identifiant"), user.get("login"));
        TextField role = readOnlyField(I18n.t("Rôle"), roleLabel(user.get("role")));
        TextField workshop = readOnlyField(I18n.t("Atelier"), user.get("workshop_name"));

        Button save = new Button(I18n.t("Enregistrer"), event -> {
            if (firstName.getValue().isBlank() || lastName.getValue().isBlank()) {
                Notification.show(I18n.t("Le nom et le prénom sont obligatoires"));
                return;
            }
            DatabaseManager.update("""
                UPDATE app_user SET first_name = ?, name = ? WHERE id = ?
                """, firstName.getValue().trim(), lastName.getValue().trim(),
                session.getCurrentUserId());
            session.login(session.getCurrentUserId(), session.getCurrentUserLogin(),
                lastName.getValue().trim(), firstName.getValue().trim(),
                session.getCurrentUserRole());
            Notification.show(I18n.t("Profil enregistré"));
        });
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        add(title, firstName, lastName, login, role, workshop, save);
    }

    private TextField readOnlyField(String label, Object value) {
        TextField field = new TextField(label);
        field.setValue(value == null ? "" : String.valueOf(value));
        field.setReadOnly(true);
        field.setWidthFull();
        return field;
    }

    private String roleLabel(Object role) {
        return switch (String.valueOf(role)) {
            case "MANAGER" -> I18n.t("Responsable d'atelier");
            case "ADMINISTRATEUR" -> I18n.t("Administrateur");
            default -> I18n.t("Ouvrier");
        };
    }
}
