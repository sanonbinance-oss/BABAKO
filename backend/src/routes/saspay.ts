import { Router, Request, Response } from 'express';
import crypto from 'crypto';
import { pool } from '../db';
import { AuthRequest, requireAuth, normalizePhone } from '../middleware';
import { OFFICIAL_PREMIUM_PLANS } from '../plans';

export const saspayRouter = Router();

const SANDBOX_URL = 'https://sandbox-api.saspay.me/api/v1';
const SIGNATURE_TOLERANCE_SECONDS = 300;

function config() {
  const apiKey = (process.env.SASPAY_API_KEY || '').trim();
  const baseUrl = (process.env.SASPAY_BASE_URL || SANDBOX_URL).trim().replace(/\/$/, '');
  return {
    apiKey,
    baseUrl,
    webhookSecret: (process.env.SASPAY_WEBHOOK_SECRET || '').trim(),
    fallbackEmail: (process.env.SASPAY_CUSTOMER_EMAIL || '').trim(),
    publicUrl: (process.env.PUBLIC_BASE_URL || 'https://babako.onrender.com').replace(/\/$/, ''),
    // Une clé réelle ne doit jamais partir vers la sandbox, et inversement
    mismatch: apiKey.startsWith('sk_live_') && baseUrl === SANDBOX_URL,
  };
}

// eslint-disable-next-line @typescript-eslint/no-explicit-any
async function saspay(path: string, method: 'GET' | 'POST' = 'GET', body?: unknown): Promise<any> {
  const { apiKey, baseUrl } = config();
  const response = await fetch(`${baseUrl}${path}`, {
    method,
    headers: {
      Authorization: `Bearer ${apiKey}`,
      ...(body ? { 'Content-Type': 'application/json' } : {}),
    },
    body: body ? JSON.stringify(body) : undefined,
    signal: AbortSignal.timeout(12_000),
  });
  const text = await response.text();
  if (!response.ok) {
    throw new Error(`SasPay ${method} ${path} -> ${response.status} ${text.slice(0, 300)}`);
  }
  const json = text ? JSON.parse(text) : {};
  return json.data ?? json; // enveloppe { success, data, code }
}

type Intent = {
  reference: string;
  user_id: string;
  plan_code: string;
  amount_fcfa: number;
  status: 'pending' | 'paid' | 'failed';
  provider_tx_id: string | null;
  provider_session_id: string | null;
};

/** Active le Premium une seule fois (webhook et application peuvent arriver en même temps). */
async function activatePremium(reference: string, transactionId: string): Promise<void> {
  const client = await pool.connect();
  try {
    await client.query('BEGIN');
    const found = await client.query(`SELECT * FROM payment_intents WHERE reference = $1 FOR UPDATE`, [reference]);
    const intent = found.rows[0] as Intent | undefined;
    if (!intent || intent.status === 'paid') {
      await client.query('COMMIT');
      return;
    }
    const plan = OFFICIAL_PREMIUM_PLANS[intent.plan_code];
    if (!plan) throw new Error(`Forfait inconnu : ${intent.plan_code}`);

    await client.query(
      `UPDATE payment_intents SET status = 'paid', provider_tx_id = $2, paid_at = CURRENT_TIMESTAMP WHERE reference = $1`,
      [reference, transactionId]
    );
    await client.query(
      `UPDATE users
       SET is_premium = TRUE,
           is_verified = TRUE,
           subscription_tier = 'pro',
           subscription_status = 'active',
           subscription_plan = $2,
           subscription_expires_at = GREATEST(COALESCE(premium_until, subscription_expires_at, CURRENT_TIMESTAMP), CURRENT_TIMESTAMP) + ($3::int || ' days')::INTERVAL,
           premium_until = GREATEST(COALESCE(premium_until, subscription_expires_at, CURRENT_TIMESTAMP), CURRENT_TIMESTAMP) + ($3::int || ' days')::INTERVAL,
           updated_at = CURRENT_TIMESTAMP
       WHERE id = $1`,
      [intent.user_id, plan.name.slice(0, 40), plan.duration_days]
    );
    await client.query(
      `INSERT INTO wallet_ledger (user_id, payment_reference, entry_type, direction, amount_fcfa, note)
       VALUES ($1, $2, 'subscription_pro', 'credit', $3, $4)`,
      [intent.user_id, reference, intent.amount_fcfa, `Abonnement Premium ${plan.name} payé via SasPay`]
    );
    await client.query('COMMIT');
  } catch (err) {
    await client.query('ROLLBACK');
    throw err;
  } finally {
    client.release();
  }
}

/** Interroge SasPay (seule source de vérité) et met la base à jour. */
async function reconcile(intent: Intent, expectedTransactionId?: string): Promise<'paid' | 'failed' | 'pending'> {
  if (intent.status === 'paid') return 'paid';
  if (!intent.provider_session_id) return intent.status;

  const session = await saspay(`/checkout-sessions/${encodeURIComponent(intent.provider_session_id)}/status/`);
  const transactionId: string | undefined = session.transaction_id || undefined;
  if (expectedTransactionId && transactionId !== expectedTransactionId) return intent.status;
  if (!transactionId) return intent.status;

  const payment = await saspay(`/payments/${encodeURIComponent(transactionId)}/verify/`);
  if (payment.status === 'SUCCESS') {
    if (payment.currency !== 'XOF' || Number(payment.requested_amount) !== Number(intent.amount_fcfa)) {
      console.error(`SasPay : montant inattendu pour ${intent.reference}`);
      return intent.status;
    }
    await activatePremium(intent.reference, transactionId);
    return 'paid';
  }
  if (payment.status === 'FAILED' || payment.status === 'CANCELLED') {
    await pool.query(
      `UPDATE payment_intents SET status = 'failed', provider_tx_id = $2 WHERE reference = $1 AND status = 'pending'`,
      [intent.reference, transactionId]
    );
    return 'failed';
  }
  return 'pending';
}

async function findOwnIntent(req: AuthRequest): Promise<Intent | undefined> {
  const result = await pool.query(
    `SELECT * FROM payment_intents WHERE reference = $1 AND user_id = $2 AND provider = 'saspay'`,
    [req.params.reference, req.user!.userId]
  );
  return result.rows[0];
}

saspayRouter.post('/checkout', requireAuth, async (req: AuthRequest, res: Response) => {
  const cfg = config();
  if (!cfg.apiKey || !cfg.fallbackEmail || cfg.mismatch) {
    res.status(503).json({ error: 'Le paiement en ligne n’est pas encore configuré.' });
    return;
  }
  const plan = OFFICIAL_PREMIUM_PLANS[String(req.body?.plan_code || '')];
  if (!plan) {
    res.status(400).json({ error: 'Forfait invalide.' });
    return;
  }

  try {
    const userRes = await pool.query(`SELECT full_name, phone FROM users WHERE id = $1`, [req.user!.userId]);
    const user = userRes.rows[0];
    if (!user) {
      res.status(404).json({ error: 'Compte introuvable.' });
      return;
    }
    const digits = normalizePhone(user.phone).replace(/\D/g, '');
    const phone = digits.length === 8 ? `+226${digits}` : `+${digits}`;
    const reference = `BBK-SAS-${crypto.randomUUID().replace(/-/g, '').slice(0, 16).toUpperCase()}`;

    await pool.query(
      `INSERT INTO payment_intents (reference, user_id, purpose, amount_fcfa, status, provider, plan_code)
       VALUES ($1, $2, 'subscription_pro', $3, 'pending', 'saspay', $4)`,
      [reference, req.user!.userId, plan.amount_fcfa, plan.code]
    );

    const session = await saspay('/checkout-sessions/', 'POST', {
      amount: plan.amount_fcfa.toFixed(2),
      currency: 'XOF',
      country: 'BF',
      customer_name: user.full_name,
      customer_email: cfg.fallbackEmail, // les comptes BABAKO n'ont pas d'e-mail
      customer_phone: phone,
      description: `BABAKO Premium ${plan.name}`,
      return_url: `${cfg.publicUrl}/api/payments/saspay/return`,
      metadata: { reference },
    });

    await pool.query(`UPDATE payment_intents SET provider_session_id = $2 WHERE reference = $1`, [reference, session.id]);
    res.status(201).json({ reference, checkout_url: session.checkout_url, amount_fcfa: plan.amount_fcfa });
  } catch (err) {
    console.error('SasPay checkout error:', err);
    res.status(502).json({ error: 'Impossible d’ouvrir le paiement pour le moment. Réessayez.' });
  }
});

saspayRouter.get('/status/:reference', requireAuth, async (req: AuthRequest, res: Response) => {
  try {
    const intent = await findOwnIntent(req);
    if (!intent) {
      res.status(404).json({ error: 'Paiement introuvable.' });
      return;
    }
    res.json({ reference: intent.reference, status: await reconcile(intent) });
  } catch (err) {
    console.error('SasPay status error:', err);
    res.status(502).json({ error: 'Vérification indisponible. Réessayez dans un instant.' });
  }
});

saspayRouter.post('/cancel/:reference', requireAuth, async (req: AuthRequest, res: Response) => {
  try {
    const intent = await findOwnIntent(req);
    if (!intent) {
      res.status(404).json({ error: 'Paiement introuvable.' });
      return;
    }
    // Le client a peut-être déjà payé : on vérifie avant d'annuler
    const current = await reconcile(intent);
    if (current !== 'pending' || !intent.provider_session_id) {
      res.json({ reference: intent.reference, status: current === 'pending' ? 'cancelled' : current });
      return;
    }
    await saspay(`/checkout-sessions/${encodeURIComponent(intent.provider_session_id)}/cancel/`, 'POST');
    await pool.query(`UPDATE payment_intents SET status = 'failed' WHERE reference = $1 AND status = 'pending'`, [
      intent.reference,
    ]);
    res.json({ reference: intent.reference, status: 'cancelled' });
  } catch (err) {
    console.error('SasPay cancel error:', err);
    res.status(502).json({ error: 'Annulation impossible pour le moment. Vérifiez le statut du paiement.' });
  }
});

saspayRouter.get('/return', (_req: Request, res: Response) => {
  res
    .type('html')
    .send(
      '<!doctype html><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">' +
        '<title>BABAKO</title><p style="font:18px sans-serif;padding:24px">Retournez dans l’application BABAKO pour voir le résultat de votre paiement.</p>'
    );
});

export function isValidSignature(rawBody: string, signature: string, timestamp: string, secret: string): boolean {
  const age = Math.abs(Math.floor(Date.now() / 1000) - Number(timestamp));
  if (!secret || !signature || !timestamp || !Number.isFinite(age) || age > SIGNATURE_TOLERANCE_SECONDS) return false;
  const expected = Buffer.from(crypto.createHmac('sha256', secret).update(`${timestamp}.${rawBody}`).digest('hex'));
  const provided = Buffer.from(signature);
  return provided.length === expected.length && crypto.timingSafeEqual(provided, expected);
}

saspayRouter.post('/webhook', async (req: Request, res: Response) => {
  const rawBody = (req as unknown as { rawBody?: string }).rawBody || '';
  if (
    !isValidSignature(
      rawBody,
      String(req.headers['x-webhook-signature'] || ''),
      String(req.headers['x-webhook-timestamp'] || ''),
      config().webhookSecret
    )
  ) {
    res.status(401).json({ error: 'Signature invalide.' });
    return;
  }

  const event = String(req.body?.event || '');
  const transactionId = String(req.body?.data?.id || '');
  if (!event.startsWith('transaction.') || !transactionId) {
    res.json({ received: true });
    return;
  }

  try {
    // La charge utile ne désigne pas la session de checkout : on la retrouve via son statut
    const candidates = await pool.query(
      `SELECT * FROM payment_intents
       WHERE provider = 'saspay' AND status <> 'paid' AND provider_session_id IS NOT NULL
         AND created_at > CURRENT_TIMESTAMP - INTERVAL '48 hours'
         AND (provider_tx_id = $1 OR provider_tx_id IS NULL OR status = 'pending')
       ORDER BY (provider_tx_id = $1) DESC NULLS LAST, created_at DESC
       LIMIT 20`,
      [transactionId]
    );
    const results = await Promise.allSettled(
      (candidates.rows as Intent[]).map((intent) => reconcile(intent, transactionId))
    );
    const failed = results.some((r) => r.status === 'rejected');
    // 503 : SasPay retentera la livraison plus tard
    res.status(failed ? 503 : 200).json({ received: !failed });
  } catch (err) {
    console.error('SasPay webhook error:', err);
    res.status(500).json({ error: 'Erreur de traitement.' });
  }
});
