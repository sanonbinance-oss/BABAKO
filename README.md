# BABAKO — Guide de mise en production

Marketplace B2B/B2C autonome du Burkina Faso (**3 rôles** : `individual`, `merchant`, `wholesaler` + `super_admin` fondateur), **zéro donnée fictive**, connectée exclusivement à **PostgreSQL** via une API REST **Node.js / Express / TypeScript** hébergée sur Render (`https://babako.onrender.com/api/`) et une application Android native **Kotlin / Jetpack Compose**.

---

## 1. Base de données PostgreSQL (Production)

```bash
psql "$DATABASE_URL" -f backend/schema_prod.sql
```

Tables créées : `users`, `products`, `cart_items`, `group_orders`, `orders`, `rfq_requests`, `rfq_offers`, `payment_intents`, `wallet_ledger` (UUID, triggers `updated_at` & désactivation automatique si `stock_qty = 0`, index de performance).

---

## 2. Backend Node.js/TypeScript sur Render (`https://babako.onrender.com`)

Variables d'environnement (`backend/.env.example`) :
- `DATABASE_URL` : URI PostgreSQL SSL
- `JWT_SECRET` : clé secrète aléatoire (64+ caractères)
- `SUPER_ADMIN_PHONE` : numéro E.164 du fondateur (ex: `+22670000000`)
- `CINETPAY_API_KEY`, `CINETPAY_SITE_ID`, `CINETPAY_SECRET_KEY` *(optionnelles au démarrage — Orange Money & Moov Money Burkina Faso)*
- `ALLOWED_ORIGINS` : `https://babako.onrender.com`
- `PUBLIC_BASE_URL` : `https://babako.onrender.com`

Commandes Render :
- Build : `cd backend && npm install && npm run build`
- Start : `cd backend && npm start`

Endpoints CinetPay :
- `POST https://babako.onrender.com/api/payments/cinetpay/init`
- `POST https://babako.onrender.com/api/payments/cinetpay/webhook`

---

## 3. Application Android (`BABAKO`)

- `BASE_URL` configuré dans `app/build.gradle.kts` (`BuildConfig.BASE_URL`) sur **`https://babako.onrender.com/api/`** en **Debug** et **Release**.
- **Timeouts OkHttp 60s** (`connect`, `read`, `write`) + `retryOnConnectionFailure(true)` pour absorber le réveil à froid (cold start) de l'instance gratuite Render.
- **Conformité Google Play** : sélecteur photo Android (`PickVisualMedia`, sans permission `READ_MEDIA_IMAGES`), Politique de Confidentialité intégrée, et suppression définitive de compte (`DELETE /api/users/me`).
