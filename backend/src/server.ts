import express, { NextFunction, Request, Response } from 'express';
import cors from 'cors';
import helmet from 'helmet';
import rateLimit from 'express-rate-limit';
import dotenv from 'dotenv';
import bcrypt from 'bcryptjs';
import crypto from 'crypto';
import path from 'path';
import fs from 'fs';
import multer from 'multer';
import sharp from 'sharp';
import { createClient, SupabaseClient } from '@supabase/supabase-js';
import { pool } from './db';
import {
  AuthRequest,
  UserRole,
  isFounderPhone,
  isSafeHttpUrl,
  isSafeImageUrl,
  normalizePhone,
  optionalAuth,
  requireAuth,
  signToken,
} from './middleware';
import { adminRouter } from './routes/admin';
import { paymentsRouter } from './routes/payments';
import { saspayRouter } from './routes/saspay';
import { OFFICIAL_PREMIUM_PLANS } from './plans';

dotenv.config();

const app = express();
const PORT = Number(process.env.PORT) || 3000;

const ALLOWED_CITIES = [
  'Ouagadougou',
  'Bobo-Dioulasso',
  'Koudougou',
  'Banfora',
  'Ouahigouya',
  'Autre',
];

const REGISTER_ROLES: UserRole[] = ['individual', 'merchant', 'wholesaler'];
const FREE_LISTING_LIMITS: Record<string, number> = {
  individual: 5,
  merchant: 5,
  wholesaler: 5,
};
const COMMISSION_RATE = 0.03;

// Derrière le proxy Render : limiter par adresse réelle et non par celle du proxy
app.set('trust proxy', 1);

// Sécurité HTTP & Rate Limiting
app.use(helmet({ crossOriginResourcePolicy: { policy: 'cross-origin' } }));
app.use(
  rateLimit({
    windowMs: 15 * 60 * 1000,
    max: 300,
    standardHeaders: true,
    legacyHeaders: false,
  })
);

const allowedOrigins = (process.env.ALLOWED_ORIGINS || '')
  .split(',')
  .map((o) => o.trim())
  .filter(Boolean);

app.use(
  cors({
    origin: (origin, callback) => {
      if (!origin || allowedOrigins.length === 0 || allowedOrigins.includes(origin)) {
        callback(null, true);
      } else {
        callback(new Error('Origine CORS refusée'));
      }
    },
    credentials: true,
  })
);

app.use(
  express.json({
    limit: '10mb',
    verify: (req, _res, buf) => {
      (req as unknown as { rawBody?: string }).rawBody = buf.toString('utf8');
    },
  })
);
app.use(
  express.urlencoded({
    extended: true,
    limit: '1mb',
    verify: (req, _res, buf) => {
      (req as unknown as { rawBody?: string }).rawBody = buf.toString('utf8');
    },
  })
);

// Dossier d'uploads statique confiné et sécurisé
const UPLOADS_DIR = path.resolve(__dirname, '..', 'uploads');
fs.mkdirSync(UPLOADS_DIR, { recursive: true });
app.use('/uploads', express.static(UPLOADS_DIR, { maxAge: '7d', dotfiles: 'deny' }));

const upload = multer({
  storage: multer.memoryStorage(),
  limits: { fileSize: 5 * 1024 * 1024 },
  fileFilter: (_req, file, cb) => {
    const allowed = ['image/jpeg', 'image/png', 'image/webp'];
    cb(null, allowed.includes(file.mimetype));
  },
});

const SUPABASE_BUCKET = 'products';
const supabaseUrl = (process.env.SUPABASE_URL || '').trim();
const supabaseServiceKey = (process.env.SUPABASE_SERVICE_ROLE_KEY || '').trim();
let supabaseClient: SupabaseClient | null = null;
if (supabaseUrl && supabaseServiceKey) {
  supabaseClient = createClient(supabaseUrl, supabaseServiceKey, {
    auth: { persistSession: false, autoRefreshToken: false },
  });
  console.log('Supabase Storage initialisé (bucket: products).');
} else {
  console.warn('SUPABASE_URL ou SUPABASE_SERVICE_ROLE_KEY absent : fallback Base64 activé.');
}

async function optimizeToJpegBuffer(inputBuffer: Buffer): Promise<Buffer> {
  return sharp(inputBuffer)
    .rotate()
    .resize({ width: 800, height: 800, fit: 'inside', withoutEnlargement: true })
    .jpeg({ quality: 75 })
    .toBuffer();
}

async function uploadJpegBufferToSupabase(
  jpegBuffer: Buffer
): Promise<{ url: string; storage: 'supabase' | 'base64' }> {
  if (supabaseClient) {
    try {
      const fileName = `product-${Date.now()}-${Math.random().toString(36).slice(2)}.jpg`;
      const { error } = await supabaseClient.storage
        .from(SUPABASE_BUCKET)
        .upload(fileName, jpegBuffer, {
          contentType: 'image/jpeg',
          cacheControl: '31536000',
          upsert: false,
        });
      if (error) {
        console.error('Supabase Storage upload error, fallback Base64:', error.message);
      } else {
        const { data } = supabaseClient.storage.from(SUPABASE_BUCKET).getPublicUrl(fileName);
        if (data?.publicUrl) {
          return { url: data.publicUrl, storage: 'supabase' };
        }
      }
    } catch (err) {
      console.error('Supabase Storage unexpected error, fallback Base64:', err);
    }
  }
  const base64 = jpegBuffer.toString('base64');
  return { url: `data:image/jpeg;base64,${base64}`, storage: 'base64' };
}

async function resolveProductImageForStorage(rawImageUrl: string): Promise<string> {
  const trimmed = rawImageUrl.trim();
  if (!trimmed) return '';
  if (/^https?:\/\//i.test(trimmed)) return trimmed;
  const dataUriMatch = /^data:image\/(jpeg|jpg|png|webp);base64,([A-Za-z0-9+/=\s]+)$/i.exec(trimmed);
  if (!dataUriMatch) return trimmed;
  try {
    const rawBuffer = Buffer.from(dataUriMatch[2], 'base64');
    if (rawBuffer.length === 0 || rawBuffer.length > 5 * 1024 * 1024) return trimmed;
    const jpegBuffer = await optimizeToJpegBuffer(rawBuffer);
    const result = await uploadJpegBufferToSupabase(jpegBuffer);
    return result.url;
  } catch (err) {
    console.error('Image optimization/Supabase conversion failed, keeping original Base64:', err);
    return trimmed;
  }
}

function generatePin(): string {
  return String(crypto.randomInt(1000, 10000));
}

function publicUser(row: Record<string, unknown>) {
  const phone = String(row.phone || '');
  const role = String(row.role || 'individual');
  const isSeller = role === 'merchant' || role === 'wholesaler';
  const effectiveExpiryRaw = row.premium_until || row.subscription_expires_at || null;
  const expiresAt = effectiveExpiryRaw ? new Date(String(effectiveExpiryRaw)) : null;
  const hasValidExpiry = expiresAt !== null && !Number.isNaN(expiresAt.getTime());
  const msRemaining = hasValidExpiry ? expiresAt!.getTime() - Date.now() : 0;
  const daysRemaining = hasValidExpiry && msRemaining > 0 ? Math.ceil(msRemaining / 86_400_000) : 0;
  const expiredByDate = role !== 'super_admin' && hasValidExpiry && msRemaining <= 0;
  const rawStatus = String(row.subscription_status || (isSeller ? 'trial' : 'free'));
  const isFlaggedPremium =
    Boolean(row.is_premium) || (isSeller && rawStatus === 'active');
  const isPremiumActive =
    role === 'super_admin' ||
    (isFlaggedPremium && hasValidExpiry && msRemaining > 0);
  const effectiveStatus = expiredByDate
    ? 'expired'
    : isPremiumActive
      ? 'active'
      : isSeller
        ? (rawStatus === 'active' ? 'expired' : rawStatus)
        : 'free';
  const isVerifiedActive =
    role === 'super_admin' || isPremiumActive;
  const expiringSoon =
    !expiredByDate &&
    isPremiumActive &&
    role !== 'super_admin' &&
    daysRemaining > 0 &&
    daysRemaining <= 3;

  return {
    id: row.id,
    full_name: row.full_name,
    phone,
    city: row.city,
    role,
    is_verified: isVerifiedActive,
    is_premium: isPremiumActive,
    premium_until: effectiveExpiryRaw,
    is_active: row.is_active !== false,
    ban_reason: row.ban_reason || null,
    last_active_at: row.last_active_at || null,
    is_super_admin: role === 'super_admin' || isFounderPhone(phone),
    subscription_tier: isPremiumActive ? 'pro' : 'free',
    subscription_status: effectiveStatus,
    subscription_plan: expiredByDate ? 'free' : String(row.subscription_plan || (isPremiumActive ? 'Premium' : (isSeller ? 'trial' : 'free'))),
    subscription_expires_at: effectiveExpiryRaw,
    days_remaining: isPremiumActive ? daysRemaining : (isSeller && rawStatus === 'trial' ? daysRemaining : 0),
    expiring_soon: expiringSoon,
    rfq_credits: Number(row.rfq_credits || 0),
    wallet_balance: Number(row.wallet_balance || 0),
    created_at: row.created_at,
  };
}

async function expireOverduePremiumSubscriptions(): Promise<void> {
  try {
    await pool.query(
      `UPDATE users
       SET is_premium = FALSE,
           is_verified = FALSE,
           subscription_tier = 'free',
           subscription_status = 'expired',
           subscription_plan = 'free',
           updated_at = CURRENT_TIMESTAMP
       WHERE role <> 'super_admin'
         AND (COALESCE(is_premium, FALSE) = TRUE OR (role IN ('merchant', 'wholesaler') AND subscription_status = 'active'))
         AND (
           COALESCE(premium_until, subscription_expires_at) IS NULL
           OR COALESCE(premium_until, subscription_expires_at) <= CURRENT_TIMESTAMP
         )`
    );
  } catch (err) {
    console.warn('expireOverduePremiumSubscriptions warning:', err);
  }
}

async function ensureSchemaMigrations(): Promise<void> {
  const statements = [
    `CREATE EXTENSION IF NOT EXISTS "pgcrypto"`,
    `CREATE TABLE IF NOT EXISTS users (
       id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
       full_name VARCHAR(120) NOT NULL,
       phone VARCHAR(30) UNIQUE NOT NULL,
       password_hash TEXT NOT NULL,
       city VARCHAR(120) NOT NULL DEFAULT 'Ouagadougou',
       role VARCHAR(20) NOT NULL DEFAULT 'individual',
       is_verified BOOLEAN NOT NULL DEFAULT FALSE,
       subscription_tier VARCHAR(10) NOT NULL DEFAULT 'free',
       subscription_status VARCHAR(20) NOT NULL DEFAULT 'trial',
       subscription_plan VARCHAR(40) NOT NULL DEFAULT 'trial',
       subscription_expires_at TIMESTAMP WITH TIME ZONE,
       rfq_credits INTEGER NOT NULL DEFAULT 0,
       wallet_balance INTEGER NOT NULL DEFAULT 0,
       created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
       updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
     )`,
    `ALTER TABLE users ADD COLUMN IF NOT EXISTS is_verified BOOLEAN NOT NULL DEFAULT FALSE`,
    `ALTER TABLE users ADD COLUMN IF NOT EXISTS is_premium BOOLEAN NOT NULL DEFAULT FALSE`,
    `ALTER TABLE users ADD COLUMN IF NOT EXISTS is_active BOOLEAN NOT NULL DEFAULT TRUE`,
    `ALTER TABLE users ADD COLUMN IF NOT EXISTS last_active_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP`,
    `ALTER TABLE users ADD COLUMN IF NOT EXISTS ban_reason TEXT`,
    `ALTER TABLE users ADD COLUMN IF NOT EXISTS subscription_tier VARCHAR(10) NOT NULL DEFAULT 'free'`,
    `ALTER TABLE users ADD COLUMN IF NOT EXISTS subscription_status VARCHAR(20) NOT NULL DEFAULT 'trial'`,
    `ALTER TABLE users ADD COLUMN IF NOT EXISTS subscription_plan VARCHAR(40) NOT NULL DEFAULT 'trial'`,
    `ALTER TABLE users ALTER COLUMN subscription_plan TYPE VARCHAR(40)`,
    `ALTER TABLE users DROP CONSTRAINT IF EXISTS users_subscription_plan_check`,
    `ALTER TABLE users ADD COLUMN IF NOT EXISTS subscription_expires_at TIMESTAMP WITH TIME ZONE`,
    `ALTER TABLE users ADD COLUMN IF NOT EXISTS premium_until TIMESTAMP WITH TIME ZONE`,
    `UPDATE users SET premium_until = subscription_expires_at WHERE premium_until IS NULL AND subscription_expires_at IS NOT NULL`,
    `UPDATE users SET subscription_expires_at = premium_until WHERE subscription_expires_at IS NULL AND premium_until IS NOT NULL`,
    `UPDATE users SET subscription_status = 'free', is_premium = FALSE, is_verified = FALSE WHERE role = 'individual' AND COALESCE(is_premium, FALSE) = FALSE AND COALESCE(premium_until, subscription_expires_at) IS NULL AND subscription_status = 'active'`,
    `ALTER TABLE users ADD COLUMN IF NOT EXISTS rfq_credits INTEGER NOT NULL DEFAULT 0`,
    `ALTER TABLE users ADD COLUMN IF NOT EXISTS wallet_balance INTEGER NOT NULL DEFAULT 0`,
    `ALTER TABLE users ADD COLUMN IF NOT EXISTS created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP`,
    `ALTER TABLE users ADD COLUMN IF NOT EXISTS updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP`,
    `ALTER TABLE users ALTER COLUMN city TYPE VARCHAR(120)`,
    `ALTER TABLE users DROP CONSTRAINT IF EXISTS users_city_check`,
    `ALTER TABLE products ADD COLUMN IF NOT EXISTS whatsapp_phone VARCHAR(30) NOT NULL DEFAULT ''`,
    `ALTER TABLE products ADD COLUMN IF NOT EXISTS views_count INTEGER NOT NULL DEFAULT 0`,
    `ALTER TABLE products ADD COLUMN IF NOT EXISTS whatsapp_clicks INTEGER NOT NULL DEFAULT 0`,
    `ALTER TABLE products ADD COLUMN IF NOT EXISTS stock_quantity INTEGER DEFAULT 1`,
    `ALTER TABLE products ADD COLUMN IF NOT EXISTS original_price INTEGER`,
    `ALTER TABLE products ADD COLUMN IF NOT EXISTS cash_on_delivery BOOLEAN NOT NULL DEFAULT TRUE`,
    `CREATE TABLE IF NOT EXISTS buy_requests (
       id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
       user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
       user_name VARCHAR(120) NOT NULL,
       user_phone VARCHAR(30) NOT NULL,
       title VARCHAR(200) NOT NULL,
       quantity INTEGER NOT NULL DEFAULT 1 CHECK (quantity >= 1),
       city VARCHAR(120) NOT NULL DEFAULT 'Ouagadougou',
       max_budget INTEGER CHECK (max_budget IS NULL OR max_budget > 0),
       created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
     )`,
    `CREATE INDEX IF NOT EXISTS idx_buy_requests_city_created ON buy_requests(city, created_at DESC)`,
    `CREATE TABLE IF NOT EXISTS activation_codes (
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
     )`,
    `CREATE INDEX IF NOT EXISTS idx_activation_codes_used ON activation_codes(is_used, created_at DESC)`,
    `ALTER TABLE products ALTER COLUMN image_url TYPE TEXT`,
    `CREATE TABLE IF NOT EXISTS vendor_reviews (
       id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
       vendor_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
       reviewer_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
       reviewer_name VARCHAR(120) NOT NULL,
       rating INTEGER NOT NULL CHECK (rating >= 1 AND rating <= 5),
       comment TEXT NOT NULL DEFAULT '',
       created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
       updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
       UNIQUE (vendor_id, reviewer_id)
     )`,
    `CREATE INDEX IF NOT EXISTS idx_vendor_reviews_vendor ON vendor_reviews(vendor_id, created_at DESC)`,
    `CREATE TABLE IF NOT EXISTS app_announcements (
       id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
       message TEXT NOT NULL,
       is_active BOOLEAN NOT NULL DEFAULT TRUE,
       created_by_user_id UUID REFERENCES users(id) ON DELETE SET NULL,
       created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
     )`,
    `CREATE INDEX IF NOT EXISTS idx_app_announcements_active ON app_announcements(is_active, created_at DESC)`,
    `CREATE TABLE IF NOT EXISTS admins (
       id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
       name VARCHAR(120) NOT NULL,
       phone VARCHAR(30) UNIQUE NOT NULL,
       password_hash TEXT NOT NULL,
       created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
     )`,
    `CREATE TABLE IF NOT EXISTS subscription_requests (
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
     )`,
    `CREATE INDEX IF NOT EXISTS idx_subscription_requests_status ON subscription_requests(status, created_at DESC)`,
    `CREATE INDEX IF NOT EXISTS idx_subscription_requests_user ON subscription_requests(user_id, created_at DESC)`,
    `CREATE TABLE IF NOT EXISTS admin_logs (
       id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
       action VARCHAR(80) NOT NULL,
       target_type VARCHAR(40) NOT NULL,
       target_id VARCHAR(120) NOT NULL DEFAULT '',
       details TEXT NOT NULL DEFAULT '',
       created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
     )`,
    `CREATE INDEX IF NOT EXISTS idx_admin_logs_created ON admin_logs(created_at DESC)`,
    `ALTER TABLE payment_intents ADD COLUMN IF NOT EXISTS provider VARCHAR(20) NOT NULL DEFAULT 'cinetpay'`,
    `ALTER TABLE payment_intents ADD COLUMN IF NOT EXISTS plan_code VARCHAR(30)`,
    `ALTER TABLE payment_intents ADD COLUMN IF NOT EXISTS provider_session_id VARCHAR(120)`,
  ];

  for (const sql of statements) {
    try {
      await pool.query(sql);
    } catch (err) {
      console.warn('Migration SQL ignorée:', sql.slice(0, 60), err);
    }
  }
}

// Routes modulaires
app.use('/api/admin', adminRouter);
app.use('/api/payments/saspay', saspayRouter);
app.use('/api/payments', paymentsRouter);

// Health check
app.get('/api/health', async (_req, res: Response) => {
  try {
    await pool.query('SELECT 1');
    res.json({ status: 'ok', database: 'connected', env: process.env.NODE_ENV || 'production' });
  } catch (err) {
    console.error('Health check failed:', err);
    res.status(503).json({ status: 'error', database: 'disconnected' });
  }
});

// Upload image produit vers Supabase Storage (bucket public "products", fallback Base64)
async function handleProductImageUpload(req: AuthRequest, res: Response) {
  try {
    let sourceBuffer: Buffer | null = null;
    if (req.file && req.file.buffer && req.file.buffer.length > 0) {
      sourceBuffer = req.file.buffer;
    } else {
      const body = (req.body && typeof req.body === 'object') ? req.body : {};
      const rawDataUri = String(body.image_url ?? body.imageUrl ?? body.image ?? '').trim();
      const match = /^data:image\/(jpeg|jpg|png|webp);base64,([A-Za-z0-9+/=\s]+)$/i.exec(rawDataUri);
      if (match) {
        sourceBuffer = Buffer.from(match[2], 'base64');
      }
    }

    if (!sourceBuffer || sourceBuffer.length === 0) {
      res.status(400).json({ error: 'Fichier image JPEG/PNG/WebP ou Data URI Base64 requis (max 5 Mo).' });
      return;
    }
    if (sourceBuffer.length > 5 * 1024 * 1024) {
      res.status(400).json({ error: 'Image trop volumineuse (max 5 Mo).' });
      return;
    }

    const jpegBuffer = await optimizeToJpegBuffer(sourceBuffer);
    const result = await uploadJpegBufferToSupabase(jpegBuffer);
    res.status(201).json({
      url: result.url,
      image_url: result.url,
      imageUrl: result.url,
      storage: result.storage,
    });
  } catch (err) {
    console.error('Image upload error:', err);
    res.status(500).json({ error: 'Impossible de traiter l’image.' });
  }
}

app.post('/api/upload/product-image', requireAuth, upload.single('image'), handleProductImageUpload);
app.post('/api/uploads/product-image', requireAuth, upload.single('image'), handleProductImageUpload);

// ====================================================================
// AUTHENTIFICATION & CONFORMITÉ GOOGLE PLAY
// ====================================================================
app.post('/api/auth/register', async (req, res: Response) => {
  const body = (req.body && typeof req.body === 'object') ? req.body : {};
  const rawName = body.full_name ?? body.fullName ?? '';
  const rawPhone = body.phone ?? '';
  const rawPassword = body.password ?? '';
  const rawCity = body.city ?? '';
  const rawRole = String(body.role ?? '').trim().toLowerCase() as UserRole;

  const cleanPhone = normalizePhone(String(rawPhone));
  const phoneDigits = cleanPhone.replace(/\D/g, '');
  const cleanName = String(rawName).trim();
  const cleanCity = String(rawCity).trim() || 'Ouagadougou';
  const cleanPass = String(rawPassword);

  if (cleanName.length < 2) {
    res.status(400).json({ error: 'Veuillez saisir votre nom complet ou le nom de votre boutique (2 caractères minimum).' });
    return;
  }
  if (phoneDigits.length < 8) {
    res.status(400).json({ error: 'Numéro de téléphone invalide. Saisissez au moins 8 chiffres (ex : +22670000000).' });
    return;
  }
  if (cleanPass.length < 4) {
    res.status(400).json({ error: 'Le mot de passe ou code PIN doit contenir au moins 4 caractères.' });
    return;
  }
  if (!REGISTER_ROLES.includes(rawRole)) {
    res.status(400).json({ error: 'Choisissez un profil valide : Particulier, Commerçant ou Grossiste.' });
    return;
  }

  const assignedRole: UserRole = isFounderPhone(cleanPhone) ? 'super_admin' : rawRole;
  const initialCredits = assignedRole === 'wholesaler' ? 2 : 0;
  const isSeller = assignedRole === 'merchant' || assignedRole === 'wholesaler';
  const initialStatus = isSeller ? 'trial' : 'free';
  const initialPlan = isSeller ? 'trial' : 'free';
  const last8 = phoneDigits.slice(-8);

  try {
    const existing = await pool.query(
      `SELECT id FROM users
       WHERE phone = $1 OR RIGHT(REGEXP_REPLACE(phone, '\\D', '', 'g'), 8) = $2
       LIMIT 1`,
      [cleanPhone, last8]
    );
    if (existing.rows.length > 0) {
      res.status(409).json({ error: 'Ce numéro de téléphone est déjà inscrit. Utilisez l’onglet Connexion.' });
      return;
    }

    const hash = await bcrypt.hash(cleanPass, 12);
    const result = await pool.query(
      `INSERT INTO users (
         full_name, phone, password_hash, city, role, is_verified,
         subscription_tier, subscription_status, subscription_plan, subscription_expires_at, rfq_credits
       )
       VALUES (
         $1, $2, $3, $4, $5, $6,
         'free', $7, $8,
         CASE WHEN $9 THEN CURRENT_TIMESTAMP + INTERVAL '7 days' ELSE NULL END,
         $10
       )
       RETURNING id, full_name, phone, city, role, is_verified, subscription_tier,
                 subscription_status, subscription_plan, subscription_expires_at,
                 rfq_credits, wallet_balance, created_at`,
      [
        cleanName.slice(0, 120),
        cleanPhone,
        hash,
        cleanCity.slice(0, 120),
        assignedRole,
        assignedRole === 'super_admin',
        initialStatus,
        initialPlan,
        isSeller,
        initialCredits,
      ]
    );
    const user = result.rows[0];
    const token = signToken({ userId: user.id, role: user.role, phone: user.phone });
    res.status(201).json({ token, user: publicUser(user) });
  } catch (err: unknown) {
    const pgErr = err as { code?: string; message?: string };
    if (pgErr.code === '23505') {
      res.status(409).json({ error: 'Ce numéro de téléphone est déjà inscrit. Utilisez l’onglet Connexion.' });
      return;
    }
    if (pgErr.code === '42703' || pgErr.code === '42P01') {
      void ensureSchemaMigrations();
      res.status(503).json({ error: 'Mise à jour de la base en cours. Veuillez réessayer dans quelques secondes.' });
      return;
    }
    console.error('Register error:', err);
    res.status(500).json({ error: pgErr.message ? `Erreur serveur lors de l’inscription (${pgErr.message}).` : 'Erreur lors de la création du compte.' });
  }
});

app.post('/api/auth/login', async (req, res: Response) => {
  const body = (req.body && typeof req.body === 'object') ? req.body : {};
  const cleanPhone = normalizePhone(String(body.phone ?? ''));
  const phoneDigits = cleanPhone.replace(/\D/g, '');
  const password = String(body.password ?? '');
  if (phoneDigits.length < 8) {
    res.status(400).json({ error: 'Veuillez saisir un numéro de téléphone valide (8 chiffres minimum).' });
    return;
  }
  if (!password) {
    res.status(400).json({ error: 'Veuillez saisir votre mot de passe ou code PIN.' });
    return;
  }
  const last8 = phoneDigits.slice(-8);
  try {
    await expireOverduePremiumSubscriptions();
    const result = await pool.query(
      `SELECT id, full_name, phone, password_hash, city, role, is_verified, is_premium, premium_until,
              is_active, ban_reason, last_active_at,
              subscription_tier, subscription_status, subscription_plan, subscription_expires_at,
              rfq_credits, wallet_balance, created_at
       FROM users
       WHERE phone = $1 OR RIGHT(REGEXP_REPLACE(phone, '\\D', '', 'g'), 8) = $2
       LIMIT 1`,
      [cleanPhone, last8]
    );
    if (result.rows.length === 0) {
      res.status(401).json({ error: 'Numéro ou mot de passe incorrect.' });
      return;
    }
    const user = result.rows[0];
    const valid = await bcrypt.compare(password, user.password_hash);
    if (!valid) {
      res.status(401).json({ error: 'Numéro ou mot de passe incorrect.' });
      return;
    }
    if (user.is_active === false) {
      const reason = user.ban_reason ? ` Motif : ${user.ban_reason}` : '';
      res.status(403).json({
        error: `Votre compte a été suspendu par l’administration BABAKO.${reason}`,
      });
      return;
    }
    await pool.query(`UPDATE users SET last_active_at = CURRENT_TIMESTAMP WHERE id = $1`, [user.id]).catch(() => undefined);
    const effectiveRole: UserRole = isFounderPhone(user.phone) ? 'super_admin' : user.role;
    const token = signToken({ userId: user.id, role: effectiveRole, phone: user.phone });
    res.json({ token, user: publicUser({ ...user, role: effectiveRole, last_active_at: new Date().toISOString() }) });
  } catch (err) {
    console.error('Login error:', err);
    res.status(500).json({ error: 'Erreur lors de la connexion.' });
  }
});

// Vérifie si au moins un administrateur existe dans la table dédiée `admins`
app.get('/api/auth/super-admin-status', async (_req, res: Response) => {
  try {
    const result = await pool.query(`SELECT COUNT(*)::int AS cnt FROM admins`);
    res.json({ initialized: Number(result.rows[0]?.cnt || 0) > 0 });
  } catch (err) {
    console.error('super-admin-status error:', err);
    res.status(500).json({ error: 'Impossible de vérifier le statut Super-Admin.' });
  }
});

// Route historique désactivée : utiliser POST /api/admin/register-first (table dédiée `admins`)
app.post('/api/auth/init-super-admin', async (_req, res: Response) => {
  res.status(403).json({
    error: 'Utilisez l’écran d’inscription initiale de BABAKO Admin (/api/admin/register-first).',
  });
});

async function handleGetCurrentUser(req: AuthRequest, res: Response): Promise<void> {
  try {
    await expireOverduePremiumSubscriptions();
    const result = await pool.query(
      `SELECT id, full_name, phone, city, role, is_verified, is_premium, premium_until,
              is_active, ban_reason, last_active_at,
              subscription_tier, subscription_status, subscription_plan, subscription_expires_at,
              rfq_credits, wallet_balance, created_at
       FROM users WHERE id = $1`,
      [req.user!.userId]
    );
    if (result.rows.length === 0) {
      res.status(404).json({ error: 'Compte introuvable.' });
      return;
    }
    const row = result.rows[0];
    if (row.is_active !== false) {
      await pool.query(`UPDATE users SET last_active_at = CURRENT_TIMESTAMP WHERE id = $1`, [row.id]).catch(() => undefined);
    }
    const effectiveRole: UserRole = isFounderPhone(row.phone) ? 'super_admin' : row.role;
    res.json(publicUser({ ...row, role: effectiveRole, last_active_at: new Date().toISOString() }));
  } catch (err) {
    console.error('GET /users/me error:', err);
    res.status(500).json({ error: 'Erreur chargement du profil.' });
  }
}

app.get('/api/users/me', requireAuth, handleGetCurrentUser);
app.get('/api/auth/me', requireAuth, handleGetCurrentUser);

// Conformité Google Play : suppression définitive du compte et données personnelles
app.delete('/api/users/me', requireAuth, async (req: AuthRequest, res: Response) => {
  const client = await pool.connect();
  try {
    await client.query('BEGIN');
    const activeOrders = await client.query(
      `SELECT COUNT(*)::int AS cnt FROM orders
       WHERE (buyer_id = $1 OR seller_id = $1)
         AND escrow_status IN ('held_in_escrow', 'shipped', 'disputed')`,
      [req.user!.userId]
    );
    if (activeOrders.rows[0].cnt > 0) {
      await client.query('ROLLBACK');
      res.status(409).json({
        error: 'Impossible de supprimer le compte tant que des commandes Escrow sont en cours.',
      });
      return;
    }
    await client.query(`DELETE FROM users WHERE id = $1`, [req.user!.userId]);
    await client.query('COMMIT');
    res.json({ message: 'Votre compte et vos données ont été définitivement supprimés.' });
  } catch (err) {
    await client.query('ROLLBACK');
    console.error('DELETE /users/me error:', err);
    res.status(500).json({ error: 'Erreur lors de la suppression du compte.' });
  } finally {
    client.release();
  }
});

// ====================================================================
// CATALOGUE PRODUITS (3 rôles + filtrage + masquage tarif gros aux particuliers)
// ====================================================================
app.get('/api/products', optionalAuth, async (req: AuthRequest, res: Response) => {
  const { city, category, search, role } = req.query;
  const conditions: string[] = [];
  const params: unknown[] = [];

  if (req.user?.userId) {
    params.push(req.user.userId);
    conditions.push(`(p.is_active = TRUE OR p.seller_id = $${params.length})`);
  } else {
    conditions.push('p.is_active = TRUE');
  }

  if (city && typeof city === 'string' && city !== 'Toutes' && city !== 'Tout le Burkina') {
    params.push(`%${city.trim().toLowerCase()}%`);
    conditions.push(`LOWER(u.city) LIKE $${params.length}`);
  }
  if (category && typeof category === 'string' && category !== 'Tout') {
    params.push(category);
    conditions.push(`p.category = $${params.length}`);
  }
  if (role && typeof role === 'string' && ['wholesaler', 'merchant', 'individual'].includes(role)) {
    params.push(role);
    conditions.push(`p.seller_role = $${params.length}`);
  }
  if (search && typeof search === 'string' && search.trim()) {
    params.push(`%${search.trim().toLowerCase()}%`);
    conditions.push(
      `(LOWER(p.title) LIKE $${params.length} OR LOWER(p.description) LIKE $${params.length} OR LOWER(u.full_name) LIKE $${params.length} OR LOWER(u.city) LIKE $${params.length} OR LOWER(p.category) LIKE $${params.length})`
    );
  }

  try {
    await expireOverduePremiumSubscriptions();
    const result = await pool.query(
      `SELECT p.*, u.full_name AS seller_name, u.phone AS seller_phone,
              u.city AS seller_city,
              CASE
                WHEN u.role <> 'super_admin'
                     AND COALESCE(u.premium_until, u.subscription_expires_at) IS NOT NULL
                     AND COALESCE(u.premium_until, u.subscription_expires_at) <= CURRENT_TIMESTAMP
                THEN 'expired'
                WHEN COALESCE(u.is_premium, FALSE) = TRUE
                THEN 'active'
                ELSE u.subscription_status
              END AS seller_subscription_status,
              COALESCE(u.premium_until, u.subscription_expires_at) AS seller_subscription_expires_at,
              (u.role = 'super_admin' OR ((COALESCE(u.is_premium, FALSE) = TRUE OR (u.role IN ('merchant', 'wholesaler') AND u.subscription_status = 'active')) AND COALESCE(u.premium_until, u.subscription_expires_at) > CURRENT_TIMESTAMP)) AS seller_is_premium,
              (u.role = 'super_admin' OR ((COALESCE(u.is_premium, FALSE) = TRUE OR (u.role IN ('merchant', 'wholesaler') AND u.subscription_status = 'active')) AND COALESCE(u.premium_until, u.subscription_expires_at) > CURRENT_TIMESTAMP)) AS seller_verified,
              COALESCE(NULLIF(p.whatsapp_phone, ''), u.phone) AS whatsapp_phone,
              COALESCE(vr.avg_rating, 0)::float AS seller_avg_rating,
              COALESCE(vr.review_count, 0)::int AS seller_review_count
       FROM products p
       JOIN users u ON u.id = p.seller_id
       LEFT JOIN (
         SELECT vendor_id, ROUND(AVG(rating)::numeric, 1) AS avg_rating, COUNT(*)::int AS review_count
         FROM vendor_reviews
         GROUP BY vendor_id
       ) vr ON vr.vendor_id = p.seller_id
       WHERE ${conditions.join(' AND ')}
       ORDER BY (p.is_boosted AND (p.boost_expires_at IS NULL OR p.boost_expires_at > CURRENT_TIMESTAMP)) DESC,
                (u.role = 'super_admin' OR ((COALESCE(u.is_premium, FALSE) = TRUE OR (u.role IN ('merchant', 'wholesaler') AND u.subscription_status = 'active')) AND COALESCE(u.premium_until, u.subscription_expires_at) > CURRENT_TIMESTAMP)) DESC,
                p.created_at DESC`,
      params
    );
    const items = result.rows.map((row) => {
      const effectiveStock = Math.max(0, Number(row.stock_qty ?? row.stock_quantity ?? 0));
      const effectiveActive = effectiveStock > 0 && Boolean(row.is_active);
      return {
        ...row,
        image_url: row.image_url || '',
        imageUrl: row.image_url || '',
        stock_qty: effectiveStock,
        stock_quantity: effectiveStock,
        is_active: effectiveActive,
        is_available: effectiveActive,
        price: Number(row.unit_price),
        whatsapp_phone: row.whatsapp_phone || row.seller_phone || '',
        seller_is_premium: Boolean(row.seller_is_premium),
        seller_verified: Boolean(row.seller_verified || row.seller_is_premium),
        seller_avg_rating: Number(row.seller_avg_rating || 0),
        seller_review_count: Number(row.seller_review_count || 0),
        wholesale_price: row.wholesale_price ? Number(row.wholesale_price) : null,
        original_price: row.original_price ? Number(row.original_price) : null,
        cash_on_delivery: row.cash_on_delivery !== false,
        views_count: Number(row.views_count || 0),
        whatsapp_clicks: Number(row.whatsapp_clicks || 0),
        moq: Number(row.moq || 1),
      };
    });
    res.status(200).json(items);
  } catch (err) {
    console.error('GET /api/products error:', err);
    res.status(500).json({ error: 'Impossible de charger les produits.' });
  }
});

app.post('/api/products', requireAuth, async (req: AuthRequest, res: Response) => {
  const {
    title,
    category,
    description,
    whatsapp_phone,
    unit_price,
    wholesale_price,
    original_price,
    cash_on_delivery,
    moq,
    stock_qty,
  } = req.body;
  const rawImageUrl = String(req.body?.image_url ?? req.body?.imageUrl ?? '').trim();
  if (!title || !category || !unit_price || Number(unit_price) <= 0 || stock_qty === undefined) {
    res.status(400).json({ error: 'Nom, catégorie, prix et stock valides requis.' });
    return;
  }
  const lowerImg = rawImageUrl.toLowerCase();
  if (lowerImg.startsWith('content://') || lowerImg.startsWith('file://')) {
    res.status(400).json({ error: 'Photo locale non encodée refusée. Veuillez sélectionner la photo à nouveau.' });
    return;
  }
  if (rawImageUrl && !isSafeImageUrl(rawImageUrl)) {
    res.status(400).json({ error: 'Format photo invalide (JPEG, PNG ou WebP uniquement, max 4 Mo).' });
    return;
  }

  try {
    await expireOverduePremiumSubscriptions();
    const uRes = await pool.query(
      `SELECT phone, role, is_active, ban_reason, is_premium, premium_until,
              subscription_tier, subscription_status, subscription_expires_at
       FROM users WHERE id = $1`,
      [req.user!.userId]
    );
    if (uRes.rows.length === 0) {
      res.status(404).json({ error: 'Compte introuvable.' });
      return;
    }
    const user = uRes.rows[0];
    if (user.is_active === false) {
      const reason = user.ban_reason ? ` Motif : ${user.ban_reason}` : '';
      res.status(403).json({
        error: `Compte suspendu : impossible de publier un produit.${reason}`,
      });
      return;
    }
    await pool.query(`UPDATE users SET last_active_at = CURRENT_TIMESTAMP WHERE id = $1`, [req.user!.userId]).catch(() => undefined);
    const effectiveExpiry = user.premium_until || user.subscription_expires_at || null;
    const hasFutureExpiry =
      effectiveExpiry !== null && new Date(effectiveExpiry).getTime() > Date.now();
    const isSellerRole = user.role === 'merchant' || user.role === 'wholesaler';
    const hasUnlimitedQuota =
      user.role === 'super_admin' ||
      (hasFutureExpiry && (Boolean(user.is_premium) || (isSellerRole && user.subscription_status === 'active')));

    if (!hasUnlimitedQuota) {
      const limit = 5;
      const countRes = await pool.query(
        `SELECT COUNT(*)::int AS total FROM products WHERE seller_id = $1 AND is_active = TRUE`,
        [req.user!.userId]
      );
      if (countRes.rows[0].total >= limit) {
        res.status(403).json({
          error: `Limite atteinte : les comptes gratuits sont limités à ${limit} produits actifs. Passez Premium pour publier un nombre illimité de produits et débloquer votre badge Vendeur Vérifié.`,
        });
        return;
      }
    }

    const canSetWholesale =
      user.role === 'merchant' || user.role === 'wholesaler' || user.role === 'super_admin';
    const safeWholesale = canSetWholesale && wholesale_price ? Number(wholesale_price) : null;
    const rawOriginalPrice = original_price !== undefined && original_price !== null && original_price !== '' ? Number(original_price) : null;
    const safeOriginalPrice = rawOriginalPrice !== null && Number.isFinite(rawOriginalPrice) && rawOriginalPrice > Math.round(Number(unit_price))
      ? Math.round(rawOriginalPrice)
      : null;
    const safeCod = typeof cash_on_delivery === 'boolean' ? cash_on_delivery : true;
    const safeMoq = canSetWholesale ? Math.max(1, Math.floor(Number(moq || 1))) : 1;
    const safeStock = Math.max(0, Math.floor(Number(stock_qty)));
    const safeWhatsapp = normalizePhone(String(whatsapp_phone || user.phone || ''));

    const finalImageUrl = rawImageUrl ? await resolveProductImageForStorage(rawImageUrl) : '';

    const inserted = await pool.query(
      `INSERT INTO products (seller_id, seller_role, title, category, description, image_url, whatsapp_phone, unit_price, wholesale_price, original_price, cash_on_delivery, moq, stock_qty, stock_quantity, is_active)
       VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9, $10, $11, $12, $13, $13, $14)
       RETURNING *`,
      [
        req.user!.userId,
        user.role,
        String(title).trim(),
        String(category).trim(),
        String(description || '').trim(),
        finalImageUrl,
        safeWhatsapp,
        Math.round(Number(unit_price)),
        safeWholesale ? Math.round(safeWholesale) : null,
        safeOriginalPrice,
        safeCod,
        safeMoq,
        safeStock,
        safeStock > 0,
      ]
    );
    const createdRow = inserted.rows[0];
    res.status(201).json({
      ...createdRow,
      image_url: createdRow.image_url || '',
      imageUrl: createdRow.image_url || '',
      stock_qty: Number(createdRow.stock_qty ?? createdRow.stock_quantity ?? 0),
      stock_quantity: Number(createdRow.stock_qty ?? createdRow.stock_quantity ?? 0),
      original_price: createdRow.original_price ? Number(createdRow.original_price) : null,
      cash_on_delivery: createdRow.cash_on_delivery !== false,
      is_active: Boolean(createdRow.is_active),
      is_available: Boolean(createdRow.is_active),
      price: Number(createdRow.unit_price),
    });
  } catch (err) {
    console.error('POST /api/products error:', err);
    res.status(500).json({ error: 'Erreur publication produit.' });
  }
});

app.patch('/api/products/:id', requireAuth, async (req: AuthRequest, res: Response) => {
  const { unit_price, is_active } = req.body;
  const rawStock = req.body?.stock_qty ?? req.body?.stock_quantity;
  const parsedStock = rawStock !== undefined ? Number(rawStock) : undefined;
  if (parsedStock !== undefined && !Number.isFinite(parsedStock)) {
    res.status(400).json({ error: 'Quantité en stock invalide.' });
    return;
  }
  const nextStock = parsedStock !== undefined ? Math.max(0, Math.floor(parsedStock)) : null;
  const parsedUnitPrice = unit_price !== undefined ? Number(unit_price) : undefined;
  if (parsedUnitPrice !== undefined && (!Number.isFinite(parsedUnitPrice) || parsedUnitPrice <= 0)) {
    res.status(400).json({ error: 'Prix détail invalide (> 0).' });
    return;
  }
  const nextActive = nextStock === 0
    ? false
    : (typeof is_active === 'boolean' ? is_active : (nextStock !== null && nextStock > 0 ? true : null));
  try {
    const updated = await pool.query(
      `UPDATE products
       SET stock_qty = COALESCE($1, stock_qty),
           stock_quantity = COALESCE($1, stock_quantity),
           unit_price = COALESCE($2, unit_price),
           is_active = COALESCE($3, is_active)
       WHERE id = $4 AND seller_id = $5
       RETURNING *`,
      [
        nextStock,
        parsedUnitPrice !== undefined ? Math.max(1, Math.round(parsedUnitPrice)) : null,
        nextActive,
        req.params.id,
        req.user!.userId,
      ]
    );
    if (updated.rows.length === 0) {
      res.status(404).json({ error: 'Produit introuvable ou non autorisé.' });
      return;
    }
    res.json(updated.rows[0]);
  } catch (err) {
    console.error('PATCH /api/products/:id error:', err);
    res.status(500).json({ error: 'Erreur mise à jour produit.' });
  }
});

// Modification / Remplacement complet d'un produit (sécurisé par propriétaire ou Super-Admin)
app.put('/api/products/:id', requireAuth, async (req: AuthRequest, res: Response) => {
  const productId = req.params.id;
  try {
    const existingRes = await pool.query(`SELECT * FROM products WHERE id = $1`, [productId]);
    if (existingRes.rows.length === 0) {
      res.status(404).json({ error: 'Produit introuvable.' });
      return;
    }
    const existing = existingRes.rows[0];
    const isOwner = String(existing.seller_id) === String(req.user!.userId);
    const isAdmin = req.user!.role === 'super_admin';
    if (!isOwner && !isAdmin) {
      res.status(403).json({ error: 'Vous ne pouvez modifier que vos propres produits.' });
      return;
    }

    const body = (req.body && typeof req.body === 'object') ? req.body : {};
    const rawTitle = body.title ?? body.name;
    const nextTitle = rawTitle !== undefined ? String(rawTitle).trim() : String(existing.title);
    const nextCategory = body.category !== undefined ? String(body.category).trim() : String(existing.category);
    const nextDescription = body.description !== undefined ? String(body.description).trim() : String(existing.description || '');

    const rawPrice = body.unit_price ?? body.price;
    const nextPrice = rawPrice !== undefined ? Math.round(Number(rawPrice)) : Number(existing.unit_price);
    if (!nextTitle || !nextCategory || !Number.isFinite(nextPrice) || nextPrice <= 0) {
      res.status(400).json({ error: 'Nom, catégorie et prix détail valide (> 0) requis.' });
      return;
    }

    let nextWholesale: number | null = existing.wholesale_price !== null ? Number(existing.wholesale_price) : null;
    if ('wholesale_price' in body) {
      if (body.wholesale_price === null || body.wholesale_price === '') {
        nextWholesale = null;
      } else {
        const parsedWholesale = Number(body.wholesale_price);
        if (!Number.isFinite(parsedWholesale)) {
          res.status(400).json({ error: 'Prix de gros invalide.' });
          return;
        }
        nextWholesale = parsedWholesale <= 0 ? null : Math.round(parsedWholesale);
      }
    }

    const parsedMoq = body.moq !== undefined ? Number(body.moq) : undefined;
    if (parsedMoq !== undefined && !Number.isFinite(parsedMoq)) {
      res.status(400).json({ error: 'Quantité minimum (MOQ) invalide.' });
      return;
    }
    const nextMoq = parsedMoq !== undefined ? Math.max(1, Math.floor(parsedMoq)) : Number(existing.moq || 1);
    const rawStock = body.stock_qty ?? body.stock_quantity;
    const parsedStock = rawStock !== undefined ? Number(rawStock) : undefined;
    if (parsedStock !== undefined && !Number.isFinite(parsedStock)) {
      res.status(400).json({ error: 'Quantité en stock invalide.' });
      return;
    }
    const nextStock = parsedStock !== undefined
      ? Math.max(0, Math.floor(parsedStock))
      : Math.max(0, Number(existing.stock_qty ?? existing.stock_quantity ?? 0));

    // Synchronisation automatique rupture de stock / disponible
    const explicitAvail = body.is_active ?? body.is_available;
    const nextActive = nextStock === 0
      ? false
      : (typeof explicitAvail === 'boolean' ? explicitAvail : true);

    const candidateImage = body.image_url ?? body.imageUrl;
    let nextImageUrl = String(existing.image_url || '');
    if (typeof candidateImage === 'string' && candidateImage.trim().length > 0) {
      const trimmedImg = candidateImage.trim();
      const lowerImg = trimmedImg.toLowerCase();
      if (lowerImg.startsWith('content://') || lowerImg.startsWith('file://')) {
        res.status(400).json({ error: 'Photo locale non encodée refusée. Veuillez sélectionner la photo à nouveau.' });
        return;
      }
      if (!isSafeImageUrl(trimmedImg)) {
        res.status(400).json({ error: 'Format photo invalide (JPEG, PNG ou WebP uniquement, max 4 Mo).' });
        return;
      }
      nextImageUrl = await resolveProductImageForStorage(trimmedImg);
    }

    const nextWhatsapp = body.whatsapp_phone !== undefined
      ? normalizePhone(String(body.whatsapp_phone || ''))
      : String(existing.whatsapp_phone || '');

    let nextOriginalPrice: number | null = existing.original_price ? Number(existing.original_price) : null;
    if ('original_price' in body) {
      if (body.original_price === null || body.original_price === '') {
        nextOriginalPrice = null;
      } else {
        const parsedOrig = Number(body.original_price);
        if (!Number.isFinite(parsedOrig)) {
          res.status(400).json({ error: 'Ancien prix invalide.' });
          return;
        }
        nextOriginalPrice = parsedOrig > nextPrice ? Math.round(parsedOrig) : null;
      }
    }
    const nextCod = typeof body.cash_on_delivery === 'boolean'
      ? body.cash_on_delivery
      : (existing.cash_on_delivery !== false);

    const updated = await pool.query(
      `UPDATE products
       SET title = $1,
           category = $2,
           description = $3,
           image_url = $4,
           whatsapp_phone = $5,
           unit_price = $6,
           wholesale_price = $7,
           original_price = $8,
           cash_on_delivery = $9,
           moq = $10,
           stock_qty = $11,
           stock_quantity = $11,
           is_active = $12
       WHERE id = $13
       RETURNING *`,
      [
        nextTitle.slice(0, 180),
        nextCategory.slice(0, 80),
        nextDescription,
        nextImageUrl,
        nextWhatsapp,
        nextPrice,
        nextWholesale,
        nextOriginalPrice,
        nextCod,
        nextMoq,
        nextStock,
        nextActive,
        productId,
      ]
    );
    const row = updated.rows[0];
    res.json({
      ...row,
      image_url: row.image_url || '',
      imageUrl: row.image_url || '',
      stock_qty: Number(row.stock_qty ?? row.stock_quantity ?? 0),
      stock_quantity: Number(row.stock_qty ?? row.stock_quantity ?? 0),
      original_price: row.original_price ? Number(row.original_price) : null,
      cash_on_delivery: row.cash_on_delivery !== false,
      is_active: Boolean(row.is_active),
      is_available: Boolean(row.is_active),
      price: Number(row.unit_price),
    });
  } catch (err) {
    console.error('PUT /api/products/:id error:', err);
    res.status(500).json({ error: 'Erreur lors de la modification du produit.' });
  }
});

// Suppression d'un produit (sécurisé par propriétaire ou Super-Admin)
app.delete('/api/products/:id', requireAuth, async (req: AuthRequest, res: Response) => {
  const productId = req.params.id;
  try {
    const existingRes = await pool.query(`SELECT id, seller_id FROM products WHERE id = $1`, [productId]);
    if (existingRes.rows.length === 0) {
      res.status(404).json({ error: 'Produit introuvable.' });
      return;
    }
    const existing = existingRes.rows[0];
    const isOwner = String(existing.seller_id) === String(req.user!.userId);
    const isAdmin = req.user!.role === 'super_admin';
    if (!isOwner && !isAdmin) {
      res.status(403).json({ error: 'Vous ne pouvez supprimer que vos propres produits.' });
      return;
    }

    await pool.query(`DELETE FROM products WHERE id = $1`, [productId]);
    res.json({ message: 'Produit supprimé définitivement.' });
  } catch (err: unknown) {
    const pgErr = err as { code?: string };
    if (pgErr.code === '23503') {
      await pool.query(
        `UPDATE products SET stock_qty = 0, stock_quantity = 0, is_active = FALSE WHERE id = $1`,
        [productId]
      );
      res.json({ message: 'Produit lié à une commande : il a été retiré du catalogue (Rupture de stock).' });
      return;
    }
    console.error('DELETE /api/products/:id error:', err);
    res.status(500).json({ error: 'Erreur lors de la suppression du produit.' });
  }
});

// ====================================================================
// PANIER MULTI-ARTICLES
// ====================================================================
app.get('/api/cart', requireAuth, async (req: AuthRequest, res: Response) => {
  const canSeeWholesale =
    req.user!.role === 'merchant' ||
    req.user!.role === 'wholesaler' ||
    req.user!.role === 'super_admin';
  try {
    const result = await pool.query(
      `SELECT c.id, c.product_id, c.quantity, p.title, p.image_url, p.unit_price, p.wholesale_price,
              p.moq, p.stock_qty, p.seller_role, u.full_name AS seller_name, u.city AS seller_city,
              u.phone AS seller_phone, COALESCE(NULLIF(p.whatsapp_phone, ''), u.phone) AS whatsapp_phone
       FROM cart_items c
       JOIN products p ON p.id = c.product_id
       JOIN users u ON u.id = p.seller_id
       WHERE c.user_id = $1
       ORDER BY c.created_at DESC`,
      [req.user!.userId]
    );
    const items = result.rows.map((row) => ({
      ...row,
      image_url: row.image_url || '',
      imageUrl: row.image_url || '',
      wholesale_price: canSeeWholesale ? row.wholesale_price : null,
      moq: canSeeWholesale ? row.moq : 1,
    }));
    res.json(items);
  } catch (err) {
    console.error('GET /api/cart error:', err);
    res.status(500).json({ error: 'Impossible de charger le panier.' });
  }
});

app.post('/api/cart', requireAuth, async (req: AuthRequest, res: Response) => {
  const { product_id, quantity } = req.body;
  const qty = Math.floor(Number(quantity || 1));
  if (!product_id || !Number.isInteger(qty) || qty < 1) {
    res.status(400).json({ error: 'Produit et quantité valide requis.' });
    return;
  }
  try {
    const result = await pool.query(
      `INSERT INTO cart_items (user_id, product_id, quantity)
       VALUES ($1, $2, $3)
       ON CONFLICT (user_id, product_id)
       DO UPDATE SET quantity = cart_items.quantity + EXCLUDED.quantity
       RETURNING *`,
      [req.user!.userId, product_id, qty]
    );
    res.status(201).json(result.rows[0]);
  } catch (err: unknown) {
    const pgErr = err as { code?: string };
    if (pgErr.code === '22P02' || pgErr.code === '23503') {
      res.status(404).json({ error: 'Produit introuvable.' });
      return;
    }
    console.error('POST /api/cart error:', err);
    res.status(500).json({ error: 'Erreur ajout panier.' });
  }
});

app.delete('/api/cart/:productId', requireAuth, async (req: AuthRequest, res: Response) => {
  try {
    await pool.query(
      `DELETE FROM cart_items WHERE user_id = $1 AND product_id = $2`,
      [req.user!.userId, req.params.productId]
    );
    res.json({ removed: true });
  } catch (err) {
    console.error('DELETE /api/cart error:', err);
    res.status(500).json({ error: 'Erreur suppression article.' });
  }
});

// ====================================================================
// ACHATS GROUPÉS
// ====================================================================
app.get('/api/group-orders', async (_req, res: Response) => {
  try {
    const result = await pool.query(
      `SELECT g.*, p.title AS product_title, p.image_url AS product_image,
              p.unit_price, p.wholesale_price, p.seller_id,
              u.full_name AS creator_name, s.full_name AS seller_name, s.city AS seller_city
       FROM group_orders g
       JOIN products p ON p.id = g.product_id
       JOIN users u ON u.id = g.creator_id
       JOIN users s ON s.id = p.seller_id
       ORDER BY (g.status = 'open') DESC, g.expires_at ASC`
    );
    res.json(result.rows);
  } catch (err) {
    console.error('GET /api/group-orders error:', err);
    res.status(500).json({ error: 'Erreur chargement achats groupés.' });
  }
});

app.post('/api/group-orders', requireAuth, async (req: AuthRequest, res: Response) => {
  const { product_id, target_qty, initial_qty } = req.body;
  const target = Math.max(2, Number(target_qty || 0));
  const init = Math.min(target, Math.max(1, Number(initial_qty || 1)));
  try {
    const status = init >= target ? 'completed' : 'open';
    const result = await pool.query(
      `INSERT INTO group_orders (product_id, creator_id, target_qty, current_qty, status)
       VALUES ($1, $2, $3, $4, $5) RETURNING *`,
      [product_id, req.user!.userId, target, init, status]
    );
    res.status(201).json(result.rows[0]);
  } catch (err) {
    console.error('POST /api/group-orders error:', err);
    res.status(500).json({ error: 'Erreur création achat groupé.' });
  }
});

app.post('/api/group-orders/:id/join', requireAuth, async (req: AuthRequest, res: Response) => {
  const addQty = Math.max(1, Number(req.body.quantity || 1));
  const client = await pool.connect();
  try {
    await client.query('BEGIN');
    const found = await client.query(`SELECT * FROM group_orders WHERE id = $1 FOR UPDATE`, [req.params.id]);
    if (found.rows.length === 0 || found.rows[0].status !== 'open') {
      await client.query('ROLLBACK');
      res.status(409).json({ error: 'Achat groupé indisponible ou déjà clôturé.' });
      return;
    }
    const g = found.rows[0];
    const nextQty = Math.min(g.target_qty, g.current_qty + addQty);
    const nextStatus = nextQty >= g.target_qty ? 'completed' : 'open';
    const updated = await client.query(
      `UPDATE group_orders SET current_qty = $1, status = $2 WHERE id = $3 RETURNING *`,
      [nextQty, nextStatus, req.params.id]
    );
    await client.query('COMMIT');
    res.json(updated.rows[0]);
  } catch (err) {
    await client.query('ROLLBACK');
    console.error('Join group order error:', err);
    res.status(500).json({ error: 'Erreur transactionnelle.' });
  } finally {
    client.release();
  }
});

// ====================================================================
// COMMANDES & ESCROW (ACID: vérification stock_qty >= quantity & décrément réel)
// ====================================================================
app.get('/api/orders', requireAuth, async (req: AuthRequest, res: Response) => {
  try {
    const result = await pool.query(
      `SELECT o.*, p.title AS product_title, p.image_url AS product_image,
              b.full_name AS buyer_name, b.phone AS buyer_phone,
              s.full_name AS seller_name, s.phone AS seller_phone, s.city AS seller_city,
              COALESCE(NULLIF(p.whatsapp_phone, ''), s.phone) AS whatsapp_phone
       FROM orders o
       JOIN products p ON p.id = o.product_id
       JOIN users b ON b.id = o.buyer_id
       JOIN users s ON s.id = o.seller_id
       WHERE o.buyer_id = $1 OR o.seller_id = $1
       ORDER BY o.created_at DESC`,
      [req.user!.userId]
    );
    res.json(result.rows);
  } catch (err) {
    console.error('GET /api/orders error:', err);
    res.status(500).json({ error: 'Impossible de charger les commandes.' });
  }
});

app.post('/api/orders', requireAuth, async (req: AuthRequest, res: Response) => {
  const { product_id, quantity, group_order_id } = req.body;
  const qty = Math.floor(Number(quantity || 0));
  if (!product_id || !Number.isInteger(qty) || qty < 1) {
    res.status(400).json({ error: 'Produit et quantité entière positive requis.' });
    return;
  }

  const client = await pool.connect();
  try {
    await client.query('BEGIN');
    const prodRes = await client.query(`SELECT * FROM products WHERE id = $1 FOR UPDATE`, [product_id]);
    if (prodRes.rows.length === 0) {
      await client.query('ROLLBACK');
      res.status(404).json({ error: 'Produit introuvable.' });
      return;
    }
    const product = prodRes.rows[0];
    if (!product.is_active || product.stock_qty < qty) {
      await client.query('ROLLBACK');
      res.status(409).json({
        error: `Stock insuffisant (${product.stock_qty} disponible(s)).`,
      });
      return;
    }

    const canUseWholesale =
      (req.user!.role === 'merchant' || req.user!.role === 'wholesaler' || req.user!.role === 'super_admin') &&
      product.wholesale_price !== null &&
      (qty >= product.moq || Boolean(group_order_id));

    const unitUsed = canUseWholesale ? product.wholesale_price : product.unit_price;
    const totalAmount = unitUsed * qty;
    const commissionAmount = Math.round(totalAmount * COMMISSION_RATE);
    const paymentRef = `BBK-ORD-${crypto.randomUUID().slice(0, 12).toUpperCase()}`;
    const deliveryCode = generatePin();

    // Décrément atomique du stock (trigger DB passe is_active = FALSE si stock = 0)
    await client.query(
      `UPDATE products SET stock_qty = stock_qty - $1 WHERE id = $2`,
      [qty, product.id]
    );

    const insertedOrder = await client.query(
      `INSERT INTO orders (buyer_id, seller_id, product_id, group_order_id, quantity, total_amount, commission_amount, payment_reference, escrow_status, delivery_code)
       VALUES ($1, $2, $3, $4, $5, $6, $7, $8, 'pending_payment', $9)
       RETURNING *`,
      [req.user!.userId, product.seller_id, product.id, group_order_id || null, qty, totalAmount, commissionAmount, paymentRef, deliveryCode]
    );

    await client.query(
      `INSERT INTO payment_intents (reference, user_id, purpose, target_id, amount_fcfa, status)
       VALUES ($1, $2, 'order', $3, $4, 'pending')`,
      [paymentRef, req.user!.userId, insertedOrder.rows[0].id, totalAmount]
    );

    await client.query('COMMIT');
    res.status(201).json({
      order: insertedOrder.rows[0],
      payment_reference: paymentRef,
      cinetpay_configured: Boolean(
        process.env.CINETPAY_API_KEY &&
        process.env.CINETPAY_SITE_ID &&
        process.env.CINETPAY_SECRET_KEY
      ),
    });
  } catch (err) {
    await client.query('ROLLBACK');
    console.error('POST /api/orders error:', err);
    res.status(500).json({ error: 'Erreur transactionnelle lors de la commande.' });
  } finally {
    client.release();
  }
});

app.patch('/api/orders/:id/ship', requireAuth, async (req: AuthRequest, res: Response) => {
  const { shipping_company, tracking_receipt_url } = req.body;
  if (!shipping_company) {
    res.status(400).json({ error: 'Compagnie de transport requise.' });
    return;
  }
  if (tracking_receipt_url && !isSafeHttpUrl(String(tracking_receipt_url))) {
    res.status(400).json({ error: 'Lien de reçu invalide.' });
    return;
  }
  try {
    const updated = await pool.query(
      `UPDATE orders
       SET escrow_status = 'shipped', shipping_company = $1, tracking_receipt_url = $2
       WHERE id = $3 AND seller_id = $4 AND escrow_status = 'held_in_escrow'
       RETURNING *`,
      [String(shipping_company).trim(), tracking_receipt_url || null, req.params.id, req.user!.userId]
    );
    if (updated.rows.length === 0) {
      res.status(404).json({ error: 'Commande introuvable ou non expédiable.' });
      return;
    }
    res.json(updated.rows[0]);
  } catch (err) {
    console.error('Ship order error:', err);
    res.status(500).json({ error: 'Erreur lors de l’expédition.' });
  }
});

app.post('/api/orders/:id/confirm-delivery', requireAuth, async (req: AuthRequest, res: Response) => {
  const pin = String(req.body.delivery_code || '').trim();
  if (!/^\d{4}$/.test(pin)) {
    res.status(400).json({ error: 'Saisissez un code PIN à 4 chiffres valide.' });
    return;
  }
  const client = await pool.connect();
  try {
    await client.query('BEGIN');
    const orderRes = await client.query(`SELECT * FROM orders WHERE id = $1 FOR UPDATE`, [req.params.id]);
    if (orderRes.rows.length === 0) {
      await client.query('ROLLBACK');
      res.status(404).json({ error: 'Commande introuvable.' });
      return;
    }
    const order = orderRes.rows[0];
    if (order.buyer_id !== req.user!.userId) {
      await client.query('ROLLBACK');
      res.status(403).json({ error: 'Seul l’acheteur peut libérer les fonds Escrow.' });
      return;
    }
    if (order.delivery_code !== pin) {
      await client.query('ROLLBACK');
      res.status(400).json({ error: 'Code PIN incorrect.' });
      return;
    }
    if (!['held_in_escrow', 'shipped'].includes(order.escrow_status)) {
      await client.query('ROLLBACK');
      res.status(409).json({ error: 'Cette commande ne peut plus être libérée.' });
      return;
    }
    const sellerNet = Math.max(0, order.total_amount - order.commission_amount);
    await client.query(`UPDATE orders SET escrow_status = 'delivered' WHERE id = $1`, [order.id]);
    await client.query(`UPDATE users SET wallet_balance = wallet_balance + $1 WHERE id = $2`, [sellerNet, order.seller_id]);
    await client.query(
      `INSERT INTO wallet_ledger (user_id, order_id, payment_reference, entry_type, direction, amount_fcfa, note)
       VALUES ($1, $2, $3, 'escrow_release_seller', 'credit', $4, 'Livraison confirmée par PIN')`,
      [order.seller_id, order.id, order.payment_reference, sellerNet]
    );
    await client.query(
      `INSERT INTO wallet_ledger (order_id, payment_reference, entry_type, direction, amount_fcfa, note)
       VALUES ($1, $2, 'platform_commission', 'credit', $3, 'Commission 3% BABAKO')`,
      [order.id, order.payment_reference, order.commission_amount]
    );
    await client.query('COMMIT');
    res.json({ message: 'Livraison confirmée et fonds Escrow libérés au vendeur.' });
  } catch (err) {
    await client.query('ROLLBACK');
    console.error('confirm-delivery error:', err);
    res.status(500).json({ error: 'Erreur libération Escrow.' });
  } finally {
    client.release();
  }
});

app.post('/api/orders/:id/dispute', requireAuth, async (req: AuthRequest, res: Response) => {
  try {
    const updated = await pool.query(
      `UPDATE orders
       SET escrow_status = 'disputed'
       WHERE id = $1 AND (buyer_id = $2 OR seller_id = $2)
         AND escrow_status IN ('held_in_escrow', 'shipped')
       RETURNING *`,
      [req.params.id, req.user!.userId]
    );
    if (updated.rows.length === 0) {
      res.status(404).json({ error: 'Commande introuvable ou non éligible au litige.' });
      return;
    }
    res.json(updated.rows[0]);
  } catch (err) {
    console.error('Dispute error:', err);
    res.status(500).json({ error: 'Erreur ouverture du litige.' });
  }
});

// ====================================================================
// DEVIS EXPRESS (RFQ) — réservé aux Commerçants & Grossistes
// ====================================================================
app.get('/api/rfq', requireAuth, async (req: AuthRequest, res: Response) => {
  if (req.user!.role === 'individual') {
    res.status(403).json({ error: 'Les demandes de devis (RFQ) sont réservées aux Commerçants et Grossistes.' });
    return;
  }
  try {
    const [rfqs, offers] = await Promise.all([
      pool.query(
        `SELECT r.*, u.full_name AS buyer_name, u.phone AS buyer_phone
         FROM rfq_requests r JOIN users u ON u.id = r.buyer_id
         ORDER BY r.created_at DESC`
      ),
      pool.query(
        `SELECT o.*, u.full_name AS wholesaler_name, u.is_verified AS wholesaler_verified
         FROM rfq_offers o JOIN users u ON u.id = o.wholesaler_id
         ORDER BY o.created_at DESC`
      ),
    ]);
    const payload = rfqs.rows.map((r) => {
      const rOffers = offers.rows.filter((o) => o.rfq_id === r.id);
      const unlockedByMe = rOffers.some((o) => o.wholesaler_id === req.user!.userId && o.is_unlocked);
      return {
        ...r,
        buyer_phone: unlockedByMe || r.buyer_id === req.user!.userId ? r.buyer_phone : 'Contact masqué (1 crédit)',
        offers: rOffers,
      };
    });
    res.json(payload);
  } catch (err) {
    console.error('GET /api/rfq error:', err);
    res.status(500).json({ error: 'Erreur chargement RFQ.' });
  }
});

app.post('/api/rfq', requireAuth, async (req: AuthRequest, res: Response) => {
  if (req.user!.role !== 'merchant' && req.user!.role !== 'wholesaler' && req.user!.role !== 'super_admin') {
    res.status(403).json({ error: 'Seuls les Commerçants et Grossistes peuvent publier un devis RFQ.' });
    return;
  }
  const { title, desired_qty, target_city } = req.body;
  if (!title || Number(desired_qty) < 1 || !ALLOWED_CITIES.includes(target_city)) {
    res.status(400).json({ error: 'Paramètres RFQ invalides.' });
    return;
  }
  try {
    const inserted = await pool.query(
      `INSERT INTO rfq_requests (buyer_id, title, desired_qty, target_city)
       VALUES ($1, $2, $3, $4) RETURNING *`,
      [req.user!.userId, String(title).trim(), Number(desired_qty), target_city]
    );
    res.status(201).json(inserted.rows[0]);
  } catch (err) {
    console.error('POST /api/rfq error:', err);
    res.status(500).json({ error: 'Erreur création RFQ.' });
  }
});

app.post('/api/rfq/:id/offers', requireAuth, async (req: AuthRequest, res: Response) => {
  if (req.user!.role !== 'wholesaler' && req.user!.role !== 'super_admin') {
    res.status(403).json({ error: 'Seuls les Grossistes peuvent soumettre une offre RFQ.' });
    return;
  }
  const { proposed_price, delivery_delay } = req.body;
  if (Number(proposed_price) <= 0 || !delivery_delay) {
    res.status(400).json({ error: 'Prix et délai requis.' });
    return;
  }
  try {
    const inserted = await pool.query(
      `INSERT INTO rfq_offers (rfq_id, wholesaler_id, proposed_price, delivery_delay)
       VALUES ($1, $2, $3, $4) RETURNING *`,
      [req.params.id, req.user!.userId, Math.round(Number(proposed_price)), String(delivery_delay).trim()]
    );
    res.status(201).json(inserted.rows[0]);
  } catch (err) {
    console.error('POST /api/rfq/:id/offers error:', err);
    res.status(500).json({ error: 'Erreur envoi offre.' });
  }
});

app.post('/api/rfq/offers/:id/unlock', requireAuth, async (req: AuthRequest, res: Response) => {
  if (req.user!.role !== 'wholesaler' && req.user!.role !== 'super_admin') {
    res.status(403).json({ error: 'Réservé aux Grossistes.' });
    return;
  }
  const client = await pool.connect();
  try {
    await client.query('BEGIN');
    const offerRes = await client.query(
      `SELECT o.*, u.phone AS buyer_phone
       FROM rfq_offers o
       JOIN rfq_requests r ON r.id = o.rfq_id
       JOIN users u ON u.id = r.buyer_id
       WHERE o.id = $1 AND o.wholesaler_id = $2 FOR UPDATE`,
      [req.params.id, req.user!.userId]
    );
    if (offerRes.rows.length === 0) {
      await client.query('ROLLBACK');
      res.status(404).json({ error: 'Offre introuvable.' });
      return;
    }
    const offer = offerRes.rows[0];
    if (offer.is_unlocked) {
      await client.query('COMMIT');
      res.json({ buyer_phone: offer.buyer_phone });
      return;
    }
    const creditRes = await client.query(
      `UPDATE users SET rfq_credits = rfq_credits - 1
       WHERE id = $1 AND rfq_credits >= 1
       RETURNING rfq_credits`,
      [req.user!.userId]
    );
    if (creditRes.rows.length === 0) {
      await client.query('ROLLBACK');
      res.status(402).json({ error: 'Crédits RFQ insuffisants. Achetez un pack ou passez en Pro.' });
      return;
    }
    await client.query(`UPDATE rfq_offers SET is_unlocked = TRUE WHERE id = $1`, [offer.id]);
    await client.query(
      `INSERT INTO wallet_ledger (user_id, entry_type, direction, amount_fcfa, note)
       VALUES ($1, 'rfq_credit_unlock', 'debit', 0, '1 crédit RFQ utilisé pour débloquer contact acheteur')`,
      [req.user!.userId]
    );
    await client.query('COMMIT');
    res.json({ buyer_phone: offer.buyer_phone, remaining_credits: creditRes.rows[0].rfq_credits });
  } catch (err) {
    await client.query('ROLLBACK');
    console.error('Unlock RFQ error:', err);
    res.status(500).json({ error: 'Erreur déblocage contact.' });
  } finally {
    client.release();
  }
});

// ====================================================================
// STATISTIQUES PRODUITS (vues & clics WhatsApp)
// ====================================================================
app.post('/api/products/:id/view', async (req, res: Response) => {
  try {
    const result = await pool.query(
      `UPDATE products SET views_count = views_count + 1 WHERE id = $1 RETURNING views_count`,
      [req.params.id]
    );
    if (result.rows.length === 0) {
      res.status(404).json({ error: 'Produit introuvable.' });
      return;
    }
    res.json({ views_count: Number(result.rows[0].views_count || 0) });
  } catch (err) {
    console.error('POST /api/products/:id/view error:', err);
    res.status(500).json({ error: 'Erreur compteur vues.' });
  }
});

app.post('/api/products/:id/whatsapp-click', async (req, res: Response) => {
  try {
    const result = await pool.query(
      `UPDATE products SET whatsapp_clicks = whatsapp_clicks + 1 WHERE id = $1 RETURNING whatsapp_clicks`,
      [req.params.id]
    );
    if (result.rows.length === 0) {
      res.status(404).json({ error: 'Produit introuvable.' });
      return;
    }
    res.json({ whatsapp_clicks: Number(result.rows[0].whatsapp_clicks || 0) });
  } catch (err) {
    console.error('POST /api/products/:id/whatsapp-click error:', err);
    res.status(500).json({ error: 'Erreur compteur WhatsApp.' });
  }
});

// ====================================================================
// DEMANDES D'ACHAT EXPRESS (/api/requests)
// ====================================================================
app.get('/api/requests', async (req, res: Response) => {
  const { city, search } = req.query;
  const conditions: string[] = [];
  const params: unknown[] = [];

  if (city && typeof city === 'string' && city !== 'Toutes' && city !== 'Tout le Burkina') {
    params.push(`%${city.trim().toLowerCase()}%`);
    conditions.push(`LOWER(city) LIKE $${params.length}`);
  }
  if (search && typeof search === 'string' && search.trim()) {
    params.push(`%${search.trim().toLowerCase()}%`);
    conditions.push(`(LOWER(title) LIKE $${params.length} OR LOWER(city) LIKE $${params.length} OR LOWER(user_name) LIKE $${params.length})`);
  }

  const whereClause = conditions.length > 0 ? `WHERE ${conditions.join(' AND ')}` : '';
  try {
    const result = await pool.query(
      `SELECT id, user_id, user_name, user_phone, title, quantity, city, max_budget, created_at
       FROM buy_requests
       ${whereClause}
       ORDER BY created_at DESC
       LIMIT 100`,
      params
    );
    res.status(200).json(result.rows);
  } catch (err) {
    console.error('GET /api/requests error:', err);
    res.status(500).json({ error: 'Impossible de charger les demandes.' });
  }
});

app.post('/api/requests', requireAuth, async (req: AuthRequest, res: Response) => {
  const title = String(req.body?.title || '').trim();
  const quantity = Math.max(1, Math.floor(Number(req.body?.quantity || 1)));
  const city = String(req.body?.city || '').trim() || 'Ouagadougou';
  const rawBudget = req.body?.max_budget;
  const maxBudget = rawBudget !== undefined && rawBudget !== null && Number(rawBudget) > 0
    ? Math.round(Number(rawBudget))
    : null;
  const rawPhone = String(req.body?.user_phone || '').trim();

  if (title.length < 3) {
    res.status(400).json({ error: 'Décrivez votre besoin (ex : Recherche 30 sacs de riz).' });
    return;
  }

  try {
    const uRes = await pool.query(`SELECT full_name, phone, city FROM users WHERE id = $1`, [req.user!.userId]);
    if (uRes.rows.length === 0) {
      res.status(404).json({ error: 'Compte introuvable.' });
      return;
    }
    const u = uRes.rows[0];
    const safePhone = rawPhone ? normalizePhone(rawPhone) : u.phone;
    const inserted = await pool.query(
      `INSERT INTO buy_requests (user_id, user_name, user_phone, title, quantity, city, max_budget)
       VALUES ($1, $2, $3, $4, $5, $6, $7)
       RETURNING id, user_id, user_name, user_phone, title, quantity, city, max_budget, created_at`,
      [req.user!.userId, u.full_name, safePhone, title.slice(0, 200), quantity, city.slice(0, 120), maxBudget]
    );
    res.status(201).json(inserted.rows[0]);
  } catch (err) {
    console.error('POST /api/requests error:', err);
    res.status(500).json({ error: 'Erreur publication de la demande.' });
  }
});

app.delete('/api/requests/:id', requireAuth, async (req: AuthRequest, res: Response) => {
  try {
    const isAdmin = req.user!.role === 'super_admin' || isFounderPhone(req.user!.phone);
    const result = isAdmin
      ? await pool.query(`DELETE FROM buy_requests WHERE id = $1 RETURNING id`, [req.params.id])
      : await pool.query(`DELETE FROM buy_requests WHERE id = $1 AND user_id = $2 RETURNING id`, [req.params.id, req.user!.userId]);
    if (result.rows.length === 0) {
      res.status(404).json({ error: 'Demande introuvable ou non autorisée.' });
      return;
    }
    res.json({ message: 'Demande supprimée.' });
  } catch (err) {
    console.error('DELETE /api/requests/:id error:', err);
    res.status(500).json({ error: 'Erreur suppression de la demande.' });
  }
});

// ====================================================================
// ACTIVATION D'ABONNEMENT PAR CODE (VOUCHER PREMIUM)
// ====================================================================
app.post('/api/subscriptions/redeem', requireAuth, async (req: AuthRequest, res: Response) => {
  const rawCode = String(req.body?.code || '').trim().toUpperCase().replace(/\s+/g, '');
  if (!rawCode || rawCode.length < 6) {
    res.status(400).json({ error: 'Veuillez saisir un code d’activation valide (ex : BBK-8492-3105).' });
    return;
  }

  const client = await pool.connect();
  try {
    await client.query('BEGIN');

    const codeRes = await client.query(
      `SELECT id, code, plan_name, duration_days, is_used
       FROM activation_codes
       WHERE UPPER(code) = $1
       FOR UPDATE`,
      [rawCode]
    );
    if (codeRes.rows.length === 0) {
      await client.query('ROLLBACK');
      res.status(404).json({ error: 'Code d’activation introuvable. Vérifiez la saisie et réessayez.' });
      return;
    }
    const voucher = codeRes.rows[0];
    if (voucher.is_used) {
      await client.query('ROLLBACK');
      res.status(409).json({ error: 'Ce code d’activation a déjà été utilisé.' });
      return;
    }

    const userRes = await client.query(
      `SELECT id, full_name, phone, role FROM users WHERE id = $1 FOR UPDATE`,
      [req.user!.userId]
    );
    if (userRes.rows.length === 0) {
      await client.query('ROLLBACK');
      res.status(404).json({ error: 'Compte utilisateur introuvable.' });
      return;
    }
    const userRow = userRes.rows[0];

    const updatedUserRes = await client.query(
      `UPDATE users
       SET is_premium = TRUE,
           subscription_status = 'active',
           subscription_plan = $1,
           subscription_tier = 'pro',
           is_verified = TRUE,
           subscription_expires_at = GREATEST(COALESCE(premium_until, subscription_expires_at, CURRENT_TIMESTAMP), CURRENT_TIMESTAMP) + ($2 || ' days')::INTERVAL,
           premium_until = GREATEST(COALESCE(premium_until, subscription_expires_at, CURRENT_TIMESTAMP), CURRENT_TIMESTAMP) + ($2 || ' days')::INTERVAL,
           updated_at = CURRENT_TIMESTAMP
       WHERE id = $3
       RETURNING id, full_name, phone, city, role, is_verified, is_premium, premium_until, subscription_tier,
                 subscription_status, subscription_plan, subscription_expires_at,
                 rfq_credits, wallet_balance, created_at`,
      [voucher.plan_name, Number(voucher.duration_days), req.user!.userId]
    );

    await client.query(
      `UPDATE activation_codes
       SET is_used = TRUE,
           used_by_user_id = $1,
           used_by_phone = $2,
           used_by_name = $3,
           used_at = CURRENT_TIMESTAMP
       WHERE id = $4`,
      [userRow.id, userRow.phone, userRow.full_name, voucher.id]
    );

    await client.query('COMMIT');
    res.status(200).json({
      message: `Félicitations ! Abonnement Premium ${voucher.plan_name} (+${voucher.duration_days} jours) activé.`,
      plan_name: voucher.plan_name,
      duration_days: Number(voucher.duration_days),
      user: publicUser(updatedUserRes.rows[0]),
    });
  } catch (err) {
    await client.query('ROLLBACK');
    console.error('Redeem activation code error:', err);
    res.status(500).json({ error: 'Erreur lors de l’activation du code. Réessayez.' });
  } finally {
    client.release();
  }
});

// ====================================================================
// DEMANDES D'ABONNEMENT PREMIUM (Orange Money / Wave -> Validation Admin)
// ====================================================================
app.post('/api/subscriptions/request', requireAuth, async (req: AuthRequest, res: Response) => {
  const planCode = String(req.body?.plan_code || '').trim().toLowerCase();
  const plan = OFFICIAL_PREMIUM_PLANS[planCode];
  if (!plan) {
    res.status(400).json({ error: 'Forfait invalide. Choisissez 1 Mois, 3 Mois, 6 Mois ou 1 An.' });
    return;
  }

  const rawMethod = String(req.body?.payment_method || '').trim();
  const paymentMethod = rawMethod.toLowerCase().includes('wave')
    ? 'Wave'
    : rawMethod.toLowerCase().includes('orange')
      ? 'Orange Money'
      : '';
  if (!paymentMethod) {
    res.status(400).json({ error: 'Moyen de paiement invalide. Choisissez Orange Money ou Wave.' });
    return;
  }

  const paymentReference = String(req.body?.payment_reference || '').trim().slice(0, 120);

  try {
    const userRes = await pool.query(`SELECT id, full_name, phone FROM users WHERE id = $1`, [req.user!.userId]);
    if (userRes.rows.length === 0) {
      res.status(404).json({ error: 'Compte utilisateur introuvable.' });
      return;
    }
    const u = userRes.rows[0];

    const pendingRes = await pool.query(
      `SELECT id FROM subscription_requests WHERE user_id = $1 AND status = 'pending' LIMIT 1`,
      [u.id]
    );
    if (pendingRes.rows.length > 0) {
      res.status(409).json({
        error: 'Vous avez déjà une demande d’abonnement en attente de validation. Patientez quelques instants.',
      });
      return;
    }

    const inserted = await pool.query(
      `INSERT INTO subscription_requests
         (user_id, user_name, user_phone, plan_code, plan_name, amount_fcfa, payment_method, payment_reference, status)
       VALUES ($1, $2, $3, $4, $5, $6, $7, $8, 'pending')
       RETURNING id, user_id, user_name, user_phone, plan_code, plan_name, amount_fcfa, payment_method, payment_reference, status, created_at, reviewed_at`,
      [u.id, String(u.full_name || 'Vendeur BABAKO').slice(0, 120), String(u.phone || ''), plan.code, plan.name, plan.amount_fcfa, paymentMethod, paymentReference]
    );

    res.status(201).json({
      message: 'Demande d’abonnement envoyée ! Elle sera validée très rapidement par l’administrateur BABAKO.',
      request: inserted.rows[0],
    });
  } catch (err) {
    console.error('POST /api/subscriptions/request error:', err);
    res.status(500).json({ error: 'Impossible d’enregistrer votre demande pour le moment.' });
  }
});

app.get('/api/subscriptions/my-requests', requireAuth, async (req: AuthRequest, res: Response) => {
  try {
    const result = await pool.query(
      `SELECT id, user_id, user_name, user_phone, plan_code, plan_name, amount_fcfa, payment_method, payment_reference, status, created_at, reviewed_at
       FROM subscription_requests
       WHERE user_id = $1
       ORDER BY created_at DESC
       LIMIT 50`,
      [req.user!.userId]
    );
    res.json({ requests: result.rows });
  } catch (err) {
    console.error('GET /api/subscriptions/my-requests error:', err);
    res.status(500).json({ error: 'Impossible de charger vos demandes d’abonnement.' });
  }
});

// ====================================================================
// NOTATION & AVIS COMMERÇANTS (1 à 5 ★) + ANNONCES GLOBALES
// ====================================================================
app.get('/api/vendors/:id/reviews', async (req: Request, res: Response) => {
  const vendorId = String(req.params.id || '').trim();
  if (!vendorId) {
    res.status(400).json({ error: 'Identifiant commerçant requis.' });
    return;
  }
  try {
    const [summaryRes, listRes] = await Promise.all([
      pool.query(
        `SELECT COALESCE(ROUND(AVG(rating)::numeric, 1), 0)::float AS avg_rating,
                COUNT(*)::int AS review_count
         FROM vendor_reviews WHERE vendor_id = $1`,
        [vendorId]
      ),
      pool.query(
        `SELECT id, vendor_id, reviewer_id, reviewer_name, rating, comment, created_at, updated_at
         FROM vendor_reviews
         WHERE vendor_id = $1
         ORDER BY updated_at DESC
         LIMIT 100`,
        [vendorId]
      ),
    ]);
    res.json({
      vendor_id: vendorId,
      average_rating: Number(summaryRes.rows[0]?.avg_rating || 0),
      review_count: Number(summaryRes.rows[0]?.review_count || 0),
      reviews: listRes.rows,
    });
  } catch (err) {
    console.error('GET /api/vendors/:id/reviews error:', err);
    res.status(500).json({ error: 'Impossible de charger les avis.' });
  }
});

app.post('/api/vendors/:id/reviews', requireAuth, async (req: AuthRequest, res: Response) => {
  const vendorId = String(req.params.id || '').trim();
  const reviewerId = req.user!.userId;
  const rating = Math.floor(Number(req.body?.rating || 0));
  const comment = String(req.body?.comment || '').trim().slice(0, 500);

  if (!vendorId) {
    res.status(400).json({ error: 'Commerçant introuvable.' });
    return;
  }
  if (vendorId === reviewerId) {
    res.status(403).json({ error: 'Vous ne pouvez pas noter votre propre boutique.' });
    return;
  }
  if (!Number.isInteger(rating) || rating < 1 || rating > 5) {
    res.status(400).json({ error: 'Veuillez sélectionner une note entre 1 et 5 étoiles.' });
    return;
  }

  try {
    const [vendorCheck, reviewerRow] = await Promise.all([
      pool.query(`SELECT id FROM users WHERE id = $1`, [vendorId]),
      pool.query(`SELECT full_name FROM users WHERE id = $1`, [reviewerId]),
    ]);
    if (vendorCheck.rows.length === 0) {
      res.status(404).json({ error: 'Commerçant introuvable.' });
      return;
    }
    const reviewerName = String(reviewerRow.rows[0]?.full_name || 'Client BABAKO').slice(0, 120);

    const saved = await pool.query(
      `INSERT INTO vendor_reviews (vendor_id, reviewer_id, reviewer_name, rating, comment)
       VALUES ($1, $2, $3, $4, $5)
       ON CONFLICT (vendor_id, reviewer_id)
       DO UPDATE SET rating = EXCLUDED.rating,
                     comment = EXCLUDED.comment,
                     reviewer_name = EXCLUDED.reviewer_name,
                     updated_at = CURRENT_TIMESTAMP
       RETURNING id, vendor_id, reviewer_id, reviewer_name, rating, comment, created_at, updated_at`,
      [vendorId, reviewerId, reviewerName, rating, comment]
    );

    const agg = await pool.query(
      `SELECT COALESCE(ROUND(AVG(rating)::numeric, 1), 0)::float AS avg_rating,
              COUNT(*)::int AS review_count
       FROM vendor_reviews WHERE vendor_id = $1`,
      [vendorId]
    );

    res.status(200).json({
      message: 'Merci ! Votre avis a été enregistré.',
      review: saved.rows[0],
      average_rating: Number(agg.rows[0]?.avg_rating || 0),
      review_count: Number(agg.rows[0]?.review_count || 0),
    });
  } catch (err) {
    console.error('POST /api/vendors/:id/reviews error:', err);
    res.status(500).json({ error: 'Erreur lors de l’enregistrement de votre avis.' });
  }
});

// Annonce globale active affichée en haut de l'accueil
app.get('/api/announcements/active', async (_req: Request, res: Response) => {
  try {
    const result = await pool.query(
      `SELECT id, message, created_at
       FROM app_announcements
       WHERE is_active = TRUE
       ORDER BY created_at DESC
       LIMIT 1`
    );
    res.json({ announcement: result.rows[0] || null });
  } catch (err) {
    console.error('GET /api/announcements/active error:', err);
    res.json({ announcement: null });
  }
});

// Gestionnaire global d'erreurs JSON (garantit { error: "..." } même sur JSON malformé)
app.use((err: Error & { status?: number }, _req: Request, res: Response, _next: NextFunction) => {
  console.error('API Error:', err.message);
  const status = typeof err.status === 'number' && err.status >= 400 && err.status < 600 ? err.status : 500;
  res.status(status).json({ error: err.message || 'Erreur interne du serveur.' });
});

app.listen(PORT, () => {
  console.log(`BABAKO API active sur le port ${PORT}`);
  void ensureSchemaMigrations().then(() => expireOverduePremiumSubscriptions());
});
