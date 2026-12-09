# UX roadmap

## Product direction

Organize the application around the work people need to do, rather than around
database tables. Managers plan and monitor work; operators execute their next
task; administrators configure the workshop and people.

## Target navigation

### Manager

1. **Accueil** — production progress, material shortages, machine alerts, and
   shortcuts to the next useful action.
2. **Production** — production orders, a shop-floor task board, and an order
   detail showing operation progress and material readiness. The current
   general-goal, decomposition, and manager task screens become parts of this
   workflow.
3. **Produits & stocks**
   - Product catalogue filtered by raw material, intermediate, and finished
     product.
   - Guided product creation with standard units. Manufactured products can be
     saved as drafts and completed later.
   - Product details bring identity, bill of materials, manufacturing routing,
     and stock together.
   - Quantity-based stock by storage location, stock history, purchase orders,
     receipts, and recursive raw-material replenishment suggestions.
4. **Atelier** — one machine record contains the physical reference and
   description as well as its production capabilities, status, and cost. Keep
   the floor plan as an alternate view; do not require a separate equipment
   record for every machine.
5. **Équipe** — people, operator availability, machine authorizations, and
   invitations.
6. **Paramètres** — workshop configuration, storage locations, and
   administrator-only system operations.

### Operator

1. **Mon travail** — current task, task actions, material/machine context, and
   pause or resume actions.
2. **Historique** — completed and previous tasks.
3. **Mon profil** — editable personal details and account settings.

### Public/account screens

Keep first-time setup, login, and invitation acceptance outside the manager
navigation. Account creation remains invitation-only.

## Delivery phases

1. **Foundation and migration** — add product classification and units,
   product-component quantities, quantity-based stock/movements, purchase
   orders, and draft support. Preserve existing rows; infer legacy product
   types only where unambiguous and leave other products to classify.
2. **Navigation and role landing pages** — introduce the task-oriented manager
   and operator navigation and useful role-specific home pages.
3. **Products, stock, and purchasing** — implement catalogue, product
   creation/detail, bill of materials, stock by location, manual orders,
   receipts, and recursively calculated purchase suggestions.
4. **Production** — combine orders, operation progress, shop-floor visibility,
   and operator task execution without losing current assignment behavior.
5. **Workshop, team, and settings** — consolidate machine/capability and
   operator/user management; make workshop map a view within Atelier.
6. **Validation and cleanup** — run focused tests and a full Maven package,
   review migration compatibility, update user-facing documentation, and remove
   obsolete table-oriented navigation.

## UX and data principles

- One screen can represent several related records; database tables are not
  navigation destinations.
- Keep operator actions short and unambiguous; show technical details only
  where they help complete the current task.
- Track stock as quantities by product and location, with movements as the
  audit trail. Purchase movements reference their order line instead of
  duplicating its product; balances, received quantities, and order states are
  derived from movements. Use standard units (piece, kg, g, L, m).
- Treat raw materials as purchasable; treat intermediates and finished
  products as manufacturable. Use bills of materials to calculate gross
  requirements through intermediate products, then subtract available stock.
- A production order uses a product's manufacturing route and remains visible
  from planning through task completion.
- Keep current user data and production history; do not silently guess legacy
  product classifications.
