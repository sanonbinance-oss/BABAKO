import React from 'react';
import { Home, FileSearch, Plus, ShoppingCart, Store, User } from 'lucide-react';
import { useStore } from '../context/StoreContext';
import { isSellerRole } from '../utils/format';

export const FiveTabBar: React.FC = () => {
  const { activeTab, setActiveTab, openPublishModal, cartItems, currentUser } = useStore();
  const cartCount = cartItems.reduce((sum, i) => sum + i.quantity, 0);
  const sellerMode = currentUser ? isSellerRole(currentUser.role) : false;

  const TabBtn: React.FC<{
    active: boolean;
    label: string;
    onClick: () => void;
    icon: React.ReactNode;
    badge?: number;
  }> = ({ active, label, onClick, icon, badge }) => (
    <button
      type="button"
      onClick={onClick}
      className={`relative flex-1 flex flex-col items-center justify-center gap-1 py-2 transition-colors cursor-pointer ${
        active
          ? 'text-[#0F766E] dark:text-[#2DD4BF]'
          : 'text-slate-500 dark:text-slate-400 hover:text-slate-800 dark:hover:text-slate-200'
      }`}
    >
      <span className="relative">
        {icon}
        {badge && badge > 0 ? (
          <span className="absolute -top-1.5 -right-2.5 min-w-[18px] h-[18px] px-1 rounded-full bg-[#D97706] text-white text-[10px] font-bold flex items-center justify-center">
            {badge > 99 ? '99+' : badge}
          </span>
        ) : null}
      </span>
      <span className={`text-[11px] leading-none whitespace-nowrap ${active ? 'font-bold' : 'font-medium'}`}>
        {label}
      </span>
    </button>
  );

  return (
    <nav
      aria-label="Navigation principale"
      className="fixed bottom-0 left-0 right-0 z-40 bg-white/95 dark:bg-[#111827]/95 backdrop-blur-md border-t border-slate-200 dark:border-slate-800"
    >
      <div className="max-w-3xl mx-auto px-2 h-16 flex items-center justify-between">
        <TabBtn
          active={activeTab === 'catalog'}
          label="Accueil"
          onClick={() => setActiveTab('catalog')}
          icon={<Home className="w-5 h-5" />}
        />
        <TabBtn
          active={activeTab === 'requests'}
          label="Demandes"
          onClick={() => setActiveTab('requests')}
          icon={<FileSearch className="w-5 h-5" />}
        />

        <div className="flex-1 flex flex-col items-center justify-center -mt-5">
          <button
            type="button"
            onClick={openPublishModal}
            aria-label="Publier une annonce"
            className="w-12 h-12 rounded-2xl bg-gradient-to-br from-[#0F766E] to-[#115E59] text-white shadow-lg shadow-[#0F766E]/30 flex items-center justify-center hover:scale-105 active:scale-95 transition-transform cursor-pointer border-2 border-white dark:border-[#111827]"
          >
            <Plus className="w-6 h-6 stroke-[2.5]" />
          </button>
          <span className="text-[10px] font-semibold text-[#0F766E] dark:text-[#2DD4BF] mt-0.5 whitespace-nowrap">
            Publier
          </span>
        </div>

        <TabBtn
          active={activeTab === 'cart'}
          label="Panier"
          onClick={() => setActiveTab('cart')}
          icon={<ShoppingCart className="w-5 h-5" />}
          badge={cartCount}
        />
        <TabBtn
          active={activeTab === 'account'}
          label={sellerMode ? 'Boutique' : 'Compte'}
          onClick={() => setActiveTab('account')}
          icon={sellerMode ? <Store className="w-5 h-5" /> : <User className="w-5 h-5" />}
        />
      </div>
    </nav>
  );
};
