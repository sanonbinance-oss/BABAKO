import React, { useState } from 'react';
import {
  ArrowLeft,
  Calculator,
  ChevronDown,
  ChevronRight,
  ChevronUp,
  Download,
  Heart,
  MapPin,
  MessageCircle,
  Phone,
  Share2,
  ShoppingCart,
  Star,
  Store,
  Truck,
  X,
} from 'lucide-react';
import { useStore } from '../context/StoreContext';
import {
  buildTelUrl,
  buildWhatsappUrl,
  formatFcfa,
  getDiscountPercent,
  getEffectiveUnitPrice,
} from '../utils/format';
import { generateWhatsappPosterDataUrl } from '../utils/poster';
import {
  ProductImage,
  QuantityStepper,
  RateVendorModal,
  RoleBadge,
  StarRatingBadge,
  VerifiedBadge,
} from '../components/Common';

export const ProductDetailScreen: React.FC<{ productId: string; onClose: () => void }> = ({
  productId,
  onClose,
}) => {
  const {
    currentUser,
    getProductById,
    getUserById,
    getSellerStats,
    isFavorite,
    toggleFavorite,
    addToCart,
    trackWhatsappClick,
    openSellerStore,
    showToast,
  } = useStore();

  const product = getProductById(productId);
  const [quantity, setQuantity] = useState(1);
  const [showCalc, setShowCalc] = useState(false);
  const [resalePriceInput, setResalePriceInput] = useState('');
  const [showRate, setShowRate] = useState(false);
  const [posterUrl, setPosterUrl] = useState<string | null>(null);
  const [generatingPoster, setGeneratingPoster] = useState(false);

  if (!product) return null;

  const seller = getUserById(product.sellerId);
  const stats = getSellerStats(product.sellerId);
  const fav = isFavorite(product.id);
  const discount = getDiscountPercent(product);
  const outOfStock = !product.isActive || product.stockQty <= 0;
  const pricing = getEffectiveUnitPrice(product, quantity);
  const lineTotal = pricing.price * quantity;
  const wholesaleSavingsPerUnit =
    product.wholesalePrice && product.wholesalePrice < product.unitPrice
      ? product.unitPrice - product.wholesalePrice
      : 0;

  // Margin calculator math
  const costUnit = product.wholesalePrice && product.wholesalePrice > 0
    ? product.wholesalePrice
    : product.unitPrice;
  const suggestedResale = Number(resalePriceInput) || Math.round(costUnit * 1.25);
  const unitProfit = suggestedResale - costUnit;
  const totalProfit = unitProfit * quantity;
  const marginPct = suggestedResale > 0 ? Math.round((unitProfit / suggestedResale) * 100) : 0;

  const whatsappUrl = seller
    ? buildWhatsappUrl(
        seller.phone,
        `Bonjour ${seller.fullName}, je suis intéressé(e) par "${product.title}" sur BABAKO.\nQuantité : ${quantity}\nPrix affiché : ${formatFcfa(
          pricing.price
        )} / unité (${pricing.isWholesale ? 'Prix Gros' : 'Prix Détail'}).`
      )
    : '#';

  const handleShare = async () => {
    const text = `${product.title} — ${formatFcfa(product.unitPrice)}${
      product.wholesalePrice ? ` (Gros: ${formatFcfa(product.wholesalePrice)})` : ''
    } à ${product.city} sur BABAKO.`;
    try {
      if (navigator.share) {
        await navigator.share({ title: product.title, text });
      } else {
        await navigator.clipboard.writeText(text);
        showToast('Lien et infos copiés dans le presse-papiers.', 'success');
      }
    } catch {
      // cancelled share
    }
  };

  const handleGeneratePoster = async () => {
    setGeneratingPoster(true);
    try {
      const dataUrl = await generateWhatsappPosterDataUrl(product, seller, stats.averageRating);
      setPosterUrl(dataUrl);
    } catch {
      showToast('Impossible de générer l’affiche.', 'error');
    } finally {
      setGeneratingPoster(false);
    }
  };

  return (
    <div className="fixed inset-0 z-[85] bg-[#F8F9FA] dark:bg-[#0B1220] overflow-y-auto">
      <div className="max-w-3xl mx-auto min-h-full pb-28">
        {/* Hero Image */}
        <div className="relative aspect-[4/3] sm:aspect-[16/9] bg-slate-200 dark:bg-slate-800 overflow-hidden">
          <ProductImage
            src={product.imageUrl}
            alt={product.title}
            className="w-full h-full"
          />

          <div className="absolute top-4 left-4 right-4 flex items-center justify-between">
            <button
              type="button"
              onClick={onClose}
              aria-label="Retour"
              className="w-10 h-10 rounded-full bg-white/90 dark:bg-slate-900/90 text-slate-900 dark:text-white shadow-md flex items-center justify-center cursor-pointer hover:scale-105 transition-transform"
            >
              <ArrowLeft className="w-5 h-5" />
            </button>

            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={handleShare}
                aria-label="Partager"
                className="w-10 h-10 rounded-full bg-white/90 dark:bg-slate-900/90 text-slate-900 dark:text-white shadow-md flex items-center justify-center cursor-pointer"
              >
                <Share2 className="w-4 h-4" />
              </button>
              <button
                type="button"
                onClick={() => toggleFavorite(product.id)}
                aria-label="Favori"
                className="w-10 h-10 rounded-full bg-white/90 dark:bg-slate-900/90 shadow-md flex items-center justify-center cursor-pointer"
              >
                <Heart
                  className={`w-5 h-5 ${
                    fav ? 'fill-[#DC2626] text-[#DC2626]' : 'text-slate-700 dark:text-slate-200'
                  }`}
                />
              </button>
            </div>
          </div>

          {discount ? (
            <span className="absolute bottom-4 left-4 px-3 py-1 rounded-full bg-[#DC2626] text-white text-xs font-extrabold shadow-md">
              PROMO FLASH -{discount}%
            </span>
          ) : null}
        </div>

        <main className="px-4 py-5 space-y-4">
          {/* Badges & Title */}
          <div className="space-y-2">
            <div className="flex items-center flex-wrap gap-2">
              <span className="px-2.5 py-0.5 rounded-full bg-[#CCFBF1] dark:bg-[#134E4A] text-[#0F766E] dark:text-[#CCFBF1] text-[11px] font-bold">
                {product.category}
              </span>
              {seller ? <RoleBadge role={seller.role} /> : null}
              {seller?.isVerified ? <VerifiedBadge label /> : null}
              {stats.reviewCount > 0 ? (
                <StarRatingBadge rating={stats.averageRating} count={stats.reviewCount} size="md" />
              ) : null}
            </div>

            <h1 className="font-display font-extrabold text-xl sm:text-2xl text-slate-900 dark:text-slate-100 leading-tight">
              {product.title}
            </h1>

            <div className="flex items-center flex-wrap gap-3 text-xs text-slate-500 dark:text-slate-400">
              <span className="inline-flex items-center gap-1">
                <MapPin className="w-3.5 h-3.5 text-[#0F766E] dark:text-[#2DD4BF]" />
                {product.city}
              </span>
              <span>•</span>
              <span className={outOfStock ? 'text-red-600 font-bold' : 'text-[#15803D] font-bold'}>
                {outOfStock ? 'Rupture de stock' : `${product.stockQty} en stock`}
              </span>
              {product.cashOnDelivery ? (
                <>
                  <span>•</span>
                  <span className="inline-flex items-center gap-1 text-[#15803D] dark:text-[#4ADE80] font-semibold">
                    <Truck className="w-3.5 h-3.5" />
                    Paiement livraison
                  </span>
                </>
              ) : null}
            </div>
          </div>

          {/* Pricing Card */}
          <div className="rounded-2xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 p-4 space-y-3 shadow-xs">
            <div className="flex items-baseline justify-between gap-2 flex-wrap">
              <div>
                <div className="text-[11px] font-semibold text-slate-500 dark:text-slate-400">
                  Prix détail unitaire
                </div>
                <div className="flex items-baseline gap-2 mt-0.5">
                  <span className="font-display font-extrabold text-2xl text-[#0F766E] dark:text-[#2DD4BF]">
                    {formatFcfa(product.unitPrice)}
                  </span>
                  {product.originalPrice && product.originalPrice > product.unitPrice ? (
                    <span className="text-sm text-slate-400 line-through">
                      {formatFcfa(product.originalPrice)}
                    </span>
                  ) : null}
                </div>
              </div>
              {pricing.isWholesale ? (
                <span className="px-2.5 py-1 rounded-xl bg-[#FEF3C7] text-[#B45309] text-xs font-extrabold">
                  Tarif GROS appliqué !
                </span>
              ) : null}
            </div>

            {product.wholesalePrice && product.wholesalePrice > 0 ? (
              <div className="rounded-xl bg-[#FFFBEB] dark:bg-amber-950/40 border border-amber-200 dark:border-amber-800/60 p-3 flex items-center justify-between gap-2">
                <div>
                  <div className="text-[11px] font-bold text-[#B45309] dark:text-amber-300 uppercase">
                    Tarif Grossiste (dès {product.moq} unités)
                  </div>
                  <div className="font-display font-extrabold text-lg text-[#92400E] dark:text-amber-200">
                    {formatFcfa(product.wholesalePrice)} / unité
                  </div>
                </div>
                {wholesaleSavingsPerUnit > 0 ? (
                  <span className="px-2.5 py-1 rounded-lg bg-[#D97706] text-white text-[11px] font-bold whitespace-nowrap">
                    -{formatFcfa(wholesaleSavingsPerUnit)}/u
                  </span>
                ) : null}
              </div>
            ) : null}

            {/* Quantity & Add to cart */}
            <div className="pt-2 border-t border-slate-100 dark:border-slate-800 flex items-center justify-between gap-3 flex-wrap">
              <div className="flex items-center gap-3">
                <QuantityStepper
                  value={quantity}
                  min={1}
                  max={Math.max(1, product.stockQty)}
                  onChange={setQuantity}
                />
                <div>
                  <div className="text-[10px] text-slate-500">Sous-total</div>
                  <div className="font-display font-extrabold text-sm text-slate-900 dark:text-slate-100">
                    {formatFcfa(lineTotal)}
                  </div>
                </div>
              </div>

              <button
                type="button"
                disabled={outOfStock}
                onClick={() => addToCart(product.id, quantity)}
                className="flex-1 min-w-[160px] inline-flex items-center justify-center gap-2 py-3 px-4 rounded-xl bg-[#0F766E] hover:bg-[#115E59] disabled:opacity-50 text-white font-display font-bold text-sm transition-colors cursor-pointer"
              >
                <ShoppingCart className="w-4 h-4" />
                Ajouter au panier
              </button>
            </div>
          </div>

          {/* WhatsApp Status Poster Generator */}
          <button
            type="button"
            onClick={handleGeneratePoster}
            disabled={generatingPoster}
            className="w-full rounded-2xl bg-[#25D366]/15 hover:bg-[#25D366]/25 border border-[#25D366]/40 px-4 py-3 flex items-center justify-between gap-3 text-left transition-colors cursor-pointer"
          >
            <div className="flex items-center gap-3">
              <div className="w-9 h-9 rounded-xl bg-[#25D366] text-[#052E16] flex items-center justify-center shrink-0">
                <Download className="w-4 h-4" />
              </div>
              <div>
                <div className="font-display font-bold text-sm text-[#052E16] dark:text-[#4ADE80]">
                  {generatingPoster
                    ? 'Création de l’affiche...'
                    : 'Créer une affiche pour Statut WhatsApp'}
                </div>
                <div className="text-[11px] text-slate-600 dark:text-slate-300">
                  Image HD prête à partager avec prix et contact vendeur
                </div>
              </div>
            </div>
            <ChevronRight className="w-5 h-5 text-[#15803D] dark:text-[#4ADE80] shrink-0" />
          </button>

          {/* Collapsible Reseller Margin Calculator */}
          <div className="rounded-2xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 overflow-hidden">
            <button
              type="button"
              onClick={() => setShowCalc((v) => !v)}
              className="w-full px-4 py-3.5 flex items-center justify-between gap-2 cursor-pointer"
            >
              <div className="flex items-center gap-2.5">
                <div className="w-8 h-8 rounded-lg bg-[#FEF3C7] dark:bg-amber-900/40 text-[#B45309] dark:text-amber-300 flex items-center justify-center">
                  <Calculator className="w-4 h-4" />
                </div>
                <span className="font-display font-bold text-sm text-slate-900 dark:text-slate-100">
                  Calculateur de marge revendeur
                </span>
              </div>
              {showCalc ? (
                <ChevronUp className="w-5 h-5 text-slate-400" />
              ) : (
                <ChevronDown className="w-5 h-5 text-slate-400" />
              )}
            </button>

            {showCalc ? (
              <div className="px-4 pb-4 pt-1 border-t border-slate-100 dark:border-slate-800 space-y-3">
                <div className="text-xs text-slate-600 dark:text-slate-300">
                  Coût d’achat estimé ({product.wholesalePrice ? 'tarif gros' : 'tarif détail'}) :{' '}
                  <span className="font-bold text-slate-900 dark:text-white">
                    {formatFcfa(costUnit)} / u
                  </span>
                </div>
                <div>
                  <label className="block text-[11px] font-semibold text-slate-600 dark:text-slate-400 mb-1">
                    Votre prix de revente unitaire (FCFA)
                  </label>
                  <input
                    type="number"
                    min={0}
                    value={resalePriceInput}
                    onChange={(e) => setResalePriceInput(e.target.value)}
                    placeholder={`Ex: ${Math.round(costUnit * 1.25)}`}
                    className="w-full rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-900 px-3 py-2 text-sm text-slate-900 dark:text-slate-100"
                  />
                </div>
                <div className="grid grid-cols-3 gap-2">
                  <div className="rounded-xl bg-slate-50 dark:bg-slate-900 p-2.5 text-center">
                    <div className="text-[10px] text-slate-500">Bénéfice / u</div>
                    <div
                      className={`font-display font-extrabold text-xs mt-0.5 ${
                        unitProfit >= 0 ? 'text-[#15803D] dark:text-[#4ADE80]' : 'text-red-600'
                      }`}
                    >
                      {formatFcfa(unitProfit)}
                    </div>
                  </div>
                  <div className="rounded-xl bg-slate-50 dark:bg-slate-900 p-2.5 text-center">
                    <div className="text-[10px] text-slate-500">Marge</div>
                    <div className="font-display font-extrabold text-xs mt-0.5 text-[#0F766E] dark:text-[#2DD4BF]">
                      {marginPct}%
                    </div>
                  </div>
                  <div className="rounded-xl bg-slate-50 dark:bg-slate-900 p-2.5 text-center">
                    <div className="text-[10px] text-slate-500">Gain ({quantity}x)</div>
                    <div
                      className={`font-display font-extrabold text-xs mt-0.5 ${
                        totalProfit >= 0 ? 'text-[#15803D] dark:text-[#4ADE80]' : 'text-red-600'
                      }`}
                    >
                      {formatFcfa(totalProfit)}
                    </div>
                  </div>
                </div>
              </div>
            ) : null}
          </div>

          {/* Seller Store Card */}
          {seller ? (
            <div className="rounded-2xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 p-4 space-y-3">
              <button
                type="button"
                onClick={() => openSellerStore(seller.id)}
                className="w-full flex items-center gap-3 text-left cursor-pointer group"
              >
                <div className="w-12 h-12 rounded-2xl bg-[#CCFBF1] dark:bg-[#134E4A] text-[#0F766E] dark:text-[#2DD4BF] flex items-center justify-center shrink-0">
                  <Store className="w-6 h-6" />
                </div>
                <div className="flex-1 min-w-0">
                  <div className="flex items-center gap-1.5">
                    <span className="font-display font-bold text-sm text-slate-900 dark:text-slate-100 truncate group-hover:text-[#0F766E] dark:group-hover:text-[#2DD4BF]">
                      {seller.fullName}
                    </span>
                    {seller.isVerified ? <VerifiedBadge /> : null}
                  </div>
                  <div className="flex items-center gap-2 mt-0.5 text-xs text-slate-500">
                    <span>{seller.city}</span>
                    {stats.reviewCount > 0 ? (
                      <>
                        <span>•</span>
                        <span>★ {stats.averageRating.toFixed(1)} ({stats.reviewCount})</span>
                      </>
                    ) : null}
                  </div>
                </div>
                <ChevronRight className="w-5 h-5 text-slate-400 shrink-0" />
              </button>

              {currentUser && currentUser.id !== seller.id ? (
                <button
                  type="button"
                  onClick={() => setShowRate(true)}
                  className="w-full py-2 rounded-xl border border-slate-200 dark:border-slate-700 text-xs font-bold text-slate-700 dark:text-slate-200 flex items-center justify-center gap-1.5 hover:bg-slate-50 dark:hover:bg-slate-800 cursor-pointer"
                >
                  <Star className="w-3.5 h-3.5 text-amber-500" />
                  Noter ce vendeur
                </button>
              ) : null}
            </div>
          ) : null}

          {/* Description */}
          <div className="rounded-2xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 p-4 space-y-2">
            <h2 className="font-display font-bold text-sm text-slate-900 dark:text-slate-100">
              Description du produit
            </h2>
            <p className="text-sm text-slate-600 dark:text-slate-300 leading-relaxed whitespace-pre-line">
              {product.description}
            </p>
          </div>
        </main>
      </div>

      {/* Sticky Bottom Contact Bar */}
      {seller ? (
        <div className="fixed bottom-0 left-0 right-0 z-[86] bg-white/95 dark:bg-[#111827]/95 backdrop-blur-md border-t border-slate-200 dark:border-slate-800">
          <div className="max-w-3xl mx-auto px-4 py-3 grid grid-cols-2 gap-3">
            <a
              href={whatsappUrl}
              target="_blank"
              rel="noopener noreferrer"
              onClick={() => trackWhatsappClick(product.id)}
              className="flex items-center justify-center gap-2 py-3 rounded-xl bg-[#25D366] text-[#052E16] font-display font-extrabold text-sm hover:brightness-95 transition-all"
            >
              <MessageCircle className="w-5 h-5" />
              WhatsApp
            </a>
            <a
              href={buildTelUrl(seller.phone)}
              className="flex items-center justify-center gap-2 py-3 rounded-xl bg-[#0F766E] hover:bg-[#115E59] text-white font-display font-bold text-sm transition-colors"
            >
              <Phone className="w-5 h-5" />
              Appeler
            </a>
          </div>
        </div>
      ) : null}

      {/* Poster Preview Modal */}
      {posterUrl ? (
        <div className="fixed inset-0 z-[110] bg-black/75 backdrop-blur-xs flex items-center justify-center p-4">
          <div className="animate-fade-up w-full max-w-sm rounded-3xl bg-white dark:bg-[#111827] overflow-hidden shadow-2xl">
            <div className="px-4 py-3 border-b border-slate-100 dark:border-slate-800 flex items-center justify-between">
              <span className="font-display font-bold text-sm text-slate-900 dark:text-slate-100">
                Affiche Statut WhatsApp
              </span>
              <button
                type="button"
                onClick={() => setPosterUrl(null)}
                className="p-1 rounded-full hover:bg-slate-100 dark:hover:bg-slate-800 cursor-pointer"
              >
                <X className="w-5 h-5 text-slate-500" />
              </button>
            </div>
            <div className="p-3 bg-slate-100 dark:bg-slate-900 flex justify-center">
              <img
                src={posterUrl}
                alt="Affiche produit BABAKO"
                className="max-h-[58vh] rounded-2xl shadow-md"
              />
            </div>
            <div className="p-4 flex gap-2">
              <a
                href={posterUrl}
                download={`babako-${product.id}.png`}
                className="flex-1 flex items-center justify-center gap-1.5 py-2.5 rounded-xl bg-[#0F766E] text-white text-xs font-bold hover:bg-[#115E59]"
              >
                <Download className="w-4 h-4" />
                Télécharger PNG
              </a>
              <button
                type="button"
                onClick={() => setPosterUrl(null)}
                className="px-4 py-2.5 rounded-xl bg-slate-100 dark:bg-slate-800 text-xs font-bold text-slate-700 dark:text-slate-200 cursor-pointer"
              >
                Fermer
              </button>
            </div>
          </div>
        </div>
      ) : null}

      {seller ? (
        <RateVendorModal
          open={showRate}
          vendorId={seller.id}
          vendorName={seller.fullName}
          onClose={() => setShowRate(false)}
        />
      ) : null}
    </div>
  );
};
