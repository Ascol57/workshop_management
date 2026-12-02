# Tutoriel : créer et fabriquer une casserole

Ce guide suit l'exemple d'une casserole composée d'un fond métallique et d'une
poignée en plastique. Les quantités de matière sont à renseigner selon votre
recette réelle : elles ne sont pas imposées par l'application.

## Le modèle à créer

La casserole est le produit fini. Le fond et la poignée sont des produits
intermédiaires fabriqués séparément. Le plastique et le métal sont des matières
premières achetées.

```text
Casserole (produit fini)
├── 1 poignée (produit intermédiaire)
│   └── quantité de plastique nécessaire
└── 1 fond (produit intermédiaire)
    └── quantité de métal nécessaire
```

Cette structure permet de fabriquer et stocker les poignées et les fonds avant
de les assembler. Elle permet aussi de calculer les besoins en matières
premières à partir des commandes de production.

## 1. Préparer l'atelier et les machines

Dans le menu, ouvrez **Atelier**. Les capacités, équipements et machines se
gèrent dans les onglets de cette page.

### 1.1 Vérifier l'atelier

Dans **Vue d'ensemble**, vérifiez qu'un atelier existe. Si la liste est vide,
ajoutez-en un : les équipements et les produits doivent être associés à un
atelier.

### 1.2 Créer les capacités

Ouvrez l'onglet **Capacités**, puis cliquez sur **Ajouter**. Créez les capacités
qui seront utilisées par les étapes de fabrication :

| Capacité | Opération associée |
|---|---|
| Moulage plastique | Fondre le plastique et mouler la poignée |
| Formage métal | Mettre en forme le fond |
| Assemblage | Fixer la poignée au fond |

Une capacité décrit le savoir-faire requis. Elle sert ensuite à associer une
opération à une machine compatible.

### 1.3 Créer les équipements

Ouvrez l'onglet **Équipements**, puis **Ajouter**. Créez un équipement pour
chaque poste que vous voulez enregistrer, par exemple :

- une presse à injection ou une machine de moulage plastique ;
- une presse ou une machine de formage du métal ;
- un poste d'assemblage.

Renseignez une référence, une description et l'atelier. L'équipement est la
fiche de l'équipement physique à laquelle la machine sera rattachée.

### 1.4 Créer les machines

Ouvrez l'onglet **Machines**, puis cliquez sur **Ajouter**. Pour chaque machine,
renseignez son type, son coût horaire, sa position, son statut et l'équipement
correspondant. Cochez aussi les capacités qu'elle peut réaliser :

- machine de moulage plastique → **Moulage plastique** ;
- presse de formage → **Formage métal** ;
- poste d'assemblage → **Assemblage**.

L'équipement et les capacités sont nécessaires pour enregistrer une machine et
pour que le système puisse l'affecter aux opérations appropriées.

> Si la fusion du plastique et le moulage sont réalisés sur deux machines
> distinctes, créez deux capacités, deux machines et deux étapes dans la gamme
> de la poignée.

### 1.5 Autoriser les opérateurs à utiliser les machines

Dans **Équipe**, associez les machines nécessaires aux opérateurs. L'affectation
automatique ne peut pas proposer une tâche si aucun opérateur disponible n'est
autorisé à utiliser la machine compatible.

## 2. Créer les cinq produits

Ouvrez **Produits**, puis cliquez sur **Créer un produit** pour chaque ligne du
tableau. Choisissez le même atelier pour les composants et la casserole.

| Code suggéré | Description | Type | Unité |
|---|---|---|---|
| `PLASTIQUE` | Granulés ou matière plastique | Matière première | kg, ou l'unité utilisée à l'achat |
| `METAL` | Tôle ou matière métallique | Matière première | kg ou pièce, selon l'achat |
| `POIGNEE` | Poignée de casserole | Produit intermédiaire | pièce |
| `FOND` | Fond de casserole | Produit intermédiaire | pièce |
| `CASSEROLE` | Casserole assemblée | Produit fini | pièce |

Les codes sont des exemples : utilisez ceux qui conviennent à votre catalogue.
Choisissez l'unité des matières premières en fonction de la manière dont vous
les commandez et les mesurez. L'unité ne pourra plus être modifiée après
l'enregistrement de mouvements de stock pour le produit.

## 3. Définir les nomenclatures

Dans **Produits**, sélectionnez un produit dans la liste. Pour les produits
intermédiaires et finis, la fiche affiche la section **Nomenclature**.
Cliquez sur **Ajouter un composant** et saisissez la quantité nécessaire pour
fabriquer **une unité** du produit sélectionné.

Configurez les nomenclatures suivantes :

1. **POIGNEE** → composant **PLASTIQUE** : quantité réelle de plastique pour
   une poignée.
2. **FOND** → composant **METAL** : quantité réelle de métal pour un fond.
3. **CASSEROLE** → composant **POIGNEE** : `1` pièce.
4. **CASSEROLE** → composant **FOND** : `1` pièce.

Les quantités de plastique et de métal doivent correspondre à leurs unités :
par exemple, si le plastique est géré en kg, indiquez des kg par poignée.
L'application refuse les fractions pour les composants comptés en pièces et
empêche les dépendances circulaires entre nomenclatures.

## 4. Créer les gammes et leurs opérations

Toujours depuis la fiche d'un produit, dans la section **Fabrication** :

1. Cliquez sur **Ajouter une gamme**.
2. Donnez-lui une référence, par exemple `G-POIGNEE`.
3. Cliquez sur **Configurer les étapes**.
4. Ajoutez les opérations dans leur ordre d'exécution.

Créez une gamme pour chacun des produits fabriqués :

| Produit | Référence suggérée | Opération | Capacité |
|---|---|---|---|
| Poignée | `G-POIGNEE` | Faire fondre le plastique puis mouler la poignée | Moulage plastique |
| Fond | `G-FOND` | Mettre en forme le métal pour obtenir le fond | Formage métal |
| Casserole | `G-CASSEROLE` | Assembler la poignée et le fond | Assemblage |

Pour chaque opération, indiquez une description, une durée estimée et la
capacité correspondante. Dans le parcours de production par quantités,
l'application consomme automatiquement la nomenclature au démarrage de la
première opération. Le champ facultatif **Pièce nécessaire** concerne le
parcours historique avec des pièces suivies individuellement ; laissez-le vide
pour ces nouveaux produits.

## 5. Créer les emplacements et approvisionner les matières

Ouvrez **Stocks & approvisionnement**, onglet **Stock**. Cliquez sur **Ajouter
un emplacement** et créez au moins un emplacement pour l'atelier qui produira
les articles.

Ensuite, ouvrez l'onglet **Approvisionnement** :

1. Cliquez sur **Nouvelle commande**.
2. Choisissez **PLASTIQUE** ou **METAL**, puis indiquez la quantité à commander.
3. Enregistrez la commande.
4. Quand la matière arrive, cliquez sur **Réceptionner** pour la commande.
5. Indiquez la quantité reçue et l'emplacement de stockage.

Répétez pour les deux matières premières. Les quantités en stock doivent être
suffisantes pour démarrer les ordres de fabrication des poignées et des fonds.
Les suggestions d'approvisionnement sont calculées depuis les ordres actifs ;
elles ne remplacent pas la création et la réception d'une commande.

## 6. Fabriquer d'abord les poignées et les fonds

Ouvrez **Production**, puis cliquez sur **Ajouter**.

1. Créez un ordre pour **POIGNEE**, avec la quantité souhaitée, sa gamme
   `G-POIGNEE` et un emplacement de sortie.
2. Créez un autre ordre pour **FOND**, avec la quantité souhaitée, sa gamme
   `G-FOND` et un emplacement de sortie.
3. Les opérateurs ouvrent **Mon travail** et cliquent sur **Demander une tâche**.
   Une tâche n'est attribuable que si le stock de composants est suffisant et
   qu'une machine ainsi qu'un opérateur autorisé sont disponibles.
4. À la fin de chaque tâche, l'opérateur clique sur **Terminer**.

Quand leur dernière opération est terminée, les poignées et les fonds fabriqués
apparaissent dans le stock comme produits intermédiaires.

## 7. Assembler les casseroles

Après avoir vérifié que le stock contient assez de poignées et de fonds :

1. Dans **Production**, créez un ordre pour **CASSEROLE**.
2. Choisissez la gamme `G-CASSEROLE`, la quantité à fabriquer et l'emplacement
   de sortie.
3. Les opérateurs demandent puis terminent les tâches d'assemblage dans
   **Mon travail**.
4. Consultez la progression dans **Production** et les mouvements dans
   **Stocks & approvisionnement**.

Pour un ordre de `N` casseroles, la nomenclature demande `N` poignées et `N`
fonds. Vérifiez donc ces deux stocks avant de lancer l'assemblage.

## Si aucune tâche n'est proposée

Vérifiez les points suivants :

- les matières premières nécessaires sont en stock et ont été réceptionnées ;
- chaque produit fabriqué possède une gamme avec au moins une opération ;
- chaque opération utilise une capacité attribuée à une machine ;
- un opérateur disponible est autorisé à utiliser cette machine dans **Équipe** ;
- la quantité de poignées et de fonds couvre l'ordre d'assemblage ;
- l'ordre de production est actif et dispose d'un emplacement de sortie.
