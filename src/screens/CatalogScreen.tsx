import React, { useMemo, useState } from 'react';
import {
  ChevronDown,
  Flame,
  Heart,
  MapPin,
  Megaphone,
  Mic,
  Moon,
  Package,
  Search,
  Sparkles,
  Sun,
  Tag,
  Truck,
  X,
  Check,
} from 'lucide-react';
import {
  BURKINA_CITIES,
  CATEGORIES,
  LOGO_URL,
  ROLE_FILTERS,
} from '../constants';
import { useStore } from '../context/StoreContext';
import { formatFcfa, getDiscountPercent } from '../utils/format';
import {
  PremiumGoldCtaBanner,
  ProductImage,
  RoleBadge,
  StarRatingBadge,
  VerifiedBadge,
} from '../components/Common';

interface BrowserSpeechRecognition {
  lang: string;
  interimResults: boolean;
  maxAlternatives: number;
  start: () => void;
  onresult: ((ev: { results: ArrayLike<ArrayLike<{ transcript: string }>> }) => void) | null;
  onerror: (() => void) | null;
  onend: (() => void) | null;
}

export const CatalogScreen: React.FC = () => {
  const {
    products,
    announcement,
    favoriteIds,
    recentlyViewedIds,
    darkModeEnabled,
    toggleDarkMode,
    selectedCity,
    setSelectedCity,
    selectedCategory,
    setSelectedCategory,
    selectedRoleFilter,
    setSelectedRoleFilter,
    searchQuery,
    setSearchQuery,
    onlyWholesale,
    setOnlyWholesale,
    onlyPromos,
    setOnlyPromos,
    onlyCod,
    setOnlyCod,
    resetCatalogFilters,
    getUserById,
    getSellerStats,
    isFavorite,
    toggleFavorite,
    openProductDetail,
    setShowFavorites,
    setShowPremiumSheet,
    setActiveTab,
    showToast,
  } = useStore();

  const [showCityModal, setShowCityModal] = useState(false);
  const [listening, setListening] = useState(false);

  const visibleProducts = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return products
      .filter((p) => !p.isModeratedHidden)
      .filter((p) => {
        if (selectedCity !== 'Tout le Burkina' && p.city !== selectedCity) return false;
        if (selectedCategory !== 'Tout' && p.category !== selectedCategory) return false;
        const seller = getUserById(p.sellerId);
        if (selectedRoleFilter !== 'all' && seller?.role !== selectedRoleFilter) return false;
        if (onlyWholesale && !(p.wholesalePrice && p.wholesalePrice > 0)) return false;
        if (onlyPromos && !getDiscountPercent(p)) return false;
        if (onlyCod && !p.cashOnDelivery) return false;
        if (q) {
          const hay = `${p.title} ${p.description} ${p.category} ${p.city} ${seller?.fullName || ''}`.toLowerCase();
          if (!hay.includes(q)) return false;
        }
        return true;
      })
      .sort((a, b) => b.createdAt.localeCompare(a.createdAt));
  }, [
    products,
    searchQuery,
    selectedCity,
    selectedCategory,
    selectedRoleFilter,
    onlyWholesale,
    onlyPromos,
    onlyCod,
    getUserById,
  ]);

  const recentlyViewedProducts = useMemo(
    () =>
      recentlyViewedIds
        .map((id) => products.find((p) => p.id === id && !p.isModeratedHidden))
        .filter((p): p is NonNullable<typeof p> => Boolean(p))
        .slice(0, 6),
    [recentlyViewedIds, products]
  );

  const hasActiveFilters =
    selectedCity !== 'Tout le Burkina' ||
    selectedCategory !== 'Tout' ||
    selectedRoleFilter !== 'all' ||
    searchQuery.trim().length > 0 ||
    onlyWholesale ||
    onlyPromos ||
    onlyCod;

  const handleVoiceSearch = () => {
    const win = window as unknown as {
      SpeechRecognition?: new () => BrowserSpeechRecognition;
      webkitSpeechRecognition?: new () => BrowserSpeechRecognition;
    };
    const SpeechRec = win.SpeechRecognition || win.webkitSpeechRecognition;
    if (!SpeechRec) {
      showToast('Recherche vocale non supportée sur ce navigateur.', 'info');
      return;
    }
    try {
      const rec = new SpeechRec();
      rec.lang = 'fr-FR';
      rec.interimResults = false;
      rec.maxAlternatives = 1;
      setListening(true);
      rec.onresult = (event) => {
        const transcript = event.results?.[0]?.[0]?.transcript || '';
        if (transcript) {
          setSearchQuery(transcript);
          showToast(`Recherche : "${transcript}"`, 'success');
        }
      };
      rec.onerror = () => {
        setListening(false);
        showToast('Impossible de capter votre voix.', 'error');
      };
      rec.onend = () => setListening(false);
      rec.start();
    } catch {
      setListening(false);
    }
  };

  const cityHeaderLabel = selectedCity === 'Tout le Burkina' ? 'Burkina' : selectedCity;

  return (
    <div className="min-h-screen bg-[#F8F9FA] dark:bg-[#0B1220] pb-24">
      <div className="max-w-3xl mx-auto">
        {/* Gradient Header */}
        <header className="bg-gradient-to-br from-[#0F766E] via-[#115E59] to-[#134E4A] text-white px-4 pt-4 pb-5 rounded-b-[1.75rem] shadow-md sticky top-0 z-30">
          <div className="flex items-center justify-between gap-2 mb-3.5">
            <div className="flex items-center gap-2.5 min-w-0">
              <div className="w-9 h-9 rounded-xl overflow-hidden bg-white border border-white/25 shrink-0">
                <img src={LOGO_URL} alt="BABAKO" className="w-full h-full object-cover" />
              </div>
              <div className="min-w-0">
                <div className="font-display font-extrabold text-lg leading-none tracking-tight">
                  BABAKO
                </div>
                <button
                  type="button"
                  onClick={() => setShowCityModal(true)}
                  className="flex items-center gap-1 text-[11px] text-[#CCFBF1] hover:text-white mt-0.5 cursor-pointer font-medium"
                >
                  <MapPin className="w-3 h-3" />
                  <span className="truncate max-w-[130px]">{cityHeaderLabel}</span>
                  <ChevronDown className="w-3 h-3" />
                </button>
              </div>
            </div>

            <div className="flex items-center gap-1.5 shrink-0">
              <button
                type="button"
                onClick={() => setShowFavorites(true)}
                aria-label="Mes favoris"
                className="relative p-2 rounded-xl bg-white/15 hover:bg-white/25 transition-colors cursor-pointer"
              >
                <Heart className="w-5 h-5" />
                {favoriteIds.length > 0 ? (
                  <span className="absolute -top-1 -right-1 min-w-[17px] h-[17px] px-1 rounded-full bg-[#D97706] text-white text-[10px] font-bold flex items-center justify-center">
                    {favoriteIds.length}
                  </span>
                ) : null}
              </button>
              <button
                type="button"
                onClick={toggleDarkMode}
                aria-label="Thème clair/sombre"
                className="p-2 rounded-xl bg-white/15 hover:bg-white/25 transition-colors cursor-pointer"
              >
                {darkModeEnabled ? <Sun className="w-5 h-5" /> : <Moon className="w-5 h-5" />}
              </button>
            </div>
          </div>

          {/* Search bar */}
          <div className="flex items-center gap-2 bg-white dark:bg-[#111827] rounded-2xl px-3.5 py-2.5 shadow-sm">
            <Search className="w-4 h-4 text-slate-400 shrink-0" />
            <input
              type="text"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder="Rechercher riz, bazin, solaire, téléphone..."
              className="flex-1 min-w-0 bg-transparent text-sm text-slate-900 dark:text-slate-100 placeholder:text-slate-400 focus:outline-none"
            />
            {searchQuery ? (
              <button
                type="button"
                onClick={() => setSearchQuery('')}
                aria-label="Effacer la recherche"
                className="p-1 text-slate-400 hover:text-slate-600 dark:hover:text-slate-200 cursor-pointer"
              >
                <X className="w-4 h-4" />
              </button>
            ) : null}
            <button
              type="button"
              onClick={handleVoiceSearch}
              aria-label="Recherche vocale"
              className={`p-1.5 rounded-xl transition-colors cursor-pointer ${
                listening
                  ? 'bg-red-500 text-white animate-pulse'
                  : 'bg-[#CCFBF1] dark:bg-[#134E4A] text-[#0F766E] dark:text-[#2DD4BF]'
              }`}
            >
              <Mic className="w-4 h-4" />
            </button>
          </div>
        </header>

        <main className="px-4 py-4 space-y-4">
          {/* Golden Premium CTA banner */}
          <PremiumGoldCtaBanner onClick={() => setShowPremiumSheet(true)} />

          {/* Global Announcement Banner */}
          {announcement.isActive && announcement.message ? (
            <div className="rounded-2xl bg-[#FFFBEB] dark:bg-amber-950/40 border border-amber-200 dark:border-amber-800/60 px-3.5 py-2.5 flex items-start gap-2.5">
              <Megaphone className="w-4 h-4 text-[#D97706] dark:text-[#FBBF24] shrink-0 mt-0.5" />
              <p className="text-xs font-medium text-amber-900 dark:text-amber-100 leading-snug">
                {announcement.message}
              </p>
            </div>
          ) : null}

          {/* Promo Banner Carousel */}
          <div className="flex gap-3 overflow-x-auto no-scrollbar pb-1 -mx-4 px-4">
            <button
              type="button"
              onClick={() => setSelectedRoleFilter('wholesaler')}
              className="min-w-[235px] text-left rounded-2xl p-4 bg-gradient-to-br from-[#0F766E] to-[#134E4A] text-white shrink-0 cursor-pointer hover:brightness-105 transition-all"
            >
              <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded-full bg-white/15 text-[10px] font-bold">
                <Sparkles className="w-3 h-3" /> B2B DIRECT
              </span>
              <div className="font-display font-bold text-sm mt-2">Grossistes Vérifiés</div>
              <div className="text-[11px] text-[#CCFBF1] mt-0.5">
                Tarifs cartons & palettes dès 3 unités
              </div>
            </button>

            <button
              type="button"
              onClick={() => setOnlyPromos(true)}
              className="min-w-[235px] text-left rounded-2xl p-4 bg-gradient-to-br from-[#DC2626] to-[#991B1B] text-white shrink-0 cursor-pointer hover:brightness-105 transition-all"
            >
              <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded-full bg-white/15 text-[10px] font-bold">
                <Flame className="w-3 h-3" /> ARRIVAGES DU JOUR
              </span>
              <div className="font-display font-bold text-sm mt-2">Promos Flash</div>
              <div className="text-[11px] text-red-100 mt-0.5">
                Réductions immédiates sur stocks limités
              </div>
            </button>

            <button
              type="button"
              onClick={() => setActiveTab('requests')}
              className="min-w-[235px] text-left rounded-2xl p-4 bg-gradient-to-br from-[#D97706] to-[#92400E] text-white shrink-0 cursor-pointer hover:brightness-105 transition-all"
            >
              <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded-full bg-white/15 text-[10px] font-bold">
                <Tag className="w-3 h-3" /> DEVIS EXPRESS
              </span>
              <div className="font-display font-bold text-sm mt-2">Publier une demande</div>
              <div className="text-[11px] text-amber-100 mt-0.5">
                Recevez des propositions sur WhatsApp
              </div>
            </button>
          </div>

          {/* Quick city filter chips */}
          <div className="flex gap-2 overflow-x-auto no-scrollbar -mx-4 px-4">
            {BURKINA_CITIES.map((city) => {
              const active = selectedCity === city;
              const label = city === 'Tout le Burkina' ? 'Toutes' : city;
              return (
                <button
                  key={city}
                  type="button"
                  onClick={() => setSelectedCity(city)}
                  className={`px-3.5 py-1.5 rounded-full text-xs font-semibold whitespace-nowrap shrink-0 cursor-pointer transition-colors border ${
                    active
                      ? 'bg-[#0F766E] border-[#0F766E] text-white'
                      : 'bg-white dark:bg-[#111827] border-slate-200 dark:border-slate-800 text-slate-600 dark:text-slate-300'
                  }`}
                >
                  {label}
                </button>
              );
            })}
          </div>

          {/* Category chips */}
          <div className="flex gap-2 overflow-x-auto no-scrollbar -mx-4 px-4">
            {CATEGORIES.map((cat) => {
              const active = selectedCategory === cat;
              return (
                <button
                  key={cat}
                  type="button"
                  onClick={() => setSelectedCategory(cat)}
                  className={`px-3.5 py-1.5 rounded-xl text-xs font-semibold whitespace-nowrap shrink-0 cursor-pointer transition-colors ${
                    active
                      ? 'bg-[#CCFBF1] dark:bg-[#134E4A] text-[#0F766E] dark:text-[#CCFBF1] ring-1 ring-[#0F766E]/40'
                      : 'bg-slate-100 dark:bg-slate-800/80 text-slate-700 dark:text-slate-300 hover:bg-slate-200 dark:hover:bg-slate-700'
                  }`}
                >
                  {cat}
                </button>
              );
            })}
          </div>

          {/* Role & Smart filter chips */}
          <div className="space-y-2">
            <div className="flex gap-2 overflow-x-auto no-scrollbar -mx-4 px-4">
              {ROLE_FILTERS.map((rf) => {
                const active = selectedRoleFilter === rf.value;
                return (
                  <button
                    key={rf.value}
                    type="button"
                    onClick={() => setSelectedRoleFilter(rf.value)}
                    className={`px-3 py-1.5 rounded-lg text-[11px] font-bold whitespace-nowrap shrink-0 cursor-pointer transition-colors ${
                      active
                        ? 'bg-slate-900 dark:bg-white text-white dark:text-slate-900'
                        : 'bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 text-slate-600 dark:text-slate-300'
                    }`}
                  >
                    {rf.label}
                  </button>
                );
              })}

              <button
                type="button"
                onClick={() => setOnlyWholesale(!onlyWholesale)}
                className={`inline-flex items-center gap-1 px-3 py-1.5 rounded-lg text-[11px] font-bold whitespace-nowrap shrink-0 cursor-pointer border transition-colors ${
                  onlyWholesale
                    ? 'bg-[#FEF3C7] border-[#D97706] text-[#B45309]'
                    : 'bg-white dark:bg-[#111827] border-slate-200 dark:border-slate-800 text-slate-600 dark:text-slate-300'
                }`}
              >
                <Package className="w-3.5 h-3.5" />
                Prix Grossistes
              </button>

              <button
                type="button"
                onClick={() => setOnlyPromos(!onlyPromos)}
                className={`inline-flex items-center gap-1 px-3 py-1.5 rounded-lg text-[11px] font-bold whitespace-nowrap shrink-0 cursor-pointer border transition-colors ${
                  onlyPromos
                    ? 'bg-[#FEE2E2] border-[#DC2626] text-[#DC2626]'
                    : 'bg-white dark:bg-[#111827] border-slate-200 dark:border-slate-800 text-slate-600 dark:text-slate-300'
                }`}
              >
                <Flame className="w-3.5 h-3.5" />
                Promos Flash
              </button>

              <button
                type="button"
                onClick={() => setOnlyCod(!onlyCod)}
                className={`inline-flex items-center gap-1 px-3 py-1.5 rounded-lg text-[11px] font-bold whitespace-nowrap shrink-0 cursor-pointer border transition-colors ${
                  onlyCod
                    ? 'bg-[#DCFCE7] border-[#15803D] text-[#15803D]'
                    : 'bg-white dark:bg-[#111827] border-slate-200 dark:border-slate-800 text-slate-600 dark:text-slate-300'
                }`}
              >
                <Truck className="w-3.5 h-3.5" />
                Paiement livraison
              </button>
            </div>

            <div className="flex items-center justify-between text-xs px-0.5">
              <span className="font-semibold text-slate-600 dark:text-slate-400">
                {visibleProducts.length} annonce{visibleProducts.length > 1 ? 's' : ''}
              </span>
              {hasActiveFilters ? (
                <button
                  type="button"
                  onClick={resetCatalogFilters}
                  className="font-bold text-[#0F766E] dark:text-[#2DD4BF] hover:underline cursor-pointer"
                >
                  Réinitialiser les filtres
                </button>
              ) : null}
            </div>
          </div>

          {/* Recently Viewed row */}
          {recentlyViewedProducts.length > 0 && !searchQuery ? (
            <section className="space-y-2">
              <h2 className="font-display font-bold text-sm text-slate-900 dark:text-slate-100">
                Vus récemment
              </h2>
              <div className="flex gap-2.5 overflow-x-auto no-scrollbar -mx-4 px-4">
                {recentlyViewedProducts.map((p) => (
                  <button
                    key={p.id}
                    type="button"
                    onClick={() => openProductDetail(p.id)}
                    className="w-32 shrink-0 text-left rounded-2xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 overflow-hidden cursor-pointer hover:border-[#0F766E] transition-colors"
                  >
                    <div className="h-20 w-full overflow-hidden">
                      <ProductImage src={p.imageUrl} alt={p.title} className="w-full h-full" />
                    </div>
                    <div className="p-2">
                      <div className="text-[11px] font-semibold text-slate-800 dark:text-slate-200 truncate">
                        {p.title}
                      </div>
                      <div className="text-[11px] font-bold text-[#0F766E] dark:text-[#2DD4BF] mt-0.5">
                        {formatFcfa(p.unitPrice)}
                      </div>
                    </div>
                  </button>
                ))}
              </div>
            </section>
          ) : null}

          {/* 2-Column Bento Product Grid */}
          {visibleProducts.length === 0 ? (
            <div className="rounded-3xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 p-8 text-center">
              <Package className="w-10 h-10 text-slate-300 dark:text-slate-600 mx-auto mb-2.5" />
              <h3 className="font-display font-bold text-base text-slate-900 dark:text-slate-100">
                Aucun produit trouvé
              </h3>
              <p className="text-xs text-slate-500 dark:text-slate-400 mt-1 max-w-xs mx-auto">
                Essayez une autre ville, catégorie ou élargissez votre recherche.
              </p>
              <button
                type="button"
                onClick={resetCatalogFilters}
                className="mt-4 px-4 py-2 rounded-xl bg-[#0F766E] text-white text-xs font-bold cursor-pointer hover:bg-[#115E59]"
              >
                Voir tout le catalogue
              </button>
            </div>
          ) : (
            <div className="grid grid-cols-2 gap-3">
              {visibleProducts.map((product) => {
                const seller = getUserById(product.sellerId);
                const stats = getSellerStats(product.sellerId);
                const discount = getDiscountPercent(product);
                const fav = isFavorite(product.id);
                const outOfStock = !product.isActive || product.stockQty <= 0;

                return (
                  <article
                    key={product.id}
                    className="group rounded-2xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 overflow-hidden shadow-xs hover:shadow-md transition-shadow flex flex-col"
                  >
                    <div
                      onClick={() => openProductDetail(product.id)}
                      className="relative aspect-square overflow-hidden bg-slate-100 dark:bg-slate-800 cursor-pointer"
                    >
                      <ProductImage
                        src={product.imageUrl}
                        alt={product.title}
                        className={`w-full h-full group-hover:scale-105 transition-transform duration-300 ${
                          outOfStock ? 'opacity-50 grayscale' : ''
                        }`}
                      />

                      {/* Badges top-left */}
                      <div className="absolute top-2 left-2 flex flex-col gap-1 items-start">
                        {discount ? (
                          <span className="px-2 py-0.5 rounded-full bg-[#DC2626] text-white text-[10px] font-extrabold shadow-xs">
                            -{discount}%
                          </span>
                        ) : null}
                        {outOfStock ? (
                          <span className="px-2 py-0.5 rounded-full bg-slate-900/85 text-white text-[10px] font-bold">
                            Épuisé
                          </span>
                        ) : null}
                      </div>

                      {/* Favorite button */}
                      <button
                        type="button"
                        onClick={(e) => {
                          e.stopPropagation();
                          toggleFavorite(product.id);
                        }}
                        aria-label={fav ? 'Retirer des favoris' : 'Ajouter aux favoris'}
                        className="absolute top-2 right-2 w-8 h-8 rounded-full bg-white/90 dark:bg-slate-900/85 flex items-center justify-center shadow-xs cursor-pointer hover:scale-105 transition-transform"
                      >
                        <Heart
                          className={`w-4 h-4 ${
                            fav ? 'fill-[#DC2626] text-[#DC2626]' : 'text-slate-600 dark:text-slate-300'
                          }`}
                        />
                      </button>

                      {/* City chip bottom-left */}
                      <span className="absolute bottom-2 left-2 inline-flex items-center gap-0.5 px-2 py-0.5 rounded-full bg-black/55 backdrop-blur-xs text-white text-[10px] font-semibold">
                        <MapPin className="w-2.5 h-2.5" />
                        {product.city}
                      </span>
                    </div>

                    <div
                      onClick={() => openProductDetail(product.id)}
                      className="p-3 flex-1 flex flex-col cursor-pointer"
                    >
                      <div className="flex items-center justify-between gap-1 mb-1">
                        {seller ? <RoleBadge role={seller.role} compact /> : <span />}
                        {stats.averageRating > 0 ? (
                          <StarRatingBadge rating={stats.averageRating} size="sm" />
                        ) : null}
                      </div>

                      <h3 className="font-display font-bold text-[13px] text-slate-900 dark:text-slate-100 leading-snug line-clamp-2">
                        {product.title}
                      </h3>

                      <div className="mt-auto pt-2 space-y-1">
                        <div className="flex items-baseline gap-1.5 flex-wrap">
                          <span className="font-display font-extrabold text-sm text-[#0F766E] dark:text-[#2DD4BF]">
                            {formatFcfa(product.unitPrice)}
                          </span>
                          {product.originalPrice && product.originalPrice > product.unitPrice ? (
                            <span className="text-[10px] text-slate-400 line-through">
                              {formatFcfa(product.originalPrice)}
                            </span>
                          ) : null}
                        </div>

                        {product.wholesalePrice && product.wholesalePrice > 0 ? (
                          <div className="inline-flex items-center gap-1 px-2 py-0.5 rounded-lg bg-[#FEF3C7] dark:bg-amber-900/40 text-[#B45309] dark:text-amber-300 text-[10px] font-bold">
                            Gros : {formatFcfa(product.wholesalePrice)} ({product.moq}+)
                          </div>
                        ) : null}

                        <div className="flex items-center justify-between gap-1 pt-1 text-[10px] text-slate-500 dark:text-slate-400">
                          <span className="truncate font-medium">{seller?.fullName || 'Vendeur'}</span>
                          {seller?.isVerified ? <VerifiedBadge /> : null}
                        </div>
                      </div>
                    </div>
                  </article>
                );
              })}
            </div>
          )}
        </main>
      </div>

      {/* City Selector Modal */}
      {showCityModal ? (
        <div className="fixed inset-0 z-[90] bg-black/60 backdrop-blur-xs flex items-end sm:items-center justify-center p-0 sm:p-4">
          <div className="animate-fade-up w-full sm:max-w-sm rounded-t-3xl sm:rounded-3xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 p-5 shadow-2xl">
            <div className="flex items-center justify-between mb-3">
              <h3 className="font-display font-bold text-base text-slate-900 dark:text-slate-100">
                Choisir une ville
              </h3>
              <button
                type="button"
                onClick={() => setShowCityModal(false)}
                className="p-1.5 rounded-full hover:bg-slate-100 dark:hover:bg-slate-800 cursor-pointer"
              >
                <X className="w-5 h-5 text-slate-500" />
              </button>
            </div>
            <div className="space-y-1 max-h-80 overflow-y-auto">
              {BURKINA_CITIES.map((city) => {
                const active = selectedCity === city;
                return (
                  <button
                    key={city}
                    type="button"
                    onClick={() => {
                      setSelectedCity(city);
                      setShowCityModal(false);
                    }}
                    className={`w-full flex items-center justify-between px-3.5 py-2.5 rounded-xl text-sm font-semibold cursor-pointer transition-colors ${
                      active
                        ? 'bg-[#CCFBF1] dark:bg-[#134E4A] text-[#0F766E] dark:text-[#CCFBF1]'
                        : 'text-slate-700 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800'
                    }`}
                  >
                    <span>{city}</span>
                    {active ? <Check className="w-4 h-4" /> : null}
                  </button>
                );
              })}
            </div>
          </div>
        </div>
      ) : null}
    </div>
  );
};
