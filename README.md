# Mijote

[![CI](https://github.com/AlexisRodenas/mijote/actions/workflows/ci.yml/badge.svg)](https://github.com/AlexisRodenas/mijote/actions/workflows/ci.yml)

**Meal planning from what you already have, community recipes and a smart shopping list · Planning de repas à partir de ce que vous avez, recettes communautaires et liste de courses intelligente**

🇬🇧 [English](#english) · 🇫🇷 [Français](#français)

![Week plan](docs/screenshots/week.png)

---

## English

Mijote plans the meals of your week from your tastes and from what is already in your kitchen, then writes the shopping list of what is missing. Members share their own recipes, rate and comment them.

I started this project to learn Java, Spring Boot and React, the stack I see most often in junior developer job offers.

> **Status**: the REST API and the web interface work and are tested. Coming next: filling the pantry from a photo, then deployment.

### Features

- Account and preferences: household size, diet (omnivore, pescatarian, vegetarian, vegan), allergens (the 14 EU allergens), ingredients you never want, maximum cooking time, number of meals per week.
- Pantry: what you have at home, with expiry dates; what expires within 4 days is listed first. Quantities are merged and converted between units (2 onions ↔ 220 g, 2 tablespoons of oil ↔ 27.6 g).
- Community recipes: search by title, diet, time and tag; create, edit, make public or private, rate and comment. Quantities follow the number of people. Allergens and compatible diets are computed from the ingredients. 26 original recipes are provided.
- Week planner: suggests the meals of the week. With "use my stock first", it favours recipes the pantry already covers and ingredients that expire soon; the simulated stock is consumed meal after meal, so two recipes can't both count on the same ingredients. Any meal can be swapped.
- Shopping list: only what is missing, scaled to the household, rounded to what you can buy and sorted by supermarket aisle. Ticking an item puts it in the pantry.

**Coming next**: photo of a shopping list or a receipt (OCR with Tesseract, or a vision AI when an API key is set) to fill the pantry, barcode scan with Open Food Facts, deployment.

| Shopping list | Pantry | Recipe | Phone |
| --- | --- | --- | --- |
| ![Shopping list](docs/screenshots/shopping-list.png) | ![Pantry](docs/screenshots/pantry.png) | ![Recipe](docs/screenshots/recipe.png) | ![Week on a phone](docs/screenshots/week-mobile.png) |

### Stack

| Layer | Tools |
| --- | --- |
| API | Java 21, Spring Boot 4 (Web MVC, Data JPA, Security, Validation), JWT (OAuth2 resource server) |
| Database | PostgreSQL 17, Flyway migrations, Hibernate |
| Web interface | React 19, TypeScript, React Router, Vite |
| Tests | JUnit 5, AssertJ, MockMvc integration tests against PostgreSQL; Vitest and Testing Library |
| CI | GitHub Actions: API tests with a PostgreSQL service container; lint, tests and build of the interface |

### Run it

Requirements: JDK 21, Node.js 22.22 or newer, and PostgreSQL 17 with a `mijote` user (password `mijote`) owning the databases `mijote` and `mijote_test`.

```bash
docker compose up -d db          # PostgreSQL with both databases, if you have Docker

cd backend
./mvnw spring-boot:run           # API on http://localhost:8080
./mvnw test                      # unit and integration tests

cd frontend
npm install
npm run dev                      # interface on http://localhost:5173
npm test                         # interface tests
```

API settings come from environment variables: `DB_URL`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET` (at least 32 characters, required outside development), `CORS_ORIGINS`. The interface reads the API address from `VITE_API_URL` (default `http://localhost:8080`, see `frontend/.env.example`).

### API overview

| Endpoint | What it does |
| --- | --- |
| `POST /api/auth/register`, `POST /api/auth/login` | Account creation and login, returns a JWT |
| `GET/PUT /api/me/preferences` | Diet, allergens, household, planning options |
| `GET /api/ingredients?q=` | Ingredient search (autocomplete) |
| `GET /api/recipes?q=&tag=&diet=&maxMinutes=&mine=` | Recipe search, paginated |
| `POST/PUT/DELETE /api/recipes/{id}`, `PUT /api/recipes/{id}/rating` | Community recipes and ratings |
| `GET/POST/PUT/DELETE /api/pantry`, `POST /api/pantry/batch` | Pantry |
| `POST /api/plans`, `GET /api/plans/current`, `PUT /api/plans/{id}/meals/{mealId}` | Week plan |
| `PUT /api/plans/{id}/shopping/{itemId}` | Tick a shopping item (adds it to the pantry) |

Errors are returned as RFC 9457 problem details.

### Code layout

**API** (`backend/src/main/java/io/github/alexisrodenas/mijote`)

| Package | Content |
| --- | --- |
| `user` | Accounts, JWT issuing, preferences |
| `ingredient` | Ingredients, aisles, allergens, diets, unit conversion (`Quantities`) |
| `recipe` | Recipes, search (`RecipeSearch`, JPA Criteria), ratings |
| `pantry` | Pantry |
| `planner` | `MealPlanner` (scoring, pure logic), `ShoppingCalculator`, plans and shopping lists |
| `seed` | Provided ingredients and recipes (`src/main/resources/seed`) |

**Interface** (`frontend/src`)

| Folder | Content |
| --- | --- |
| `api` | Typed API client: token, errors translated to French, one function per endpoint |
| `auth` | Signed-in user (React context), protected pages |
| `pages` | One component per page: week, shopping list, pantry, recipes, recipe form, preferences |
| `components` | Layout, ingredient autocomplete, stars, loading and error states |
| `lib` | Quantity, date and expiry formatting, French labels, data loading hook |

---

## Français

Mijote planifie les repas de votre semaine selon vos goûts et selon ce qu'il y a déjà dans votre cuisine, puis écrit la liste de courses de ce qui manque. Les membres partagent leurs propres recettes, les notent et les commentent.

J'ai commencé ce projet pour apprendre Java, Spring Boot et React, les technologies que je vois le plus souvent dans les offres de développeur junior.

> **État** : l'API REST et l'interface web fonctionnent et sont testées. Prochaines étapes : remplir le garde-manger à partir d'une photo, puis la mise en ligne.

### Fonctionnalités

- Compte et préférences : taille du foyer, régime (omnivore, pescétarien, végétarien, vegan), allergènes (les 14 allergènes européens), ingrédients refusés, temps de cuisine maximal, nombre de repas par semaine.
- Garde-manger : ce que vous avez chez vous, avec les dates de péremption ; ce qui périme dans les 4 jours apparaît en premier. Les quantités sont additionnées et converties entre unités (2 oignons ↔ 220 g, 2 cuillères à soupe d'huile ↔ 27,6 g).
- Recettes communautaires : recherche par titre, régime, temps et étiquette ; créer, modifier, rendre publiques ou privées, noter et commenter. Les quantités suivent le nombre de personnes. Les allergènes et les régimes compatibles sont calculés à partir des ingrédients. 26 recettes originales sont fournies.
- Planning de la semaine : propose les repas de la semaine. Avec « utiliser d'abord mon garde-manger », il privilégie les recettes que le stock couvre déjà et les ingrédients qui périment bientôt ; le stock simulé est consommé repas après repas, pour que deux recettes ne comptent pas sur les mêmes ingrédients. Chaque repas peut être remplacé.
- Liste de courses : uniquement ce qui manque, adapté au foyer, arrondi à ce qu'on peut acheter et rangé par rayon. Cocher un article l'ajoute au garde-manger.

**À venir** : photo d'une liste de courses ou d'un ticket de caisse (OCR avec Tesseract, ou IA de vision si une clé API est configurée) pour remplir le garde-manger, scan de codes-barres avec Open Food Facts, mise en ligne.

### Technologies

| Couche | Outils |
| --- | --- |
| API | Java 21, Spring Boot 4 (Web MVC, Data JPA, Security, Validation), JWT (OAuth2 resource server) |
| Base de données | PostgreSQL 17, migrations Flyway, Hibernate |
| Interface web | React 19, TypeScript, React Router, Vite |
| Tests | JUnit 5, AssertJ, tests d'intégration MockMvc sur PostgreSQL ; Vitest et Testing Library |
| CI | GitHub Actions : tests de l'API avec PostgreSQL en conteneur de service ; lint, tests et build de l'interface |

### Lancer le projet

Prérequis : JDK 21, Node.js 22.22 ou plus récent, et PostgreSQL 17 avec un utilisateur `mijote` (mot de passe `mijote`) propriétaire des bases `mijote` et `mijote_test`.

```bash
docker compose up -d db          # PostgreSQL avec les deux bases, si vous avez Docker

cd backend
./mvnw spring-boot:run           # API sur http://localhost:8080
./mvnw test                      # tests unitaires et d'intégration

cd frontend
npm install
npm run dev                      # interface sur http://localhost:5173
npm test                         # tests de l'interface
```

Sous Windows sans Docker, `scripts/dev-db.ps1 start` démarre un PostgreSQL local installé dans `%LOCALAPPDATA%\mijote`.

L'API se configure par des variables d'environnement : `DB_URL`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET` (au moins 32 caractères, obligatoire hors développement), `CORS_ORIGINS`. L'interface lit l'adresse de l'API dans `VITE_API_URL` (par défaut `http://localhost:8080`, voir `frontend/.env.example`).

### Aperçu de l'API

| Point d'accès | Rôle |
| --- | --- |
| `POST /api/auth/register`, `POST /api/auth/login` | Création de compte et connexion, renvoie un JWT |
| `GET/PUT /api/me/preferences` | Régime, allergènes, foyer, options du planning |
| `GET /api/ingredients?q=` | Recherche d'ingrédients (autocomplétion) |
| `GET /api/recipes?q=&tag=&diet=&maxMinutes=&mine=` | Recherche de recettes, paginée |
| `POST/PUT/DELETE /api/recipes/{id}`, `PUT /api/recipes/{id}/rating` | Recettes communautaires et notes |
| `GET/POST/PUT/DELETE /api/pantry`, `POST /api/pantry/batch` | Garde-manger |
| `POST /api/plans`, `GET /api/plans/current`, `PUT /api/plans/{id}/meals/{mealId}` | Planning de la semaine |
| `PUT /api/plans/{id}/shopping/{itemId}` | Cocher un article (l'ajoute au garde-manger) |

Les erreurs sont renvoyées au format « problem details » (RFC 9457).

### Organisation du code

**API** (`backend/src/main/java/io/github/alexisrodenas/mijote`)

| Package | Contenu |
| --- | --- |
| `user` | Comptes, émission des JWT, préférences |
| `ingredient` | Ingrédients, rayons, allergènes, régimes, conversion d'unités (`Quantities`) |
| `recipe` | Recettes, recherche (`RecipeSearch`, JPA Criteria), notes |
| `pantry` | Garde-manger |
| `planner` | `MealPlanner` (score, logique pure), `ShoppingCalculator`, plannings et listes de courses |
| `seed` | Ingrédients et recettes fournis (`src/main/resources/seed`) |

**Interface** (`frontend/src`)

| Dossier | Contenu |
| --- | --- |
| `api` | Client typé de l'API : jeton, erreurs traduites en français, une fonction par point d'accès |
| `auth` | Utilisateur connecté (contexte React), pages protégées |
| `pages` | Un composant par page : semaine, liste de courses, garde-manger, recettes, formulaire de recette, préférences |
| `components` | Mise en page, autocomplétion des ingrédients, étoiles, états de chargement et d'erreur |
| `lib` | Mise en forme des quantités, des dates et des péremptions, libellés français, chargement des données |

## License · Licence

[MIT](LICENSE)
