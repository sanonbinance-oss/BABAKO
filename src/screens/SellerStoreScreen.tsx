import React, { useState } from 'react';
import {
  ArrowLeft,
  MapPin,
  MessageCircle,
  Phone,
  Star,
  Store,
} from 'lucide-react';
import { useStore } from '../context/StoreContext';
import {
  buildTelUrl,
  buildWhatsappUrl,
  formatDateFr,
  formatFcfa,
} from '../utils/format';
import {
  ProductImage,
  RateVendorModal,
  RoleBadge,
  StarRatingBadge,
  VerifiedBadge,
} from '../components/Common';

export const SellerStoreScreen: React.FC<{ sellerId: string; onBack: () => void }> = ({
  sellerId,
  onBack,
}) => {
  const {
    currentUser,
    getUserById,
    getUserProducts,
    getSellerStats,
    getSellerReviews,
    openProductDetail,
  } = useStore();

  const [showRate, setShowRate] = useState(false);

  const seller = getUserById(sellerId);
  const storeProducts = getUserProducts(sellerId).filter((p) => !p.isModeratedHidden);
  const stats = getSellerStats(sellerId);
  const reviews = getSellerReviews(sellerId);

  if (!seller) {
    return (
      <div className="fixed inset-0 z-[82] bg-[#F8F9FA] dark:bg-[#0B1220] flex items-center justify-center p-6">
        <div className="text-center space-y-3">
          <p className="text-sm font-semibold text-slate-600 dark:text-slate-300">
            Boutique introuvable.
          </p>
          <button
            type="button"
            onClick={onBack}
            className="px-4 py-2 rounded-xl bg-[#0F766E] text-white text-xs font-bold cursor-pointer"
          >
            Retour
          </button>
        </div>
      </div>
    );
  }

  const canRate = currentUser && currentUser.id !== seller.id;

  return (
    <div className="fixed inset-0 z-[82] bg-[#F8F9FA] dark:bg-[#0B1220] overflow-y-auto">
      <div className="max-w-3xl mx-auto min-h-full pb-12">
        <header className="bg-gradient-to-br from-[#0F766E] via-[#115E59] to-[#134E4A] text-white px-4 pt-4 pb-6 rounded-b-[2rem] shadow-md">
          <div className="flex items-center gap-3 mb-4">
            <button
              type="button"
              onClick={onBack}
              aria-label="Retour"
              className="p-2 rounded-xl bg-white/15 hover:bg-white/25 cursor-pointer"
            >
              <ArrowLeft className="w-5 h-5" />
            </button>
            <span className="font-display font-bold text-sm">Boutique vendeur</span>
          </div>

          <div className="flex items-start gap-3.5">
            <div className="w-16 h-16 rounded-2xl bg-white/20 border border-white/30 flex items-center justify-center shrink-0">
              <Store className="w-8 h-8 text-white" />
            </div>
            <div className="flex-1 min-w-0">
              <div className="flex items-center gap-1.5 flex-wrap">
                <h1 className="font-display font-extrabold text-xl leading-tight">
                  {seller.fullName}
                </h1>
                {seller.isVerified ? <VerifiedBadge /> : null}
              </div>
              <div className="flex items-center gap-2 mt-1.5 flex-wrap">
                <RoleBadge role={seller.role} />
                <span className="inline-flex items-center gap-1 text-xs text-[#CCFBF1]">
                  <MapPin className="w-3.5 h-3.5" />
                  {seller.city}
                </span>
                {stats.reviewCount > 0 ? (
                  <StarRatingBadge rating={stats.averageRating} count={stats.reviewCount} />
                ) : null}
              </div>
              {seller.shopDescription ? (
                <p className="text-xs text-white/85 mt-2 leading-relaxed">
                  {seller.shopDescription}
                </p>
              ) : null}
            </div>
          </div>

          <div className="grid grid-cols-3 gap-2 mt-5">
            <a
              href={buildWhatsappUrl(
                seller.phone,
                `Bonjour ${seller.fullName}, je visite votre boutique sur BABAKO.`
              )}
              target="_blank"
              rel="noopener noreferrer"
              className="flex items-center justify-center gap-1.5 py-2.5 px-2 rounded-xl bg-[#25D366] text-[#052E16] text-xs font-extrabold whitespace-nowrap"
            >
              <MessageCircle className="w-4 h-4" />
              WhatsApp
            </a>
            <a
              href={buildTelUrl(seller.phone)}
              className="flex items-center justify-center gap-1.5 py-2.5 px-2 rounded-xl bg-white/15 hover:bg-white/25 text-white text-xs font-bold whitespace-nowrap"
            >
              <Phone className="w-4 h-4" />
              Appeler
            </a>
            <button
              type="button"
              onClick={() => setShowRate(true)}
              disabled={!canRate}
              className="flex items-center justify-center gap-1.5 py-2.5 px-2 rounded-xl bg-[#D97706] hover:bg-[#B45309] disabled:opacity-50 text-white text-xs font-bold cursor-pointer whitespace-nowrap"
            >
              <Star className="w-4 h-4" />
              Noter
            </button>
          </div>
        </header>

        <main className="px-4 py-5 space-y-6">
          <section className="space-y-3">
            <h2 className="font-display font-bold text-base text-slate-900 dark:text-slate-100">
              Produits en boutique ({storeProducts.length})
            </h2>
            {storeProducts.length === 0 ? (
              <div className="rounded-2xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 p-6 text-center text-xs text-slate-500">
                Aucun produit publié pour le moment.
              </div>
            ) : (
              <div className="grid grid-cols-2 gap-3">
                {storeProducts.map((p) => (
                  <button
                    key={p.id}
                    type="button"
                    onClick={() => openProductDetail(p.id)}
                    className="text-left rounded-2xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 overflow-hidden cursor-pointer hover:border-[#0F766E] transition-colors"
                  >
                    <div className="aspect-square bg-slate-100 dark:bg-slate-800">
                      <ProductImage src={p.imageUrl} alt={p.title} className="w-full h-full" />
                    </div>
                    <div className="p-3 space-y-1">
                      <div className="font-display font-bold text-xs text-slate-900 dark:text-slate-100 line-clamp-2">
                        {p.title}
                      </div>
                      <div className="font-display font-extrabold text-sm text-[#0F766E] dark:text-[#2DD4BF]">
                        {formatFcfa(p.unitPrice)}
                      </div>
                      {p.wholesalePrice ? (
                        <div className="text-[10px] font-bold text-[#B45309] dark:text-amber-300">
                          Gros : {formatFcfa(p.wholesalePrice)} ({p.moq}+)
                        </div>
                      ) : null}
                    </div>
                  </button>
                ))}
              </div>
            )}
          </section>

          <section className="space-y-3">
            <h2 className="font-display font-bold text-base text-slate-900 dark:text-slate-100">
              Avis clients ({reviews.length})
            </h2>
            {reviews.length === 0 ? (
              <div className="rounded-2xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 p-6 text-center text-xs text-slate-500">
                Aucun avis laissé sur cette boutique pour l’instant.
              </div>
            ) : (
              <div className="space-y-2.5">
                {reviews.map((rev) => (
                  <div
                    key={rev.id}
                    className="rounded-2xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 p-3.5"
                  >
                    <div className="flex items-center justify-between gap-2">
                      <span className="font-bold text-xs text-slate-900 dark:text-slate-100">
                        {rev.reviewerName}
                      </span>
                      <span className="text-[10px] text-slate-400">
                        {formatDateFr(rev.createdAt)}
                      </span>
                    </div>
                    <div className="flex items-center gap-0.5 my-1">
                      {[1, 2, 3, 4, 5].map((s) => (
                        <Star
                          key={s}
                          className={`w-3.5 h-3.5 ${
                            s <= rev.rating
                              ? 'fill-amber-400 text-amber-500'
                              : 'text-slate-300 dark:text-slate-600'
                          }`}
                        />
                      ))}
                    </div>
                    {rev.comment ? (
                      <p className="text-xs text-slate-600 dark:text-slate-300 leading-relaxed">
                        {rev.comment}
                      </p>
                    ) : null}
                  </div>
                ))}
              </div>
            )}
          </section>
        </main>
      </div>

      <RateVendorModal
        open={showRate}
        vendorId={seller.id}
        vendorName={seller.fullName}
        onClose={() => setShowRate(false)}
      />
    </div>
  );
};
