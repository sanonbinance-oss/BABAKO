import { Router, Request, Response } from 'express';
import crypto from 'crypto';
import { pool } from '../db';
import { AuthRequest, requireAuth } from '../middleware';

export const paymentsRouter = Router();

const PRO_PRICE_FCFA = 10000;
const BOOST_PRICE_FCFA = 1500;
const RFQ_PACK_PRICE_FCFA = 2500;
const RFQ_PACK_CREDITS = 5;

function verifyWebhookSecret(req: Request): boolean {
  const configured = process.env.KKIAPAY_SECRET || '';
  if (!configured) {
    return false;
  }
  const provided = String(
    req.headers['x-kkiapay-secret'] || req.headers['x-webhook-secret'] || ''
  );
  if (!provided || provided.length !== configured.length) {
    return false;
  }
  return crypto.timingSafeEqual(Buffer.from(provided), Buffer.from(configured));
}

// Initier une intention de paiement réelle (Pro / Boost / Crédits RFQ)
paymentsRouter.post('/initiate', requireAuth, async (req: AuthRequest, res: Response) => {
  const { purpose, target_id } = req.body;
  let amount = 0;

  if (purpose === 'subscription_pro') {
    amount = PRO_PRICE_FCFA;
  } else if (purpose === 'product_boost') {
    if (!target_id) {
      res.status(400).json({ error: 'Identifiant produit requis pour un boost.' });
      return;
    }
    amount = BOOST_PRICE_FCFA;
  } else if (purpose === 'rfq_credits') {
    amount = RFQ_PACK_PRICE_FCFA;
  } else {
    res.status(400).json({ error: 'Motif de paiement invalide.' });
    return;
  }

  const reference = `FG-${purpose.slice(0, 3).toUpperCase()}-${crypto.randomUUID().slice(0, 12).toUpperCase()}`;
  try {
    await pool.query(
      `INSERT INTO payment_intents (reference, user_id, purpose, target_id, amount_fcfa, status)
       VALUES ($1, $2, $3, $4, $5, 'pending')`,
      [reference, req.user!.userId, purpose, target_id || null, amount]
    );
    res.status(201).json({
      payment_reference: reference,
      amount_fcfa: amount,
      public_key: process.env.KKIAPAY_PUBLIC_KEY || '',
      purpose,
    });
  } catch (err) {
    console.error('Payment initiate error:', err);
    res.status(500).json({ error: 'Impossible d’initier le paiement.' });
  }
});

// Webhook sécurisé Kkiapay / Ligdicash (idempotent + ACID)
paymentsRouter.post('/webhook', async (req: Request, res: Response) => {
  if (!verifyWebhookSecret(req)) {
    res.status(401).json({ error: 'Signature webhook invalide ou KKIAPAY_SECRET non configuré.' });
    return;
  }

  const { payment_reference, transaction_id, status } = req.body;
  if (!payment_reference || typeof payment_reference !== 'string') {
    res.status(400).json({ error: 'payment_reference requis.' });
    return;
  }

  if (status !== 'SUCCESS' && status !== 'paid' && status !== 'completed') {
    await pool.query(
      `UPDATE payment_intents SET status = 'failed', provider_tx_id = $2 WHERE reference = $1 AND status = 'pending'`,
      [payment_reference, String(transaction_id || '')]
    );
    res.json({ received: true, updated: 'failed' });
    return;
  }

  const client = await pool.connect();
  try {
    await client.query('BEGIN');
    const intentRes = await client.query(
      `SELECT * FROM payment_intents WHERE reference = $1 FOR UPDATE`,
      [payment_reference]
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

    await client.query(
      `UPDATE payment_intents SET status = 'paid', provider_tx_id = $2, paid_at = CURRENT_TIMESTAMP WHERE reference = $1`,
      [payment_reference, String(transaction_id || '')]
    );

    if (intent.purpose === 'order') {
      await client.query(
        `UPDATE orders SET escrow_status = 'held_in_escrow' WHERE payment_reference = $1 AND escrow_status = 'pending_payment'`,
        [payment_reference]
      );
      await client.query(
        `INSERT INTO wallet_ledger (user_id, order_id, payment_reference, entry_type, direction, amount_fcfa, note)
         VALUES ($1, $2, $3, 'escrow_deposit', 'credit', $4, 'Dépôt Escrow confirmé par webhook Mobile Money')`,
        [intent.user_id, intent.target_id, payment_reference, intent.amount_fcfa]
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
         VALUES ($1, $2, 'subscription_pro', 'credit', $3, 'Abonnement Pro 30 jours activé')`,
        [intent.user_id, payment_reference, intent.amount_fcfa]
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
         VALUES ($1, $2, 'product_boost', 'credit', $3, 'Boost arrivage 48h activé')`,
        [intent.user_id, payment_reference, intent.amount_fcfa]
      );
    } else if (intent.purpose === 'rfq_credits') {
      await client.query(
        `UPDATE users SET rfq_credits = rfq_credits + $1 WHERE id = $2`,
        [RFQ_PACK_CREDITS, intent.user_id]
      );
      await client.query(
        `INSERT INTO wallet_ledger (user_id, payment_reference, entry_type, direction, amount_fcfa, note)
         VALUES ($1, $2, 'rfq_credit_purchase', 'credit', $3, 'Pack de 5 crédits RFQ')`,
        [intent.user_id, payment_reference, intent.amount_fcfa]
      );
    }

    await client.query('COMMIT');
    res.json({ received: true, status: 'paid', purpose: intent.purpose });
  } catch (err) {
    await client.query('ROLLBACK');
    console.error('Webhook processing error:', err);
    res.status(500).json({ error: 'Erreur transactionnelle webhook.' });
  } finally {
    client.release();
  }
});
