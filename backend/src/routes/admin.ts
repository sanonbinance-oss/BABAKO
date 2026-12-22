import { Router, Response } from 'express';
import { pool } from '../db';
import { AuthRequest, isSuperAdmin, requireAuth } from '../middleware';

export const adminRouter = Router();

adminRouter.use(requireAuth, isSuperAdmin);

// Liste des grossistes en attente de vérification
adminRouter.get('/pending-wholesalers', async (_req: AuthRequest, res: Response) => {
  try {
    const result = await pool.query(
      `SELECT id, full_name, phone, city, role, is_verified, subscription_tier, created_at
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
        [order.id, order.payment_reference, order.commission_amount, 'Commission FasoGros (litige clôturé)']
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
    const [revenueRes, usersRes, ordersRes, disputesRes] = await Promise.all([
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
                COUNT(*) FILTER (WHERE role = 'wholesaler' AND is_verified = FALSE)::int AS pending_wholesalers,
                COUNT(*) FILTER (WHERE subscription_tier = 'pro')::int AS pro_users
         FROM users`
      ),
      pool.query(
        `SELECT COUNT(*)::int AS total_orders,
                COALESCE(SUM(total_amount) FILTER (WHERE escrow_status IN ('held_in_escrow', 'shipped')), 0)::bigint AS escrow_held_fcfa
         FROM orders`
      ),
      pool.query(`SELECT COUNT(*)::int AS open_disputes FROM orders WHERE escrow_status = 'disputed'`),
    ]);

    const r = revenueRes.rows[0];
    const totalRevenue =
      Number(r.commissions_fcfa) +
      Number(r.subscriptions_fcfa) +
      Number(r.boosts_fcfa) +
      Number(r.rfq_credits_fcfa);

    res.json({
      total_revenue_fcfa: totalRevenue,
      commissions_fcfa: Number(r.commissions_fcfa),
      subscriptions_fcfa: Number(r.subscriptions_fcfa),
      boosts_fcfa: Number(r.boosts_fcfa),
      rfq_credits_fcfa: Number(r.rfq_credits_fcfa),
      total_users: usersRes.rows[0].total_users,
      pending_wholesalers: usersRes.rows[0].pending_wholesalers,
      pro_users: usersRes.rows[0].pro_users,
      total_orders: ordersRes.rows[0].total_orders,
      escrow_held_fcfa: Number(ordersRes.rows[0].escrow_held_fcfa),
      open_disputes: disputesRes.rows[0].open_disputes,
    });
  } catch (err) {
    console.error('Admin stats error:', err);
    res.status(500).json({ error: 'Erreur calcul des statistiques.' });
  }
});
