import React, { useMemo, useState } from 'react';
import {
  ArrowLeft,
  Ban,
  Check,
  CheckCircle2,
  Copy,
  Crown,
  Eye,
  EyeOff,
  KeyRound,
  Megaphone,
  MessageCircle,
  Package,
  Plus,
  ScrollText,
  ShieldAlert,
  Trash2,
  Users,
  X,
} from 'lucide-react';
import { OFFICIAL_PLANS } from '../constants';
import { useStore } from '../context/StoreContext';
import {
  formatCompactNumber,
  formatDateTimeFr,
  formatFcfa,
  getEffectiveSubscriptionStatus,
} from '../utils/format';
import { RoleBadge } from '../components/Common';
import type { SubscriptionPlanId } from '../types';

type AdminTab =
  | 'dashboard'
  | 'subscriptions'
  | 'codes'
  | 'users'
  | 'products'
  | 'disputes'
  | 'announcement'
  | 'logs';

export const AdminConsoleScreen: React.FC<{ onBack: () => void }> = ({ onBack }) => {
  const {
    users,
    products,
    orders,
    activationCodes,
    subscriptionRequests,
    adminLogs,
    announcement,
    adminApproveSubRequest,
    adminRejectSubRequest,
    adminGenerateCode,
    adminDeleteCode,
    adminToggleSuspendUser,
    adminExtendUserSubscription,
    adminDeleteUser,
    adminToggleModerateProduct,
    adminDeleteProduct,
    adminResolveDispute,
    adminUpdateAnnouncement,
    showToast,
  } = useStore();

  const [tab, setTab] = useState<AdminTab>('dashboard');
  const [newCodePlan, setNewCodePlan] = useState<SubscriptionPlanId>('1_month');
  const [userSearch, setUserSearch] = useState('');
  const [annMessage, setAnnMessage] = useState(announcement.message);
  const [annActive, setAnnActive] = useState(announcement.isActive);

  const stats = useMemo(() => {
    const activeSubs = users.filter(
      (u) => u.role !== 'super_admin' && getEffectiveSubscriptionStatus(u) === 'active'
    ).length;
    const trialSubs = users.filter(
      (u) => getEffectiveSubscriptionStatus(u) === 'trial'
    ).length;
    const expiredSubs = users.filter(
      (u) => getEffectiveSubscriptionStatus(u) === 'expired'
    ).length;
    const approvedRevenue = subscriptionRequests
      .filter((r) => r.status === 'approved')
      .reduce((sum, r) => sum + r.amountFcfa, 0);
    const codeRevenue = activationCodes
      .filter((c) => c.isUsed)
      .reduce((sum, c) => sum + c.priceFcfa, 0);
    const totalViews = products.reduce((sum, p) => sum + p.viewsCount, 0);
    const totalWaClicks = products.reduce((sum, p) => sum + p.whatsappClicks, 0);
    const disputesCount = orders.filter((o) => o.status === 'disputed').length;
    const pendingSubsCount = subscriptionRequests.filter((r) => r.status === 'pending').length;

    return {
      revenue: approvedRevenue + codeRevenue,
      usersCount: users.length,
      activeSubs,
      trialSubs,
      expiredSubs,
      productsCount: products.length,
      totalViews,
      totalWaClicks,
      disputesCount,
      pendingSubsCount,
    };
  }, [users, products, orders, subscriptionRequests, activationCodes]);

  const filteredUsers = useMemo(() => {
    const q = userSearch.trim().toLowerCase();
    return users.filter(
      (u) =>
        !q ||
        u.fullName.toLowerCase().includes(q) ||
        u.phone.includes(q) ||
        u.city.toLowerCase().includes(q)
    );
  }, [users, userSearch]);

  const disputedOrders = useMemo(
    () => orders.filter((o) => o.status === 'disputed'),
    [orders]
  );

  const tabs: Array<{ id: AdminTab; label: string; badge?: number }> = [
    { id: 'dashboard', label: 'Tableau' },
    { id: 'subscriptions', label: 'Abonnements', badge: stats.pendingSubsCount },
    { id: 'codes', label: 'Codes BBK' },
    { id: 'users', label: 'Utilisateurs' },
    { id: 'products', label: 'Produits' },
    { id: 'disputes', label: 'Litiges', badge: stats.disputesCount },
    { id: 'announcement', label: 'Annonce' },
    { id: 'logs', label: 'Logs' },
  ];

  const handleCopy = async (text: string) => {
    try {
      await navigator.clipboard.writeText(text);
      showToast(`Copié : ${text}`, 'success');
    } catch {
      showToast('Copie non disponible sur ce navigateur.', 'info');
    }
  };

  return (
    <div className="fixed inset-0 z-[92] bg-[#F8F9FA] dark:bg-[#0B1220] overflow-y-auto">
      <div className="max-w-4xl mx-auto min-h-full pb-12">
        <header className="bg-gradient-to-r from-slate-900 via-slate-800 to-[#134E4A] text-white px-4 py-4 sticky top-0 z-20 shadow-md">
          <div className="flex items-center gap-3 mb-3">
            <button
              type="button"
              onClick={onBack}
              aria-label="Retour"
              className="p-2 rounded-xl bg-white/15 hover:bg-white/25 cursor-pointer"
            >
              <ArrowLeft className="w-5 h-5" />
            </button>
            <div>
              <h1 className="font-display font-extrabold text-lg leading-none flex items-center gap-2">
                <ShieldAlert className="w-5 h-5 text-[#2DD4BF]" />
                Console Super-Admin BABAKO
              </h1>
              <p className="text-[11px] text-slate-300 mt-0.5">
                Pilotage local • Modération • Codes d’activation • Arbitrage
              </p>
            </div>
          </div>

          <div className="flex gap-1.5 overflow-x-auto no-scrollbar pb-0.5">
            {tabs.map((t) => (
              <button
                key={t.id}
                type="button"
                onClick={() => setTab(t.id)}
                className={`inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl text-xs font-bold whitespace-nowrap shrink-0 cursor-pointer transition-colors ${
                  tab === t.id
                    ? 'bg-[#2DD4BF] text-slate-950'
                    : 'bg-white/10 text-white hover:bg-white/20'
                }`}
              >
                {t.label}
                {t.badge && t.badge > 0 ? (
                  <span className="px-1.5 py-0.2 rounded-full bg-[#DC2626] text-white text-[10px]">
                    {t.badge}
                  </span>
                ) : null}
              </button>
            ))}
          </div>
        </header>

        <main className="px-4 py-4 space-y-4">
          {/* DASHBOARD */}
          {tab === 'dashboard' ? (
            <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
              {[
                { label: 'Revenus validés', value: formatFcfa(stats.revenue), icon: <Crown className="w-4 h-4 text-[#D97706]" /> },
                { label: 'Utilisateurs', value: String(stats.usersCount), icon: <Users className="w-4 h-4 text-[#0F766E]" /> },
                { label: 'Abonnés actifs', value: String(stats.activeSubs), icon: <CheckCircle2 className="w-4 h-4 text-[#15803D]" /> },
                { label: 'En essai / Expirés', value: `${stats.trialSubs} / ${stats.expiredSubs}`, icon: <KeyRound className="w-4 h-4 text-amber-500" /> },
                { label: 'Produits en ligne', value: String(stats.productsCount), icon: <Package className="w-4 h-4 text-[#0F766E]" /> },
                { label: 'Vues catalogue', value: formatCompactNumber(stats.totalViews), icon: <Eye className="w-4 h-4 text-sky-500" /> },
                { label: 'Clics WhatsApp', value: formatCompactNumber(stats.totalWaClicks), icon: <MessageCircle className="w-4 h-4 text-[#25D366]" /> },
                { label: 'Litiges ouverts', value: String(stats.disputesCount), icon: <ShieldAlert className="w-4 h-4 text-red-500" /> },
              ].map((card) => (
                <div
                  key={card.label}
                  className="rounded-2xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 p-3.5"
                >
                  <div className="flex items-center justify-between mb-1.5">
                    <span className="text-[11px] font-medium text-slate-500">{card.label}</span>
                    {card.icon}
                  </div>
                  <div className="font-display font-extrabold text-lg text-slate-900 dark:text-slate-100">
                    {card.value}
                  </div>
                </div>
              ))}
            </div>
          ) : null}

          {/* SUBSCRIPTIONS */}
          {tab === 'subscriptions' ? (
            <div className="space-y-3">
              {subscriptionRequests.length === 0 ? (
                <div className="rounded-2xl bg-white dark:bg-[#111827] p-6 text-center text-xs text-slate-500 border border-slate-200 dark:border-slate-800">
                  Aucune demande d’abonnement.
                </div>
              ) : (
                subscriptionRequests.map((req) => (
                  <div
                    key={req.id}
                    className="rounded-2xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3"
                  >
                    <div>
                      <div className="font-display font-bold text-sm text-slate-900 dark:text-slate-100">
                        {req.userName} • {req.planLabel} ({formatFcfa(req.amountFcfa)})
                      </div>
                      <div className="text-xs text-slate-500 mt-0.5">
                        {req.paymentMethod} • Réf: {req.payerPhoneOrRef} • {req.userPhone}
                      </div>
                      <div className="text-[10px] text-slate-400 mt-0.5">
                        {formatDateTimeFr(req.createdAt)}
                      </div>
                    </div>
                    {req.status === 'pending' ? (
                      <div className="flex gap-2 shrink-0">
                        <button
                          type="button"
                          onClick={() => adminApproveSubRequest(req.id)}
                          className="inline-flex items-center gap-1 px-3 py-2 rounded-xl bg-[#15803D] text-white text-xs font-bold cursor-pointer"
                        >
                          <Check className="w-4 h-4" />
                          Approuver
                        </button>
                        <button
                          type="button"
                          onClick={() => adminRejectSubRequest(req.id)}
                          className="inline-flex items-center gap-1 px-3 py-2 rounded-xl bg-red-600 text-white text-xs font-bold cursor-pointer"
                        >
                          <X className="w-4 h-4" />
                          Refuser
                        </button>
                      </div>
                    ) : (
                      <span
                        className={`px-3 py-1 rounded-full text-xs font-bold ${
                          req.status === 'approved'
                            ? 'bg-[#DCFCE7] text-[#15803D]'
                            : 'bg-red-100 text-red-700'
                        }`}
                      >
                        {req.status === 'approved' ? 'Validé' : 'Refusé'}
                      </span>
                    )}
                  </div>
                ))
              )}
            </div>
          ) : null}

          {/* ACTIVATION CODES */}
          {tab === 'codes' ? (
            <div className="space-y-4">
              <div className="rounded-2xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 p-4 flex flex-wrap items-center gap-2.5">
                <select
                  value={newCodePlan}
                  onChange={(e) => setNewCodePlan(e.target.value as SubscriptionPlanId)}
                  className="flex-1 min-w-[160px] rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-900 px-3 py-2.5 text-xs font-bold text-slate-900 dark:text-slate-100"
                >
                  {OFFICIAL_PLANS.map((p) => (
                    <option key={p.id} value={p.id}>
                      {p.label} — {formatFcfa(p.priceFcfa)} ({p.durationDays}j)
                    </option>
                  ))}
                </select>
                <button
                  type="button"
                  onClick={() => adminGenerateCode(newCodePlan)}
                  className="inline-flex items-center gap-1.5 px-4 py-2.5 rounded-xl bg-[#0F766E] hover:bg-[#115E59] text-white text-xs font-bold cursor-pointer"
                >
                  <Plus className="w-4 h-4" />
                  Générer un code BBK
                </button>
              </div>

              <div className="space-y-2">
                {activationCodes.map((c) => (
                  <div
                    key={c.id}
                    className="rounded-2xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 p-3.5 flex items-center justify-between gap-2"
                  >
                    <div>
                      <div className="font-mono font-extrabold text-sm text-slate-900 dark:text-slate-100">
                        {c.code}
                      </div>
                      <div className="text-[11px] text-slate-500 mt-0.5">
                        {c.durationDays} jours • {formatFcfa(c.priceFcfa)}{' '}
                        {c.isUsed ? `• Utilisé par ${c.usedByName}` : '• Disponible'}
                      </div>
                    </div>
                    <div className="flex items-center gap-1.5">
                      <button
                        type="button"
                        onClick={() => handleCopy(c.code)}
                        aria-label="Copier"
                        className="p-2 rounded-xl bg-slate-100 dark:bg-slate-800 text-slate-700 dark:text-slate-200 cursor-pointer"
                      >
                        <Copy className="w-4 h-4" />
                      </button>
                      {!c.isUsed ? (
                        <button
                          type="button"
                          onClick={() => adminDeleteCode(c.id)}
                          aria-label="Supprimer"
                          className="p-2 rounded-xl bg-red-50 dark:bg-red-900/30 text-red-600 cursor-pointer"
                        >
                          <Trash2 className="w-4 h-4" />
                        </button>
                      ) : null}
                    </div>
                  </div>
                ))}
              </div>
            </div>
          ) : null}

          {/* USERS */}
          {tab === 'users' ? (
            <div className="space-y-3">
              <input
                type="text"
                value={userSearch}
                onChange={(e) => setUserSearch(e.target.value)}
                placeholder="Rechercher un utilisateur par nom, téléphone ou ville..."
                className="w-full rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-[#111827] px-3.5 py-2.5 text-xs text-slate-900 dark:text-slate-100"
              />
              {filteredUsers.map((u) => (
                <div
                  key={u.id}
                  className="rounded-2xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 p-3.5 flex flex-col sm:flex-row sm:items-center justify-between gap-3"
                >
                  <div>
                    <div className="flex items-center gap-2 flex-wrap">
                      <span className="font-display font-bold text-sm text-slate-900 dark:text-slate-100">
                        {u.fullName}
                      </span>
                      <RoleBadge role={u.role} compact />
                      {u.isSuspended ? (
                        <span className="px-2 py-0.5 rounded-full bg-red-100 text-red-700 text-[10px] font-bold">
                          Suspendu
                        </span>
                      ) : null}
                    </div>
                    <div className="text-[11px] text-slate-500 mt-0.5">
                      {u.phone} • {u.city} • Abonnement : {getEffectiveSubscriptionStatus(u)}
                    </div>
                  </div>

                  {u.role !== 'super_admin' ? (
                    <div className="flex flex-wrap gap-1.5">
                      <button
                        type="button"
                        onClick={() => adminExtendUserSubscription(u.id, 30)}
                        className="px-2.5 py-1.5 rounded-lg bg-[#CCFBF1] dark:bg-[#134E4A] text-[#0F766E] dark:text-[#CCFBF1] text-[11px] font-bold cursor-pointer"
                      >
                        +30j
                      </button>
                      <button
                        type="button"
                        onClick={() => adminToggleSuspendUser(u.id)}
                        className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg bg-amber-100 text-amber-800 text-[11px] font-bold cursor-pointer"
                      >
                        <Ban className="w-3 h-3" />
                        {u.isSuspended ? 'Réactiver' : 'Suspendre'}
                      </button>
                      <button
                        type="button"
                        onClick={() => adminDeleteUser(u.id)}
                        className="p-1.5 rounded-lg bg-red-50 text-red-600 cursor-pointer"
                        aria-label="Supprimer"
                      >
                        <Trash2 className="w-4 h-4" />
                      </button>
                    </div>
                  ) : null}
                </div>
              ))}
            </div>
          ) : null}

          {/* PRODUCTS */}
          {tab === 'products' ? (
            <div className="space-y-2.5">
              {products.map((p) => (
                <div
                  key={p.id}
                  className="rounded-2xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 p-3.5 flex items-center justify-between gap-3"
                >
                  <div className="min-w-0">
                    <div className="font-display font-bold text-xs sm:text-sm text-slate-900 dark:text-slate-100 truncate">
                      {p.title}
                    </div>
                    <div className="text-[11px] text-slate-500 mt-0.5">
                      {formatFcfa(p.unitPrice)} • {p.city} • {p.viewsCount} vues •{' '}
                      {p.isModeratedHidden ? 'Masqué (modération)' : 'Visible'}
                    </div>
                  </div>
                  <div className="flex gap-1.5 shrink-0">
                    <button
                      type="button"
                      onClick={() => adminToggleModerateProduct(p.id)}
                      className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg bg-slate-100 dark:bg-slate-800 text-slate-700 dark:text-slate-200 text-[11px] font-bold cursor-pointer"
                    >
                      {p.isModeratedHidden ? (
                        <>
                          <Eye className="w-3.5 h-3.5" /> Restaurer
                        </>
                      ) : (
                        <>
                          <EyeOff className="w-3.5 h-3.5" /> Masquer
                        </>
                      )}
                    </button>
                    <button
                      type="button"
                      onClick={() => adminDeleteProduct(p.id)}
                      className="p-1.5 rounded-lg bg-red-50 text-red-600 cursor-pointer"
                      aria-label="Supprimer"
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  </div>
                </div>
              ))}
            </div>
          ) : null}

          {/* DISPUTES */}
          {tab === 'disputes' ? (
            <div className="space-y-3">
              {disputedOrders.length === 0 ? (
                <div className="rounded-2xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 p-6 text-center text-xs text-slate-500">
                  Aucun litige en cours.
                </div>
              ) : (
                disputedOrders.map((o) => (
                  <div
                    key={o.id}
                    className="rounded-2xl bg-white dark:bg-[#111827] border border-red-200 dark:border-red-800 p-4 space-y-2.5"
                  >
                    <div className="font-display font-bold text-sm text-slate-900 dark:text-slate-100">
                      {o.reference} — {o.productTitle} ({formatFcfa(o.totalAmount)})
                    </div>
                    <div className="text-xs text-red-600 dark:text-red-400">
                      Motif : {o.disputeReason}
                    </div>
                    <div className="flex gap-2">
                      <button
                        type="button"
                        onClick={() => adminResolveDispute(o.id, 'refund_buyer')}
                        className="flex-1 py-2 rounded-xl bg-slate-800 text-white text-xs font-bold cursor-pointer"
                      >
                        Rembourser l’acheteur
                      </button>
                      <button
                        type="button"
                        onClick={() => adminResolveDispute(o.id, 'release_seller')}
                        className="flex-1 py-2 rounded-xl bg-[#0F766E] text-white text-xs font-bold cursor-pointer"
                      >
                        Libérer au vendeur
                      </button>
                    </div>
                  </div>
                ))
              )}
            </div>
          ) : null}

          {/* GLOBAL ANNOUNCEMENT */}
          {tab === 'announcement' ? (
            <div className="rounded-2xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 p-4 space-y-3">
              <div className="flex items-center justify-between">
                <h2 className="font-display font-bold text-sm text-slate-900 dark:text-slate-100 flex items-center gap-2">
                  <Megaphone className="w-4 h-4 text-[#D97706]" />
                  Bannière d’annonce globale
                </h2>
                <button
                  type="button"
                  onClick={() => setAnnActive((v) => !v)}
                  className={`px-3 py-1 rounded-full text-xs font-bold cursor-pointer ${
                    annActive
                      ? 'bg-[#DCFCE7] text-[#15803D]'
                      : 'bg-slate-200 dark:bg-slate-700 text-slate-600 dark:text-slate-300'
                  }`}
                >
                  {annActive ? 'Active' : 'Désactivée'}
                </button>
              </div>
              <textarea
                value={annMessage}
                onChange={(e) => setAnnMessage(e.target.value)}
                rows={3}
                className="w-full rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-900 px-3 py-2 text-xs text-slate-900 dark:text-slate-100"
              />
              <button
                type="button"
                onClick={() => adminUpdateAnnouncement(annMessage, annActive)}
                className="w-full py-2.5 rounded-xl bg-[#0F766E] text-white text-xs font-bold cursor-pointer"
              >
                Enregistrer l’annonce
              </button>
            </div>
          ) : null}

          {/* AUDIT LOGS */}
          {tab === 'logs' ? (
            <div className="space-y-2">
              {adminLogs.map((log) => (
                <div
                  key={log.id}
                  className="rounded-xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 px-3.5 py-2.5 flex items-start gap-2.5 text-xs"
                >
                  <ScrollText className="w-4 h-4 text-[#0F766E] dark:text-[#2DD4BF] shrink-0 mt-0.5" />
                  <div className="flex-1 min-w-0">
                    <span className="font-bold text-slate-900 dark:text-slate-100">
                      {log.action}
                    </span>{' '}
                    <span className="text-slate-500">— {log.target}</span>
                    <div className="text-[10px] text-slate-400 mt-0.5">
                      {log.actorName} • {formatDateTimeFr(log.createdAt)}
                    </div>
                  </div>
                </div>
              ))}
            </div>
          ) : null}
        </main>
      </div>
    </div>
  );
};
