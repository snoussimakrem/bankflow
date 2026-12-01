# BankFlow — Backend Spring Boot (sans tests)

API bancaire **pédagogique**, pour opérations fictives uniquement. Java 21, Spring Boot 3.5, PostgreSQL, JWT, Flyway, Swagger.

## Démarrage

1. Installer Docker et Docker Compose.
2. Copier `.env.example` vers `.env`.
3. Générer une clé JWT aléatoire avec `openssl rand -base64 48` et remplacer `JWT_SECRET` dans `.env`.
4. Exécuter `docker compose up --build`.
5. Ouvrir `http://localhost:8080/swagger-ui.html`.

Pour lancer localement : `docker compose up -d db` puis exporter `JWT_SECRET` et lancer `mvn spring-boot:run` avec Maven 3.9+.

## Exemple de parcours API

**Inscription** : `POST /api/auth/register`
```json
{"fullName":"Client Demo","email":"demo@example.com","password":"DemoPass123!"}
```
**Connexion** : `POST /api/auth/login` avec email et password, puis utiliser `Authorization: Bearer <accessToken>`.

**Création de compte** : `POST /api/accounts`.

**Dépôt simulé** : `POST /api/accounts/{id}/deposits` : `{"amount":1000.00}`.

**Virement** : `POST /api/transfers`, ajouter un en-tête `Idempotency-Key: <UUID unique par intention>` :
```json
{"sourceId":1,"destinationId":2,"amount":200.00}
```

## API disponibles

- Authentification et profil : `/api/auth/*`, `/api/users/me`
- Comptes, dépôts, retraits, limites, historique, statistiques : `/api/accounts/*`
- Virements et référence : `/api/transfers`, `/api/transactions/{reference}`
- Bénéficiaires : `/api/beneficiaries/*`
- Notifications : `/api/notifications/*`
- Administration : `/api/admin/*`

## Administration

Les inscriptions publiques créent uniquement des comptes `CLIENT`. Pour un environnement local de démonstration, créer un utilisateur via l'API puis promouvoir son rôle dans la base de développement :
```sql
UPDATE app_users SET role='ADMIN' WHERE email='admin@example.com';
```
Ne jamais exposer cette procédure dans un système réel.

## Limitations et pistes d'amélioration

- **Aucun fichier de test** n'est inclus, conformément au périmètre demandé.
- Application de démonstration, **non adaptée à une production bancaire**.
- Notifications après commit via événements Spring : un arrêt du processus peut perdre un événement. Utiliser une *transactional outbox* pour une livraison durable.
- L'idempotence protège les requêtes répétées après la première opération validée ; deux requêtes strictement simultanées utilisant la même clé peuvent aboutir à un conflit d'unicité, à gérer côté client par nouvelle lecture.
- Historique non paginé, pas de rafraîchissement/révocation des JWT, pas de limitation de débit, pas de gestion des devises multiples.
- Le solde stocké et les écritures sont maintenus dans une transaction locale. Une comptabilité double entrée complète nécessiterait des comptes techniques pour les dépôts/retraits.
- Pour des besoins réels, ajouter une politique de gestion des secrets, observabilité, sauvegardes, migrations, audit renforcé et revue de sécurité.
