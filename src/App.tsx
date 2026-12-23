import React, { useState } from 'react';
import { useStore } from './context/StoreContext';
import { SplashIntroScreen } from './screens/SplashIntroScreen';
import { GuestOnboardingScreen } from './screens/GuestOnboardingScreen';
import { CatalogScreen } from './screens/CatalogScreen';
import { BuyRequestsScreen } from './screens/BuyRequestsScreen';
import { CartScreen } from './screens/CartScreen';
import { AccountScreen } from './screens/AccountScreen';
import { ProductDetailScreen } from './screens/ProductDetailScreen';
import { SellerStoreScreen } from './screens/SellerStoreScreen';
import { FavoritesScreen } from './screens/FavoritesScreen';
import { OrdersScreen } from './screens/OrdersScreen';
import { PremiumSubscriptionScreen } from './screens/PremiumSubscriptionScreen';
import { AdminConsoleScreen } from './screens/AdminConsoleScreen';
import { FiveTabBar } from './components/FiveTabBar';
import { ProductFormModal } from './components/Common';
import { ToastStack } from './components/Toast';

export default function App() {
  const {
    currentUser,
    activeTab,
    selectedProductId,
    closeProductDetail,
    selectedSellerId,
    closeSellerStore,
    showFavorites,
    setShowFavorites,
    showOrders,
    setShowOrders,
    showPremiumSheet,
    setShowPremiumSheet,
    showAdminConsole,
    setShowAdminConsole,
    showPublishModal,
    editingProduct,
    closePublishModal,
  } = useStore();

  const [showSplash, setShowSplash] = useState(true);

  if (showSplash) {
    return <SplashIntroScreen onFinish={() => setShowSplash(false)} />;
  }

  return (
    <>
      {!currentUser ? (
        <GuestOnboardingScreen />
      ) : (
        <div className="min-h-screen bg-[#F8F9FA] dark:bg-[#0B1220]">
          {activeTab === 'catalog' ? <CatalogScreen /> : null}
          {activeTab === 'requests' ? <BuyRequestsScreen /> : null}
          {activeTab === 'cart' ? <CartScreen /> : null}
          {activeTab === 'account' ? <AccountScreen /> : null}

          <FiveTabBar />

          {/* Overlays */}
          {showFavorites ? (
            <FavoritesScreen onBack={() => setShowFavorites(false)} />
          ) : null}

          {showOrders ? (
            <OrdersScreen onBack={() => setShowOrders(false)} />
          ) : null}

          {showPremiumSheet ? (
            <PremiumSubscriptionScreen onBack={() => setShowPremiumSheet(false)} />
          ) : null}

          {showAdminConsole && currentUser.role === 'super_admin' ? (
            <AdminConsoleScreen onBack={() => setShowAdminConsole(false)} />
          ) : null}

          {selectedSellerId ? (
            <SellerStoreScreen
              sellerId={selectedSellerId}
              onBack={closeSellerStore}
            />
          ) : null}

          {selectedProductId ? (
            <ProductDetailScreen
              productId={selectedProductId}
              onClose={closeProductDetail}
            />
          ) : null}

          <ProductFormModal
            open={showPublishModal}
            editingProduct={editingProduct}
            onClose={closePublishModal}
          />
        </div>
      )}

      <ToastStack />
    </>
  );
}
