import React, { useState } from 'react';
import {
  AlertTriangle,
  BarChart3,
  CheckCircle2,
  ClipboardList,
  Crown,
  Edit3,
  Eye,
  Heart,
  KeyRound,
  LogOut,
  MapPin,
  MessageCircle,
  Package,
  Plus,
  Shield,
  ShieldAlert,
  Store,
  Trash2,
  User as UserIcon,
  X,
} from 'lucide-react';
import {
  APP_VERSION,
  OFFICIAL_PLANS,
  SUPPORT_WHATSAPP_DISPLAY,
  SUPPORT_WHATSAPP_RAW,
} from '../constants';
import { useStore } from '../context/StoreContext';
import {
  buildWhatsappUrl,
  formatCompactNumber,
  formatDateFr,
  formatFcfa,
  getDaysRemaining,
  getEffectiveSubscriptionStatus,
  isExpiringSoon,
  isSellerRole,
} from '../utils/format';
import {
  ConfirmDialog,
  PremiumGoldCtaBanner,
  ProductImage,
  RoleBadge,
  VerifiedBadge,
} from '../components/Common';

export const AccountScreen: React.FC = () => {
  const {
    currentUser,
    getUserProducts,
    getSellerStats,
    toggleProductStock,
    deleteProduct,
    openPublishModal,
    openEditProductModal,
    openProductDetail,
    redeemActivationCode,
    setShowPremiumSheet,
    setShowOrders,
    setShowFavorites,
    setShowAdminConsole,
    logout,
    deleteCurrentAccount,
    favoriteIds,
  } = useStore();

  const [voucherCode, setVoucherCode] = useState('');
  const [voucherError, setVoucherError] = useState('');
  const [deleteProdId, setDeleteProdId] = useState<string | null>(null);
  const [showDeleteAccount, setShowDeleteAccount] = useState(false);
  const [showPrivacy, setShowPrivacy] = useState(false);

  if (!currentUser) return null;

  const isSeller = isSellerRole(currentUser.role);
  const isAdmin = currentUser.role === 'super_admin';
  const myProducts = getUserProducts(currentUser.id);
  const stats = getSellerStats(currentUser.id);
  const effectiveSub = getEffectiveSubscriptionStatus(currentUser);
  const daysLeft = getDaysRemaining(currentUser.subscriptionExpiresAt);
  const expiringSoon = isExpiringSoon(currentUser);
  const subExpired = isSeller && effectiveSub === 'expired';

  const handleRedeem = (e: React.FormEvent) => {
    e.preventDefault();
    setVoucherError('');
    const res = redeemActivationCode(voucherCode);
    if (!res.ok) {
      setVoucherError(res.error || 'Code invalide.');
      return;
    }
    setVoucherCode('');
  };

  return (
    <div className="min-h-screen bg-[#F8F9FA] dark:bg-[#0B1220] pb-24">
      <div className="max-w-3xl mx-auto">
        {/* Header Profile */}
        <header className="bg-gradient-to-br from-[#0F766E] via-[#115E59] to-[#134E4A] text-white px-4 pt-5 pb-6 rounded-b-[2rem] shadow-md">
          <div className="flex items-start gap-3.5">
            <div className="w-14 h-14 rounded-2xl bg-white/20 border border-white/30 flex items-center justify-center shrink-0">
              {isSeller ? <Store className="w-7 h-7" /> : <UserIcon className="w-7 h-7" />}
            </div>
            <div className="flex-1 min-w-0">
              <div className="flex items-center gap-1.5 flex-wrap">
                <h1 className="font-display font-extrabold text-lg sm:text-xl leading-tight truncate">
                  {currentUser.fullName}
                </h1>
                {currentUser.isVerified ? <VerifiedBadge /> : null}
              </div>
              <div className="flex items-center gap-2 mt-1 flex-wrap">
                <RoleBadge role={currentUser.role} />
                <span className="inline-flex items-center gap-1 text-[11px] text-[#CCFBF1]">
                  <MapPin className="w-3 h-3" />
                  {currentUser.city}
                </span>
              </div>
              <div className="text-[11px] text-white/75 mt-1">{currentUser.phone}</div>
            </div>
          </div>
        </header>

        <main className="px-4 py-4 space-y-4">
          {/* Expiry Warning Banner */}
          {expiringSoon ? (
            <div className="rounded-2xl bg-amber-50 dark:bg-amber-950/40 border border-amber-300 dark:border-amber-700 p-3.5 flex items-start gap-2.5">
              <AlertTriangle className="w-5 h-5 text-[#D97706] shrink-0 mt-0.5" />
              <div className="flex-1">
                <div className="text-xs font-bold text-amber-900 dark:text-amber-200">
                  Votre accès {effectiveSub === 'trial' ? "d'essai" : 'Premium'} expire dans {daysLeft} jour{daysLeft > 1 ? 's' : ''}
                </div>
                <p className="text-[11px] text-amber-800 dark:text-amber-300 mt-0.5">
                  Renouvelez maintenant pour conserver vos annonces illimitées et votre badge Vérifié.
                </p>
              </div>
            </div>
          ) : null}

          {/* Admin Console shortcut */}
          {isAdmin ? (
            <button
              type="button"
              onClick={() => setShowAdminConsole(true)}
              className="w-full rounded-2xl p-4 bg-gradient-to-r from-slate-900 to-slate-800 text-white flex items-center justify-between gap-3 shadow-md cursor-pointer hover:brightness-110 transition-all"
            >
              <div className="flex items-center gap-3">
                <div className="w-10 h-10 rounded-xl bg-teal-500/20 text-[#2DD4BF] flex items-center justify-center">
                  <ShieldAlert className="w-5 h-5" />
                </div>
                <div className="text-left">
                  <div className="font-display font-bold text-sm">Console Super-Admin</div>
                  <div className="text-[11px] text-slate-300">
                    Statistiques, abonnements, codes BBK, modération & litiges
                  </div>
                </div>
              </div>
              <span className="px-2.5 py-1 rounded-lg bg-[#2DD4BF] text-slate-950 text-[11px] font-extrabold">
                Ouvrir
              </span>
            </button>
          ) : null}

          {/* Golden Premium CTA */}
          <PremiumGoldCtaBanner
            title={
              effectiveSub === 'active'
                ? 'Gérer mon abonnement Premium'
                : 'Passez en Boutique Premium'
            }
            subtitle={
              effectiveSub === 'active' && currentUser.subscriptionExpiresAt
                ? `Actif jusqu’au ${formatDateFr(currentUser.subscriptionExpiresAt)} (${daysLeft}j restants)`
                : 'Annonces illimitées • Badge Vérifié • Dès 1 500 FCFA/mois'
            }
            onClick={() => setShowPremiumSheet(true)}
          />

          {/* Quick Shortcuts */}
          <div className="grid grid-cols-2 gap-3">
            <button
              type="button"
              onClick={() => setShowOrders(true)}
              className="rounded-2xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 p-3.5 flex items-center gap-3 cursor-pointer hover:border-[#0F766E] transition-colors text-left"
            >
              <div className="w-10 h-10 rounded-xl bg-[#CCFBF1] dark:bg-[#134E4A] text-[#0F766E] dark:text-[#2DD4BF] flex items-center justify-center shrink-0">
                <ClipboardList className="w-5 h-5" />
              </div>
              <div>
                <div className="font-display font-bold text-xs text-slate-900 dark:text-slate-100">
                  Mes commandes
                </div>
                <div className="text-[10px] text-slate-500">Escrow & suivis</div>
              </div>
            </button>

            <button
              type="button"
              onClick={() => setShowFavorites(true)}
              className="rounded-2xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 p-3.5 flex items-center gap-3 cursor-pointer hover:border-[#0F766E] transition-colors text-left"
            >
              <div className="w-10 h-10 rounded-xl bg-[#FEE2E2] dark:bg-red-900/40 text-[#DC2626] dark:text-red-400 flex items-center justify-center shrink-0">
                <Heart className="w-5 h-5" />
              </div>
              <div>
                <div className="font-display font-bold text-xs text-slate-900 dark:text-slate-100">
                  Mes favoris
                </div>
                <div className="text-[10px] text-slate-500">
                  {favoriteIds.length} sauvegardé{favoriteIds.length > 1 ? 's' : ''}
                </div>
              </div>
            </button>
          </div>

          {/* Seller Subscription Status & 4 Official Plans */}
          <section className="rounded-2xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 p-4 space-y-3">
            <div className="flex items-center justify-between">
              <h2 className="font-display font-bold text-sm text-slate-900 dark:text-slate-100 flex items-center gap-2">
                <Crown className="w-4 h-4 text-[#D97706]" />
                Plans Officiels BABAKO
              </h2>
              <span
                className={`px-2 py-0.5 rounded-full text-[10px] font-bold ${
                  effectiveSub === 'active'
                    ? 'bg-[#DCFCE7] text-[#15803D]'
                    : effectiveSub === 'trial'
                      ? 'bg-[#FEF3C7] text-[#B45309]'
                      : 'bg-slate-100 dark:bg-slate-800 text-slate-600 dark:text-slate-300'
                }`}
              >
                {effectiveSub === 'active'
                  ? 'Actif'
                  : effectiveSub === 'trial'
                    ? `Essai (${Math.max(0, daysLeft)}j)`
                    : effectiveSub === 'expired'
                      ? 'Expiré'
                      : 'Gratuit'}
              </span>
            </div>

            <div className="grid grid-cols-2 gap-2.5">
              {OFFICIAL_PLANS.map((plan) => (
                <button
                  key={plan.id}
                  type="button"
                  onClick={() => setShowPremiumSheet(true)}
                  className={`text-left rounded-xl border p-3 transition-colors cursor-pointer ${
                    plan.popular
                      ? 'border-[#D97706] bg-[#FFFBEB] dark:bg-amber-950/30'
                      : 'border-slate-200 dark:border-slate-700 hover:border-[#0F766E]'
                  }`}
                >
                  <div className="flex items-center justify-between gap-1">
                    <span className="font-display font-bold text-xs text-slate-900 dark:text-slate-100">
                      {plan.label}
                    </span>
                    <span className="text-[10px] font-bold text-[#D97706]">{plan.tag}</span>
                  </div>
                  <div className="font-display font-extrabold text-sm text-[#0F766E] dark:text-[#2DD4BF] mt-1">
                    {formatFcfa(plan.priceFcfa)}
                  </div>
                  <div className="text-[10px] text-slate-400 line-through">
                    {formatFcfa(plan.originalPriceFcfa)}
                  </div>
                </button>
              ))}
            </div>

            <a
              href={buildWhatsappUrl(
                `+${SUPPORT_WHATSAPP_RAW}`,
                `Bonjour support BABAKO, je souhaite des informations sur l’abonnement Premium pour le compte ${currentUser.fullName} (${currentUser.phone}).`
              )}
              target="_blank"
              rel="noopener noreferrer"
              className="w-full py-2.5 rounded-xl bg-[#25D366]/15 text-[#15803D] dark:text-[#4ADE80] text-xs font-bold flex items-center justify-center gap-1.5 hover:bg-[#25D366]/25 transition-colors"
            >
              <MessageCircle className="w-4 h-4" />
              Support WhatsApp ({SUPPORT_WHATSAPP_DISPLAY})
            </a>
          </section>

          {/* Voucher Code Activation */}
          <section className="rounded-2xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 p-4 space-y-2.5">
            <h2 className="font-display font-bold text-sm text-slate-900 dark:text-slate-100 flex items-center gap-2">
              <KeyRound className="w-4 h-4 text-[#0F766E] dark:text-[#2DD4BF]" />
              Activer un code prépayé
            </h2>
            <p className="text-[11px] text-slate-500 dark:text-slate-400">
              Codes de démonstration disponibles : <span className="font-mono font-bold">BBK-2026-1001</span> (1 mois), <span className="font-mono font-bold">BBK-2026-3003</span> (3 mois).
            </p>
            <form onSubmit={handleRedeem} className="flex gap-2">
              <input
                type="text"
                value={voucherCode}
                onChange={(e) => setVoucherCode(e.target.value.toUpperCase())}
                placeholder="BBK-XXXX-XXXX"
                className="flex-1 rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-900 px-3 py-2 text-xs font-mono font-bold text-slate-900 dark:text-slate-100 uppercase"
              />
              <button
                type="submit"
                className="px-4 py-2 rounded-xl bg-[#0F766E] hover:bg-[#115E59] text-white text-xs font-bold cursor-pointer whitespace-nowrap"
              >
                Activer
              </button>
            </form>
            {voucherError ? (
              <div className="text-xs text-red-600 dark:text-red-400 font-medium">{voucherError}</div>
            ) : null}
          </section>

          {/* My Shop / My Listings Analytics */}
          <section className="rounded-2xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 p-4 space-y-3.5">
            <div className="flex items-center justify-between gap-2">
              <h2 className="font-display font-bold text-sm text-slate-900 dark:text-slate-100 flex items-center gap-2">
                <BarChart3 className="w-4 h-4 text-[#0F766E] dark:text-[#2DD4BF]" />
                {isSeller ? 'Ma Boutique' : 'Mes annonces'} ({myProducts.length})
              </h2>
              <button
                type="button"
                onClick={openPublishModal}
                className="inline-flex items-center gap-1 px-3 py-1.5 rounded-lg bg-[#0F766E] text-white text-[11px] font-bold cursor-pointer hover:bg-[#115E59]"
              >
                <Plus className="w-3.5 h-3.5" />
                Publier
              </button>
            </div>

            <div className="grid grid-cols-3 gap-2">
              <div className="rounded-xl bg-slate-50 dark:bg-slate-900 p-2.5 text-center">
                <div className="text-[10px] text-slate-500 flex items-center justify-center gap-1">
                  <Package className="w-3 h-3" /> Articles
                </div>
                <div className="font-display font-extrabold text-base text-slate-900 dark:text-slate-100">
                  {myProducts.length}
                </div>
              </div>
              <div className="rounded-xl bg-slate-50 dark:bg-slate-900 p-2.5 text-center">
                <div className="text-[10px] text-slate-500 flex items-center justify-center gap-1">
                  <Eye className="w-3 h-3" /> Vues
                </div>
                <div className="font-display font-extrabold text-base text-[#0F766E] dark:text-[#2DD4BF]">
                  {formatCompactNumber(stats.totalViews)}
                </div>
              </div>
              <div className="rounded-xl bg-slate-50 dark:bg-slate-900 p-2.5 text-center">
                <div className="text-[10px] text-slate-500 flex items-center justify-center gap-1">
                  <MessageCircle className="w-3 h-3" /> WhatsApp
                </div>
                <div className="font-display font-extrabold text-base text-[#15803D] dark:text-[#4ADE80]">
                  {formatCompactNumber(stats.totalWhatsappClicks)}
                </div>
              </div>
            </div>

            {subExpired ? (
              <div className="rounded-xl bg-red-50 dark:bg-red-950/30 border border-red-200 dark:border-red-800 p-3 text-xs text-red-700 dark:text-red-300">
                Votre essai/abonnement est expiré. Quota gratuit limité à 3 annonces actives.
              </div>
            ) : null}

            {myProducts.length === 0 ? (
              <div className="rounded-xl border border-dashed border-slate-300 dark:border-slate-700 p-6 text-center text-xs text-slate-500">
                Vous n’avez pas encore publié d’article.
              </div>
            ) : (
              <div className="space-y-2.5">
                {myProducts.map((p) => (
                  <div
                    key={p.id}
                    className="rounded-xl border border-slate-200 dark:border-slate-700 p-2.5 flex gap-3 items-center"
                  >
                    <button
                      type="button"
                      onClick={() => openProductDetail(p.id)}
                      className="w-16 h-16 rounded-xl overflow-hidden bg-slate-100 dark:bg-slate-800 shrink-0 cursor-pointer"
                    >
                      <ProductImage src={p.imageUrl} alt={p.title} className="w-full h-full" />
                    </button>

                    <div className="flex-1 min-w-0">
                      <div className="font-display font-bold text-xs text-slate-900 dark:text-slate-100 truncate">
                        {p.title}
                      </div>
                      <div className="text-xs font-extrabold text-[#0F766E] dark:text-[#2DD4BF] mt-0.5">
                        {formatFcfa(p.unitPrice)}
                      </div>
                      <div className="flex items-center gap-2 mt-1 text-[10px] text-slate-500">
                        <span>{p.viewsCount} vues</span>
                        <span>•</span>
                        <span>{p.whatsappClicks} clics WA</span>
                      </div>

                      <div className="flex items-center gap-1.5 mt-2 flex-wrap">
                        <button
                          type="button"
                          onClick={() => toggleProductStock(p.id)}
                          className={`inline-flex items-center gap-1 px-2 py-1 rounded-lg text-[10px] font-bold cursor-pointer ${
                            p.isActive
                              ? 'bg-[#DCFCE7] text-[#15803D]'
                              : 'bg-slate-200 dark:bg-slate-700 text-slate-700 dark:text-slate-200'
                          }`}
                        >
                          <CheckCircle2 className="w-3 h-3" />
                          {p.isActive ? 'En stock' : 'Épuisé'}
                        </button>
                        <button
                          type="button"
                          onClick={() => openEditProductModal(p)}
                          className="inline-flex items-center gap-1 px-2 py-1 rounded-lg bg-slate-100 dark:bg-slate-800 text-slate-700 dark:text-slate-200 text-[10px] font-bold cursor-pointer"
                        >
                          <Edit3 className="w-3 h-3" />
                          Modifier
                        </button>
                        <button
                          type="button"
                          onClick={() => setDeleteProdId(p.id)}
                          className="inline-flex items-center gap-1 px-2 py-1 rounded-lg bg-red-50 dark:bg-red-900/30 text-red-600 dark:text-red-400 text-[10px] font-bold cursor-pointer"
                        >
                          <Trash2 className="w-3 h-3" />
                          Supprimer
                        </button>
                      </div>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </section>

          {/* Account Actions */}
          <section className="space-y-2.5">
            <button
              type="button"
              onClick={() => setShowPrivacy(true)}
              className="w-full rounded-2xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 px-4 py-3 flex items-center gap-3 text-left text-xs font-semibold text-slate-700 dark:text-slate-200 cursor-pointer"
            >
              <Shield className="w-4 h-4 text-[#0F766E] dark:text-[#2DD4BF]" />
              Politique de confidentialité & conditions
            </button>

            <button
              type="button"
              onClick={logout}
              className="w-full rounded-2xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 px-4 py-3 flex items-center gap-3 text-left text-xs font-bold text-slate-800 dark:text-slate-100 cursor-pointer hover:bg-slate-50 dark:hover:bg-slate-800/70"
            >
              <LogOut className="w-4 h-4 text-slate-500" />
              Se déconnecter
            </button>

            <button
              type="button"
              onClick={() => setShowDeleteAccount(true)}
              className="w-full rounded-2xl bg-red-50 dark:bg-red-950/30 border border-red-200 dark:border-red-800/60 px-4 py-3 flex items-center gap-3 text-left text-xs font-bold text-red-600 dark:text-red-400 cursor-pointer"
            >
              <Trash2 className="w-4 h-4" />
              Supprimer mon compte définitivement
            </button>
          </section>

          <footer className="text-center text-[11px] text-slate-400 pt-2">
            BABAKO Web v{APP_VERSION} • Burkina Faso
          </footer>
        </main>
      </div>

      {/* Privacy Policy Modal */}
      {showPrivacy ? (
        <div className="fixed inset-0 z-[100] bg-black/60 backdrop-blur-xs flex items-center justify-center p-4">
          <div className="animate-fade-up w-full max-w-md rounded-3xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 p-5 shadow-2xl space-y-3">
            <div className="flex items-center justify-between">
              <h3 className="font-display font-bold text-base text-slate-900 dark:text-slate-100">
                Confidentialité & Données
              </h3>
              <button
                type="button"
                onClick={() => setShowPrivacy(false)}
                className="p-1 rounded-full hover:bg-slate-100 dark:hover:bg-slate-800 cursor-pointer"
              >
                <X className="w-5 h-5 text-slate-500" />
              </button>
            </div>
            <p className="text-xs text-slate-600 dark:text-slate-300 leading-relaxed">
              Dans cette version web autonome, toutes vos données (compte, annonces, panier, commandes, favoris et avis) sont enregistrées localement dans le stockage de votre navigateur. Aucune donnée personnelle n’est transmise à un serveur externe. Les liens WhatsApp et téléphone s’ouvrent uniquement à votre demande.
            </p>
            <button
              type="button"
              onClick={() => setShowPrivacy(false)}
              className="w-full py-2.5 rounded-xl bg-[#0F766E] text-white text-xs font-bold cursor-pointer"
            >
              Compris
            </button>
          </div>
        </div>
      ) : null}

      <ConfirmDialog
        open={Boolean(deleteProdId)}
        title="Supprimer cette annonce ?"
        message="Cette action retirera définitivement le produit du catalogue."
        confirmLabel="Supprimer"
        destructive
        onCancel={() => setDeleteProdId(null)}
        onConfirm={() => {
          if (deleteProdId) deleteProduct(deleteProdId);
          setDeleteProdId(null);
        }}
      />

      <ConfirmDialog
        open={showDeleteAccount}
        title="Supprimer votre compte ?"
        message="Toutes vos annonces, demandes d’achat et informations locales seront définitivement supprimées."
        confirmLabel="Supprimer définitivement"
        destructive
        onCancel={() => setShowDeleteAccount(false)}
        onConfirm={() => {
          setShowDeleteAccount(false);
          deleteCurrentAccount();
        }}
      />
    </div>
  );
};
