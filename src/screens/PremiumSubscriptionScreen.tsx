import React, { useMemo, useState } from 'react';
import {
  ArrowLeft,
  CheckCircle2,
  Clock,
  Crown,
  MessageCircle,
  Smartphone,
  XCircle,
} from 'lucide-react';
import {
  OFFICIAL_PLANS,
  SUPPORT_WHATSAPP_DISPLAY,
  SUPPORT_WHATSAPP_RAW,
} from '../constants';
import { useStore } from '../context/StoreContext';
import {
  buildWhatsappUrl,
  formatDateFr,
  formatDateTimeFr,
  formatFcfa,
  getDaysRemaining,
  getEffectiveSubscriptionStatus,
} from '../utils/format';
import type { SubscriptionPlanId } from '../types';

export const PremiumSubscriptionScreen: React.FC<{ onBack: () => void }> = ({ onBack }) => {
  const {
    currentUser,
    subscriptionRequests,
    submitSubscriptionRequest,
  } = useStore();

  const [selectedPlanId, setSelectedPlanId] = useState<SubscriptionPlanId>('3_months');
  const [paymentMethod, setPaymentMethod] = useState<'Orange Money' | 'Wave'>('Orange Money');
  const [payerRef, setPayerRef] = useState(currentUser?.phone || '');
  const [error, setError] = useState('');

  const myRequests = useMemo(() => {
    if (!currentUser) return [];
    return subscriptionRequests
      .filter((r) => r.userId === currentUser.id)
      .sort((a, b) => b.createdAt.localeCompare(a.createdAt));
  }, [subscriptionRequests, currentUser]);

  if (!currentUser) return null;

  const effectiveSub = getEffectiveSubscriptionStatus(currentUser);
  const daysLeft = getDaysRemaining(currentUser.subscriptionExpiresAt);
  const selectedPlan = OFFICIAL_PLANS.find((p) => p.id === selectedPlanId) || OFFICIAL_PLANS[1];

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    const res = submitSubscriptionRequest({
      planId: selectedPlanId,
      paymentMethod,
      payerPhoneOrRef: payerRef,
    });
    if (!res.ok) {
      setError(res.error || 'Impossible d’envoyer la demande.');
      return;
    }
    setPayerRef('');
  };

  return (
    <div className="fixed inset-0 z-[90] bg-[#F8F9FA] dark:bg-[#0B1220] overflow-y-auto">
      <div className="max-w-3xl mx-auto min-h-full pb-12">
        <header className="bg-gradient-to-br from-[#D97706] via-[#B45309] to-[#92400E] text-white px-4 py-4 sticky top-0 z-20 flex items-center gap-3 shadow-md">
          <button
            type="button"
            onClick={onBack}
            aria-label="Retour"
            className="p-2 rounded-xl bg-white/15 hover:bg-white/25 cursor-pointer"
          >
            <ArrowLeft className="w-5 h-5" />
          </button>
          <div>
            <h1 className="font-display font-extrabold text-lg leading-none flex items-center gap-1.5">
              <Crown className="w-5 h-5" />
              Abonnement Premium
            </h1>
            <p className="text-[11px] text-amber-100 mt-0.5">
              Annonces illimitées & Badge Vendeur Vérifié
            </p>
          </div>
        </header>

        <main className="px-4 py-4 space-y-4">
          {/* Current Status Card */}
          <div className="rounded-2xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 p-4 flex items-center justify-between gap-3">
            <div>
              <div className="text-xs font-semibold text-slate-500 dark:text-slate-400">
                Statut actuel
              </div>
              <div className="font-display font-extrabold text-base text-slate-900 dark:text-slate-100 mt-0.5">
                {effectiveSub === 'active'
                  ? 'Boutique Premium Active'
                  : effectiveSub === 'trial'
                    ? 'Période d’essai 7 jours'
                    : effectiveSub === 'expired'
                      ? 'Abonnement expiré'
                      : 'Compte gratuit (3 annonces)'}
              </div>
              {currentUser.subscriptionExpiresAt ? (
                <div className="text-[11px] text-slate-500 mt-0.5">
                  Échéance : {formatDateFr(currentUser.subscriptionExpiresAt)} ({Math.max(0, daysLeft)}j restants)
                </div>
              ) : null}
            </div>
            <Crown
              className={`w-9 h-9 shrink-0 ${
                effectiveSub === 'active' ? 'text-[#D97706]' : 'text-slate-300 dark:text-slate-600'
              }`}
            />
          </div>

          {/* 4 Selectable Plan Cards */}
          <section className="space-y-2.5">
            <h2 className="font-display font-bold text-sm text-slate-900 dark:text-slate-100">
              1. Choisissez votre formule
            </h2>
            <div className="grid grid-cols-2 gap-2.5">
              {OFFICIAL_PLANS.map((plan) => {
                const selected = selectedPlanId === plan.id;
                return (
                  <button
                    key={plan.id}
                    type="button"
                    onClick={() => setSelectedPlanId(plan.id)}
                    className={`relative text-left rounded-2xl p-3.5 border-2 transition-all cursor-pointer ${
                      selected
                        ? 'border-[#0F766E] bg-[#F0FDFA] dark:bg-[#134E4A]/40 shadow-sm'
                        : 'border-slate-200 dark:border-slate-800 bg-white dark:bg-[#111827]'
                    }`}
                  >
                    {plan.popular ? (
                      <span className="absolute -top-2.5 right-2.5 px-2 py-0.5 rounded-full bg-[#D97706] text-white text-[9px] font-extrabold">
                        POPULAIRE
                      </span>
                    ) : null}
                    <div className="text-[10px] font-bold text-[#0F766E] dark:text-[#2DD4BF] uppercase">
                      {plan.tag}
                    </div>
                    <div className="font-display font-extrabold text-base text-slate-900 dark:text-slate-100 mt-0.5">
                      {plan.label}
                    </div>
                    <div className="font-display font-extrabold text-lg text-[#0F766E] dark:text-[#2DD4BF] mt-1">
                      {formatFcfa(plan.priceFcfa)}
                    </div>
                    <div className="text-[11px] text-slate-400 line-through">
                      {formatFcfa(plan.originalPriceFcfa)}
                    </div>
                    {plan.note ? (
                      <div className="text-[10px] font-semibold text-[#B45309] dark:text-amber-300 mt-1">
                        {plan.note}
                      </div>
                    ) : null}
                  </button>
                );
              })}
            </div>
          </section>

          {/* Payment Method & Submit */}
          <form
            onSubmit={handleSubmit}
            className="rounded-2xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 p-4 space-y-3.5"
          >
            <h2 className="font-display font-bold text-sm text-slate-900 dark:text-slate-100">
              2. Paiement Mobile Money (déclaratif local)
            </h2>

            <div className="grid grid-cols-2 gap-2.5">
              <button
                type="button"
                onClick={() => setPaymentMethod('Orange Money')}
                className={`py-2.5 px-3 rounded-xl border-2 text-xs font-extrabold cursor-pointer flex items-center justify-center gap-1.5 ${
                  paymentMethod === 'Orange Money'
                    ? 'border-[#D97706] bg-[#FEF3C7] text-[#92400E]'
                    : 'border-slate-200 dark:border-slate-700 text-slate-600 dark:text-slate-300'
                }`}
              >
                <Smartphone className="w-4 h-4" />
                Orange Money
              </button>
              <button
                type="button"
                onClick={() => setPaymentMethod('Wave')}
                className={`py-2.5 px-3 rounded-xl border-2 text-xs font-extrabold cursor-pointer flex items-center justify-center gap-1.5 ${
                  paymentMethod === 'Wave'
                    ? 'border-[#0284C7] bg-[#E0F2FE] text-[#0369A1]'
                    : 'border-slate-200 dark:border-slate-700 text-slate-600 dark:text-slate-300'
                }`}
              >
                <Smartphone className="w-4 h-4" />
                Wave
              </button>
            </div>

            <div className="rounded-xl bg-slate-50 dark:bg-slate-900 border border-slate-200 dark:border-slate-700 p-3 text-xs text-slate-600 dark:text-slate-300 leading-relaxed">
              Montant à transférer pour <span className="font-bold">{selectedPlan.label}</span> :{' '}
              <span className="font-extrabold text-[#0F766E] dark:text-[#2DD4BF]">
                {formatFcfa(selectedPlan.priceFcfa)}
              </span>{' '}
              vers le <span className="font-bold">{SUPPORT_WHATSAPP_DISPLAY}</span> ({paymentMethod}).
              <div className="text-[10px] text-slate-400 mt-1">
                Mode démo local : la demande est transmise dans la Console Super-Admin pour validation immédiate.
              </div>
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">
                Numéro payeur ou référence de transaction *
              </label>
              <input
                type="text"
                value={payerRef}
                onChange={(e) => setPayerRef(e.target.value)}
                placeholder="Ex: +226 70 12 34 56 / TX-84920"
                className="w-full rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-900 px-3 py-2.5 text-sm text-slate-900 dark:text-slate-100"
              />
            </div>

            {error ? (
              <div className="text-xs text-red-600 dark:text-red-400 font-medium">{error}</div>
            ) : null}

            <button
              type="submit"
              className="w-full py-3 rounded-xl bg-[#0F766E] hover:bg-[#115E59] text-white font-display font-bold text-sm cursor-pointer"
            >
              Envoyer ma demande ({formatFcfa(selectedPlan.priceFcfa)})
            </button>

            <a
              href={buildWhatsappUrl(
                `+${SUPPORT_WHATSAPP_RAW}`,
                `Bonjour BABAKO, je souhaite activer le plan ${selectedPlan.label} (${formatFcfa(
                  selectedPlan.priceFcfa
                )}) via ${paymentMethod} pour ${currentUser.fullName} (${currentUser.phone}).`
              )}
              target="_blank"
              rel="noopener noreferrer"
              className="w-full py-2.5 rounded-xl bg-[#25D366]/15 text-[#15803D] dark:text-[#4ADE80] text-xs font-bold flex items-center justify-center gap-1.5"
            >
              <MessageCircle className="w-4 h-4" />
              Envoyer la preuve sur WhatsApp
            </a>
          </form>

          {/* Request History */}
          {myRequests.length > 0 ? (
            <section className="space-y-2.5">
              <h2 className="font-display font-bold text-sm text-slate-900 dark:text-slate-100">
                Historique de mes demandes
              </h2>
              {myRequests.map((req) => (
                <div
                  key={req.id}
                  className="rounded-2xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 p-3.5 flex items-center justify-between gap-2"
                >
                  <div>
                    <div className="font-bold text-xs text-slate-900 dark:text-slate-100">
                      {req.planLabel} • {formatFcfa(req.amountFcfa)} ({req.paymentMethod})
                    </div>
                    <div className="text-[11px] text-slate-500 mt-0.5">
                      Réf: {req.payerPhoneOrRef} • {formatDateTimeFr(req.createdAt)}
                    </div>
                  </div>
                  <span
                    className={`inline-flex items-center gap-1 px-2.5 py-1 rounded-full text-[10px] font-bold shrink-0 ${
                      req.status === 'approved'
                        ? 'bg-[#DCFCE7] text-[#15803D]'
                        : req.status === 'rejected'
                          ? 'bg-red-100 text-red-700'
                          : 'bg-amber-100 text-amber-800'
                    }`}
                  >
                    {req.status === 'approved' ? (
                      <CheckCircle2 className="w-3 h-3" />
                    ) : req.status === 'rejected' ? (
                      <XCircle className="w-3 h-3" />
                    ) : (
                      <Clock className="w-3 h-3" />
                    )}
                    {req.status === 'approved'
                      ? 'Validé'
                      : req.status === 'rejected'
                        ? 'Refusé'
                        : 'En attente'}
                  </span>
                </div>
              ))}
            </section>
          ) : null}
        </main>
      </div>
    </div>
  );
};
