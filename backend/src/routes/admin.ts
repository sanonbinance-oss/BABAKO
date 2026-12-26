import { Router, Request, Response } from 'express';
import crypto from 'crypto';
import bcrypt from 'bcryptjs';
import { pool } from '../db';
import { AuthRequest, isSuperAdmin, normalizePhone, requireAuth, signToken } from '../middleware';
import { OFFICIAL_PREMIUM_PLANS } from '../plans';

export const adminRouter = Router();

// Helper : vérifie la correspondance des 8 derniers chiffres du téléphone (+22607452674 vs 07452674)
function phoneLast8(raw: string): string {
  return normalizePhone(raw).replace(/\D/g, '').slice(-8);
}

// Helper : enregistre chaque action sensible dans admin_logs sans bloquer l'action principale
async function logAdminAction(
  action: string,
  targetType: string,
  targetId: string,
  details: string
): Promise<void> {
  try {
    await pool.query(
      `INSERT INTO admin_logs (action, target_type, target_id, details)
       VALUES ($1, $2, $3, $4)`,
      [
        String(action).slice(0, 80),
        String(targetType).slice(0, 40),
        String(targetId || '').slice(0, 120),
        String(details || '').slice(0, 500),
      ]
    );
  } catch (err) {
    console.warn('logAdminAction ignored:', err);
  }
}

// 1. Vérifie s'il existe déjà au moins un administrateur dans la table dédiée `admins`
adminRouter.get('/exists', async (_req: Request, res: Response) => {
  try {
    const result = await pool.query(`SELECT COUNT(*)::int AS cnt FROM admins`);
    res.json({ exists: Number(result.rows[0]?.cnt || 0) > 0 });
  } catch (err) {
    console.error('GET /api/admin/exists error:', err);
    res.status(500).json({ error: 'Impossible de vérifier le statut administrateur.' });
  }
});

// 2. Inscription UNIQUE et VERROUILLÉE du tout premier Administrateur Principal
adminRouter.post('/register-first', async (req: Request, res: Response) => {
  const name = String(req.body?.name ?? req.body?.full_name ?? '').trim();
  const phone = normalizePhone(String(req.body?.phone ?? ''));
  const password = String(req.body?.password ?? '');

  if (name.length < 2) {
    res.status(400).json({ error: 'Veuillez saisir le nom de l’administrateur (2 caractères min.).' });
    return;
  }
  if (phone.replace(/\D/g, '').length < 8) {
    res.status(400).json({ error: 'Veuillez saisir un numéro de téléphone valide.' });
    return;
  }
  if (password.length < 4) {
    res.status(400).json({ error: 'Le mot de passe doit contenir au moins 4 caractères.' });
    return;
  }

  const formattedPhone = phone.startsWith('+')
    ? phone
    : phone.length === 8
      ? `+226${phone}`
      : phone;

  const client = await pool.connect();
  try {
    await client.query('BEGIN');
    // Verrou atomique empêchant deux inscriptions simultanées
    await client.query('LOCK TABLE admins IN SHARE ROW EXCLUSIVE MODE');
    const existing = await client.query(`SELECT COUNT(*)::int AS cnt FROM admins`);
    if (Number(existing.rows[0]?.cnt || 0) > 0) {
      await client.query('ROLLBACK');
      res.status(403).json({ error: 'Un administrateur principal existe déjà.' });
      return;
    }

    const passwordHash = await bcrypt.hash(password, 12);
    const inserted = await client.query(
      `INSERT INTO admins (name, phone, password_hash)
       VALUES ($1, $2, $3)
       RETURNING id, name, phone, created_at`,
      [name.slice(0, 120), formattedPhone, passwordHash]
    );
    await client.query('COMMIT');

    const admin = inserted.rows[0];
    const token = signToken({
      userId: admin.id,
      role: 'super_admin',
      phone: admin.phone,
      isAdminTable: true,
    });
    res.status(201).json({
      token,
      admin,
      user: {
        id: admin.id,
        full_name: admin.name,
        phone: admin.phone,
        city: 'Ouagadougou',
        role: 'super_admin',
        is_super_admin: true,
      },
      message: 'Administrateur principal créé et verrouillé avec succès !',
    });
  } catch (err: unknown) {
    await client.query('ROLLBACK');
    const pgErr = err as { code?: string };
    if (pgErr.code === '23505') {
      res.status(403).json({ error: 'Un administrateur principal existe déjà.' });
      return;
    }
    console.error('POST /api/admin/register-first error:', err);
    res.status(500).json({ error: 'Erreur lors de la création de l’administrateur.' });
  } finally {
    client.release();
  }
});

// 3. Connexion dédiée Administrateur contre la table `admins`
adminRouter.post('/login', async (req: Request, res: Response) => {
  const phone = normalizePhone(String(req.body?.phone ?? ''));
  const password = String(req.body?.password ?? '');
  const last8 = phoneLast8(phone);

  if (last8.length < 8 || !password) {
    res.status(400).json({ error: 'Numéro de téléphone et mot de passe requis.' });
    return;
  }

  try {
    const result = await pool.query(
      `SELECT id, name, phone, password_hash, created_at
       FROM admins
       WHERE RIGHT(REGEXP_REPLACE(phone, '\\D', '', 'g'), 8) = $1
       LIMIT 1`,
      [last8]
    );
    if (result.rows.length === 0) {
      res.status(401).json({ error: 'Identifiants administrateur invalides.' });
      return;
    }
    const admin = result.rows[0];
    const match = await bcrypt.compare(password, admin.password_hash);
    if (!match) {
      res.status(401).json({ error: 'Identifiants administrateur invalides.' });
      return;
    }

    const token = signToken({
      userId: admin.id,
      role: 'super_admin',
      phone: admin.phone,
      isAdminTable: true,
    });
    res.json({
      token,
      admin: {
        id: admin.id,
        name: admin.name,
        phone: admin.phone,
        created_at: admin.created_at,
      },
      user: {
        id: admin.id,
        full_name: admin.name,
        phone: admin.phone,
        city: 'Ouagadougou',
        role: 'super_admin',
        is_super_admin: true,
      },
    });
  } catch (err) {
    console.error('POST /api/admin/login error:', err);
    res.status(500).json({ error: 'Erreur lors de la connexion administrateur.' });
  }
});

// Toutes les routes ci-dessous exigent une session Administrateur valide issue de la table `admins`
adminRouter.use(requireAuth, isSuperAdmin);

// 4. Ajouter un autre administrateur (confirmation du mot de passe actuel obligatoire)
adminRouter.post('/add-admin', async (req: AuthRequest, res: Response) => {
  const currentPassword = String(req.body?.current_password ?? req.body?.currentPassword ?? '');
  const name = String(req.body?.name ?? req.body?.full_name ?? '').trim();
  const phone = normalizePhone(String(req.body?.phone ?? ''));
  const password = String(req.body?.password ?? '');

  if (!currentPassword) {
    res.status(400).json({ error: 'Veuillez confirmer votre mot de passe administrateur actuel.' });
    return;
  }
  if (name.length < 2) {
    res.status(400).json({ error: 'Nom du nouvel administrateur requis.' });
    return;
  }
  if (phone.replace(/\D/g, '').length < 8) {
    res.status(400).json({ error: 'Numéro de téléphone invalide.' });
    return;
  }
  if (password.length < 4) {
    res.status(400).json({ error: 'Le mot de passe du nouvel administrateur doit contenir au moins 4 caractères.' });
    return;
  }

  const formattedPhone = phone.startsWith('+')
    ? phone
    : phone.length === 8
      ? `+226${phone}`
      : phone;

  try {
    const meRes = await pool.query(`SELECT password_hash FROM admins WHERE id = $1`, [req.user!.userId]);
    if (meRes.rows.length === 0) {
      res.status(401).json({ error: 'Session administrateur invalide.' });
      return;
    }
    const confirmed = await bcrypt.compare(currentPassword, meRes.rows[0].password_hash);
    if (!confirmed) {
      res.status(403).json({ error: 'Mot de passe actuel incorrect.' });
      return;
    }

    const passwordHash = await bcrypt.hash(password, 12);
    const inserted = await pool.query(
      `INSERT INTO admins (name, phone, password_hash)
       VALUES ($1, $2, $3)
       RETURNING id, name, phone, created_at`,
      [name.slice(0, 120), formattedPhone, passwordHash]
    );
    res.status(201).json({
      message: 'Nouvel administrateur ajouté avec succès !',
      admin: inserted.rows[0],
    });
  } catch (err: unknown) {
    const pgErr = err as { code?: string };
    if (pgErr.code === '23505') {
      res.status(409).json({ error: 'Ce numéro est déjà enregistré comme administrateur.' });
      return;
    }
    console.error('POST /api/admin/add-admin error:', err);
    res.status(500).json({ error: 'Erreur lors de l’ajout de l’administrateur.' });
  }
});

// Liste complète des utilisateurs inscrits (filtrage, recherche, activité & stats produits)
adminRouter.get('/users', async (req: AuthRequest, res: Response) => {
  const filter = String(req.query?.filter || 'all').trim().toLowerCase();
  const search = String(req.query?.search || '').trim().toLowerCase();
  try {
    const result = await pool.query(
      `SELECT u.id, u.full_name, u.phone, u.city, u.role, u.is_verified,
              COALESCE(u.is_premium, FALSE) AS is_premium,
              COALESCE(u.is_active, TRUE) AS is_active,
              u.ban_reason,
              COALESCE(u.last_active_at, u.created_at) AS last_active_at,
              u.subscription_tier, u.subscription_status, u.subscription_plan,
              u.subscription_expires_at, u.premium_until, u.rfq_credits, u.wallet_balance, u.created_at,
              COUNT(DISTINCT p.id)::int AS products_count,
              COALESCE(SUM(p.views_count), 0)::int AS total_views,
              COALESCE(SUM(p.whatsapp_clicks), 0)::int AS total_whatsapp_clicks,
              COALESCE(vr.avg_rating, 0)::float AS avg_rating,
              COALESCE(vr.review_count, 0)::int AS review_count
       FROM users u
       LEFT JOIN products p ON p.seller_id = u.id
       LEFT JOIN (
         SELECT vendor_id, ROUND(AVG(rating)::numeric, 1) AS avg_rating, COUNT(*)::int AS review_count
         FROM vendor_reviews
         GROUP BY vendor_id
       ) vr ON vr.vendor_id = u.id
       GROUP BY u.id, vr.avg_rating, vr.review_count
       ORDER BY u.created_at DESC`
    );
    const now = Date.now();
    const thirtyDaysMs = 30 * 86_400_000;
    let rows = result.rows.map((u) => {
      const expiresAt = u.premium_until || u.subscription_expires_at ? new Date(String(u.premium_until || u.subscription_expires_at)) : null;
      const validExpiry = expiresAt !== null && !Number.isNaN(expiresAt.getTime());
      const msLeft = validExpiry ? expiresAt!.getTime() - now : 0;
      const daysRemaining = validExpiry && msLeft > 0 ? Math.ceil(msLeft / 86_400_000) : 0;
      const isSeller = u.role === 'merchant' || u.role === 'wholesaler';
      const expiredByDate = u.role !== 'super_admin' && validExpiry && msLeft <= 0;
      const effectiveStatus = expiredByDate ? 'expired' : (u.subscription_status || (isSeller ? 'trial' : 'free'));
      const isPremiumActive = u.role === 'super_admin' || ((Boolean(u.is_premium) || (isSeller && effectiveStatus === 'active')) && validExpiry && msLeft > 0);
      const isVerifiedActive = u.role === 'super_admin' || (isPremiumActive && Boolean(u.is_verified));
      const lastActiveMs = u.last_active_at ? new Date(String(u.last_active_at)).getTime() : 0;
      const inactiveDays = lastActiveMs > 0 ? Math.max(0, Math.floor((now - lastActiveMs) / 86_400_000)) : 0;
      return {
        ...u,
        is_verified: isVerifiedActive,
        is_premium: isPremiumActive,
        is_active: u.is_active !== false,
        ban_reason: u.ban_reason || null,
        subscription_status: effectiveStatus,
        subscription_plan: u.subscription_plan || 'trial',
        subscription_tier: isPremiumActive ? 'pro' : 'free',
        days_remaining: daysRemaining,
        inactive_days: inactiveDays,
        products_count: Number(u.products_count || 0),
        total_views: Number(u.total_views || 0),
        total_whatsapp_clicks: Number(u.total_whatsapp_clicks || 0),
        avg_rating: Number(u.avg_rating || 0),
        review_count: Number(u.review_count || 0),
      };
    });

    if (search) {
      rows = rows.filter((u) =>
        String(u.id || '').toLowerCase().includes(search) ||
        String(u.full_name || '').toLowerCase().includes(search) ||
        String(u.phone || '').toLowerCase().includes(search) ||
        String(u.city || '').toLowerCase().includes(search)
      );
    }

    switch (filter) {
      case 'active':
        rows = rows.filter((u) => u.is_active !== false);
        break;
      case 'inactive_30d':
        rows = rows.filter((u) => {
          const t = u.last_active_at ? new Date(String(u.last_active_at)).getTime() : 0;
          return t > 0 && now - t >= thirtyDaysMs;
        });
        break;
      case 'banned':
        rows = rows.filter((u) => u.is_active === false);
        break;
      case 'premium':
        rows = rows.filter((u) => u.is_premium === true);
        break;
      default:
        break;
    }

    res.json(rows);
  } catch (err) {
    console.error('Admin users error:', err);
    res.status(500).json({ error: 'Erreur chargement des utilisateurs.' });
  }
});

// Suspendre ou réactiver un compte utilisateur
adminRouter.put('/users/:id/status', async (req: AuthRequest, res: Response) => {
  const userId = String(req.params.id || '').trim();
  const isActive = Boolean(req.body?.is_active);
  const banReason = String(req.body?.ban_reason ?? req.body?.reason ?? '').trim().slice(0, 300);

  if (!userId) {
    res.status(400).json({ error: 'Identifiant utilisateur requis.' });
    return;
  }

  try {
    const check = await pool.query(`SELECT id, full_name, phone, role FROM users WHERE id = $1`, [userId]);
    if (check.rows.length === 0) {
      res.status(404).json({ error: 'Utilisateur introuvable.' });
      return;
    }
    const target = check.rows[0];
    if (target.role === 'super_admin') {
      res.status(403).json({ error: 'Impossible de suspendre un compte Super-Admin.' });
      return;
    }

    const updated = await pool.query(
      `UPDATE users
       SET is_active = $1,
           ban_reason = $2,
           updated_at = CURRENT_TIMESTAMP
       WHERE id = $3
       RETURNING id, full_name, phone, is_active, ban_reason`,
      [isActive, isActive ? null : (banReason || 'Non-respect des conditions BABAKO'), userId]
    );

    if (!isActive) {
      // Masque automatiquement ses produits tant que le compte est suspendu
      await pool.query(`UPDATE products SET is_active = FALSE WHERE seller_id = $1`, [userId]).catch(() => undefined);
    }

    await logAdminAction(
      isActive ? 'user_reactivated' : 'user_suspended',
      'user',
      userId,
      isActive
        ? `Compte réactivé : ${target.full_name} (${target.phone})`
        : `Compte suspendu : ${target.full_name} (${target.phone})${banReason ? ` · Motif : ${banReason}` : ''}`
    );

    res.json({
      message: isActive ? 'Compte réactivé avec succès.' : 'Compte suspendu et produits masqués.',
      user: updated.rows[0],
    });
  } catch (err) {
    console.error('PUT /api/admin/users/:id/status error:', err);
    res.status(500).json({ error: 'Erreur mise à jour du statut du compte.' });
  }
});

// Suppression définitive d'un utilisateur et de ses produits associés
adminRouter.delete('/users/:id', async (req: AuthRequest, res: Response) => {
  const userId = String(req.params.id || '').trim();
  if (!userId) {
    res.status(400).json({ error: 'Identifiant utilisateur requis.' });
    return;
  }

  const client = await pool.connect();
  try {
    await client.query('BEGIN');
    const check = await client.query(`SELECT id, full_name, phone, role FROM users WHERE id = $1 FOR UPDATE`, [userId]);
    if (check.rows.length === 0) {
      await client.query('ROLLBACK');
      res.status(404).json({ error: 'Utilisateur introuvable.' });
      return;
    }
    const target = check.rows[0];
    if (target.role === 'super_admin') {
      await client.query('ROLLBACK');
      res.status(403).json({ error: 'Impossible de supprimer un compte Super-Admin.' });
      return;
    }

    const delProducts = await client.query(`DELETE FROM products WHERE seller_id = $1 RETURNING id`, [userId]);
    await client.query(`DELETE FROM buy_requests WHERE user_id = $1`, [userId]).catch(() => undefined);
    await client.query(`DELETE FROM subscription_requests WHERE user_id = $1`, [userId]).catch(() => undefined);
    await client.query(`DELETE FROM vendor_reviews WHERE vendor_id = $1 OR reviewer_id = $1`, [userId]).catch(() => undefined);
    await client.query(`DELETE FROM users WHERE id = $1`, [userId]);
    await client.query('COMMIT');

    await logAdminAction(
      'user_deleted',
      'user',
      userId,
      `Compte supprimé définitivement : ${target.full_name} (${target.phone}) · ${delProducts.rowCount || 0} produit(s) retiré(s)`
    );

    res.json({
      message: `Compte de ${target.full_name} supprimé définitivement (${delProducts.rowCount || 0} produit(s) nettoyé(s)).`,
    });
  } catch (err) {
    await client.query('ROLLBACK');
    console.error('DELETE /api/admin/users/:id error:', err);
    res.status(500).json({ error: 'Impossible de supprimer ce compte (lié à des commandes existantes).' });
  } finally {
    client.release();
  }
});

// Activer / renouveler abonnement (+30j, +90j, +180j, +365j, +7j) ou Suspendre
adminRouter.patch('/users/:userId/subscription', async (req: AuthRequest, res: Response) => {
  const { userId } = req.params;
  const action = String(req.body?.action || '').trim().toLowerCase();

  const planMap: Record<string, { planName: string; days: number; label: string }> = {
    mensuel: { planName: '1 Mois', days: 30, label: '1 Mois (+30 jours)' },
    '1 mois': { planName: '1 Mois', days: 30, label: '1 Mois (+30 jours)' },
    '3 mois': { planName: '3 Mois', days: 90, label: '3 Mois (+90 jours)' },
    '6 mois': { planName: '6 Mois', days: 180, label: '6 Mois (+180 jours)' },
    annuel: { planName: '1 An', days: 365, label: '1 An (+365 jours)' },
    '1 an': { planName: '1 An', days: 365, label: '1 An (+365 jours)' },
  };

  if (!planMap[action] && !['suspend', 'trial'].includes(action)) {
    res.status(400).json({ error: 'Action invalide (mensuel, 3 mois, 6 mois, annuel, trial ou suspend).' });
    return;
  }

  try {
    let result;
    let message = '';
    if (planMap[action]) {
      const cfg = planMap[action];
      result = await pool.query(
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
         RETURNING id, full_name, phone, city, role, is_verified, is_premium, premium_until, subscription_tier, subscription_status, subscription_plan, subscription_expires_at`,
        [cfg.planName, cfg.days, userId]
      );
      message = `Abonnement Premium ${cfg.label} activé — badge Vendeur Vérifié attribué.`;
    } else if (action === 'trial') {
      result = await pool.query(
        `UPDATE users
         SET is_premium = FALSE,
             subscription_status = 'trial',
             subscription_plan = 'trial',
             subscription_tier = 'free',
             subscription_expires_at = CURRENT_TIMESTAMP + INTERVAL '7 days',
             premium_until = NULL,
             updated_at = CURRENT_TIMESTAMP
         WHERE id = $1
         RETURNING id, full_name, phone, city, role, is_verified, is_premium, premium_until, subscription_tier, subscription_status, subscription_plan, subscription_expires_at`,
        [userId]
      );
      message = 'Essai gratuit accordé (+7 jours).';
    } else {
      result = await pool.query(
        `UPDATE users
         SET is_premium = FALSE,
             subscription_status = 'expired',
             subscription_plan = 'free',
             subscription_tier = 'free',
             is_verified = CASE WHEN role = 'super_admin' THEN TRUE ELSE FALSE END,
             subscription_expires_at = CURRENT_TIMESTAMP,
             premium_until = CURRENT_TIMESTAMP,
             updated_at = CURRENT_TIMESTAMP
         WHERE id = $1
         RETURNING id, full_name, phone, city, role, is_verified, is_premium, premium_until, subscription_tier, subscription_status, subscription_plan, subscription_expires_at`,
        [userId]
      );
      message = 'Abonnement suspendu (retour au Plan de Base Gratuit).';
    }

    if (result.rows.length === 0) {
      res.status(404).json({ error: 'Utilisateur introuvable.' });
      return;
    }
    const uRow = result.rows[0];
    await logAdminAction(
      'subscription_updated',
      'user',
      String(userId),
      `${uRow.full_name} (${uRow.phone}) → ${action} (${message})`
    );
    res.json({ message, user: uRow });
  } catch (err) {
    console.error('Admin subscription update error:', err);
    res.status(500).json({ error: 'Erreur lors de la mise à jour de l’abonnement.' });
  }
});

// ====================================================================
// GÉNÉRATEUR & GESTION DES CODES D'ACTIVATION PREMIUM (VOUCHERS)
// ====================================================================
const VOUCHER_PRESETS: Array<{ key: string; planName: string; durationDays: number }> = [
  { key: '1 mois', planName: '1 Mois', durationDays: 30 },
  { key: 'mensuel', planName: '1 Mois', durationDays: 30 },
  { key: '3 mois', planName: '3 Mois', durationDays: 90 },
  { key: '6 mois', planName: '6 Mois', durationDays: 180 },
  { key: '1 an', planName: '1 An', durationDays: 365 },
  { key: 'annuel', planName: '1 An', durationDays: 365 },
];

function generateActivationCode(): string {
  const part1 = crypto.randomInt(1000, 10000);
  const part2 = crypto.randomInt(1000, 10000);
  return `BBK-${part1}-${part2}`;
}

adminRouter.post('/codes/generate', async (req: AuthRequest, res: Response) => {
  const rawPlan = String(req.body?.plan_name || req.body?.plan || '').trim().toLowerCase();
  const rawDays = Number(req.body?.duration_days || 0);

  let preset = VOUCHER_PRESETS.find((p) => p.key === rawPlan);
  if (!preset && [30, 90, 180, 365].includes(rawDays)) {
    preset = VOUCHER_PRESETS.find((p) => p.durationDays === rawDays);
  }
  if (!preset) {
    res.status(400).json({
      error: 'Forfait invalide. Choisissez : 1 Mois (30j), 3 Mois (90j), 6 Mois (180j) ou 1 An (365j).',
    });
    return;
  }

  try {
    for (let attempt = 0; attempt < 8; attempt++) {
      const candidate = generateActivationCode();
      try {
        const inserted = await pool.query(
          `INSERT INTO activation_codes (code, plan_name, duration_days, created_by_user_id)
           VALUES ($1, $2, $3, $4)
           RETURNING id, code, plan_name, duration_days, is_used, used_by_user_id,
                     used_by_phone, used_by_name, used_at, created_at`,
          [candidate, preset.planName, preset.durationDays, req.user?.isAdminTable ? null : req.user!.userId]
        );
        res.status(201).json({
          message: `Code ${preset.planName} (${preset.durationDays} jours) généré avec succès !`,
          code: inserted.rows[0],
        });
        return;
      } catch (err: unknown) {
        const pgErr = err as { code?: string };
        if (pgErr.code !== '23505') throw err;
      }
    }
    res.status(500).json({ error: 'Impossible de générer un code unique. Réessayez.' });
  } catch (err) {
    console.error('Generate activation code error:', err);
    res.status(500).json({ error: 'Erreur lors de la génération du code.' });
  }
});

adminRouter.get('/codes', async (_req: AuthRequest, res: Response) => {
  try {
    const result = await pool.query(
      `SELECT id, code, plan_name, duration_days, is_used, used_by_user_id,
              used_by_phone, used_by_name, used_at, created_at
       FROM activation_codes
       ORDER BY created_at DESC
       LIMIT 200`
    );
    res.json(result.rows);
  } catch (err) {
    console.error('List activation codes error:', err);
    res.status(500).json({ error: 'Erreur chargement des codes d’activation.' });
  }
});

adminRouter.delete('/codes/:id', async (req: AuthRequest, res: Response) => {
  try {
    const result = await pool.query(
      `DELETE FROM activation_codes WHERE id = $1 AND is_used = FALSE RETURNING id`,
      [req.params.id]
    );
    if (result.rows.length === 0) {
      res.status(404).json({ error: 'Code introuvable ou déjà utilisé.' });
      return;
    }
    res.json({ message: 'Code supprimé.' });
  } catch (err) {
    console.error('Delete activation code error:', err);
    res.status(500).json({ error: 'Erreur suppression du code.' });
  }
});

// Liste complète des produits pour modération Super-Admin
adminRouter.get('/products', async (_req: AuthRequest, res: Response) => {
  try {
    const result = await pool.query(
      `SELECT p.id, p.title, p.category, p.unit_price, p.stock_qty, p.is_active,
              p.image_url, COALESCE(p.views_count, 0)::int AS views_count,
              COALESCE(p.whatsapp_clicks, 0)::int AS whatsapp_clicks, p.created_at,
              u.full_name AS seller_name, u.phone AS seller_phone,
              u.city AS seller_city, u.is_verified AS seller_verified,
              COALESCE(NULLIF(p.whatsapp_phone, ''), u.phone) AS whatsapp_phone
       FROM products p
       JOIN users u ON u.id = p.seller_id
       ORDER BY p.created_at DESC`
    );
    res.json(result.rows.map((row) => ({
      id: row.id,
      title: row.title,
      category: row.category || '',
      price_unit: Number(row.unit_price || 0),
      stock_qty: Number(row.stock_qty || 0),
      city: row.seller_city || '',
      is_active: row.is_active !== false,
      has_image: Boolean(row.image_url && String(row.image_url).trim().length > 10),
      image_url: row.image_url || '',
      imageUrl: row.image_url || '',
      views_count: Number(row.views_count || 0),
      whatsapp_clicks: Number(row.whatsapp_clicks || 0),
      seller_name: row.seller_name || '',
      seller_phone: row.seller_phone || '',
      seller_verified: Boolean(row.seller_verified),
      created_at: row.created_at,
    })));
  } catch (err) {
    console.error('Admin products error:', err);
    res.status(500).json({ error: 'Erreur chargement des produits.' });
  }
});

// Masquer / réactiver un produit
adminRouter.patch('/products/:productId', async (req: AuthRequest, res: Response) => {
  const { productId } = req.params;
  const isActive = Boolean(req.body?.is_active);
  try {
    const result = await pool.query(
      `UPDATE products SET is_active = $1 WHERE id = $2 RETURNING id, title, is_active`,
      [isActive, productId]
    );
    if (result.rows.length === 0) {
      res.status(404).json({ error: 'Produit introuvable.' });
      return;
    }
    await logAdminAction(
      isActive ? 'product_restored' : 'product_hidden',
      'product',
      String(productId),
      `${isActive ? 'Produit réaffiché' : 'Produit masqué'} : ${result.rows[0].title}`
    );
    res.json({
      message: isActive ? 'Produit réactivé dans le catalogue.' : 'Produit masqué du catalogue.',
      product: result.rows[0],
    });
  } catch (err) {
    console.error('Admin toggle product error:', err);
    res.status(500).json({ error: 'Erreur modération produit.' });
  }
});

// Supprimer définitivement un produit
adminRouter.delete('/products/:productId', async (req: AuthRequest, res: Response) => {
  try {
    const result = await pool.query(`DELETE FROM products WHERE id = $1 RETURNING id, title`, [req.params.productId]);
    if (result.rows.length === 0) {
      res.status(404).json({ error: 'Produit introuvable.' });
      return;
    }
    await logAdminAction('product_deleted', 'product', String(req.params.productId), `Produit supprimé : ${result.rows[0].title}`);
    res.json({ message: 'Produit supprimé.' });
  } catch (err: unknown) {
    const pgErr = err as { code?: string };
    if (pgErr.code === '23503') {
      await pool.query(`UPDATE products SET is_active = FALSE WHERE id = $1`, [req.params.productId]);
      await logAdminAction('product_hidden', 'product', String(req.params.productId), 'Produit lié à une commande : masqué automatiquement');
      res.json({ message: 'Produit lié à une commande : il a été masqué du catalogue.' });
      return;
    }
    console.error('Admin delete product error:', err);
    res.status(500).json({ error: 'Erreur suppression produit.' });
  }
});

// Liste des grossistes en attente de vérification
adminRouter.get('/pending-wholesalers', async (_req: AuthRequest, res: Response) => {
  try {
    const result = await pool.query(
      `SELECT id, full_name, phone, city, role, is_verified, subscription_tier,
              subscription_status, subscription_plan, subscription_expires_at, created_at
       FROM users
       WHERE role = 'wholesaler' AND is_verified = FALSE
       ORDER BY created_at ASC`
    );
    res.json(result.rows);
  } catch (err) {
    console.error('Admin pending-wholesalers error:', err);
    res.status(500).json({ error: 'Erreur lors du chargement des grossistes.' });
  }
});

// Valider / certifier un grossiste
adminRouter.patch('/verify/:userId', async (req: AuthRequest, res: Response) => {
  const { userId } = req.params;
  const verified = req.body.is_verified !== false;
  try {
    const result = await pool.query(
      `UPDATE users
       SET is_verified = $1
       WHERE id = $2 AND role = 'wholesaler'
       RETURNING id, full_name, phone, city, role, is_verified, subscription_tier`,
      [verified, userId]
    );
    if (result.rows.length === 0) {
      res.status(404).json({ error: 'Grossiste introuvable.' });
      return;
    }
    res.json({
      message: verified ? 'Grossiste certifié Vérifié.' : 'Certification retirée.',
      user: result.rows[0],
    });
  } catch (err) {
    console.error('Admin verify error:', err);
    res.status(500).json({ error: 'Erreur de validation du grossiste.' });
  }
});

// Liste des litiges Escrow ouverts
adminRouter.get('/disputes', async (_req: AuthRequest, res: Response) => {
  try {
    const result = await pool.query(
      `SELECT o.*, p.title AS product_title,
              b.full_name AS buyer_name, b.phone AS buyer_phone,
              s.full_name AS seller_name, s.phone AS seller_phone
       FROM orders o
       JOIN products p ON p.id = o.product_id
       JOIN users b ON b.id = o.buyer_id
       JOIN users s ON s.id = o.seller_id
       WHERE o.escrow_status = 'disputed'
       ORDER BY o.updated_at DESC`
    );
    res.json(result.rows);
  } catch (err) {
    console.error('Admin disputes error:', err);
    res.status(500).json({ error: 'Erreur chargement des litiges.' });
  }
});

// Résoudre un litige Escrow (rembourser l'acheteur ou libérer au vendeur)
adminRouter.post('/resolve-dispute/:orderId', async (req: AuthRequest, res: Response) => {
  const { orderId } = req.params;
  const resolution = req.body.resolution; // 'refund_buyer' | 'release_seller'
  if (resolution !== 'refund_buyer' && resolution !== 'release_seller') {
    res.status(400).json({ error: 'Résolution invalide (refund_buyer ou release_seller).' });
    return;
  }

  const client = await pool.connect();
  try {
    await client.query('BEGIN');
    const orderRes = await client.query(
      `SELECT * FROM orders WHERE id = $1 FOR UPDATE`,
      [orderId]
    );
    if (orderRes.rows.length === 0) {
      await client.query('ROLLBACK');
      res.status(404).json({ error: 'Commande introuvable.' });
      return;
    }
    const order = orderRes.rows[0];
    if (order.escrow_status !== 'disputed') {
      await client.query('ROLLBACK');
      res.status(409).json({ error: 'Cette commande n’est pas en litige.' });
      return;
    }

    if (resolution === 'refund_buyer') {
      await client.query(`UPDATE orders SET escrow_status = 'refunded' WHERE id = $1`, [orderId]);
      await client.query(
        `UPDATE users SET wallet_balance = wallet_balance + $1 WHERE id = $2`,
        [order.total_amount, order.buyer_id]
      );
      await client.query(
        `UPDATE products SET stock_qty = stock_qty + $1, is_active = TRUE WHERE id = $2`,
        [order.quantity, order.product_id]
      );
      await client.query(
        `INSERT INTO wallet_ledger (user_id, order_id, payment_reference, entry_type, direction, amount_fcfa, note)
         VALUES ($1, $2, $3, 'escrow_refund_buyer', 'credit', $4, $5)`,
        [order.buyer_id, order.id, order.payment_reference, order.total_amount, 'Remboursement suite à arbitrage Super-Admin']
      );
    } else {
      const sellerNet = Math.max(0, order.total_amount - order.commission_amount);
      await client.query(`UPDATE orders SET escrow_status = 'delivered' WHERE id = $1`, [orderId]);
      await client.query(
        `UPDATE users SET wallet_balance = wallet_balance + $1 WHERE id = $2`,
        [sellerNet, order.seller_id]
      );
      await client.query(
        `INSERT INTO wallet_ledger (user_id, order_id, payment_reference, entry_type, direction, amount_fcfa, note)
         VALUES ($1, $2, $3, 'escrow_release_seller', 'credit', $4, $5)`,
        [order.seller_id, order.id, order.payment_reference, sellerNet, 'Libération vendeur suite à arbitrage Super-Admin']
      );
      await client.query(
        `INSERT INTO wallet_ledger (order_id, payment_reference, entry_type, direction, amount_fcfa, note)
         VALUES ($1, $2, 'platform_commission', 'credit', $3, $4)`,
        [order.id, order.payment_reference, order.commission_amount, 'Commission BABAKO (litige clôturé)']
      );
    }

    await client.query('COMMIT');
    res.json({
      message: resolution === 'refund_buyer'
        ? 'Acheteur remboursé et stock restauré.'
        : 'Fonds libérés au vendeur après arbitrage.',
      status: resolution === 'refund_buyer' ? 'refunded' : 'delivered',
    });
  } catch (err) {
    await client.query('ROLLBACK');
    console.error('Admin resolve-dispute error:', err);
    res.status(500).json({ error: 'Erreur transactionnelle lors de la résolution.' });
  } finally {
    client.release();
  }
});

// Statistiques de revenus & indicateurs plateforme
adminRouter.get('/stats', async (_req: AuthRequest, res: Response) => {
  try {
    const [revenueRes, usersRes, ordersRes, disputesRes, productsRes, voucherRevRes, expiringRes, reviewsCountRes, topSellersRes, categoryStatsRes, pendingSubReqRes] = await Promise.all([
      pool.query(
        `SELECT
           COALESCE(SUM(CASE WHEN entry_type = 'platform_commission' THEN amount_fcfa ELSE 0 END), 0)::bigint AS commissions_fcfa,
           COALESCE(SUM(CASE WHEN entry_type = 'subscription_pro' THEN amount_fcfa ELSE 0 END), 0)::bigint AS subscriptions_fcfa,
           COALESCE(SUM(CASE WHEN entry_type = 'product_boost' THEN amount_fcfa ELSE 0 END), 0)::bigint AS boosts_fcfa,
           COALESCE(SUM(CASE WHEN entry_type = 'rfq_credit_purchase' THEN amount_fcfa ELSE 0 END), 0)::bigint AS rfq_credits_fcfa
         FROM wallet_ledger`
      ),
      pool.query(
        `SELECT COUNT(*)::int AS total_users,
                COUNT(*) FILTER (WHERE created_at >= CURRENT_TIMESTAMP - INTERVAL '7 days')::int AS new_users_week,
                COUNT(*) FILTER (WHERE COALESCE(last_active_at, created_at) < CURRENT_TIMESTAMP - INTERVAL '30 days')::int AS inactive_users_30d,
                COUNT(*) FILTER (WHERE COALESCE(is_active, TRUE) = FALSE)::int AS banned_users,
                COUNT(*) FILTER (WHERE role = 'wholesaler' AND is_verified = FALSE)::int AS pending_wholesalers,
                COUNT(*) FILTER (WHERE subscription_tier = 'pro' OR subscription_status = 'active')::int AS pro_users,
                COUNT(*) FILTER (WHERE role IN ('merchant','wholesaler') AND subscription_status = 'active' AND (subscription_expires_at IS NULL OR subscription_expires_at > CURRENT_TIMESTAMP))::int AS active_subscriptions,
                COUNT(*) FILTER (WHERE role IN ('merchant','wholesaler') AND subscription_status = 'trial' AND (subscription_expires_at IS NULL OR subscription_expires_at > CURRENT_TIMESTAMP))::int AS trial_subscriptions,
                COUNT(*) FILTER (WHERE role IN ('merchant','wholesaler') AND (subscription_status = 'expired' OR (subscription_expires_at IS NOT NULL AND subscription_expires_at <= CURRENT_TIMESTAMP)))::int AS expired_subscriptions
         FROM users`
      ),
      pool.query(
        `SELECT COUNT(*)::int AS total_orders,
                COALESCE(SUM(total_amount) FILTER (WHERE escrow_status IN ('held_in_escrow', 'shipped')), 0)::bigint AS escrow_held_fcfa
         FROM orders`
      ),
      pool.query(`SELECT COUNT(*)::int AS open_disputes FROM orders WHERE escrow_status = 'disputed'`),
      pool.query(
        `SELECT COUNT(*) FILTER (WHERE is_active = TRUE)::int AS active_products,
                COUNT(*) FILTER (WHERE stock_qty <= 0)::int AS out_of_stock_products,
                COUNT(*) FILTER (WHERE image_url IS NULL OR TRIM(image_url) = '')::int AS no_photo_products,
                COALESCE(SUM(views_count), 0)::bigint AS total_views,
                COALESCE(SUM(whatsapp_clicks), 0)::bigint AS total_whatsapp_clicks
         FROM products`
      ),
      pool.query(
        `SELECT COALESCE(SUM(
           CASE
             WHEN duration_days >= 365 THEN 12000
             WHEN duration_days >= 180 THEN 7500
             WHEN duration_days >= 90 THEN 4000
             ELSE 1500
           END
         ), 0)::bigint AS voucher_revenue_fcfa
         FROM activation_codes WHERE is_used = TRUE`
      ),
      pool.query(
        `SELECT id, full_name, phone, city, role, subscription_plan, subscription_status, subscription_expires_at
         FROM users
         WHERE role IN ('merchant', 'wholesaler')
           AND subscription_status IN ('active', 'trial')
           AND subscription_expires_at IS NOT NULL
           AND subscription_expires_at > CURRENT_TIMESTAMP
           AND subscription_expires_at <= CURRENT_TIMESTAMP + INTERVAL '7 days'
         ORDER BY subscription_expires_at ASC
         LIMIT 50`
      ),
      pool.query(`SELECT COUNT(*)::int AS total_reviews FROM vendor_reviews`),
      pool.query(
        `SELECT u.id AS seller_id,
                u.full_name AS seller_name,
                u.phone AS seller_phone,
                u.city AS city,
                COUNT(p.id)::int AS products_count,
                COALESCE(SUM(p.views_count), 0)::int AS total_views,
                COALESCE(SUM(p.whatsapp_clicks), 0)::int AS total_whatsapp_clicks
         FROM users u
         INNER JOIN products p ON p.seller_id = u.id
         GROUP BY u.id, u.full_name, u.phone, u.city
         ORDER BY COALESCE(SUM(p.views_count), 0) DESC, COUNT(p.id) DESC
         LIMIT 5`
      ),
      pool.query(
        `SELECT category,
                COUNT(*)::int AS products_count,
                COALESCE(SUM(views_count), 0)::int AS total_views,
                COALESCE(SUM(whatsapp_clicks), 0)::int AS total_whatsapp_clicks
         FROM products
         GROUP BY category
         ORDER BY COALESCE(SUM(whatsapp_clicks), 0) DESC, COALESCE(SUM(views_count), 0) DESC`
      ),
      pool.query(
        `SELECT COUNT(*)::int AS pending_subscription_requests,
                COALESCE(SUM(amount_fcfa) FILTER (WHERE status = 'approved'), 0)::bigint AS approved_requests_revenue_fcfa
         FROM subscription_requests`
      ),
    ]);

    const r = revenueRes.rows[0];
    const ledgerRevenue =
      Number(r.commissions_fcfa) +
      Number(r.subscriptions_fcfa) +
      Number(r.boosts_fcfa) +
      Number(r.rfq_credits_fcfa);
    const voucherRevenue = Number(voucherRevRes.rows[0]?.voucher_revenue_fcfa || 0);
    const approvedRequestsRev = Number(pendingSubReqRes.rows[0]?.approved_requests_revenue_fcfa || 0);
    const validatedPremiumRevenue = Math.max(Number(r.subscriptions_fcfa) + voucherRevenue, approvedRequestsRev + voucherRevenue);
    const activeSubs = Number(usersRes.rows[0].active_subscriptions || 0);
    const estimatedRevenue = Math.max(ledgerRevenue + voucherRevenue, activeSubs * 1500);
    const now = Date.now();
    const expiringSoonUsers = expiringRes.rows.map((u) => {
      const ms = new Date(String(u.subscription_expires_at)).getTime() - now;
      return {
        id: u.id,
        full_name: u.full_name,
        phone: u.phone,
        city: u.city,
        role: u.role,
        subscription_plan: u.subscription_plan || 'trial',
        subscription_status: u.subscription_status,
        subscription_expires_at: u.subscription_expires_at,
        days_remaining: Math.max(1, Math.ceil(ms / 86_400_000)),
      };
    });

    res.json({
      total_revenue_fcfa: ledgerRevenue,
      estimated_revenue_fcfa: estimatedRevenue,
      validated_premium_revenue_fcfa: validatedPremiumRevenue,
      commissions_fcfa: Number(r.commissions_fcfa),
      subscriptions_fcfa: Number(r.subscriptions_fcfa),
      boosts_fcfa: Number(r.boosts_fcfa),
      rfq_credits_fcfa: Number(r.rfq_credits_fcfa),
      total_users: usersRes.rows[0].total_users,
      new_users_week: Number(usersRes.rows[0].new_users_week || 0),
      inactive_users_30d: Number(usersRes.rows[0].inactive_users_30d || 0),
      banned_users: Number(usersRes.rows[0].banned_users || 0),
      pending_wholesalers: usersRes.rows[0].pending_wholesalers,
      pro_users: usersRes.rows[0].pro_users,
      active_subscriptions: activeSubs,
      trial_subscriptions: usersRes.rows[0].trial_subscriptions,
      expired_subscriptions: usersRes.rows[0].expired_subscriptions,
      active_products: Number(productsRes.rows[0].active_products || 0),
      out_of_stock_products: Number(productsRes.rows[0].out_of_stock_products || 0),
      no_photo_products: Number(productsRes.rows[0].no_photo_products || 0),
      total_views: Number(productsRes.rows[0].total_views || 0),
      total_whatsapp_clicks: Number(productsRes.rows[0].total_whatsapp_clicks || 0),
      total_orders: ordersRes.rows[0].total_orders,
      total_reviews: Number(reviewsCountRes.rows[0]?.total_reviews || 0),
      escrow_held_fcfa: Number(ordersRes.rows[0].escrow_held_fcfa),
      open_disputes: disputesRes.rows[0].open_disputes,
      pending_subscription_requests: Number(pendingSubReqRes.rows[0]?.pending_subscription_requests || 0),
      expiring_soon_users: expiringSoonUsers,
      top_sellers: topSellersRes.rows.map((s) => ({
        seller_id: s.seller_id,
        seller_name: s.seller_name,
        seller_phone: s.seller_phone,
        city: s.city,
        products_count: Number(s.products_count || 0),
        total_views: Number(s.total_views || 0),
        total_whatsapp_clicks: Number(s.total_whatsapp_clicks || 0),
      })),
      category_stats: categoryStatsRes.rows.map((c) => ({
        category: c.category,
        products_count: Number(c.products_count || 0),
        total_views: Number(c.total_views || 0),
        total_whatsapp_clicks: Number(c.total_whatsapp_clicks || 0),
      })),
    });
  } catch (err) {
    console.error('Admin stats error:', err);
    res.status(500).json({ error: 'Erreur calcul des statistiques.' });
  }
});

// Modération des avis clients
adminRouter.get('/reviews', async (_req: AuthRequest, res: Response) => {
  try {
    const result = await pool.query(
      `SELECT r.id, r.vendor_id, r.reviewer_id, r.reviewer_name, r.rating, r.comment, r.created_at,
              v.full_name AS vendor_name, v.phone AS vendor_phone
       FROM vendor_reviews r
       JOIN users v ON v.id = r.vendor_id
       ORDER BY r.updated_at DESC
       LIMIT 200`
    );
    res.json(result.rows);
  } catch (err) {
    console.error('Admin reviews list error:', err);
    res.status(500).json({ error: 'Erreur chargement des avis.' });
  }
});

adminRouter.delete('/reviews/:reviewId', async (req: AuthRequest, res: Response) => {
  try {
    const result = await pool.query(
      `DELETE FROM vendor_reviews WHERE id = $1 RETURNING id`,
      [req.params.reviewId]
    );
    if (result.rows.length === 0) {
      res.status(404).json({ error: 'Avis introuvable.' });
      return;
    }
    res.json({ message: 'Avis supprimé avec succès.' });
  } catch (err) {
    console.error('Admin delete review error:', err);
    res.status(500).json({ error: 'Erreur suppression de l’avis.' });
  }
});

// Gestion des annonces globales affichées sur l'accueil BABAKO
adminRouter.get('/announcements', async (_req: AuthRequest, res: Response) => {
  try {
    const result = await pool.query(
      `SELECT id, message, is_active, created_at
       FROM app_announcements
       ORDER BY created_at DESC
       LIMIT 20`
    );
    res.json(result.rows);
  } catch (err) {
    console.error('Admin announcements list error:', err);
    res.status(500).json({ error: 'Erreur chargement des annonces.' });
  }
});

adminRouter.post('/announcements', async (req: AuthRequest, res: Response) => {
  const message = String(req.body?.message || '').trim().slice(0, 300);
  if (message.length < 3) {
    res.status(400).json({ error: 'Saisissez un message d’annonce (au moins 3 caractères).' });
    return;
  }
  const client = await pool.connect();
  try {
    await client.query('BEGIN');
    await client.query(`UPDATE app_announcements SET is_active = FALSE WHERE is_active = TRUE`);
    const inserted = await client.query(
      `INSERT INTO app_announcements (message, is_active, created_by_user_id)
       VALUES ($1, TRUE, $2)
       RETURNING id, message, is_active, created_at`,
      [message, req.user?.isAdminTable ? null : req.user!.userId]
    );
    await client.query('COMMIT');
    res.status(201).json({
      message: 'Annonce globale publiée sur l’accueil de tous les utilisateurs !',
      announcement: inserted.rows[0],
    });
  } catch (err) {
    await client.query('ROLLBACK');
    console.error('Admin create announcement error:', err);
    res.status(500).json({ error: 'Erreur publication de l’annonce.' });
  } finally {
    client.release();
  }
});

adminRouter.delete('/announcements/:id', async (req: AuthRequest, res: Response) => {
  try {
    const result = await pool.query(
      `UPDATE app_announcements SET is_active = FALSE WHERE id = $1 RETURNING id`,
      [req.params.id]
    );
    if (result.rows.length === 0) {
      res.status(404).json({ error: 'Annonce introuvable.' });
      return;
    }
    res.json({ message: 'Annonce retirée de l’accueil.' });
  } catch (err) {
    console.error('Admin delete announcement error:', err);
    res.status(500).json({ error: 'Erreur retrait de l’annonce.' });
  }
});

// ====================================================================
// VALIDATION DES DEMANDES D'ABONNEMENT PREMIUM
// ====================================================================
const PLAN_DURATION_DAYS: Record<string, number> = {
  '1_month': 30,
  '3_months': 90,
  '6_months': 180,
  '1_year': 365,
};

adminRouter.get('/subscriptions/requests', async (_req: AuthRequest, res: Response) => {
  try {
    const result = await pool.query(
      `SELECT id, user_id, user_name, user_phone, plan_code, plan_name, amount_fcfa,
              payment_method, payment_reference, status, created_at, reviewed_at
       FROM subscription_requests
       ORDER BY CASE WHEN status = 'pending' THEN 0 ELSE 1 END, created_at DESC
       LIMIT 200`
    );
    const pendingCount = result.rows.filter((r) => r.status === 'pending').length;
    res.json({
      pending_count: pendingCount,
      requests: result.rows,
    });
  } catch (err) {
    console.error('GET /api/admin/subscriptions/requests error:', err);
    res.status(500).json({ error: 'Erreur chargement des demandes d’abonnement.' });
  }
});

adminRouter.put('/subscriptions/requests/:id/approve', async (req: AuthRequest, res: Response) => {
  const requestId = String(req.params.id || '').trim();
  if (!requestId) {
    res.status(400).json({ error: 'Identifiant de demande manquant.' });
    return;
  }

  const client = await pool.connect();
  try {
    await client.query('BEGIN');
    const reqRes = await client.query(
      `SELECT * FROM subscription_requests WHERE id = $1 FOR UPDATE`,
      [requestId]
    );
    if (reqRes.rows.length === 0) {
      await client.query('ROLLBACK');
      res.status(404).json({ error: 'Demande d’abonnement introuvable.' });
      return;
    }

    const subReq = reqRes.rows[0];
    if (subReq.status !== 'pending') {
      await client.query('ROLLBACK');
      res.status(409).json({ error: 'Cette demande a déjà été traitée.' });
      return;
    }

    const durationDays = PLAN_DURATION_DAYS[String(subReq.plan_code)] || 30;
    const planLabel = String(subReq.plan_name || '1 Mois').slice(0, 40);

    const updatedReq = await client.query(
      `UPDATE subscription_requests
       SET status = 'approved', reviewed_at = CURRENT_TIMESTAMP
       WHERE id = $1
       RETURNING id, user_id, user_name, user_phone, plan_code, plan_name, amount_fcfa, payment_method, payment_reference, status, created_at, reviewed_at`,
      [requestId]
    );

    const updatedUser = await client.query(
      `UPDATE users
       SET is_premium = TRUE,
           is_verified = TRUE,
           subscription_tier = 'pro',
           subscription_status = 'active',
           subscription_plan = $2,
           subscription_expires_at = GREATEST(COALESCE(premium_until, subscription_expires_at, CURRENT_TIMESTAMP), CURRENT_TIMESTAMP) + ($3::int || ' days')::INTERVAL,
           premium_until = GREATEST(COALESCE(premium_until, subscription_expires_at, CURRENT_TIMESTAMP), CURRENT_TIMESTAMP) + ($3::int || ' days')::INTERVAL,
           updated_at = CURRENT_TIMESTAMP
       WHERE id = $1
       RETURNING subscription_expires_at, premium_until`,
      [subReq.user_id, planLabel, durationDays]
    );

    await client.query(
      `INSERT INTO wallet_ledger (user_id, entry_type, direction, amount_fcfa, note)
       VALUES ($1, 'subscription_pro', 'credit', $2, $3)`,
      [
        subReq.user_id,
        Number(subReq.amount_fcfa || 0),
        `Abonnement Premium ${planLabel} validé (${subReq.payment_method}${subReq.payment_reference ? ` · ${subReq.payment_reference}` : ''})`,
      ]
    );

    await client.query('COMMIT');
    await logAdminAction(
      'subscription_approved',
      'subscription_request',
      requestId,
      `Premium ${planLabel} validé pour ${subReq.user_name} (${subReq.user_phone}) · ${subReq.amount_fcfa} FCFA via ${subReq.payment_method}`
    );
    res.json({
      message: `Abonnement ${planLabel} validé et activé (+${durationDays} j) !`,
      request: updatedReq.rows[0],
      expires_at: updatedUser.rows[0]?.subscription_expires_at || null,
      premium_until: updatedUser.rows[0]?.premium_until || null,
    });
  } catch (err) {
    await client.query('ROLLBACK');
    console.error('PUT /api/admin/subscriptions/requests/:id/approve error:', err);
    res.status(500).json({ error: 'Erreur lors de l’activation de l’abonnement.' });
  } finally {
    client.release();
  }
});

adminRouter.put('/subscriptions/requests/:id/reject', async (req: AuthRequest, res: Response) => {
  const requestId = String(req.params.id || '').trim();
  if (!requestId) {
    res.status(400).json({ error: 'Identifiant de demande manquant.' });
    return;
  }
  try {
    const result = await pool.query(
      `UPDATE subscription_requests
       SET status = 'rejected', reviewed_at = CURRENT_TIMESTAMP
       WHERE id = $1 AND status = 'pending'
       RETURNING id, user_id, user_name, user_phone, plan_code, plan_name, amount_fcfa, payment_method, payment_reference, status, created_at, reviewed_at`,
      [requestId]
    );
    if (result.rows.length === 0) {
      res.status(404).json({ error: 'Demande introuvable ou déjà traitée.' });
      return;
    }
    const r = result.rows[0];
    await logAdminAction(
      'subscription_rejected',
      'subscription_request',
      requestId,
      `Demande refusée : ${r.user_name} (${r.user_phone}) · ${r.plan_name}`
    );
    res.json({
      message: 'Demande d’abonnement refusée.',
      request: r,
    });
  } catch (err) {
    console.error('PUT /api/admin/subscriptions/requests/:id/reject error:', err);
    res.status(500).json({ error: 'Erreur lors du refus de la demande.' });
  }
});

// ====================================================================
// JOURNAL D'AUDIT SUPER-ADMIN (admin_logs)
// ====================================================================
adminRouter.get('/logs', async (_req: AuthRequest, res: Response) => {
  try {
    const result = await pool.query(
      `SELECT id, action, target_type, target_id, details, created_at
       FROM admin_logs
       ORDER BY created_at DESC
       LIMIT 150`
    );
    res.json(result.rows);
  } catch (err) {
    console.error('GET /api/admin/logs error:', err);
    res.status(500).json({ error: 'Erreur chargement du journal d’audit.' });
  }
});

// ====================================================================
// PAIEMENTS SASPAY (lecture seule)
// ====================================================================
adminRouter.get('/transactions/saspay', async (_req: AuthRequest, res: Response) => {
  try {
    const result = await pool.query(
      `SELECT p.reference, p.plan_code, p.amount_fcfa, p.status, p.created_at, p.paid_at,
              u.full_name AS user_name, u.phone AS user_phone
       FROM payment_intents p
       LEFT JOIN users u ON u.id = p.user_id
       WHERE p.provider = 'saspay'
       ORDER BY p.created_at DESC
       LIMIT 500`
    );
    res.json({
      transactions: result.rows.map((row) => ({
        ...row,
        plan_name: OFFICIAL_PREMIUM_PLANS[row.plan_code]?.name || row.plan_code || '',
      })),
    });
  } catch (err) {
    console.error('GET /api/admin/transactions/saspay error:', err);
    res.status(500).json({ error: 'Erreur chargement des paiements SasPay.' });
  }
});
