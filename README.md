# Workshop Management

## English

Workshop Management is a Spring Boot and Vaadin application for managing
workshops and production planning.

### Features

- Task-oriented manager, operator, and administrator workspaces.
- Product catalogue for raw materials, intermediate goods, and finished
  products, with standard units.
- Quantity-based stock by storage location, movement history, purchase orders,
  receipts, and replenishment suggestions based on active operation inputs.
- Workshop and machine management from task-related screens. Each machine
  combines its physical reference and description with its production
  capabilities, cost, status, and floor-plan position.
- Alternative manufacturing routings for the same product, each with its own
  operation inputs, outputs, capabilities, and per-cycle yields.
- Transactional material consumption and output stock movements for every
  completed production cycle, including multi-unit yields.
- Production orders with automatic decomposition into specialized goals.
- On-demand task requests by operators.
- Automatic machine selection based on capability, operator authorization,
  availability, and hourly cost.
- Operator pause, resume, and task completion workflow.
- Interactive 2D workshop floor plan with movable and resizable machines.
- Invitation-only account creation managed by administrators.
- English and French user interface.

### Requirements

- Java 25
- Maven (or the included Maven Wrapper)
- MySQL

### Configuration

Copy the example environment file and fill in the database credentials:

```bash
cp .env.example .env
```

The application reads `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER` (optional),
and `DB_PASSWORD`. Never commit `.env`; it contains local credentials.

### Run the application

```bash
./mvnw spring-boot:run
```

On Windows:

```bat
mvnw.cmd spring-boot:run
```

Open <http://localhost:8080>.

Database migrations are applied by the application. The first launch provides
the initial setup page when no user exists.

### Build and package

```bash
./mvnw clean package
java -jar target/*.war
```

### Database reset

The reset command deletes all database tables and reapplies every migration.
It is destructive and requires an explicit confirmation flag:

```bash
./mvnw compile exec:java \
  -Dexec.mainClass=fr.ascol.database.ResetDatabaseCommand \
  -Dexec.args=--confirm-reset
```

Administrators can also apply migrations and reset production goals and tasks
from the Administration section.

### Automatic deployment to Tomcat

The `main` branch is built and deployed automatically by
`.github/workflows/deploy.yml`. The workflow deploys the WAR through the
Tomcat Manager text API over HTTPS.

Configure these GitHub repository secrets before enabling the workflow:

- `TOMCAT_USER`: a Tomcat user with the `manager-script` role.
- `TOMCAT_PASSWORD`: the corresponding password.
- `APP_ENV`: the complete production `.env` content, including `DB_HOST`,
  `DB_PORT`, `DB_NAME`, `DB_USER`, and `DB_PASSWORD`.

The application is deployed at the root context `/`, so it is available at
the root of the configured domain. Do not put Tomcat credentials or database
credentials in the repository or in `.env`.

### License

This project is distributed under the [MIT License](./LICENSE).

## Français

Workshop Management est une application Spring Boot et Vaadin de gestion
d'ateliers et de planification de production.

### Fonctionnalités

- Espaces de travail orientés tâches pour les responsables, ouvriers et
  administrateurs.
- Catalogue de matières premières, produits intermédiaires et produits finis,
  avec unités standard et nomenclatures.
- Stock en quantités par emplacement, historique des mouvements, commandes,
  réceptions et suggestions de réapprovisionnement calculées à travers les
  composants des produits.
- Gestion de l'atelier, des machines, équipes, capacités et gammes depuis les
  écrans liés aux tâches. Chaque machine rassemble sa référence, sa description,
  ses capacités de production, son coût, son statut et sa position sur le plan.
- Plusieurs gammes de fabrication alternatives pour un même produit.
- Ordres de production décomposés automatiquement en objectifs spécialisés.
- Demande de tâches à la demande par les ouvriers.
- Choix automatique de la machine selon la capacité, les autorisations de
  l'opérateur, la disponibilité et le coût horaire.
- Gestion de la pause, de la reprise et de la fin des tâches.
- Plan 2D interactif avec machines déplaçables et redimensionnables.
- Création de comptes par invitation gérée par les administrateurs.
- Interface disponible en anglais et en français.

### Prérequis

- Java 25
- Maven (ou le Maven Wrapper inclus)
- MySQL

### Développement avec une base locale

Avec Docker et Docker Compose disponibles, lancez `./scripts/dev run`.
Le script démarre MySQL 8.4 sur `127.0.0.1:3307`, attend que la base
`workshop_dev` soit prête puis lance Vaadin sur <http://127.0.0.1:8080>.
Il utilise les identifiants de développement définis dans `compose.yaml`.

- `./scripts/dev test` exécute les tests Maven sans démarrer MySQL.
- `./scripts/dev db-stop` arrête MySQL et conserve ses données pour le prochain lancement.
- `./mvnw clean package` produit le WAR dans `target/`.

Le POM et le déploiement Tomcat ciblent Java 21. Le poste de développement
et l’image Docker utilisent Java 25.

### Configuration

Copiez le fichier d'environnement d'exemple et renseignez les identifiants
de la base de données :

```bash
cp .env.example .env
```

L'application utilise `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER` (facultatif)
et `DB_PASSWORD`. Ne committez jamais `.env` : il contient des identifiants
locaux.

### Lancer l'application

```bash
./mvnw spring-boot:run
```

Sous Windows :

```bat
mvnw.cmd spring-boot:run
```

Ouvrez <http://localhost:8080>.

Les migrations de base de données sont appliquées par l'application. Au
premier lancement, la page de configuration initiale est affichée lorsqu'il
n'existe encore aucun utilisateur.

### Compiler et empaqueter

```bash
./mvnw clean package
java -jar target/*.war
```

### Réinitialiser la base de données

La commande de réinitialisation supprime toutes les tables puis réapplique
toutes les migrations. Cette opération est destructive et nécessite un
paramètre de confirmation explicite :

```bash
./mvnw compile exec:java \
  -Dexec.mainClass=fr.ascol.database.ResetDatabaseCommand \
  -Dexec.args=--confirm-reset
```

Les administrateurs peuvent également appliquer les migrations et réinitialiser
les objectifs de production et les tâches depuis la section Administration.

### Déploiement automatique sur Tomcat

La branche `main` est compilée et déployée automatiquement par
`.github/workflows/deploy.yml`. Le workflow déploie le WAR via l'API texte
Tomcat Manager en HTTPS.

Configurez ces secrets dans les paramètres du dépôt GitHub avant d'activer le
workflow :

- `TOMCAT_USER` : un utilisateur Tomcat possédant le rôle `manager-script` ;
- `TOMCAT_PASSWORD` : le mot de passe correspondant ;
- `APP_ENV` : le contenu complet du fichier `.env` de production, avec
  `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER` et `DB_PASSWORD`.

L'application est déployée sous le contexte racine `/`, et sera donc
disponible à la racine du domaine configuré. Ne placez jamais les identifiants
Tomcat ou ceux de la base de données dans le dépôt ou dans `.env`.

### Licence

Ce projet est distribué sous [licence MIT](./LICENSE).
