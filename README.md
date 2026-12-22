# FasoGros — Guide de mise en production

Marketplace B2B/B2C autonome du Burkina Faso (**3 rôles** : `individual`, `merchant`, `wholesaler` + `super_admin` fondateur), **zéro donnée fictive**, connectée exclusivement à **PostgreSQL** via une API REST **Node.js / Express / TypeScript** et une application Android native **Kotlin / Jetpack Compose**.

---

## 1. Base de données PostgreSQL (Production)

Exécutez le script propre (sans `INSERT` de test) sur votre instance PostgreSQL managées (**Render / Railway / Koyeb / Supabase** ou serveur local) :

```bash
psql "$DATABASE_URL" -f backend/schema_prod.sql
```

Tables créées : `users`, `products`, `cart_items`, `group_orders`, `orders`, `rfq_requests`, `rfq_offers`, `payment_intents`, `wallet_ledger` (UUID, triggers `updated_at` & désactivation automatique si `stock_qty = 0`, index de performance).

---

## 2. Déploiement Backend (`/backend` sur Render / Railway / Koyeb)

1. Définissez ces variables d'environnement (modèle dans `backend/.env.example`) :
   - `DATABASE_URL` : URI PostgreSQL SSL
   - `JWT_SECRET` : clé secrète aléatoire (64+ caractères)
   - `KKIAPAY_PUBLIC_KEY`, `KKIAPAY_PRIVATE_KEY`, `KKIAPAY_SECRET`
   - `SUPER_ADMIN_PHONE` : numéro E.164 du fondateur (ex: `+22670000000`) — active automatiquement le panneau Super-Admin côté serveur
   - `ALLOWED_ORIGINS` : domaines autorisés
   - `PUBLIC_BASE_URL` : URL HTTPS publique (ex: `https://api.fasogros.bf`)
2. Build & Start :
   ```bash
   cd backend && npm install && npm run build && npm start
   ```
3. Configurez le webhook Kkiapay / Ligdicash sur :
   `POST https://api.fasogros.bf/api/payments/webhook`
   avec l'en-tête `x-kkiapay-secret: <KKIAPAY_SECRET>`.

---

## 3. Application Android (`/app` — Google Play Store)

- **`BASE_URL`** configuré dans `app/build.gradle.kts` (`BuildConfig.BASE_URL`) :
  - Debug : `http://10.0.2.2:3000/api/`
  - Release : `https://api.fasogros.bf/api/`
  - Aussi modifiable à chaud depuis l'onglet **Compte → Serveur API PostgreSQL**.
- **Cache local Room** : sert exclusivement de cache de lecture synchronisé avec PostgreSQL (aucune donnée factice).
- **Conformité Google Play** :
  - Politique de Confidentialité accessible depuis l'onglet **Compte**.
  - Suppression définitive du compte fonctionnelle (`DELETE /api/users/me`).
  - Sélection d'images produits via **Android Photo Picker** (zéro permission de stockage étendue) avec compression JPEG/WebP côté serveur.
- Compilation Release :
  ```bash
  ./gradlew :app:bundleRelease
  ```
