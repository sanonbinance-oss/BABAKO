import React, { useMemo, useState } from 'react';
import {
  ClipboardList,
  MessageCircle,
  ShieldCheck,
  ShoppingCart,
  Trash2,
} from 'lucide-react';
import { useStore } from '../context/StoreContext';
import { buildWhatsappUrl, formatFcfa, getEffectiveUnitPrice } from '../utils/format';
import { SUPPORT_WHATSAPP_RAW } from '../constants';
import { ProductImage, QuantityStepper } from '../components/Common';
import type { Order } from '../types';

export const CartScreen: React.FC = () => {
  const {
    cartItems,
    getProductById,
    getUserById,
    updateCartQuantity,
    removeFromCart,
    checkoutCart,
    setShowOrders,
    setActiveTab,
    openProductDetail,
  } = useStore();

  const [paymentMethod, setPaymentMethod] = useState<Order['paymentMethod']>('Orange Money');

  const enrichedItems = useMemo(
    () =>
      cartItems
        .map((item) => {
          const product = getProductById(item.productId);
          if (!product) return null;
          const pricing = getEffectiveUnitPrice(product, item.quantity);
          return {
            ...item,
            product,
            unitPriceApplied: pricing.price,
            isWholesale: pricing.isWholesale,
            lineTotal: pricing.price * item.quantity,
            seller: getUserById(product.sellerId),
          };
        })
        .filter((x): x is NonNullable<typeof x> => Boolean(x)),
    [cartItems, getProductById, getUserById]
  );

  const totalAmount = enrichedItems.reduce((sum, i) => sum + i.lineTotal, 0);
  const totalCount = enrichedItems.reduce((sum, i) => sum + i.quantity, 0);

  const whatsappSummaryUrl = useMemo(() => {
    const lines = enrichedItems.map(
      (i) =>
        `• ${i.quantity}x ${i.product.title} (${formatFcfa(i.unitPriceApplied)}${
          i.isWholesale ? ' GROS' : ''
        }) = ${formatFcfa(i.lineTotal)}`
    );
    const firstSellerPhone = enrichedItems[0]?.seller?.phone || `+${SUPPORT_WHATSAPP_RAW}`;
    const msg = `Bonjour, je souhaite passer commande sur BABAKO :\n${lines.join(
      '\n'
    )}\n\nTotal estimé : ${formatFcfa(totalAmount)}\nMode : ${paymentMethod}`;
    return buildWhatsappUrl(firstSellerPhone, msg);
  }, [enrichedItems, totalAmount, paymentMethod]);

  const handleCheckout = () => {
    const res = checkoutCart(paymentMethod);
    if (res.ok) {
      setShowOrders(true);
    }
  };

  return (
    <div className="min-h-screen bg-[#F8F9FA] dark:bg-[#0B1220] pb-48">
      <div className="max-w-3xl mx-auto">
        <header className="bg-gradient-to-br from-[#0F766E] via-[#115E59] to-[#134E4A] text-white px-4 pt-5 pb-5 rounded-b-[1.75rem] shadow-md sticky top-0 z-30">
          <div className="flex items-center justify-between gap-2">
            <div>
              <h1 className="font-display font-extrabold text-xl leading-none">Mon panier</h1>
              <p className="text-[11px] text-[#CCFBF1] mt-1">
                {totalCount} article{totalCount > 1 ? 's' : ''} • Tarif gros appliqué automatiquement
              </p>
            </div>
            <button
              type="button"
              onClick={() => setShowOrders(true)}
              className="inline-flex items-center gap-1.5 px-3 py-2 rounded-xl bg-white/15 hover:bg-white/25 text-xs font-bold cursor-pointer transition-colors whitespace-nowrap shrink-0"
            >
              <ClipboardList className="w-4 h-4" />
              Commandes
            </button>
          </div>
        </header>

        <main className="px-4 py-4 space-y-3">
          {enrichedItems.length === 0 ? (
            <div className="rounded-3xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 p-8 text-center mt-4">
              <ShoppingCart className="w-12 h-12 text-slate-300 dark:text-slate-600 mx-auto mb-3" />
              <h2 className="font-display font-bold text-base text-slate-900 dark:text-slate-100">
                Votre panier est vide
              </h2>
              <p className="text-xs text-slate-500 dark:text-slate-400 mt-1 max-w-xs mx-auto">
                Ajoutez des produits pour calculer automatiquement vos remises de gros.
              </p>
              <button
                type="button"
                onClick={() => setActiveTab('catalog')}
                className="mt-4 px-5 py-2.5 rounded-xl bg-[#0F766E] text-white text-xs font-bold cursor-pointer hover:bg-[#115E59]"
              >
                Explorer le catalogue
              </button>
            </div>
          ) : (
            <>
              {enrichedItems.map((item) => (
                <div
                  key={item.productId}
                  className="rounded-2xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 p-3 flex gap-3 shadow-xs"
                >
                  <button
                    type="button"
                    onClick={() => openProductDetail(item.product.id)}
                    className="w-20 h-20 rounded-xl overflow-hidden bg-slate-100 dark:bg-slate-800 shrink-0 cursor-pointer"
                  >
                    <ProductImage
                      src={item.product.imageUrl}
                      alt={item.product.title}
                      className="w-full h-full"
                    />
                  </button>

                  <div className="flex-1 min-w-0 flex flex-col justify-between">
                    <div className="flex items-start justify-between gap-2">
                      <div className="min-w-0">
                        <h3 className="font-display font-bold text-xs sm:text-sm text-slate-900 dark:text-slate-100 line-clamp-2 leading-snug">
                          {item.product.title}
                        </h3>
                        <div className="flex items-center gap-1.5 mt-1 flex-wrap">
                          <span className="text-xs font-extrabold text-[#0F766E] dark:text-[#2DD4BF]">
                            {formatFcfa(item.unitPriceApplied)}
                          </span>
                          {item.isWholesale ? (
                            <span className="px-1.5 py-0.5 rounded-md bg-[#FEF3C7] text-[#B45309] text-[10px] font-extrabold">
                              GROS
                            </span>
                          ) : item.product.wholesalePrice ? (
                            <span className="text-[10px] text-slate-400">
                              Gros dès {item.product.moq}
                            </span>
                          ) : null}
                        </div>
                      </div>
                      <button
                        type="button"
                        onClick={() => removeFromCart(item.productId)}
                        aria-label="Retirer du panier"
                        className="p-1.5 rounded-lg text-slate-400 hover:text-red-500 hover:bg-red-50 dark:hover:bg-red-900/30 cursor-pointer shrink-0"
                      >
                        <Trash2 className="w-4 h-4" />
                      </button>
                    </div>

                    <div className="flex items-center justify-between mt-2">
                      <QuantityStepper
                        size="sm"
                        value={item.quantity}
                        min={1}
                        max={Math.max(1, item.product.stockQty)}
                        onChange={(q) => updateCartQuantity(item.productId, q)}
                      />
                      <span className="font-display font-extrabold text-sm text-slate-900 dark:text-slate-100">
                        {formatFcfa(item.lineTotal)}
                      </span>
                    </div>
                  </div>
                </div>
              ))}

              {/* Payment Method Card */}
              <div className="rounded-2xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 p-4 space-y-2.5">
                <div className="text-xs font-bold text-slate-800 dark:text-slate-200 flex items-center gap-1.5">
                  <ShieldCheck className="w-4 h-4 text-[#0F766E] dark:text-[#2DD4BF]" />
                  Mode de règlement (Escrow simulé localement)
                </div>
                <div className="grid grid-cols-3 gap-2">
                  {(['Orange Money', 'Wave', 'WhatsApp / Livraison'] as const).map((m) => (
                    <button
                      key={m}
                      type="button"
                      onClick={() => setPaymentMethod(m)}
                      className={`py-2 px-2 rounded-xl border text-[11px] font-bold cursor-pointer transition-colors ${
                        paymentMethod === m
                          ? 'border-[#0F766E] bg-[#CCFBF1]/60 dark:bg-[#134E4A] text-[#0F766E] dark:text-[#CCFBF1]'
                          : 'border-slate-200 dark:border-slate-700 text-slate-600 dark:text-slate-300'
                      }`}
                    >
                      {m === 'WhatsApp / Livraison' ? 'Livraison' : m}
                    </button>
                  ))}
                </div>
              </div>
            </>
          )}
        </main>
      </div>

      {/* Bottom Summary Bar */}
      {enrichedItems.length > 0 ? (
        <div className="fixed bottom-16 left-0 right-0 z-30 bg-white/95 dark:bg-[#111827]/95 backdrop-blur-md border-t border-slate-200 dark:border-slate-800 shadow-[0_-4px_20px_rgba(0,0,0,0.06)]">
          <div className="max-w-3xl mx-auto px-4 py-3 space-y-2.5">
            <div className="flex items-center justify-between">
              <span className="text-xs font-semibold text-slate-600 dark:text-slate-400">
                Total ({totalCount} article{totalCount > 1 ? 's' : ''})
              </span>
              <span className="font-display font-extrabold text-lg text-[#0F766E] dark:text-[#2DD4BF]">
                {formatFcfa(totalAmount)}
              </span>
            </div>
            <div className="grid grid-cols-2 gap-2.5">
              <a
                href={whatsappSummaryUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="flex items-center justify-center gap-1.5 py-2.5 px-3 rounded-xl bg-[#25D366] text-[#052E16] font-extrabold text-xs hover:brightness-95 transition-all whitespace-nowrap"
              >
                <MessageCircle className="w-4 h-4" />
                Commander WhatsApp
              </a>
              <button
                type="button"
                onClick={handleCheckout}
                className="py-2.5 px-3 rounded-xl bg-[#0F766E] hover:bg-[#115E59] text-white font-display font-bold text-xs transition-colors cursor-pointer whitespace-nowrap"
              >
                Enregistrer la commande
              </button>
            </div>
          </div>
        </div>
      ) : null}
    </div>
  );
};
