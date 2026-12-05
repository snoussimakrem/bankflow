# BankFlow — Backend Spring Boot (simplifié)

API bancaire pédagogique (opérations fictives uniquement) avec Java 21, Spring Boot 3.5, PostgreSQL, JWT, Flyway et Swagger.

## Démarrage rapide

```bash
docker compose up --build
```

Une fois démarré, ouvrir Swagger UI : `http://localhost:8080/swagger-ui.html`
(Healthcheck : `http://localhost:8080/actuator/health`)

## Fonctionnalités disponibles

- **Authentification** :
  - `POST /api/auth/register` — inscription (`fullName`, `email`, `password`)
  - `POST /api/auth/login` — connexion (retourne `accessToken`)
  - `GET /api/users/me` — profil de l'utilisateur connecté
- **Comptes & Opérations** (avec `Authorization: Bearer <accessToken>`) :
  - `POST /api/accounts` — créer un compte
  - `GET /api/accounts` — lister ses comptes
  - `GET /api/accounts/{id}` — consulter un compte et son solde
  - `PATCH /api/accounts/{id}/close` — fermer un compte (solde à 0 requis)
  - `POST /api/accounts/{id}/deposits` — effectuer un dépôt (`{"amount": 1000.00}`)
  - `POST /api/accounts/{id}/withdrawals` — effectuer un retrait (`{"amount": 150.00}`)
  - `GET /api/accounts/{id}/transactions` — historique des opérations du compte
  - `POST /api/transfers` — virement (`{"sourceId": 1, "destinationId": 2, "amount": 200.00}`)
