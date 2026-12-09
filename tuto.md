# Tutoriel : créer et fabriquer une casserole

Ce guide décrit comment fabriquer une casserole à partir d'une poignée en
plastique et d'un fond en métal. Les quantités sont à adapter à votre procédé.

```text
PLASTIQUE ──(moulage)──> POIGNEE ──┐
                                   ├──(assemblage)──> CASSEROLE
METAL ──────(formage)──> FOND ─────┘
```

Une gamme est une façon de fabriquer un produit. Chaque gamme possède ses
propres étapes, matières consommées, compétences et rendements. Un produit peut
donc avoir plusieurs gammes alternatives.

## 1. Préparer l'atelier et les machines

Dans **Atelier**, vérifiez qu'un atelier existe. Les machines et produits
doivent être associés à un atelier.

### Créer les compétences

Dans l'onglet **Capacités**, ajoutez les compétences nécessaires :

| Compétence | Utilisation |
|---|---|
| Moulage plastique | Fondre et mouler la poignée |
| Formage métal | Mettre en forme le fond |
| Assemblage | Fixer la poignée au fond |

Une compétence décrit le savoir-faire requis pour une étape.

### Créer les machines et leur attribuer des compétences

Dans **Machines**, créez chaque machine avec sa référence, sa description, son
atelier, son type, son coût horaire, sa position et son statut. Attribuez à
chaque machine les compétences qu'elle peut réaliser :

- presse à injection → **Moulage plastique** ;
- presse de formage → **Formage métal** ;
- poste d'assemblage → **Assemblage**.

Il n'y a pas de fiche Équipement à créer séparément. La machine est la ressource
physique. Quand une tâche est demandée, l'application choisit une machine
disponible avec la compétence requise et autorisée pour l'opérateur.

Dans **Équipe**, associez ensuite les machines nécessaires aux opérateurs.

## 2. Créer les produits

Dans **Produits**, cliquez sur **Créer un produit** pour chaque ligne :

| Code suggéré | Description | Type | Unité |
|---|---|---|---|
| `PLASTIQUE` | Granulés ou matière plastique | Matière première | kg ou unité d'achat |
| `METAL` | Tôle ou matière métallique | Matière première | pièce ou kg |
| `POIGNEE` | Poignée de casserole | Produit intermédiaire | pièce |
| `FOND` | Fond de casserole | Produit intermédiaire | pièce |
| `CASSEROLE` | Casserole assemblée | Produit fini | pièce |

Choisissez l'unité de chaque matière selon la façon dont vous la commandez et
la mesurez. L'unité ne pourra plus être modifiée après l'enregistrement de
mouvements de stock.

## 3. Définir les gammes sur la fiche produit

Sélectionnez un produit intermédiaire ou fini dans **Produits**. Dans la
section **Fabrication par gamme**, cliquez sur **Ajouter une gamme**, donnez-lui
une référence, puis cliquez sur **Définir les étapes**.

Pour chaque étape, renseignez :

1. l'opération et sa durée estimée ;
2. la compétence requise ;
3. une ou plusieurs entrées consommées par cycle et leur quantité ;
4. un ou plusieurs résultats produits par cycle et leur quantité.

Les quantités sont exprimées dans l'unité du produit. Par exemple, si le
plastique est géré en kg, saisissez les kg consommés pour un cycle de moulage.
Les machines compatibles avec la compétence sont affichées.

Créez les gammes suivantes :

| Produit | Étape | Entrées par cycle | Compétence | Résultat par cycle |
|---|---|---|---|---|
| `POIGNEE` | Fondre et mouler la poignée | quantité réelle de `PLASTIQUE` | Moulage plastique | `1 POIGNEE` |
| `FOND` | Mettre en forme la tôle | quantité réelle de `METAL` | Formage métal | `1 FOND` |
| `CASSEROLE` | Assembler le fond et la poignée | `1 FOND` + `1 POIGNEE` | Assemblage | `1 CASSEROLE` |

### Plusieurs méthodes pour un même produit

Ajoutez plusieurs gammes à un produit si vous pouvez le fabriquer de façons
différentes. Chaque gamme conserve ses propres matières et quantités. Par
exemple, une gamme peut utiliser une plaque entière, une autre des chutes déjà
en stock. Choisissez la gamme voulue lors de la création de l'ordre de
production.

### Une étape peut produire plusieurs pièces

Pour couper une plaque de métal en deux demi-plaques, créez un produit
`DEMI-PLAQUE`, puis définissez une étape ainsi :

| Entrée par cycle | Opération | Résultat par cycle |
|---|---|---|
| `1 PLAQUE` | Découper — compétence Découpe métal | `2 DEMI-PLAQUE` |

Un ordre de 5 demi-plaques nécessitera 3 cycles et produira 6 pièces. La pièce
supplémentaire restera en stock. Le calcul du nombre de cycles tient compte des
rendements des étapes et des intermédiaires produits par les étapes précédentes.

## 4. Créer un emplacement et approvisionner les matières

Dans **Stocks & approvisionnement**, onglet **Stock**, créez un emplacement
pour l'atelier.

Dans l'onglet **Approvisionnement** :

1. cliquez sur **Nouvelle commande** ;
2. choisissez `PLASTIQUE` ou `METAL` et la quantité à commander ;
3. enregistrez la commande ;
4. à la réception, cliquez sur **Réceptionner** et indiquez la quantité ainsi
   que l'emplacement.

Répétez pour les matières premières nécessaires. Une étape ne pourra pas
démarrer si ses entrées ne sont pas en stock.

## 5. Fabriquer les poignées et les fonds

Dans **Production**, créez un ordre pour `POIGNEE`, choisissez sa gamme, la
quantité voulue et l'emplacement de sortie. Créez ensuite un ordre similaire
pour `FOND`.

Les opérateurs vont dans **Mon travail** et cliquent sur **Demander une tâche**.
Au démarrage, les entrées de l'étape sont consommées dans une transaction. À la
fin, les résultats sont ajoutés au stock dans la même transaction que la
validation de la tâche.

## 6. Assembler les casseroles

Quand le stock contient assez de poignées et de fonds :

1. dans **Production**, créez un ordre pour `CASSEROLE` ;
2. choisissez la gamme d'assemblage, la quantité et l'emplacement de sortie ;
3. les opérateurs demandent puis terminent les tâches d'assemblage ;
4. suivez la progression dans **Production** et les mouvements dans
   **Stocks & approvisionnement**.

Pour `N` casseroles, l'étape d'assemblage consomme `N` poignées et `N` fonds.

## Si aucune tâche n'est proposée

Vérifiez que :

- la matière nécessaire est en stock et a été réceptionnée ;
- la dernière étape de la gamme produit bien le produit de l'ordre ;
- chaque étape possède au moins une entrée, un résultat et une compétence ;
- une machine disponible possède cette compétence ;
- l'opérateur est autorisé à utiliser cette machine ;
- les étapes précédentes de la gamme ont terminé les cycles requis ;
- l'ordre de production est actif et dispose d'un emplacement de sortie.
