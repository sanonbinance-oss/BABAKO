-- ====================================================================
-- BABAKO — Schéma PostgreSQL PRODUCTION (ZÉRO donnée fictive)
-- Compatible PostgreSQL 14+ (Render, Railway, Koyeb, Supabase, Windows)
-- ====================================================================

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- 1. Utilisateurs (3 rôles autonomes + super_admin serveur uniquement)
CREATE TABLE IF NOT EXISTS users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    full_name VARCHAR(120) NOT NULL,
    phone VARCHAR(30) UNIQUE NOT NULL,
    password_hash TEXT NOT NULL,
    city VARCHAR(120) NOT NULL DEFAULT 'Ouagadougou',
    role VARCHAR(20) NOT NULL CHECK (
        role IN ('individual', 'merchant', 'wholesaler', 'super_admin')
    ),
    is_verified BOOLEAN NOT NULL DEFAULT FALSE,
    subscription_tier VARCHAR(10) NOT NULL DEFAULT 'free' CHECK (
        subscription_tier IN ('free', 'pro')
    ),
    subscription_status VARCHAR(20) NOT NULL DEFAULT 'trial' CHECK (
        subscription_status IN ('trial', 'active', 'expired')
    ),
    subscription_plan VARCHAR(40) NOT NULL DEFAULT 'trial',
    subscription_expires_at TIMESTAMP WITH TIME ZONE,
    rfq_credits INTEGER NOT NULL DEFAULT 0 CHECK (rfq_credits >= 0),
    wallet_balance INTEGER NOT NULL DEFAULT 0 CHECK (wallet_balance >= 0),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 2. Catalogue Produits (multi-rôles avec contrôle strict du stock & contact WhatsApp)
CREATE TABLE IF NOT EXISTS products (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    seller_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    seller_role VARCHAR(20) NOT NULL CHECK (
        seller_role IN ('individual', 'merchant', 'wholesaler', 'super_admin')
    ),
    title VARCHAR(180) NOT NULL,
    category VARCHAR(80) NOT NULL,
    description TEXT NOT NULL DEFAULT '',
    image_url TEXT NOT NULL DEFAULT '',
    whatsapp_phone VARCHAR(30) NOT NULL DEFAULT '',
    unit_price INTEGER NOT NULL CHECK (unit_price > 0),
    wholesale_price INTEGER CHECK (wholesale_price IS NULL OR wholesale_price > 0),
    moq INTEGER NOT NULL DEFAULT 1 CHECK (moq >= 1),
    stock_qty INTEGER NOT NULL CHECK (stock_qty >= 0),
    is_boosted BOOLEAN NOT NULL DEFAULT FALSE,
    boost_expires_at TIMESTAMP WITH TIME ZONE,
    views_count INTEGER NOT NULL DEFAULT 0,
    whatsapp_clicks INTEGER NOT NULL DEFAULT 0,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 3. Panier Multi-Articles
CREATE TABLE IF NOT EXISTS cart_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    product_id UUID NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    quantity INTEGER NOT NULL CHECK (quantity >= 1),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (user_id, product_id)
);

-- 4. Achats Groupés
CREATE TABLE IF NOT EXISTS group_orders (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id UUID NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    creator_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    target_qty INTEGER NOT NULL CHECK (target_qty >= 2),
    current_qty INTEGER NOT NULL DEFAULT 0 CHECK (current_qty >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'open' CHECK (
        status IN ('open', 'completed', 'expired')
    ),
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT (CURRENT_TIMESTAMP + INTERVAL '72 hours'),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 5. Commandes & Escrow Mobile Money
CREATE TABLE IF NOT EXISTS orders (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    buyer_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    seller_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    product_id UUID NOT NULL REFERENCES products(id) ON DELETE RESTRICT,
    group_order_id UUID REFERENCES group_orders(id) ON DELETE SET NULL,
    quantity INTEGER NOT NULL CHECK (quantity >= 1),
    total_amount INTEGER NOT NULL CHECK (total_amount > 0),
    commission_amount INTEGER NOT NULL DEFAULT 0 CHECK (commission_amount >= 0),
    payment_reference VARCHAR(100) UNIQUE NOT NULL,
    escrow_status VARCHAR(25) NOT NULL DEFAULT 'pending_payment' CHECK (
        escrow_status IN ('pending_payment', 'held_in_escrow', 'shipped', 'delivered', 'disputed', 'refunded')
    ),
    delivery_code VARCHAR(4) NOT NULL CHECK (delivery_code ~ '^[0-9]{4}$'),
    shipping_company VARCHAR(60),
    tracking_receipt_url TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 6. Demandes de Devis Express (RFQ) & Offres Grossistes
CREATE TABLE IF NOT EXISTS rfq_requests (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    buyer_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    title VARCHAR(200) NOT NULL,
    desired_qty INTEGER NOT NULL CHECK (desired_qty >= 1),
    target_city VARCHAR(50) NOT NULL CHECK (
        target_city IN ('Ouagadougou', 'Bobo-Dioulasso', 'Koudougou', 'Banfora', 'Ouahigouya', 'Autre')
    ),
    status VARCHAR(15) NOT NULL DEFAULT 'open' CHECK (status IN ('open', 'closed')),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS rfq_offers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    rfq_id UUID NOT NULL REFERENCES rfq_requests(id) ON DELETE CASCADE,
    wholesaler_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    proposed_price INTEGER NOT NULL CHECK (proposed_price > 0),
    delivery_delay VARCHAR(60) NOT NULL,
    is_unlocked BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 7. Intentions de Paiement (CinetPay — Orange Money & Moov Money) — idempotence webhook
CREATE TABLE IF NOT EXISTS payment_intents (
    reference VARCHAR(100) PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    purpose VARCHAR(30) NOT NULL CHECK (
        purpose IN ('order', 'subscription_pro', 'product_boost', 'rfq_credits')
    ),
    target_id UUID,
    amount_fcfa INTEGER NOT NULL CHECK (amount_fcfa > 0),
    status VARCHAR(20) NOT NULL DEFAULT 'pending' CHECK (
        status IN ('pending', 'paid', 'failed')
    ),
    provider_tx_id VARCHAR(120),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    paid_at TIMESTAMP WITH TIME ZONE
);

-- 8. Grand Livre Comptable (Escrow, Commissions, Abonnements, Boosts)
CREATE TABLE IF NOT EXISTS wallet_ledger (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    order_id UUID REFERENCES orders(id) ON DELETE SET NULL,
    payment_reference VARCHAR(100),
    entry_type VARCHAR(40) NOT NULL CHECK (
        entry_type IN (
            'escrow_deposit',
            'escrow_release_seller',
            'escrow_refund_buyer',
            'platform_commission',
            'subscription_pro',
            'product_boost',
            'rfq_credit_purchase',
            'rfq_credit_unlock'
        )
    ),
    direction VARCHAR(10) NOT NULL CHECK (direction IN ('credit', 'debit')),
    amount_fcfa INTEGER NOT NULL CHECK (amount_fcfa >= 0),
    note TEXT NOT NULL DEFAULT '',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ====================================================================
-- Triggers automatiques (updated_at & désactivation automatique si stock = 0)
-- ====================================================================
CREATE OR REPLACE FUNCTION set_updated_at()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_users_updated_at ON users;
CREATE TRIGGER trg_users_updated_at
    BEFORE UPDATE ON users
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

DROP TRIGGER IF EXISTS trg_products_updated_at ON products;
CREATE TRIGGER trg_products_updated_at
    BEFORE UPDATE ON products
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

DROP TRIGGER IF EXISTS trg_orders_updated_at ON orders;
CREATE TRIGGER trg_orders_updated_at
    BEFORE UPDATE ON orders
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE OR REPLACE FUNCTION sync_product_active_on_stock()
RETURNS TRIGGER AS $$
BEGIN
    IF NEW.stock_qty = 0 THEN
        NEW.is_active = FALSE;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_products_stock_guard ON products;
CREATE TRIGGER trg_products_stock_guard
    BEFORE UPDATE OF stock_qty ON products
    FOR EACH ROW EXECUTE FUNCTION sync_product_active_on_stock();

-- ====================================================================
-- Index SQL de performance
-- ====================================================================
CREATE INDEX IF NOT EXISTS idx_users_city ON users(city);
CREATE INDEX IF NOT EXISTS idx_users_role_verified ON users(role, is_verified);
CREATE INDEX IF NOT EXISTS idx_products_category ON products(category);
CREATE INDEX IF NOT EXISTS idx_products_seller_role ON products(seller_role);
CREATE INDEX IF NOT EXISTS idx_products_seller_active ON products(seller_id, is_active);
CREATE INDEX IF NOT EXISTS idx_products_boosted ON products(is_boosted DESC, boost_expires_at DESC, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_cart_items_user_id ON cart_items(user_id);
CREATE INDEX IF NOT EXISTS idx_group_orders_status ON group_orders(status, expires_at ASC);
CREATE INDEX IF NOT EXISTS idx_orders_escrow_status ON orders(escrow_status);
CREATE INDEX IF NOT EXISTS idx_orders_buyer_id ON orders(buyer_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_orders_seller_id ON orders(seller_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_rfq_requests_city_status ON rfq_requests(target_city, status);
CREATE INDEX IF NOT EXISTS idx_rfq_offers_rfq_id ON rfq_offers(rfq_id);
CREATE INDEX IF NOT EXISTS idx_wallet_ledger_type_created ON wallet_ledger(entry_type, created_at DESC);

-- Migrations idempotentes pour bases PostgreSQL Neon déjà existantes
ALTER TABLE users ADD COLUMN IF NOT EXISTS is_verified BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE users ADD COLUMN IF NOT EXISTS subscription_tier VARCHAR(10) NOT NULL DEFAULT 'free';
ALTER TABLE users ADD COLUMN IF NOT EXISTS subscription_status VARCHAR(20) NOT NULL DEFAULT 'trial';
ALTER TABLE users ADD COLUMN IF NOT EXISTS subscription_plan VARCHAR(40) NOT NULL DEFAULT 'trial';
ALTER TABLE users ALTER COLUMN subscription_plan TYPE VARCHAR(40);
ALTER TABLE users DROP CONSTRAINT IF EXISTS users_subscription_plan_check;
ALTER TABLE users ADD COLUMN IF NOT EXISTS subscription_expires_at TIMESTAMP WITH TIME ZONE;
ALTER TABLE users ADD COLUMN IF NOT EXISTS rfq_credits INTEGER NOT NULL DEFAULT 0;
ALTER TABLE users ADD COLUMN IF NOT EXISTS wallet_balance INTEGER NOT NULL DEFAULT 0;
ALTER TABLE users ADD COLUMN IF NOT EXISTS created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE users ADD COLUMN IF NOT EXISTS updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE users ALTER COLUMN city TYPE VARCHAR(120);
ALTER TABLE users DROP CONSTRAINT IF EXISTS users_city_check;
ALTER TABLE products ADD COLUMN IF NOT EXISTS whatsapp_phone VARCHAR(30) NOT NULL DEFAULT '';
ALTER TABLE products ADD COLUMN IF NOT EXISTS views_count INTEGER NOT NULL DEFAULT 0;
ALTER TABLE products ADD COLUMN IF NOT EXISTS whatsapp_clicks INTEGER NOT NULL DEFAULT 0;
ALTER TABLE products ADD COLUMN IF NOT EXISTS stock_quantity INTEGER DEFAULT 1;
ALTER TABLE products ADD COLUMN IF NOT EXISTS original_price INTEGER;
ALTER TABLE products ADD COLUMN IF NOT EXISTS cash_on_delivery BOOLEAN NOT NULL DEFAULT TRUE;

-- 9. Demandes d'Achat Express (Appels d'offres ouverts aux acheteurs & vendeurs)
CREATE TABLE IF NOT EXISTS buy_requests (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    user_name VARCHAR(120) NOT NULL,
    user_phone VARCHAR(30) NOT NULL,
    title VARCHAR(200) NOT NULL,
    quantity INTEGER NOT NULL DEFAULT 1 CHECK (quantity >= 1),
    city VARCHAR(120) NOT NULL DEFAULT 'Ouagadougou',
    max_budget INTEGER CHECK (max_budget IS NULL OR max_budget > 0),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_buy_requests_city_created ON buy_requests(city, created_at DESC);

-- 10. Codes d'Activation Premium (Vouchers générés depuis BABAKO Admin)
CREATE TABLE IF NOT EXISTS activation_codes (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code VARCHAR(32) UNIQUE NOT NULL,
    plan_name VARCHAR(40) NOT NULL,
    duration_days INTEGER NOT NULL CHECK (duration_days > 0),
    is_used BOOLEAN NOT NULL DEFAULT FALSE,
    used_by_user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    used_by_phone VARCHAR(30),
    used_by_name VARCHAR(120),
    used_at TIMESTAMP WITH TIME ZONE,
    created_by_user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_activation_codes_used ON activation_codes(is_used, created_at DESC);

ALTER TABLE products ALTER COLUMN image_url TYPE TEXT;

-- 11. Avis & Notes des Commerçants (1 à 5 étoiles)
CREATE TABLE IF NOT EXISTS vendor_reviews (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    vendor_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    reviewer_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    reviewer_name VARCHAR(120) NOT NULL,
    rating INTEGER NOT NULL CHECK (rating >= 1 AND rating <= 5),
    comment TEXT NOT NULL DEFAULT '',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (vendor_id, reviewer_id)
);
CREATE INDEX IF NOT EXISTS idx_vendor_reviews_vendor ON vendor_reviews(vendor_id, created_at DESC);

-- 12. Annonces Globales (bannière d'information en haut de l'accueil)
CREATE TABLE IF NOT EXISTS app_announcements (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    message TEXT NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_by_user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_app_announcements_active ON app_announcements(is_active, created_at DESC);

-- 13. Administrateurs dédiés à BABAKO Admin (inscription unique & verrouillée)
CREATE TABLE IF NOT EXISTS admins (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(120) NOT NULL,
    phone VARCHAR(30) UNIQUE NOT NULL,
    password_hash TEXT NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 14. Demandes d'abonnement Premium (Orange Money / Wave -> validation BABAKO Admin)
ALTER TABLE users ADD COLUMN IF NOT EXISTS is_premium BOOLEAN NOT NULL DEFAULT FALSE;
CREATE TABLE IF NOT EXISTS subscription_requests (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    user_name VARCHAR(120) NOT NULL,
    user_phone VARCHAR(30) NOT NULL,
    plan_code VARCHAR(30) NOT NULL,
    plan_name VARCHAR(80) NOT NULL,
    amount_fcfa INTEGER NOT NULL,
    payment_method VARCHAR(40) NOT NULL,
    payment_reference VARCHAR(120) NOT NULL DEFAULT '',
    status VARCHAR(20) NOT NULL DEFAULT 'pending',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    reviewed_at TIMESTAMP WITH TIME ZONE
);
CREATE INDEX IF NOT EXISTS idx_subscription_requests_status ON subscription_requests(status, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_subscription_requests_user ON subscription_requests(user_id, created_at DESC);

-- 15. Gestion des comptes (suspension / activité) & Journal d'audit Super-Admin
ALTER TABLE users ADD COLUMN IF NOT EXISTS is_active BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE users ADD COLUMN IF NOT EXISTS last_active_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE users ADD COLUMN IF NOT EXISTS ban_reason TEXT;

CREATE TABLE IF NOT EXISTS admin_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    action VARCHAR(80) NOT NULL,
    target_type VARCHAR(40) NOT NULL,
    target_id VARCHAR(120) NOT NULL DEFAULT '',
    details TEXT NOT NULL DEFAULT '',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_admin_logs_created ON admin_logs(created_at DESC);



-- Paiement SasPay (abonnements Premium)
ALTER TABLE payment_intents ADD COLUMN IF NOT EXISTS provider VARCHAR(20) NOT NULL DEFAULT 'cinetpay';
ALTER TABLE payment_intents ADD COLUMN IF NOT EXISTS plan_code VARCHAR(30);
ALTER TABLE payment_intents ADD COLUMN IF NOT EXISTS provider_session_id VARCHAR(120);
