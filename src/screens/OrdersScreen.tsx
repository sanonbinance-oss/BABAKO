import React, { useMemo, useState } from 'react';
import {
  AlertTriangle,
  ArrowLeft,
  CheckCircle2,
  ClipboardList,
  MessageCircle,
  ShieldCheck,
  Truck,
} from 'lucide-react';
import { SHIPPING_COMPANIES } from '../constants';
import { useStore } from '../context/StoreContext';
import {
  buildWhatsappUrl,
  formatDateTimeFr,
  formatFcfa,
  orderStatusMeta,
} from '../utils/format';
import { ProductImage } from '../components/Common';

export const OrdersScreen: React.FC<{ onBack: () => void }> = ({ onBack }) => {
  const {
    orders,
    currentUser,
    getUserById,
    shipOrder,
    confirmOrderDelivery,
    disputeOrder,
    showToast,
  } = useStore();

  const [roleView, setRoleView] = useState<'all' | 'buyer' | 'seller'>('all');
  const [pinInputs, setPinInputs] = useState<Record<string, string>>({});
  const [carrierInputs, setCarrierInputs] = useState<Record<string, string>>({});
  const [receiptInputs, setReceiptInputs] = useState<Record<string, string>>({});
  const [disputeTargetId, setDisputeTargetId] = useState<string | null>(null);
  const [disputeReason, setDisputeReason] = useState('');

  const myOrders = useMemo(() => {
    if (!currentUser) return [];
    const list =
      currentUser.role === 'super_admin'
        ? orders
        : orders.filter(
            (o) => o.buyerId === currentUser.id || o.sellerId === currentUser.id
          );
    return list
      .filter((o) => {
        if (roleView === 'buyer') return o.buyerId === currentUser.id;
        if (roleView === 'seller') return o.sellerId === currentUser.id;
        return true;
      })
      .sort((a, b) => b.createdAt.localeCompare(a.createdAt));
  }, [orders, currentUser, roleView]);

  const handleConfirmPin = (orderId: string) => {
    const pin = pinInputs[orderId] || '';
    const res = confirmOrderDelivery(orderId, pin);
    if (!res.ok) {
      showToast(res.error || 'Code PIN incorrect.', 'error');
    } else {
      setPinInputs((prev) => ({ ...prev, [orderId]: '' }));
    }
  };

  const handleShip = (orderId: string) => {
    const company = carrierInputs[orderId] || SHIPPING_COMPANIES[0];
    const receipt = receiptInputs[orderId] || '';
    shipOrder(orderId, company, receipt);
  };

  return (
    <div className="fixed inset-0 z-[80] bg-[#F8F9FA] dark:bg-[#0B1220] overflow-y-auto">
      <div className="max-w-3xl mx-auto min-h-full pb-12">
        <header className="bg-gradient-to-br from-[#0F766E] to-[#134E4A] text-white px-4 py-4 sticky top-0 z-20 flex items-center gap-3 shadow-md">
          <button
            type="button"
            onClick={onBack}
            aria-label="Retour"
            className="p-2 rounded-xl bg-white/15 hover:bg-white/25 cursor-pointer"
          >
            <ArrowLeft className="w-5 h-5" />
          </button>
          <div>
            <h1 className="font-display font-extrabold text-lg leading-none">
              Mes commandes & Escrow
            </h1>
            <p className="text-[11px] text-[#CCFBF1] mt-0.5">
              Suivi expéditions TSR / STAF et validation par code PIN
            </p>
          </div>
        </header>

        <main className="px-4 py-4 space-y-4">
          {/* View tabs */}
          <div className="grid grid-cols-3 p-1 rounded-2xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800">
            {[
              { id: 'all' as const, label: 'Toutes' },
              { id: 'buyer' as const, label: 'Mes achats' },
              { id: 'seller' as const, label: 'Mes ventes' },
            ].map((tab) => (
              <button
                key={tab.id}
                type="button"
                onClick={() => setRoleView(tab.id)}
                className={`py-2 rounded-xl text-xs font-bold cursor-pointer transition-colors ${
                  roleView === tab.id
                    ? 'bg-[#0F766E] text-white'
                    : 'text-slate-600 dark:text-slate-400'
                }`}
              >
                {tab.label}
              </button>
            ))}
          </div>

          {myOrders.length === 0 ? (
            <div className="rounded-3xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 p-8 text-center">
              <ClipboardList className="w-10 h-10 text-slate-300 dark:text-slate-600 mx-auto mb-2.5" />
              <h2 className="font-display font-bold text-base text-slate-900 dark:text-slate-100">
                Aucune commande ici
              </h2>
              <p className="text-xs text-slate-500 dark:text-slate-400 mt-1">
                Vos achats et ventes enregistrés apparaîtront dans cet espace.
              </p>
            </div>
          ) : (
            <div className="space-y-3.5">
              {myOrders.map((order) => {
                const isBuyer = currentUser?.id === order.buyerId;
                const isSeller = currentUser?.id === order.sellerId;
                const counterparty = getUserById(isBuyer ? order.sellerId : order.buyerId);
                const meta = orderStatusMeta(order.status);

                return (
                  <article
                    key={order.id}
                    className="rounded-2xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 p-4 space-y-3 shadow-xs"
                  >
                    <div className="flex items-center justify-between gap-2 flex-wrap">
                      <div>
                        <span className="font-display font-extrabold text-xs text-slate-900 dark:text-slate-100">
                          {order.reference}
                        </span>
                        <span className="text-[11px] text-slate-400 ml-2">
                          {formatDateTimeFr(order.createdAt)}
                        </span>
                      </div>
                      <span
                        className={`px-2.5 py-0.5 rounded-full text-[11px] font-bold ${meta.bg} ${meta.text}`}
                      >
                        {meta.label}
                      </span>
                    </div>

                    <div className="flex gap-3">
                      <div className="w-16 h-16 rounded-xl overflow-hidden bg-slate-100 dark:bg-slate-800 shrink-0">
                        <ProductImage
                          src={order.productImage}
                          alt={order.productTitle}
                          className="w-full h-full"
                        />
                      </div>
                      <div className="flex-1 min-w-0">
                        <h3 className="font-display font-bold text-sm text-slate-900 dark:text-slate-100 line-clamp-2">
                          {order.productTitle}
                        </h3>
                        <div className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
                          {order.quantity} × {formatFcfa(order.unitPriceApplied)}
                          {order.isWholesaleApplied ? (
                            <span className="ml-1.5 px-1.5 py-0.5 rounded bg-[#FEF3C7] text-[#B45309] text-[10px] font-bold">
                              GROS
                            </span>
                          ) : null}
                        </div>
                        <div className="font-display font-extrabold text-sm text-[#0F766E] dark:text-[#2DD4BF] mt-0.5">
                          Total : {formatFcfa(order.totalAmount)} • {order.paymentMethod}
                        </div>
                      </div>
                    </div>

                    {/* Shipping info if shipped */}
                    {order.shippingCompany ? (
                      <div className="rounded-xl bg-sky-50 dark:bg-sky-950/40 border border-sky-200 dark:border-sky-800/60 px-3 py-2 text-xs text-sky-900 dark:text-sky-200 flex items-center gap-2">
                        <Truck className="w-4 h-4 shrink-0" />
                        <div className="min-w-0">
                          <span className="font-bold">Compagnie : {order.shippingCompany}</span>
                          {order.shippingReceiptUrl ? (
                            <div className="truncate opacity-80">
                              Reçu : {order.shippingReceiptUrl}
                            </div>
                          ) : null}
                        </div>
                      </div>
                    ) : null}

                    {/* Buyer PIN display */}
                    {isBuyer && (order.status === 'held_in_escrow' || order.status === 'shipped') ? (
                      <div className="rounded-xl bg-[#F0FDFA] dark:bg-[#134E4A]/40 border border-[#0F766E]/25 px-3 py-2.5 flex items-center justify-between gap-2">
                        <div className="flex items-center gap-2 text-xs text-[#0F766E] dark:text-[#CCFBF1]">
                          <ShieldCheck className="w-4 h-4 shrink-0" />
                          <span>Votre code PIN de réception :</span>
                        </div>
                        <span className="font-display font-extrabold text-base tracking-widest text-[#0F766E] dark:text-[#2DD4BF]">
                          {order.deliveryPin}
                        </span>
                      </div>
                    ) : null}

                    {/* Seller shipping form when held_in_escrow */}
                    {isSeller && order.status === 'held_in_escrow' ? (
                      <div className="rounded-xl bg-slate-50 dark:bg-slate-900 border border-slate-200 dark:border-slate-700 p-3 space-y-2">
                        <div className="text-xs font-bold text-slate-800 dark:text-slate-200">
                          Expédier le colis
                        </div>
                        <div className="grid grid-cols-2 gap-2">
                          <select
                            value={carrierInputs[order.id] || SHIPPING_COMPANIES[0]}
                            onChange={(e) =>
                              setCarrierInputs((prev) => ({
                                ...prev,
                                [order.id]: e.target.value,
                              }))
                            }
                            className="rounded-lg border border-slate-200 dark:border-slate-700 bg-white dark:bg-[#111827] px-2.5 py-2 text-xs text-slate-900 dark:text-slate-100"
                          >
                            {SHIPPING_COMPANIES.map((c) => (
                              <option key={c} value={c}>
                                {c}
                              </option>
                            ))}
                          </select>
                          <input
                            type="text"
                            value={receiptInputs[order.id] || ''}
                            onChange={(e) =>
                              setReceiptInputs((prev) => ({
                                ...prev,
                                [order.id]: e.target.value,
                              }))
                            }
                            placeholder="N° reçu (optionnel)"
                            className="rounded-lg border border-slate-200 dark:border-slate-700 bg-white dark:bg-[#111827] px-2.5 py-2 text-xs text-slate-900 dark:text-slate-100"
                          />
                        </div>
                        <button
                          type="button"
                          onClick={() => handleShip(order.id)}
                          className="w-full py-2 rounded-lg bg-[#0F766E] hover:bg-[#115E59] text-white text-xs font-bold cursor-pointer"
                        >
                          Marquer comme expédiée
                        </button>
                      </div>
                    ) : null}

                    {/* Buyer PIN confirmation when shipped */}
                    {isBuyer && order.status === 'shipped' ? (
                      <div className="flex gap-2">
                        <input
                          type="text"
                          maxLength={4}
                          value={pinInputs[order.id] || ''}
                          onChange={(e) =>
                            setPinInputs((prev) => ({
                              ...prev,
                              [order.id]: e.target.value.replace(/\D/g, ''),
                            }))
                          }
                          placeholder="Saisir PIN 4 chiffres"
                          className="flex-1 rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-900 px-3 py-2 text-xs font-bold text-slate-900 dark:text-slate-100"
                        />
                        <button
                          type="button"
                          onClick={() => handleConfirmPin(order.id)}
                          className="inline-flex items-center gap-1 px-3.5 py-2 rounded-xl bg-[#15803D] text-white text-xs font-bold cursor-pointer whitespace-nowrap"
                        >
                          <CheckCircle2 className="w-4 h-4" />
                          Valider réception
                        </button>
                      </div>
                    ) : null}

                    {order.disputeReason ? (
                      <div className="rounded-xl bg-red-50 dark:bg-red-950/40 border border-red-200 dark:border-red-800 px-3 py-2 text-xs text-red-700 dark:text-red-300">
                        <span className="font-bold">Motif du litige :</span> {order.disputeReason}
                      </div>
                    ) : null}

                    {/* Actions row */}
                    <div className="pt-2 border-t border-slate-100 dark:border-slate-800 flex items-center justify-between gap-2 flex-wrap">
                      {counterparty ? (
                        <a
                          href={buildWhatsappUrl(
                            counterparty.phone,
                            `Bonjour ${counterparty.fullName}, concernant la commande BABAKO ${order.reference} (${order.productTitle}).`
                          )}
                          target="_blank"
                          rel="noopener noreferrer"
                          className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-[#25D366]/15 text-[#15803D] dark:text-[#4ADE80] text-xs font-bold hover:bg-[#25D366]/25 transition-colors"
                        >
                          <MessageCircle className="w-3.5 h-3.5" />
                          Contacter {isBuyer ? 'le vendeur' : "l'acheteur"}
                        </a>
                      ) : (
                        <span />
                      )}

                      {isBuyer &&
                      (order.status === 'held_in_escrow' || order.status === 'shipped') ? (
                        <button
                          type="button"
                          onClick={() => setDisputeTargetId(order.id)}
                          className="inline-flex items-center gap-1 text-xs font-semibold text-red-600 dark:text-red-400 hover:underline cursor-pointer"
                        >
                          <AlertTriangle className="w-3.5 h-3.5" />
                          Signaler un problème
                        </button>
                      ) : null}
                    </div>
                  </article>
                );
              })}
            </div>
          )}
        </main>
      </div>

      {/* Dispute modal */}
      {disputeTargetId ? (
        <div className="fixed inset-0 z-[100] bg-black/60 backdrop-blur-xs flex items-center justify-center p-4">
          <div className="animate-fade-up w-full max-w-sm rounded-3xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 p-5 shadow-2xl space-y-3">
            <h3 className="font-display font-bold text-base text-slate-900 dark:text-slate-100">
              Signaler un problème
            </h3>
            <p className="text-xs text-slate-500 dark:text-slate-400">
              Les fonds Escrow restent bloqués jusqu’à l’arbitrage de notre équipe.
            </p>
            <textarea
              value={disputeReason}
              onChange={(e) => setDisputeReason(e.target.value)}
              rows={3}
              placeholder="Décrivez le souci (colis non reçu, produit différent, quantité manquante)..."
              className="w-full rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-900 px-3 py-2 text-xs text-slate-900 dark:text-slate-100"
            />
            <div className="flex gap-2">
              <button
                type="button"
                onClick={() => {
                  setDisputeTargetId(null);
                  setDisputeReason('');
                }}
                className="flex-1 py-2.5 rounded-xl bg-slate-100 dark:bg-slate-800 text-xs font-bold text-slate-700 dark:text-slate-200 cursor-pointer"
              >
                Annuler
              </button>
              <button
                type="button"
                onClick={() => {
                  disputeOrder(disputeTargetId, disputeReason);
                  setDisputeTargetId(null);
                  setDisputeReason('');
                }}
                className="flex-1 py-2.5 rounded-xl bg-[#DC2626] text-white text-xs font-bold cursor-pointer"
              >
                Ouvrir un litige
              </button>
            </div>
          </div>
        </div>
      ) : null}
    </div>
  );
};
