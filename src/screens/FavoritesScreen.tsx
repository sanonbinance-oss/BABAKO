import React from 'react';
import { ArrowLeft, Heart, MapPin } from 'lucide-react';
import { useStore } from '../context/StoreContext';
import { formatFcfa, getDiscountPercent } from '../utils/format';
import { ProductImage, RoleBadge } from '../components/Common';

export const FavoritesScreen: React.FC<{ onBack: () => void }> = ({ onBack }) => {
  const {
    favoriteIds,
    products,
    getUserById,
    toggleFavorite,
    openProductDetail,
  } = useStore();

  const favProducts = favoriteIds
    .map((id) => products.find((p) => p.id === id))
    .filter((p): p is NonNullable<typeof p> => Boolean(p));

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
            <h1 className="font-display font-extrabold text-lg leading-none">Mes favoris</h1>
            <p className="text-[11px] text-[#CCFBF1] mt-0.5">
              {favProducts.length} article{favProducts.length > 1 ? 's' : ''} enregistré{favProducts.length > 1 ? 's' : ''}
            </p>
          </div>
        </header>

        <main className="px-4 py-4">
          {favProducts.length === 0 ? (
            <div className="rounded-3xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 p-8 text-center mt-4">
              <Heart className="w-11 h-11 text-slate-300 dark:text-slate-600 mx-auto mb-2.5" />
              <h2 className="font-display font-bold text-base text-slate-900 dark:text-slate-100">
                Aucun favori pour l’instant
              </h2>
              <p className="text-xs text-slate-500 dark:text-slate-400 mt-1">
                Touchez le cœur sur un produit pour le retrouver rapidement ici.
              </p>
            </div>
          ) : (
            <div className="grid grid-cols-2 gap-3">
              {favProducts.map((product) => {
                const seller = getUserById(product.sellerId);
                const discount = getDiscountPercent(product);
                return (
                  <article
                    key={product.id}
                    className="rounded-2xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 overflow-hidden shadow-xs"
                  >
                    <div
                      onClick={() => openProductDetail(product.id)}
                      className="relative aspect-square bg-slate-100 dark:bg-slate-800 cursor-pointer"
                    >
                      <ProductImage src={product.imageUrl} alt={product.title} className="w-full h-full" />
                      {discount ? (
                        <span className="absolute top-2 left-2 px-2 py-0.5 rounded-full bg-[#DC2626] text-white text-[10px] font-extrabold">
                          -{discount}%
                        </span>
                      ) : null}
                      <button
                        type="button"
                        onClick={(e) => {
                          e.stopPropagation();
                          toggleFavorite(product.id);
                        }}
                        aria-label="Retirer des favoris"
                        className="absolute top-2 right-2 w-8 h-8 rounded-full bg-white/90 dark:bg-slate-900/90 flex items-center justify-center cursor-pointer"
                      >
                        <Heart className="w-4 h-4 fill-[#DC2626] text-[#DC2626]" />
                      </button>
                    </div>
                    <div
                      onClick={() => openProductDetail(product.id)}
                      className="p-3 space-y-1 cursor-pointer"
                    >
                      {seller ? <RoleBadge role={seller.role} compact /> : null}
                      <h3 className="font-display font-bold text-xs text-slate-900 dark:text-slate-100 line-clamp-2">
                        {product.title}
                      </h3>
                      <div className="font-display font-extrabold text-sm text-[#0F766E] dark:text-[#2DD4BF]">
                        {formatFcfa(product.unitPrice)}
                      </div>
                      <div className="flex items-center gap-1 text-[10px] text-slate-500">
                        <MapPin className="w-3 h-3" />
                        {product.city}
                      </div>
                    </div>
                  </article>
                );
              })}
            </div>
          )}
        </main>
      </div>
    </div>
  );
};
