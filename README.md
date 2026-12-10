# Itadaki いただき

POC d'une application de nutrition réalisé avec Spring Boot et Spring AI (EPITA, décembre 2026).

L'utilisateur importe la photo de son assiette. L'IA reconnaît le plat, en donne une description, liste les aliments avec leur quantité, puis calcule les calories, les glucides, les lipides, les protéines et les fibres. Si l'analyse est fausse, l'utilisateur explique l'erreur et l'IA refait l'analyse de la même photo. Il peut aussi corriger les valeurs à la main, consulter l'historique de ses photos et de ses analyses, et suivre l'évolution de sa consommation.

## Fonctionnalités

- **Analyse d'un plat** : nom, description, aliments avec leur poids, calories, macronutriments, appréciation nutritionnelle et conseil.
- **Étiquettes sur la photo** : chaque aliment est repéré sur l'image. On peut masquer les étiquettes.
- **Deuxième analyse** : bouton « Ce n'est pas ça ». L'utilisateur donne des indications et l'IA refait l'analyse. Toutes les versions sont conservées.
- **Correction manuelle** du nom, du moment, des calories et des macros.
- **Classement des repas** en petit-déjeuner, déjeuner, collation ou dîner. Le moment est choisi au moment de l'import et peut être changé ensuite.
- **Journal quotidien** avec les calories restantes par rapport à l'objectif, et un calendrier pour consulter n'importe quel jour.
- **Historique** des photos, avec recherche par plat ou par aliment.
- **Évolution** sur 7 ou 30 jours : graphique des calories et moyenne des macros.
- **Profil** : objectif calorique quotidien et objectifs de macros qui en découlent.

## Technologies

| Besoin | Choix |
|---|---|
| Framework | Spring Boot 4.2 (Java 25) |
| IA | Spring AI 2.1, API Groq (compatible OpenAI), modèle multimodal `qwen/qwen3.8-27b` |
| Persistance | Spring Data JPA et base H2 enregistrée dans un fichier |
| Documentation de l'API | springdoc-openapi (Swagger UI) |
| Interface | HTML, CSS et JavaScript, servis par Spring Boot et branchés sur l'API REST |

## Lancer le projet

### 1. La clé d'API Groq

Crée une clé gratuite sur https://console.groq.com/keys, puis crée un fichier `secrets.properties` à la racine du projet :

```properties
spring.ai.openai.api-key=gsk_ta_cle
```

Ce fichier est exclu de Git par le `.gitignore`. Tu peux aussi passer la clé par la variable d'environnement `GROQ_API_KEY`.

### 2. Démarrer

```bash
./mvnw spring-boot:run
```

L'application est disponible sur http://localhost:8080.

Une seule instance peut tourner à la fois. Si une autre utilise déjà le port 8080 ou la base H2, le démarrage échoue.

## Liens utiles

| Quoi | Adresse |
|---|---|
| Application | http://localhost:8080 |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| Description OpenAPI (JSON) | http://localhost:8080/v3/api-docs |
| Console H2 | http://localhost:8080/h2-console |
| Javadoc en ligne | https://hajar-khettou.github.io/ITADAKI/javadoc/ |

## Tests

```bash
./mvnw test
```

76 tests (JUnit 5, AssertJ, Mockito), sans clé d'API ni appel à Groq : l'IA est simulée par des mocks, et la base est une H2 en mémoire (la vraie base `./data` n'est pas touchée).

| Classe de test | Ce qui est testé |
|---|---|
| `MomentTest` | Le moment déduit de l'heure, aux limites de chaque tranche (5 h, 11 h, 15 h, 18 h) |
| `RepasServiceImplTest` | Calcul des calories et des macros, bornes des valeurs de l'IA, vérification et réduction des photos, réanalyse, correction, journal, calendrier, statistiques |
| `AnalyseIaServiceImplTest` | Lecture de la réponse du modèle (JSON, balises `<think>`, texte autour), nouvel essai, pannes, contenu du message envoyé |
| `RepasRepositoryTest` | Tri de l'historique, recherche entre deux dates, suppression en cascade |
| `RepasControllerTest`, `SuiviControllerTest` | Routes, codes HTTP (201, 204, 400, 404, 422), validation et format des erreurs |
| `ItadakiApplicationTests` | Le démarrage de l'application |

## Javadoc

**📖 [Voir la Javadoc en ligne](https://hajar-khettou.github.io/ITADAKI/javadoc/)**

Toutes les classes, méthodes et champs sont documentés en Javadoc, et chaque package a son `package-info.java`. Une copie de la documentation HTML est dans [`docs/javadoc/`](docs/javadoc/), publiée par GitHub Pages.

Pour la regénérer après une modification du code :

```bash
./mvnw javadoc:javadoc -Dshow=private
rm -rf docs/javadoc && cp -r target/reports/apidocs docs/javadoc
```

Elle est d'abord créée dans `target/reports/apidocs/` : tu peux aussi ouvrir `target/reports/apidocs/index.html` directement dans un navigateur. Sans `-Dshow=private`, seules les classes et méthodes publiques apparaissent.

## Accéder à la base de données

L'application doit être lancée. Ouvre http://localhost:8080/h2-console et renseigne :

| Champ | Valeur |
|---|---|
| Driver Class | `org.h2.Driver` |
| JDBC URL | `jdbc:h2:file:./data/itadaki` |
| User Name | `sa` |
| Password | *(vide)* |

Les tables sont :

- `REPAS` : un repas, avec son nom, sa description, son moment, ses valeurs nutritionnelles et son appréciation.
- `REPAS_ALIMENT` : les aliments du repas, avec leur quantité, leurs calories et leur position sur la photo.
- `ANALYSE` : toutes les analyses successives d'un repas, avec les indications données par l'utilisateur.
- `PHOTO` : les images.

Les données sont enregistrées dans le dossier `data/`. Supprime ce dossier, application arrêtée, pour repartir d'une base vide.

## API REST

| Méthode | Route | Rôle |
|---|---|---|
| `POST` | `/api/repas` | Analyser une photo (multipart : `photo`, `moment` facultatif) |
| `POST` | `/api/repas/{id}/reanalyse` | Refaire l'analyse avec des indications (`{"indications": "..."}`) |
| `PUT` | `/api/repas/{id}` | Corriger un repas à la main |
| `PATCH` | `/api/repas/{id}/moment` | Changer le moment d'un repas (`{"moment": "DINER"}`) |
| `GET` | `/api/repas` | Historique des repas |
| `GET` | `/api/repas/{id}` | Détail d'un repas avec ses analyses |
| `GET` | `/api/repas/{id}/photo` | Photo d'un repas |
| `DELETE` | `/api/repas/{id}` | Supprimer un repas |
| `GET` | `/api/journal?date=AAAA-MM-JJ` | Repas et bilan d'une journée |
| `GET` | `/api/calendrier?mois=AAAA-MM` | Bilan de chaque jour d'un mois |
| `GET` | `/api/statistiques?jours=7` | Évolution sur une période |

Le moment vaut `PETIT_DEJEUNER`, `DEJEUNER`, `COLLATION` ou `DINER`. S'il n'est pas envoyé, il est déduit de l'heure : avant 11 h petit-déjeuner, de 11 h à 15 h déjeuner, de 15 h à 18 h collation, ensuite dîner.

## Comment les calories sont calculées

Les modèles de langage se trompent souvent quand on leur demande directement les calories d'un plat. Itadaki demande donc à l'IA, pour chaque aliment, sa quantité estimée en grammes et ses valeurs nutritionnelles pour 100 g (d'après les tables Ciqual et USDA). C'est le serveur qui calcule ensuite les valeurs de chaque aliment et les totaux du plat. La réponse de l'IA est demandée au format JSON. Si elle est illisible, l'appel est relancé une fois.

## Utiliser Ollama à la place de Groq

Le sujet autorise soit un modèle local avec Ollama, soit une API d'IA. Le projet utilise l'API Groq, car un modèle multimodal local demande beaucoup de mémoire. Pour passer à Ollama :

1. Installer Ollama, puis télécharger un modèle qui comprend les images, par exemple `ollama pull qwen2.5vl` ou `ollama pull llava`.
2. Dans `pom.xml`, remplacer `spring-ai-starter-model-openai` par `spring-ai-starter-model-ollama`.
3. Dans `application.properties`, remplacer les lignes `spring.ai.openai.*` par :

```properties
spring.ai.ollama.base-url=http://localhost:11434
spring.ai.ollama.chat.model=qwen2.5vl
```

4. Dans `AnalyseIaServiceImpl`, remplacer les options `OpenAiChatOptions` par leur équivalent Ollama, ou les retirer.

## Structure

```
src/main/java/fr/epita/team/itadaki
├── config        configuration de Swagger
├── controller    contrôleurs REST (repas, suivi)
├── dto           objets échangés avec l'API et avec l'IA
├── exception     exceptions et réponses d'erreur
├── model         entités JPA (Repas, Analyse, Aliment, Photo)
├── repository    accès aux données
└── service       logique métier et appel à l'IA
src/main/resources
├── application.properties
└── static        interface web (index.html, css, js)
```
