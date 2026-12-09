package fr.insa.crusche.webui;

import com.vaadin.flow.server.VaadinSession;
import java.util.Map;

/**
 * Minimal UI translation service. English is the default language.
 */
public final class I18n {

    private static final String LOCALE_KEY = I18n.class.getName() + ".locale";
    private static final Map<String, String> ENGLISH = Map.ofEntries(
        Map.entry("Atelier", "Workshop"),
        Map.entry("Équipement", "Equipment"),
        Map.entry("Machine", "Machine"),
        Map.entry("Produit", "Product"),
        Map.entry("Gamme", "Routing"),
        Map.entry("Objectif Général", "General goal"),
        Map.entry("Tâche", "Task"),
        Map.entry("Tournois", "Tournaments"),
        Map.entry("Joueurs", "Players"),
        Map.entry("Matchs & Rondes", "Matches & rounds"),
        Map.entry("Administration", "Administration"),
        Map.entry("Connexion", "Login"),
        Map.entry("Inscription", "Sign up"),
        Map.entry("Déconnexion", "Log out"),
        Map.entry("Profil", "Profile"),
        Map.entry("Tableau de bord", "Dashboard"),
        Map.entry("Aperçu rapide", "Quick overview"),
        Map.entry("Ateliers", "Workshops"),
        Map.entry("Machines", "Machines"),
        Map.entry("Produits", "Products"),
        Map.entry("Stockage", "Storage"),
        Map.entry("Tâches", "Tasks"),
        Map.entry("Actualiser", "Refresh"),
        Map.entry("Identifiant", "Username"),
        Map.entry("Mot de passe", "Password"),
        Map.entry("Votre login", "Your username"),
        Map.entry("Votre mot de passe", "Your password"),
        Map.entry("Se souvenir de moi", "Remember me"),
        Map.entry("Se connecter", "Log in"),
        Map.entry("Pas encore de compte ? S'inscrire", "No account yet? Sign up"),
        Map.entry("Veuillez remplir tous les champs", "Please fill in all fields"),
        Map.entry("Identifiant ou mot de passe incorrect", "Invalid username or password"),
        Map.entry("Configuration initiale", "Initial setup"),
        Map.entry("Créer l'administrateur et continuer", "Create administrator and continue"),
        Map.entry("Nom", "Last name"),
        Map.entry("Prénom", "First name"),
        Map.entry("Login", "Username"),
        Map.entry("Administrateur", "Administrator"),
        Map.entry("ADMINISTRATEUR", "ADMINISTRATOR"),
        Map.entry("Première configuration", "Initial setup")
        ,Map.entry("Aucun utilisateur trouvé. Créez le compte administrateur initial.",
            "No users found. Create the initial administrator account.")
        ,Map.entry("⚠️ Cette page n'apparaît qu'une seule fois", "⚠️ This page is shown only once")
        ,Map.entry("Informations du compte", "Account information")
        ,Map.entry("Identifiants administrateur", "Administrator credentials")
        ,Map.entry("Identifiant unique pour la connexion", "Unique username used to log in")
        ,Map.entry("Minimum 8 caractères recommandés", "At least 8 characters recommended")
        ,Map.entry("Confirmer le mot de passe", "Confirm password")
        ,Map.entry("Confirmer le mot de passe *", "Confirm password *")
        ,Map.entry("Ce compte aura le rôle ADMINISTRATEUR avec tous les droits sur l'application.",
            "This account will have the ADMINISTRATOR role with full application access.")
        ,Map.entry("Tous les champs obligatoires (*) doivent être remplis",
            "All required fields (*) must be filled in")
        ,Map.entry("Les mots de passe ne correspondent pas", "Passwords do not match")
        ,Map.entry("Le mot de passe doit contenir au moins 8 caractères",
            "The password must contain at least 8 characters")
        ,Map.entry("Administrateur créé avec succès ! Redirection vers la connexion...",
            "Administrator created successfully! Redirecting to login...")
        ,Map.entry("Erreur lors de la création de l'administrateur",
            "Error creating administrator")
        ,Map.entry("Créer un compte", "Create an account")
        ,Map.entry("Identifiant (login)", "Username")
        ,Map.entry("Unique, sera utilisé pour la connexion", "Unique username used to log in")
        ,Map.entry("S'inscrire", "Sign up")
        ,Map.entry("Déjà un compte ? Se connecter", "Already have an account? Log in")
        ,Map.entry("Tous les champs obligatoires doivent être remplis",
            "All required fields must be filled in")
        ,Map.entry("Le mot de passe doit contenir au moins 6 caractères",
            "The password must contain at least 6 characters")
        ,Map.entry("Identifiant déjà utilisé", "Username already in use")
        ,Map.entry("Compte créé avec succès ! Vous pouvez maintenant vous connecter.",
            "Account created successfully! You can now log in.")
        ,Map.entry("Erreur lors de la création du compte", "Error creating account")
        ,Map.entry("Mon Profil", "My profile")
        ,Map.entry("Le login ne peut pas être changé", "The username cannot be changed")
        ,Map.entry("Nom complet complet", "Full name")
        ,Map.entry("Rôle", "Role")
        ,Map.entry("Atelier ID", "Workshop ID")
        ,Map.entry("Erreur : utilisateur non connecté", "Error: user is not logged in")
        ,Map.entry("Gestion des ateliers", "Workshop management")
        ,Map.entry("Gestion des utilisateurs", "User management")
        ,Map.entry("Utilisateurs", "Users")
        ,Map.entry("Migrations BDD", "Database migrations")
        ,Map.entry("Vérifier et appliquer les migrations", "Check and apply migrations")
        ,Map.entry("Clear DB and redo all migrations", "Clear DB and redo all migrations")
        ,Map.entry("Annuler", "Cancel")
        ,Map.entry("Enregistrer", "Save")
        ,Map.entry("Supprimer", "Delete")
        ,Map.entry("Modifier", "Edit")
        ,Map.entry("Ajouter", "Add")
        ,Map.entry("Ajouter un atelier", "Add a workshop")
        ,Map.entry("Modifier l'atelier", "Edit workshop")
        ,Map.entry("Ajouter un équipement", "Add equipment")
        ,Map.entry("Modifier l'équipement", "Edit equipment")
        ,Map.entry("Ajouter une machine", "Add machine")
        ,Map.entry("Modifier la machine", "Edit machine")
        ,Map.entry("Ajouter un produit", "Add product")
        ,Map.entry("Modifier le produit", "Edit product")
        ,Map.entry("Ajouter une gamme", "Add routing")
        ,Map.entry("Modifier la gamme", "Edit routing")
        ,Map.entry("Ajouter un objectif", "Add goal")
        ,Map.entry("Modifier l'objectif", "Edit goal")
        ,Map.entry("Ordres de production", "Production orders")
        ,Map.entry("Quantité à produire", "Quantity to produce")
        ,Map.entry("Gamme de fabrication", "Manufacturing routing")
        ,Map.entry("Réalisé", "Completed")
        ,Map.entry("Restant", "Remaining")
        ,Map.entry("Réinitialiser les objectifs et tâches", "Reset goals and tasks")
        ,Map.entry("Cette action supprimera tous les objectifs généraux, objectifs spécialisés et tâches.",
            "This action will delete all general goals, specialized goals, and tasks.")
        ,Map.entry("Les produits, gammes, machines et utilisateurs seront conservés.",
            "Products, routings, machines, and users will be kept.")
        ,Map.entry("Saisissez RESET pour confirmer", "Type RESET to confirm")
        ,Map.entry("Saisissez exactement RESET pour confirmer", "Type exactly RESET to confirm")
        ,Map.entry("Réinitialiser", "Reset")
        ,Map.entry("Objectifs et tâches réinitialisés", "Goals and tasks reset")
        ,Map.entry("Impossible de réinitialiser les objectifs et tâches",
            "Unable to reset goals and tasks")
        ,Map.entry("Produit à fabriquer", "Product to manufacture")
        ,Map.entry("Ajouter un ordre de production", "Add a production order")
        ,Map.entry("Modifier l'ordre de production", "Edit production order")
        ,Map.entry("Impossible de supprimer cette gamme", "Unable to delete this routing")
        ,Map.entry("Impossible de supprimer cet objectif", "Unable to delete this goal")
        ,Map.entry("Le nom est obligatoire", "The name is required")
        ,Map.entry("Données invalides", "Invalid data")
        ,Map.entry("Impossible de supprimer cet atelier", "Unable to delete this workshop")
        ,Map.entry("Impossible de supprimer cet équipement", "Unable to delete this equipment")
        ,Map.entry("Impossible de supprimer ce produit", "Unable to delete this product")
        ,Map.entry("Impossible de supprimer cette machine", "Unable to delete this machine")
        ,Map.entry("Position de la machine enregistrée", "Machine position saved")
        ,Map.entry("Plan de la machine enregistré", "Machine layout saved")
        ,Map.entry("Capacités", "Capabilities")
        ,Map.entry("Capacités des machines", "Machine capabilities")
        ,Map.entry("Ajouter une capacité", "Add a capability")
        ,Map.entry("Nom de la capacité", "Capability name")
        ,Map.entry("Cette capacité existe déjà", "This capability already exists")
        ,Map.entry("Impossible de supprimer cette capacité", "Unable to delete this capability")
        ,Map.entry("Opérations", "Operations")
        ,Map.entry("Étapes de fabrication", "Manufacturing steps")
        ,Map.entry("Fabrication par gamme", "Manufacturing routings")
        ,Map.entry("Chaque gamme définit ses étapes, les matières consommées et les produits obtenus.",
            "Each routing defines its steps, consumed materials, and produced products.")
        ,Map.entry("Définir les étapes", "Define steps")
        ,Map.entry("Étapes", "Steps")
        ,Map.entry("Entrées par cycle", "Inputs per run")
        ,Map.entry("Résultats par cycle", "Outputs per run")
        ,Map.entry("Compétence requise", "Required capability")
        ,Map.entry("Machines compatibles", "Compatible machines")
        ,Map.entry("Ajouter une étape", "Add a step")
        ,Map.entry("Matières utilisées", "Materials consumed")
        ,Map.entry("Produits obtenus", "Products produced")
        ,Map.entry("Quantité consommée par cycle", "Quantity consumed per run")
        ,Map.entry("Quantité produite par cycle", "Quantity produced per run")
        ,Map.entry("Ajouter une entrée", "Add input")
        ,Map.entry("Ajouter un résultat", "Add output")
        ,Map.entry("Chaque étape doit avoir une compétence, au moins une entrée et un résultat.",
            "Each step needs a capability, at least one input, and one output.")
        ,Map.entry("Sélectionnez un produit et une quantité positive.",
            "Select a product and a positive quantity.")
        ,Map.entry("La gamme doit contenir au moins une étape.",
            "The routing must contain at least one step.")
        ,Map.entry("La quantité à produire doit être positive.",
            "The production quantity must be positive.")
        ,Map.entry("La gamme sélectionnée ne fabrique pas ce produit.",
            "The selected routing does not manufacture this product.")
        ,Map.entry("Un produit ne peut être fabriqué que par une étape de cette gamme.",
            "A product can only be produced by one step in this routing.")
        ,Map.entry("La dernière étape doit produire le produit de la gamme.",
            "The last step must produce the routing's product.")
        ,Map.entry("Les matières d'une étape doivent être produites par une étape précédente.",
            "An input must be produced by an earlier step in the routing.")
        ,Map.entry("Quantité de production trop élevée.", "Production quantity is too large.")
        ,Map.entry("Terminez ou annulez les ordres actifs avant de modifier cette gamme.",
            "Complete or cancel active production orders before editing this routing.")
        ,Map.entry("Un ordre ne peut plus être modifié après la création de tâches.",
            "A production order cannot be changed after tasks have been created.")
        ,Map.entry("Retirez les gammes qui fabriquent ce produit avant de le classer comme matière première.",
            "Remove routings that manufacture this product before classifying it as a raw material.")
        ,Map.entry("Cycles terminés", "Completed cycles")
        ,Map.entry("Cycles restants", "Remaining cycles")
        ,Map.entry("Impossible d'enregistrer l'étape", "Unable to save the step")
        ,Map.entry("Impossible de réordonner les étapes", "Unable to reorder the steps")
        ,Map.entry("Opération introuvable", "Operation not found")
        ,Map.entry("Opérations de fabrication", "Manufacturing operations")
        ,Map.entry("Ordre", "Order")
        ,Map.entry("Capacité", "Capability")
        ,Map.entry("Machine compatible", "Compatible machine")
        ,Map.entry("Ajouter une opération", "Add an operation")
        ,Map.entry("Modifier l'opération", "Edit operation")
        ,Map.entry("Impossible de supprimer une opération utilisée",
            "Unable to delete an operation that is in use")
        ,Map.entry("Impossible de supprimer cette opération", "Unable to delete this operation")
        ,Map.entry("Durée", "Duration")
        ,Map.entry("Opérateurs", "Operators")
        ,Map.entry("Utilisateur", "User")
        ,Map.entry("Machines autorisées", "Allowed machines")
        ,Map.entry("Ajouter un opérateur", "Add an operator")
        ,Map.entry("Modifier l'opérateur", "Edit operator")
        ,Map.entry("Invitations", "Invitations")
        ,Map.entry("Inviter un utilisateur", "Invite a user")
        ,Map.entry("Adresse e-mail", "Email address")
        ,Map.entry("Générer le lien d'invitation", "Generate invitation link")
        ,Map.entry("Lien d'invitation", "Invitation link")
        ,Map.entry("Lien généré : copiez-le et envoyez-le à la personne invitée",
            "Link generated: copy it and send it to the invited person")
        ,Map.entry("Finaliser votre inscription", "Complete your registration")
        ,Map.entry("Créer mon compte", "Create my account")
        ,Map.entry("Invitation invalide ou expirée", "Invalid or expired invitation")
        ,Map.entry("Informations invalides", "Invalid information")
        ,Map.entry("Compte créé avec succès", "Account created successfully")
        ,Map.entry("Décomposition : Objectif Général → Spécialisé → Tâche",
            "Breakdown: General goal → Specialized goal → Task")
        ,Map.entry("Objectifs Généraux", "General goals")
        ,Map.entry("Quantité cible", "Target quantity")
        ,Map.entry("Statut", "Status")
        ,Map.entry("Objectifs Spécialisés (décomposition du général)",
            "Specialized goals (breakdown of the general goal)")
        ,Map.entry("Étape", "Step")
        ,Map.entry("Objectif général", "General goal")
        ,Map.entry("Tâches (générées par objectif spécialisé)",
            "Tasks (generated by specialized goal)")
        ,Map.entry("ID Tâche", "Task ID")
        ,Map.entry("Démarrer", "Start")
        ,Map.entry("Terminer", "Finish")
        ,Map.entry("Actions", "Actions")
        ,Map.entry("Opérateur", "Operator")
        ,Map.entry("Opération", "Operation")
        ,Map.entry("Objectif Sp.", "Specialized goal")
        ,Map.entry("Décomposer le général sélectionné", "Break down selected general goal")
        ,Map.entry("Étape (ex: préparation, production, finition)",
            "Step (e.g. preparation, production, finishing)")
        ,Map.entry("Créer objectif + tâches", "Create goal + tasks")
        ,Map.entry("Mes tâches", "My tasks")
        ,Map.entry("Demander une tâche", "Request a task")
        ,Map.entry("Partir en pause", "Take a break")
        ,Map.entry("Passer à la tâche suivante", "Go to next task")
        ,Map.entry("Reprendre le travail", "Resume work")
        ,Map.entry("Reprenez le travail avant de démarrer une tâche",
            "Resume work before starting a task")
        ,Map.entry("Terminez la tâche en cours avant la pause",
            "Finish the current task before taking a break")
        ,Map.entry("Aucune tâche suivante disponible", "No next task available")
        ,Map.entry("Aucune tâche disponible pour le moment", "No task available at the moment")
        ,Map.entry("Tâche attribuée", "Task assigned")
        ,Map.entry("Reprenez le travail avant de demander une tâche",
            "Resume work before requesting a task")
        ,Map.entry("Tâche introuvable", "Task not found")
        ,Map.entry("Plan de l'atelier", "Workshop floor plan")
        ,Map.entry("Position de l'emplacement enregistrée", "Storage location position saved")
        ,Map.entry("Aucun stock dans cet emplacement", "No stock at this location")
        ,Map.entry("Stockage et pièces", "Storage and pieces")
        ,Map.entry("Ajouter un emplacement", "Add storage location")
        ,Map.entry("Ajouter une pièce", "Add piece")
        ,Map.entry("Référence pièce", "Piece reference")
        ,Map.entry("Pièce", "Piece")
        ,Map.entry("Pièce nécessaire", "Required piece")
        ,Map.entry("Définir une capacité", "Set capacity")
        ,Map.entry("Capacité maximale", "Maximum capacity")
        ,Map.entry("Illimité", "Unlimited")
        ,Map.entry("La capacité est inférieure au stock actuel",
            "Capacity is lower than current stock")
        ,Map.entry("Commander des pièces", "Order pieces")
        ,Map.entry("Approvisionner", "Supply")
        ,Map.entry("Commander", "Order")
        ,Map.entry("Préfixe des références", "Reference prefix")
        ,Map.entry("Commande enregistrée", "Order recorded")
        ,Map.entry("Réceptionner", "Receive")
        ,Map.entry("Réceptionner la pièce", "Receive piece")
        ,Map.entry("La capacité est insuffisante", "Storage capacity is insufficient")
        ,Map.entry("Besoins de pièces primaires", "Primary piece requirements")
        ,Map.entry("Pièce primaire", "Primary piece")
        ,Map.entry("Besoin", "Required")
        ,Map.entry("Stock disponible", "Available stock")
        ,Map.entry("À commander", "To order")
        ,Map.entry("Emplacement", "Location")
        ,Map.entry("Impossible de supprimer cette pièce", "Unable to delete this piece")
        ,Map.entry("Bonjour", "Hello")
        ,Map.entry("Voici les points qui demandent votre attention dans l'atelier.",
            "Here are the items that need your attention in the workshop.")
        ,Map.entry("Ordres actifs", "Active orders")
        ,Map.entry("Tâches en cours", "Tasks in progress")
        ,Map.entry("Machines à vérifier", "Machines to check")
        ,Map.entry("Matières à réapprovisionner", "Materials to replenish")
        ,Map.entry("Accès rapides", "Quick actions")
        ,Map.entry("Suivre la production", "Track production")
        ,Map.entry("Gérer les produits", "Manage products")
        ,Map.entry("Voir stocks et commandes", "View stock and orders")
        ,Map.entry("Voir l'atelier", "View the workshop")
        ,Map.entry("Ouvrir", "Open")
        ,Map.entry("PILOTAGE", "OVERVIEW")
        ,Map.entry("RESSOURCES", "RESOURCES")
        ,Map.entry("Mon travail", "My work")
        ,Map.entry("Accueil", "Home")
        ,Map.entry("Production", "Production")
        ,Map.entry("Équipe", "Team")
        ,Map.entry("Mon profil", "My profile")
        ,Map.entry("Produits & stocks", "Products & stock")
        ,Map.entry("Stocks & approvisionnement", "Stock & purchasing")
        ,Map.entry("Créer un produit", "Create product")
        ,Map.entry("Type de produit", "Product type")
        ,Map.entry("Tous les types", "All types")
        ,Map.entry("Matières premières", "Raw materials")
        ,Map.entry("Produits intermédiaires", "Intermediate products")
        ,Map.entry("Produits finis", "Finished products")
        ,Map.entry("À classer", "Needs classification")
        ,Map.entry("Rechercher par code ou description", "Search by code or description")
        ,Map.entry("Code", "Code")
        ,Map.entry("Description", "Description")
        ,Map.entry("Catégorie", "Category")
        ,Map.entry("Matière première", "Raw material")
        ,Map.entry("Produit intermédiaire", "Intermediate product")
        ,Map.entry("Produit fini", "Finished product")
        ,Map.entry("Unité", "Unit")
        ,Map.entry("Stock total", "Total stock")
        ,Map.entry("Sélectionnez un produit", "Select a product")
        ,Map.entry("Nomenclature", "Bill of materials")
        ,Map.entry("Ajouter un composant", "Add component")
        ,Map.entry("Composant", "Component")
        ,Map.entry("Quantité par unité", "Quantity per unit")
        ,Map.entry("Retirer", "Remove")
        ,Map.entry("Fabrication", "Manufacturing")
        ,Map.entry("Configurer les étapes", "Configure steps")
        ,Map.entry("Ce produit existait avant la nouvelle classification. Modifiez-le pour choisir son type.",
            "This product predates product classification. Edit it to choose its type.")
        ,Map.entry("Les matières premières sont approvisionnées depuis la page Stocks.",
            "Raw materials are replenished from the Stock page.")
        ,Map.entry("Quantité par unité fabriquée", "Quantity per unit manufactured")
        ,Map.entry("Référence de gamme", "Routing reference")
        ,Map.entry("Stock", "Stock")
        ,Map.entry("Stocks", "Stock")
        ,Map.entry("Quantité", "Quantity")
        ,Map.entry("Ajuster", "Adjust")
        ,Map.entry("Approvisionnement", "Purchasing")
        ,Map.entry("Besoin estimé", "Estimated need")
        ,Map.entry("Créer une commande", "Create purchase order")
        ,Map.entry("Commandes en cours", "Open orders")
        ,Map.entry("Suggestions calculées depuis les ordres actifs",
            "Suggestions calculated from active production orders")
        ,Map.entry("Nouvelle commande", "New purchase order")
        ,Map.entry("Commande", "Purchase order")
        ,Map.entry("Commandé", "Ordered")
        ,Map.entry("Reçu", "Received")
        ,Map.entry("Quantité à commander", "Quantity to order")
        ,Map.entry("Réceptionner la commande", "Receive purchase order")
        ,Map.entry("Quantité reçue", "Quantity received")
        ,Map.entry("La quantité reçue dépasse le reste à recevoir",
            "Received quantity exceeds the remaining amount")
        ,Map.entry("Le stock ne peut pas devenir négatif", "Stock cannot become negative")
        ,Map.entry("Stock introuvable", "Stock balance not found")
        ,Map.entry("Impossible de créer la commande", "Unable to create purchase order")
        ,Map.entry("Impossible d'enregistrer la réception", "Unable to record receipt")
        ,Map.entry("Impossible de mettre à jour le stock", "Unable to update stock")
        ,Map.entry("Motif", "Reason")
        ,Map.entry("Ajuster le stock", "Adjust stock")
        ,Map.entry("Nouvelle quantité", "New quantity")
        ,Map.entry("Sélectionnez une matière première", "Select a raw material")
        ,Map.entry("Sélectionnez un emplacement", "Select a storage location")
        ,Map.entry("Cycle détecté dans les nomenclatures", "Cycle detected in bills of materials")
        ,Map.entry("Une erreur est survenue pendant l'opération",
            "An error occurred while processing the operation")
        ,Map.entry("État des machines", "Machine status")
        ,Map.entry("Ateliers configurés", "Configured workshops")
        ,Map.entry("Gérer les machines", "Manage machines")
        ,Map.entry("Gérer les équipements", "Manage equipment")
        ,Map.entry("Suivi atelier", "Shop-floor")
        ,Map.entry("Planifier et suivre les ordres", "Plan and track orders")
        ,Map.entry("Activité de l'atelier", "Workshop activity")
        ,Map.entry("Inviter un membre", "Invite a team member")
        ,Map.entry("Créer l'invitation", "Create invitation")
        ,Map.entry("Invitation créée", "Invitation created")
        ,Map.entry("Fermer", "Close")
        ,Map.entry("Seules les matières premières peuvent être commandées",
            "Only raw materials can be ordered")
        ,Map.entry("Impossible d'enregistrer l'opérateur", "Unable to save operator")
        ,Map.entry("Opérateur introuvable", "Operator not found")
        ,Map.entry("Impossible d'enregistrer la machine", "Unable to save machine")
        ,Map.entry("Machine introuvable", "Machine not found")
        ,Map.entry("Aucun emplacement n'est configuré pour le stock de sortie",
            "No storage location is configured for produced stock")
        ,Map.entry("Cette invitation a déjà été utilisée", "This invitation has already been used")
        ,Map.entry("Impossible de finaliser l'inscription", "Unable to complete registration")
        ,Map.entry("Référence", "Reference")
        ,Map.entry("Type", "Type")
        ,Map.entry("Coût/h", "Hourly cost")
        ,Map.entry("Coût horaire", "Hourly cost")
    );

    private I18n() {
    }

    public static String t(String french) {
        return isFrench() ? french : ENGLISH.getOrDefault(french, french);
    }

    public static boolean isFrench() {
        return "fr".equals(getLocale());
    }

    public static String getLocale() {
        VaadinSession session = VaadinSession.getCurrent();
        if (session == null) {
            return "en";
        }
        String locale = (String) session.getAttribute(LOCALE_KEY);
        return locale == null ? "en" : locale;
    }

    public static void setLocale(String locale) {
        if (!"fr".equals(locale) && !"en".equals(locale)) {
            throw new IllegalArgumentException("Unsupported locale: " + locale);
        }
        VaadinSession.getCurrent().setAttribute(LOCALE_KEY, locale);
    }
}
