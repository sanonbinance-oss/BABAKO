import { Router, Request, Response } from 'express';
import crypto from 'crypto';
import { pool } from '../db';
import { AuthRequest, requireAuth } from '../middleware';

export const paymentsRouter = Router();

const PRO_PRICE_FCFA = 10000;
const BOOST_PRICE_FCFA = 1500;
const RFQ_PACK_PRICE_FCFA = 2500;
const RFQ_PACK_CREDITS = 5;

function getCinetPayConfig() {
  const apiKey = (process.env.CINETPAY_API_KEY || '').trim();
  const siteId = (process.env.CINETPAY_SITE_ID || '').trim();
  const secretKey = (process.env.CINETPAY_SECRET_KEY || '').trim();
  return {
    apiKey,
    siteId,
    secretKey,
    isConfigured: Boolean(apiKey && siteId && secretKey),
  };
}

function verifyCinetPayToken(req: Request, rawPayload: string): boolean {
  const { secretKey } = getCinetPayConfig();
  if (!secretKey) return false;

  const provided = String(
    req.headers['x-token'] || req.headers['x-cinetpay-signature'] || ''
  ).trim();
  if (!provided) return false;

  // Vérification HMAC-SHA256 standard CinetPay (x-token) ou secret direct timing-safe
  const computedHmac = crypto
    .createHmac('sha256', secretKey)
    .update(rawPayload)
    .digest('hex');

  if (provided.length === computedHmac.length) {
    if (crypto.timingSafeEqual(Buffer.from(provided), Buffer.from(computedHmac))) {
      return true;
    }
  }
  if (provided.length === secretKey.length) {
    return crypto.timingSafeEqual(Buffer.from(provided), Buffer.from(secretKey));
  }
  return false;
}

async function resolveIntentAmountAndTarget(
  userId: string,
  purpose: string,
  targetId?: string
): Promise<
  | { amount: number; target: string | null; existingReference?: string }
  | { error: string; status: number }
> {
  if (purpose === 'subscription_pro') {
    return { amount: PRO_PRICE_FCFA, target: null };
  }
  if (purpose === 'product_boost') {
    if (!targetId) return { error: 'Identifiant produit requis pour un boost.', status: 400 };
    try {
      const prodRes = await pool.query(
        `SELECT id FROM products WHERE id = $1 AND seller_id = $2`,
        [targetId, userId]
      );
      if (prodRes.rows.length === 0) {
        return { error: 'Produit introuvable ou non autorisé pour le boost.', status: 404 };
      }
      return { amount: BOOST_PRICE_FCFA, target: targetId };
    } catch {
      return { error: 'Identifiant produit invalide.', status: 400 };
    }
  }
  if (purpose === 'rfq_credits') {
    return { amount: RFQ_PACK_PRICE_FCFA, target: null };
  }
  if (purpose === 'order') {
    if (!targetId) return { error: 'Identifiant commande requis.', status: 400 };
    try {
      const orderRes = await pool.query(
        `SELECT id, total_amount, payment_reference, escrow_status
         FROM orders
         WHERE id = $1 AND buyer_id = $2`,
        [targetId, userId]
      );
      if (orderRes.rows.length === 0) {
        return { error: 'Commande introuvable.', status: 404 };
      }
      const order = orderRes.rows[0];
      if (order.escrow_status !== 'pending_payment') {
        return { error: 'Cette commande n’est plus en attente de paiement.', status: 409 };
      }
      return {
        amount: Number(order.total_amount),
        target: targetId,
        existingReference: String(order.payment_reference),
      };
    } catch {
      return { error: 'Identifiant commande invalide.', status: 400 };
    }
  }
  return { error: 'Motif de paiement invalide.', status: 400 };
}

// Endpoint unifié d'initialisation CinetPay (Orange Money & Moov Money Burkina Faso)
async function handleCinetPayInit(req: AuthRequest, res: Response): Promise<void> {
  const { purpose, target_id } = req.body;
  const resolved = await resolveIntentAmountAndTarget(req.user!.userId, String(purpose || ''), target_id);
  if ('error' in resolved) {
    res.status(resolved.status).json({ error: resolved.error });
    return;
  }

  const reference =
    resolved.existingReference ||
    `BBK-${String(purpose).slice(0, 3).toUpperCase()}-${crypto.randomUUID().slice(0, 12).toUpperCase()}`;
  const cfg = getCinetPayConfig();

  try {
    await pool.query(
      `INSERT INTO payment_intents (reference, user_id, purpose, target_id, amount_fcfa, status)
       VALUES ($1, $2, $3, $4, $5, 'pending')
       ON CONFLICT (reference) DO NOTHING`,
      [reference, req.user!.userId, purpose, resolved.target, resolved.amount]
    );

    // Mode dégradé propre si les clés CinetPay ne sont pas encore configurées sur Render
    if (!cfg.isConfigured) {
      res.status(201).json({
        provider: 'cinetpay',
        configured: false,
        payment_reference: reference,
        amount_fcfa: resolved.amount,
        purpose,
        message: 'Intention enregistrée. Renseignez CINETPAY_API_KEY, CINETPAY_SITE_ID et CINETPAY_SECRET_KEY pour activer le lien de paiement Mobile Money.',
      });
      return;
    }

    const baseUrl = (process.env.PUBLIC_BASE_URL || 'https://babako.onrender.com').replace(/\/$/, '');
    const cinetPayResponse = await fetch('https://api-checkout.cinetpay.com/v2/payment', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        apikey: cfg.apiKey,
        site_id: cfg.siteId,
        transaction_id: reference,
        amount: resolved.amount,
        currency: 'XOF',
        description: `BABAKO - ${purpose}`,
        channels: 'MOBILE_MONEY',
        notify_url: `${baseUrl}/api/payments/cinetpay/webhook`,
        return_url: `${baseUrl}/api/health`,
        lang: 'FR',
        metadata: JSON.stringify({ purpose, user_id: req.user!.userId, target_id: resolved.target }),
      }),
    });

    const data = (await cinetPayResponse.json()) as {
      code?: string;
      message?: string;
      data?: { payment_url?: string; payment_token?: string };
    };

    if (!cinetPayResponse.ok || data.code !== '201' || !data.data?.payment_url) {
      res.status(502).json({
        error: data.message || 'Impossible de créer le lien de paiement CinetPay.',
        payment_reference: reference,
      });
      return;
    }

    res.status(201).json({
      provider: 'cinetpay',
      configured: true,
      payment_reference: reference,
      amount_fcfa: resolved.amount,
      payment_url: data.data.payment_url,
      purpose,
    });
  } catch (err) {
    console.error('CinetPay init error:', err);
    res.status(500).json({ error: 'Erreur lors de l’initialisation du paiement CinetPay.' });
  }
}

paymentsRouter.post('/cinetpay/init', requireAuth, handleCinetPayInit);
paymentsRouter.post('/initiate', requireAuth, handleCinetPayInit);

// Traitement idempotent et transactionnel (ACID) du webhook CinetPay
async function finalizePayment(
  paymentReference: string,
  providerTxId: string,
  succeeded: boolean,
  verifiedAmount: number | null,
  res: Response
): Promise<void> {
  if (!succeeded) {
    await pool.query(
      `UPDATE payment_intents SET status = 'failed', provider_tx_id = $2 WHERE reference = $1 AND status = 'pending'`,
      [paymentReference, providerTxId]
    );
    res.json({ received: true, updated: 'failed' });
    return;
  }

  const client = await pool.connect();
  try {
    await client.query('BEGIN');
    const intentRes = await client.query(
      `SELECT * FROM payment_intents WHERE reference = $1 FOR UPDATE`,
      [paymentReference]
    );
    if (intentRes.rows.length === 0) {
      await client.query('ROLLBACK');
      res.status(404).json({ error: 'Intention de paiement introuvable.' });
      return;
    }
    const intent = intentRes.rows[0];
    if (intent.status === 'paid') {
      await client.query('COMMIT');
      res.json({ received: true, idempotent: true });
      return;
    }
    if (verifiedAmount !== null && Math.round(verifiedAmount) !== Number(intent.amount_fcfa)) {
      await client.query('ROLLBACK');
      res.status(409).json({ error: 'Montant CinetPay différent du montant attendu.' });
      return;
    }

    await client.query(
      `UPDATE payment_intents SET status = 'paid', provider_tx_id = $2, paid_at = CURRENT_TIMESTAMP WHERE reference = $1`,
      [paymentReference, providerTxId]
    );

    if (intent.purpose === 'order') {
      await client.query(
        `UPDATE orders SET escrow_status = 'held_in_escrow' WHERE payment_reference = $1 AND escrow_status = 'pending_payment'`,
        [paymentReference]
      );
      await client.query(
        `INSERT INTO wallet_ledger (user_id, order_id, payment_reference, entry_type, direction, amount_fcfa, note)
         VALUES ($1, $2, $3, 'escrow_deposit', 'credit', $4, 'Dépôt Escrow confirmé par CinetPay')`,
        [intent.user_id, intent.target_id, paymentReference, intent.amount_fcfa]
      );
    } else if (intent.purpose === 'subscription_pro') {
      await client.query(
        `UPDATE users
         SET subscription_tier = 'pro',
             subscription_expires_at = GREATEST(COALESCE(subscription_expires_at, CURRENT_TIMESTAMP), CURRENT_TIMESTAMP) + INTERVAL '30 days',
             rfq_credits = rfq_credits + 10
         WHERE id = $1`,
        [intent.user_id]
      );
      await client.query(
        `INSERT INTO wallet_ledger (user_id, payment_reference, entry_type, direction, amount_fcfa, note)
         VALUES ($1, $2, 'subscription_pro', 'credit', $3, 'Abonnement Pro 30 jours activé via CinetPay')`,
        [intent.user_id, paymentReference, intent.amount_fcfa]
      );
    } else if (intent.purpose === 'product_boost') {
      await client.query(
        `UPDATE products
         SET is_boosted = TRUE,
             boost_expires_at = CURRENT_TIMESTAMP + INTERVAL '48 hours'
         WHERE id = $1 AND seller_id = $2`,
        [intent.target_id, intent.user_id]
      );
      await client.query(
        `INSERT INTO wallet_ledger (user_id, payment_reference, entry_type, direction, amount_fcfa, note)
         VALUES ($1, $2, 'product_boost', 'credit', $3, 'Boost arrivage 48h activé via CinetPay')`,
        [intent.user_id, paymentReference, intent.amount_fcfa]
      );
    } else if (intent.purpose === 'rfq_credits') {
      await client.query(
        `UPDATE users SET rfq_credits = rfq_credits + $1 WHERE id = $2`,
        [RFQ_PACK_CREDITS, intent.user_id]
      );
      await client.query(
        `INSERT INTO wallet_ledger (user_id, payment_reference, entry_type, direction, amount_fcfa, note)
         VALUES ($1, $2, 'rfq_credit_purchase', 'credit', $3, 'Pack de 5 crédits RFQ via CinetPay')`,
        [intent.user_id, paymentReference, intent.amount_fcfa]
      );
    }

    await client.query('COMMIT');
    res.json({ received: true, status: 'paid', purpose: intent.purpose });
  } catch (err) {
    await client.query('ROLLBACK');
    console.error('CinetPay webhook error:', err);
    res.status(500).json({ error: 'Erreur transactionnelle webhook CinetPay.' });
  } finally {
    client.release();
  }
}

paymentsRouter.post('/cinetpay/webhook', async (req: Request, res: Response) => {
  const cfg = getCinetPayConfig();
  if (!cfg.isConfigured) {
    res.status(503).json({ error: 'CinetPay non configuré (variables CINETPAY_* manquantes).' });
    return;
  }

  const rawBody =
    (req as unknown as { rawBody?: string }).rawBody ?? JSON.stringify(req.body || {});
  if (!verifyCinetPayToken(req, rawBody)) {
    res.status(401).json({ error: 'Signature webhook CinetPay invalide.' });
    return;
  }

  const txId = String(req.body?.cpm_trans_id || req.body?.payment_reference || '').trim();
  if (!txId) {
    res.status(400).json({ error: 'cpm_trans_id requis.' });
    return;
  }

  // Vérification serveur-à-serveur auprès de CinetPay check API
  try {
    const checkRes = await fetch('https://api-checkout.cinetpay.com/v2/payment/check', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        apikey: cfg.apiKey,
        site_id: cfg.siteId,
        transaction_id: txId,
      }),
    });
    const checkJson = (await checkRes.json()) as {
      code?: string;
      data?: { status?: string; operator_id?: string; amount?: string | number };
    };
    const isAccepted = checkJson.code === '00' && checkJson.data?.status === 'ACCEPTED';
    const parsedAmount =
      checkJson.data?.amount !== undefined && checkJson.data?.amount !== null
        ? Number(checkJson.data.amount)
        : null;
    const verifiedAmount =
      parsedAmount !== null && Number.isFinite(parsedAmount) ? parsedAmount : null;
    await finalizePayment(
      txId,
      String(checkJson.data?.operator_id || txId),
      isAccepted,
      verifiedAmount,
      res
    );
  } catch (err) {
    console.error('CinetPay check error:', err);
    res.status(502).json({ error: 'Impossible de vérifier la transaction auprès de CinetPay.' });
  }
});
