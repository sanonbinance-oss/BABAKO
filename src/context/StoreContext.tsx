import React, { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import type {
  ActivationCode,
  AdminLog,
  Announcement,
  AppTab,
  BuyRequest,
  CartItem,
  GuestTab,
  Order,
  Product,
  SellerStats,
  SubscriptionPlanId,
  SubscriptionRequest,
  ToastMessage,
  User,
  UserRole,
  VendorReview,
} from '../types';
import {
  COMMISSION_RATE,
  OFFICIAL_PLANS,
  STORAGE_KEY,
  TRIAL_DURATION_DAYS,
} from '../constants';
import {
  SEED_ACTIVATION_CODES,
  SEED_ADMIN_LOGS,
  SEED_ANNOUNCEMENT,
  SEED_BUY_REQUESTS,
  SEED_ORDERS,
  SEED_PRODUCTS,
  SEED_REVIEWS,
  SEED_SUBSCRIPTION_REQUESTS,
  SEED_USERS,
} from '../data/seed';
import {
  generateId,
  generatePin4,
  generateVoucherCode,
  getEffectiveUnitPrice,
  getUserProductLimit,
  isSellerRole,
  normalizeBurkinaPhone,
} from '../utils/format';

interface PersistedState {
  users: User[];
  currentUserId: string | null;
  products: Product[];
  cartItems: CartItem[];
  orders: Order[];
  buyRequests: BuyRequest[];
  vendorReviews: VendorReview[];
  activationCodes: ActivationCode[];
  subscriptionRequests: SubscriptionRequest[];
  adminLogs: AdminLog[];
  announcement: Announcement;
  favoriteIds: string[];
  recentlyViewedIds: string[];
  darkModeEnabled: boolean;
}

const DEFAULT_PERSISTED_STATE: PersistedState = {
  users: SEED_USERS,
  currentUserId: null,
  products: SEED_PRODUCTS,
  cartItems: [],
  orders: SEED_ORDERS,
  buyRequests: SEED_BUY_REQUESTS,
  vendorReviews: SEED_REVIEWS,
  activationCodes: SEED_ACTIVATION_CODES,
  subscriptionRequests: SEED_SUBSCRIPTION_REQUESTS,
  adminLogs: SEED_ADMIN_LOGS,
  announcement: SEED_ANNOUNCEMENT,
  favoriteIds: [],
  recentlyViewedIds: [],
  darkModeEnabled: false,
};

function loadInitialState(): PersistedState {
  try {
    const raw = window.localStorage.getItem(STORAGE_KEY);
    if (!raw) return DEFAULT_PERSISTED_STATE;
    const parsed = JSON.parse(raw) as Partial<PersistedState>;
    return {
      ...DEFAULT_PERSISTED_STATE,
      ...parsed,
      users: Array.isArray(parsed.users) && parsed.users.length > 0 ? parsed.users : SEED_USERS,
      products: Array.isArray(parsed.products) ? parsed.products : SEED_PRODUCTS,
      cartItems: Array.isArray(parsed.cartItems) ? parsed.cartItems : [],
      orders: Array.isArray(parsed.orders) ? parsed.orders : SEED_ORDERS,
      buyRequests: Array.isArray(parsed.buyRequests) ? parsed.buyRequests : SEED_BUY_REQUESTS,
      vendorReviews: Array.isArray(parsed.vendorReviews) ? parsed.vendorReviews : SEED_REVIEWS,
      activationCodes: Array.isArray(parsed.activationCodes) ? parsed.activationCodes : SEED_ACTIVATION_CODES,
      subscriptionRequests: Array.isArray(parsed.subscriptionRequests)
        ? parsed.subscriptionRequests
        : SEED_SUBSCRIPTION_REQUESTS,
      adminLogs: Array.isArray(parsed.adminLogs) ? parsed.adminLogs : SEED_ADMIN_LOGS,
      announcement: parsed.announcement || SEED_ANNOUNCEMENT,
      favoriteIds: Array.isArray(parsed.favoriteIds) ? parsed.favoriteIds : [],
      recentlyViewedIds: Array.isArray(parsed.recentlyViewedIds) ? parsed.recentlyViewedIds : [],
      darkModeEnabled: Boolean(parsed.darkModeEnabled),
    };
  } catch {
    return DEFAULT_PERSISTED_STATE;
  }
}

export interface ProductInput {
  title: string;
  description: string;
  category: string;
  city: string;
  unitPrice: number;
  originalPrice: number | null;
  wholesalePrice: number | null;
  moq: number;
  stockQty: number;
  imageUrl: string;
  cashOnDelivery: boolean;
}

export interface AuthResult {
  ok: boolean;
  error?: string;
}

interface StoreContextValue {
  // State
  users: User[];
  currentUser: User | null;
  products: Product[];
  cartItems: CartItem[];
  orders: Order[];
  buyRequests: BuyRequest[];
  vendorReviews: VendorReview[];
  activationCodes: ActivationCode[];
  subscriptionRequests: SubscriptionRequest[];
  adminLogs: AdminLog[];
  announcement: Announcement;
  favoriteIds: string[];
  recentlyViewedIds: string[];
  darkModeEnabled: boolean;
  toasts: ToastMessage[];

  // UI Navigation State
  activeTab: AppTab;
  setActiveTab: (tab: AppTab) => void;
  guestTab: GuestTab;
  setGuestTab: (tab: GuestTab) => void;
  selectedProductId: string | null;
  openProductDetail: (productId: string) => void;
  closeProductDetail: () => void;
  selectedSellerId: string | null;
  openSellerStore: (sellerId: string) => void;
  closeSellerStore: () => void;
  showFavorites: boolean;
  setShowFavorites: (open: boolean) => void;
  showOrders: boolean;
  setShowOrders: (open: boolean) => void;
  showPremiumSheet: boolean;
  setShowPremiumSheet: (open: boolean) => void;
  showAdminConsole: boolean;
  setShowAdminConsole: (open: boolean) => void;
  showPublishModal: boolean;
  openPublishModal: () => void;
  closePublishModal: () => void;
  editingProduct: Product | null;
  openEditProductModal: (product: Product) => void;

  // Filters
  selectedCity: string;
  setSelectedCity: (city: string) => void;
  selectedCategory: string;
  setSelectedCategory: (cat: string) => void;
  selectedRoleFilter: 'all' | UserRole;
  setSelectedRoleFilter: (role: 'all' | UserRole) => void;
  searchQuery: string;
  setSearchQuery: (q: string) => void;
  onlyWholesale: boolean;
  setOnlyWholesale: (v: boolean) => void;
  onlyPromos: boolean;
  setOnlyPromos: (v: boolean) => void;
  onlyCod: boolean;
  setOnlyCod: (v: boolean) => void;
  resetCatalogFilters: () => void;

  // Helpers
  showToast: (message: string, tone?: ToastMessage['tone']) => void;
  dismissToast: (id: number) => void;
  toggleDarkMode: () => void;
  getUserById: (id: string) => User | undefined;
  getProductById: (id: string) => Product | undefined;
  getSellerStats: (sellerId: string) => SellerStats;
  getSellerReviews: (sellerId: string) => VendorReview[];
  getUserProducts: (userId: string) => Product[];
  isFavorite: (productId: string) => boolean;
  toggleFavorite: (productId: string) => void;
  trackWhatsappClick: (productId: string) => void;

  // Auth
  login: (phone: string, password: string) => AuthResult;
  register: (payload: {
    fullName: string;
    phone: string;
    password: string;
    role: 'individual' | 'merchant' | 'wholesaler';
    city: string;
  }) => AuthResult;
  logout: () => void;
  deleteCurrentAccount: () => void;
  updateCurrentUserProfile: (patch: Partial<Pick<User, 'fullName' | 'city' | 'shopDescription'>>) => void;

  // Products
  createProduct: (input: ProductInput) => AuthResult;
  updateProduct: (productId: string, input: ProductInput) => AuthResult;
  toggleProductStock: (productId: string) => void;
  deleteProduct: (productId: string) => void;

  // Cart & Orders
  addToCart: (productId: string, quantity: number) => void;
  updateCartQuantity: (productId: string, quantity: number) => void;
  removeFromCart: (productId: string) => void;
  clearCart: () => void;
  checkoutCart: (paymentMethod?: Order['paymentMethod']) => { ok: boolean; count: number; error?: string };
  shipOrder: (orderId: string, shippingCompany: string, receiptUrl: string) => void;
  confirmOrderDelivery: (orderId: string, pin: string) => AuthResult;
  disputeOrder: (orderId: string, reason: string) => void;

  // Buy Requests
  createBuyRequest: (payload: {
    title: string;
    description: string;
    category: string;
    city: string;
    quantity: string;
    maxBudget: number | null;
  }) => AuthResult;
  deleteBuyRequest: (requestId: string) => void;

  // Reviews
  submitVendorReview: (vendorId: string, rating: number, comment: string) => AuthResult;

  // Subscriptions & Vouchers
  redeemActivationCode: (rawCode: string) => AuthResult;
  submitSubscriptionRequest: (payload: {
    planId: SubscriptionPlanId;
    paymentMethod: 'Orange Money' | 'Wave';
    payerPhoneOrRef: string;
  }) => AuthResult;

  // Admin actions
  adminApproveSubRequest: (requestId: string) => void;
  adminRejectSubRequest: (requestId: string, reason?: string) => void;
  adminGenerateCode: (planId: SubscriptionPlanId) => ActivationCode;
  adminDeleteCode: (codeId: string) => void;
  adminToggleSuspendUser: (userId: string) => void;
  adminExtendUserSubscription: (userId: string, days: number) => void;
  adminDeleteUser: (userId: string) => void;
  adminToggleModerateProduct: (productId: string) => void;
  adminDeleteProduct: (productId: string) => void;
  adminResolveDispute: (orderId: string, resolution: 'refund_buyer' | 'release_seller') => void;
  adminUpdateAnnouncement: (message: string, isActive: boolean) => void;
}

const StoreContext = createContext<StoreContextValue | null>(null);

export const StoreProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [state, setState] = useState<PersistedState>(() => loadInitialState());
  const [toasts, setToasts] = useState<ToastMessage[]>([]);

  // Navigation & overlays
  const [activeTab, setActiveTab] = useState<AppTab>('catalog');
  const [guestTab, setGuestTab] = useState<GuestTab>('discover');
  const [selectedProductId, setSelectedProductId] = useState<string | null>(null);
  const [selectedSellerId, setSelectedSellerId] = useState<string | null>(null);
  const [showFavorites, setShowFavorites] = useState(false);
  const [showOrders, setShowOrders] = useState(false);
  const [showPremiumSheet, setShowPremiumSheet] = useState(false);
  const [showAdminConsole, setShowAdminConsole] = useState(false);
  const [showPublishModal, setShowPublishModal] = useState(false);
  const [editingProduct, setEditingProduct] = useState<Product | null>(null);

  // Catalog filters
  const [selectedCity, setSelectedCity] = useState('Tout le Burkina');
  const [selectedCategory, setSelectedCategory] = useState('Tout');
  const [selectedRoleFilter, setSelectedRoleFilter] = useState<'all' | UserRole>('all');
  const [searchQuery, setSearchQuery] = useState('');
  const [onlyWholesale, setOnlyWholesale] = useState(false);
  const [onlyPromos, setOnlyPromos] = useState(false);
  const [onlyCod, setOnlyCod] = useState(false);

  // Persist to localStorage
  useEffect(() => {
    try {
      window.localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
    } catch {
      // Handle storage quota silently if a huge image is added
    }
  }, [state]);

  // Sync dark mode class on <html>
  useEffect(() => {
    const root = document.documentElement;
    if (state.darkModeEnabled) {
      root.classList.add('dark');
    } else {
      root.classList.remove('dark');
    }
  }, [state.darkModeEnabled]);

  const showToast = useCallback((message: string, tone: ToastMessage['tone'] = 'info') => {
    const id = Date.now() + Math.floor(Math.random() * 1000);
    setToasts((prev) => [...prev.slice(-2), { id, message, tone }]);
    window.setTimeout(() => {
      setToasts((prev) => prev.filter((t) => t.id !== id));
    }, 3400);
  }, []);

  const dismissToast = useCallback((id: number) => {
    setToasts((prev) => prev.filter((t) => t.id !== id));
  }, []);

  const currentUser = useMemo(
    () => state.users.find((u) => u.id === state.currentUserId) || null,
    [state.users, state.currentUserId]
  );

  const appendLog = useCallback((prev: PersistedState, action: string, target: string): AdminLog[] => {
    const actor = prev.users.find((u) => u.id === prev.currentUserId);
    const log: AdminLog = {
      id: generateId('log'),
      actorName: actor?.fullName || 'Système',
      action,
      target,
      createdAt: new Date().toISOString(),
    };
    return [log, ...prev.adminLogs].slice(0, 120);
  }, []);

  const toggleDarkMode = useCallback(() => {
    setState((prev) => ({ ...prev, darkModeEnabled: !prev.darkModeEnabled }));
  }, []);

  const getUserById = useCallback(
    (id: string) => state.users.find((u) => u.id === id),
    [state.users]
  );

  const getProductById = useCallback(
    (id: string) => state.products.find((p) => p.id === id),
    [state.products]
  );

  const getSellerReviews = useCallback(
    (sellerId: string) =>
      state.vendorReviews
        .filter((r) => r.vendorId === sellerId)
        .sort((a, b) => b.createdAt.localeCompare(a.createdAt)),
    [state.vendorReviews]
  );

  const getSellerStats = useCallback(
    (sellerId: string): SellerStats => {
      const reviews = state.vendorReviews.filter((r) => r.vendorId === sellerId);
      const sellerProducts = state.products.filter((p) => p.sellerId === sellerId);
      const avg = reviews.length
        ? reviews.reduce((sum, r) => sum + r.rating, 0) / reviews.length
        : 0;
      return {
        averageRating: avg,
        reviewCount: reviews.length,
        productCount: sellerProducts.length,
        totalViews: sellerProducts.reduce((sum, p) => sum + p.viewsCount, 0),
        totalWhatsappClicks: sellerProducts.reduce((sum, p) => sum + p.whatsappClicks, 0),
      };
    },
    [state.vendorReviews, state.products]
  );

  const getUserProducts = useCallback(
    (userId: string) =>
      state.products
        .filter((p) => p.sellerId === userId)
        .sort((a, b) => b.createdAt.localeCompare(a.createdAt)),
    [state.products]
  );

  const isFavorite = useCallback(
    (productId: string) => state.favoriteIds.includes(productId),
    [state.favoriteIds]
  );

  const toggleFavorite = useCallback(
    (productId: string) => {
      setState((prev) => {
        const exists = prev.favoriteIds.includes(productId);
        const nextIds = exists
          ? prev.favoriteIds.filter((id) => id !== productId)
          : [productId, ...prev.favoriteIds];
        return { ...prev, favoriteIds: nextIds };
      });
    },
    []
  );

  const openProductDetail = useCallback((productId: string) => {
    setSelectedProductId(productId);
    setState((prev) => ({
      ...prev,
      recentlyViewedIds: [productId, ...prev.recentlyViewedIds.filter((id) => id !== productId)].slice(0, 10),
      products: prev.products.map((p) =>
        p.id === productId ? { ...p, viewsCount: p.viewsCount + 1 } : p
      ),
    }));
  }, []);

  const closeProductDetail = useCallback(() => setSelectedProductId(null), []);

  const openSellerStore = useCallback((sellerId: string) => {
    setSelectedSellerId(sellerId);
  }, []);

  const closeSellerStore = useCallback(() => setSelectedSellerId(null), []);

  const trackWhatsappClick = useCallback((productId: string) => {
    setState((prev) => ({
      ...prev,
      products: prev.products.map((p) =>
        p.id === productId ? { ...p, whatsappClicks: p.whatsappClicks + 1 } : p
      ),
    }));
  }, []);

  const resetCatalogFilters = useCallback(() => {
    setSelectedCity('Tout le Burkina');
    setSelectedCategory('Tout');
    setSelectedRoleFilter('all');
    setSearchQuery('');
    setOnlyWholesale(false);
    setOnlyPromos(false);
    setOnlyCod(false);
  }, []);

  // Auth
  const login = useCallback(
    (rawPhone: string, password: string): AuthResult => {
      const normalized = normalizeBurkinaPhone(rawPhone);
      if (normalized.replace(/\D/g, '').length < 11) {
        return { ok: false, error: 'Numéro de téléphone invalide (ex: +226 70 12 34 56).' };
      }
      if (password.trim().length < 4) {
        return { ok: false, error: 'Le mot de passe / PIN doit contenir au moins 4 caractères.' };
      }
      const user = state.users.find((u) => normalizeBurkinaPhone(u.phone) === normalized);
      if (!user) {
        return { ok: false, error: 'Aucun compte trouvé avec ce numéro. Créez un compte.' };
      }
      if (user.password !== password.trim()) {
        return { ok: false, error: 'Mot de passe ou code PIN incorrect.' };
      }
      if (user.isSuspended) {
        return { ok: false, error: 'Ce compte est suspendu par la modération BABAKO.' };
      }
      setState((prev) => ({ ...prev, currentUserId: user.id }));
      setActiveTab('catalog');
      showToast(`Bienvenue ${user.fullName} !`, 'success');
      return { ok: true };
    },
    [state.users, showToast]
  );

  const register = useCallback(
    (payload: {
      fullName: string;
      phone: string;
      password: string;
      role: 'individual' | 'merchant' | 'wholesaler';
      city: string;
    }): AuthResult => {
      const fullName = payload.fullName.trim();
      if (fullName.length < 2) {
        return { ok: false, error: 'Veuillez renseigner votre nom complet ou nom de boutique.' };
      }
      const normalized = normalizeBurkinaPhone(payload.phone);
      if (normalized.replace(/\D/g, '').length < 11) {
        return { ok: false, error: 'Numéro burkinabè invalide (8 chiffres après +226).' };
      }
      if (payload.password.trim().length < 4) {
        return { ok: false, error: 'Mot de passe / PIN trop court (minimum 4 caractères).' };
      }
      if (state.users.some((u) => normalizeBurkinaPhone(u.phone) === normalized)) {
        return { ok: false, error: 'Un compte existe déjà avec ce numéro. Connectez-vous.' };
      }

      const isSeller = isSellerRole(payload.role);
      const trialExpires = isSeller
        ? new Date(Date.now() + TRIAL_DURATION_DAYS * 24 * 60 * 60 * 1000).toISOString()
        : null;

      const newUser: User = {
        id: generateId('usr'),
        phone: normalized,
        password: payload.password.trim(),
        fullName,
        role: payload.role,
        city: payload.city.trim() || 'Ouagadougou',
        isVerified: false,
        isSuspended: false,
        subscriptionStatus: isSeller ? 'trial' : 'none',
        subscriptionExpiresAt: trialExpires,
        rfqCredits: payload.role === 'wholesaler' ? 2 : 0,
        shopDescription: isSeller ? `Boutique officielle sur ${payload.city || 'Ouagadougou'}.` : '',
        createdAt: new Date().toISOString(),
      };

      setState((prev) => ({
        ...prev,
        users: [newUser, ...prev.users],
        currentUserId: newUser.id,
      }));
      setActiveTab('catalog');
      showToast(
        isSeller
          ? `Compte créé ! Essai gratuit Premium de ${TRIAL_DURATION_DAYS} jours activé.`
          : `Bienvenue sur BABAKO, ${fullName} !`,
        'success'
      );
      return { ok: true };
    },
    [state.users, showToast]
  );

  const logout = useCallback(() => {
    setSelectedProductId(null);
    setSelectedSellerId(null);
    setShowFavorites(false);
    setShowOrders(false);
    setShowPremiumSheet(false);
    setShowAdminConsole(false);
    setShowPublishModal(false);
    setEditingProduct(null);
    setGuestTab('auth');
    setState((prev) => ({ ...prev, currentUserId: null }));
    showToast('Vous êtes déconnecté.', 'info');
  }, [showToast]);

  const deleteCurrentAccount = useCallback(() => {
    if (!currentUser) return;
    const uid = currentUser.id;
    setState((prev) => ({
      ...prev,
      currentUserId: null,
      users: prev.users.filter((u) => u.id !== uid),
      products: prev.products.filter((p) => p.sellerId !== uid),
      buyRequests: prev.buyRequests.filter((r) => r.userId !== uid),
      cartItems: [],
    }));
    setSelectedProductId(null);
    setSelectedSellerId(null);
    setShowFavorites(false);
    setShowOrders(false);
    setShowPremiumSheet(false);
    setShowAdminConsole(false);
    setGuestTab('discover');
    showToast('Votre compte a été supprimé définitivement.', 'info');
  }, [currentUser, showToast]);

  const updateCurrentUserProfile = useCallback(
    (patch: Partial<Pick<User, 'fullName' | 'city' | 'shopDescription'>>) => {
      if (!currentUser) return;
      setState((prev) => ({
        ...prev,
        users: prev.users.map((u) => (u.id === currentUser.id ? { ...u, ...patch } : u)),
      }));
      showToast('Profil mis à jour.', 'success');
    },
    [currentUser, showToast]
  );

  // Publish modal controls
  const openPublishModal = useCallback(() => {
    if (!currentUser) {
      setGuestTab('auth');
      return;
    }
    const limit = getUserProductLimit(currentUser);
    const currentCount = state.products.filter((p) => p.sellerId === currentUser.id).length;
    if (limit !== null && currentCount >= limit) {
      showToast(
        `Limite atteinte (${limit} annonces gratuites). Passez en Premium pour publier sans limite.`,
        'error'
      );
      setShowPremiumSheet(true);
      return;
    }
    setEditingProduct(null);
    setShowPublishModal(true);
  }, [currentUser, state.products, showToast]);

  const openEditProductModal = useCallback((product: Product) => {
    setEditingProduct(product);
    setShowPublishModal(true);
  }, []);

  const closePublishModal = useCallback(() => {
    setShowPublishModal(false);
    setEditingProduct(null);
  }, []);

  const createProduct = useCallback(
    (input: ProductInput): AuthResult => {
      if (!currentUser) return { ok: false, error: 'Veuillez vous connecter.' };
      const limit = getUserProductLimit(currentUser);
      const currentCount = state.products.filter((p) => p.sellerId === currentUser.id).length;
      if (limit !== null && currentCount >= limit) {
        return {
          ok: false,
          error: `Limite de ${limit} annonces gratuites atteinte. Activez un plan Premium.`,
        };
      }
      if (input.title.trim().length < 3) {
        return { ok: false, error: 'Le titre du produit est trop court.' };
      }
      if (input.unitPrice <= 0) {
        return { ok: false, error: 'Le prix unitaire doit être supérieur à 0 FCFA.' };
      }

      const newProduct: Product = {
        id: generateId('prd'),
        sellerId: currentUser.id,
        title: input.title.trim(),
        description: input.description.trim() || 'Article disponible sur BABAKO Burkina Faso.',
        category: input.category,
        city: input.city,
        unitPrice: Math.round(input.unitPrice),
        originalPrice: input.originalPrice && input.originalPrice > input.unitPrice ? Math.round(input.originalPrice) : null,
        wholesalePrice:
          input.wholesalePrice && input.wholesalePrice > 0 ? Math.round(input.wholesalePrice) : null,
        moq: Math.max(1, Math.round(input.moq || 1)),
        stockQty: Math.max(0, Math.round(input.stockQty)),
        imageUrl: input.imageUrl,
        cashOnDelivery: input.cashOnDelivery,
        isActive: input.stockQty > 0,
        viewsCount: 0,
        whatsappClicks: 0,
        createdAt: new Date().toISOString(),
      };

      setState((prev) => ({
        ...prev,
        products: [newProduct, ...prev.products],
      }));
      setShowPublishModal(false);
      showToast('Annonce publiée avec succès !', 'success');
      return { ok: true };
    },
    [currentUser, state.products, showToast]
  );

  const updateProduct = useCallback(
    (productId: string, input: ProductInput): AuthResult => {
      if (input.title.trim().length < 3) {
        return { ok: false, error: 'Le titre du produit est trop court.' };
      }
      if (input.unitPrice <= 0) {
        return { ok: false, error: 'Le prix unitaire doit être supérieur à 0 FCFA.' };
      }
      setState((prev) => ({
        ...prev,
        products: prev.products.map((p) => {
          if (p.id !== productId) return p;
          const nextStock = Math.max(0, Math.round(input.stockQty));
          return {
            ...p,
            title: input.title.trim(),
            description: input.description.trim(),
            category: input.category,
            city: input.city,
            unitPrice: Math.round(input.unitPrice),
            originalPrice:
              input.originalPrice && input.originalPrice > input.unitPrice
                ? Math.round(input.originalPrice)
                : null,
            wholesalePrice:
              input.wholesalePrice && input.wholesalePrice > 0
                ? Math.round(input.wholesalePrice)
                : null,
            moq: Math.max(1, Math.round(input.moq || 1)),
            stockQty: nextStock,
            imageUrl: input.imageUrl,
            cashOnDelivery: input.cashOnDelivery,
            isActive: nextStock > 0,
          };
        }),
      }));
      setShowPublishModal(false);
      setEditingProduct(null);
      showToast('Annonce mise à jour.', 'success');
      return { ok: true };
    },
    [showToast]
  );

  const toggleProductStock = useCallback(
    (productId: string) => {
      setState((prev) => ({
        ...prev,
        products: prev.products.map((p) => {
          if (p.id !== productId) return p;
          const makeActive = !p.isActive;
          return {
            ...p,
            isActive: makeActive,
            stockQty: makeActive && p.stockQty === 0 ? 10 : makeActive ? p.stockQty : 0,
          };
        }),
      }));
      showToast('Statut du stock mis à jour.', 'info');
    },
    [showToast]
  );

  const deleteProduct = useCallback(
    (productId: string) => {
      setState((prev) => ({
        ...prev,
        products: prev.products.filter((p) => p.id !== productId),
        cartItems: prev.cartItems.filter((c) => c.productId !== productId),
        favoriteIds: prev.favoriteIds.filter((id) => id !== productId),
      }));
      if (selectedProductId === productId) setSelectedProductId(null);
      showToast('Annonce supprimée.', 'info');
    },
    [selectedProductId, showToast]
  );

  // Cart & Orders
  const addToCart = useCallback(
    (productId: string, quantity: number) => {
      const product = state.products.find((p) => p.id === productId);
      if (!product) return;
      if (!product.isActive || product.stockQty <= 0) {
        showToast('Ce produit est actuellement en rupture de stock.', 'error');
        return;
      }
      const safeQty = Math.max(1, Math.min(quantity, product.stockQty));
      setState((prev) => {
        const existing = prev.cartItems.find((c) => c.productId === productId);
        if (existing) {
          return {
            ...prev,
            cartItems: prev.cartItems.map((c) =>
              c.productId === productId
                ? { ...c, quantity: Math.min(c.quantity + safeQty, product.stockQty) }
                : c
            ),
          };
        }
        return {
          ...prev,
          cartItems: [...prev.cartItems, { productId, quantity: safeQty }],
        };
      });
      showToast(`Ajouté au panier (${safeQty}x).`, 'success');
    },
    [state.products, showToast]
  );

  const updateCartQuantity = useCallback(
    (productId: string, quantity: number) => {
      const product = state.products.find((p) => p.id === productId);
      if (!product) return;
      if (quantity <= 0) {
        setState((prev) => ({
          ...prev,
          cartItems: prev.cartItems.filter((c) => c.productId !== productId),
        }));
        return;
      }
      const clamped = Math.min(quantity, Math.max(1, product.stockQty));
      setState((prev) => ({
        ...prev,
        cartItems: prev.cartItems.map((c) =>
          c.productId === productId ? { ...c, quantity: clamped } : c
        ),
      }));
    },
    [state.products]
  );

  const removeFromCart = useCallback((productId: string) => {
    setState((prev) => ({
      ...prev,
      cartItems: prev.cartItems.filter((c) => c.productId !== productId),
    }));
  }, []);

  const clearCart = useCallback(() => {
    setState((prev) => ({ ...prev, cartItems: [] }));
  }, []);

  const checkoutCart = useCallback(
    (paymentMethod: Order['paymentMethod'] = 'Orange Money') => {
      if (!currentUser) {
        return { ok: false, count: 0, error: 'Connectez-vous pour enregistrer votre commande.' };
      }
      if (state.cartItems.length === 0) {
        return { ok: false, count: 0, error: 'Votre panier est vide.' };
      }

      const nowIso = new Date().toISOString();
      const newOrders: Order[] = [];
      const stockDeductions: Record<string, number> = {};

      for (const item of state.cartItems) {
        const product = state.products.find((p) => p.id === item.productId);
        if (!product) continue;
        const qty = Math.min(item.quantity, Math.max(1, product.stockQty));
        const { price, isWholesale } = getEffectiveUnitPrice(product, qty);
        const subtotal = price * qty;
        const commissionAmount = Math.round(subtotal * COMMISSION_RATE);

        newOrders.push({
          id: generateId('ord'),
          reference: `BBK-CMD-${Math.floor(1000 + Math.random() * 9000)}`,
          buyerId: currentUser.id,
          sellerId: product.sellerId,
          productId: product.id,
          productTitle: product.title,
          productImage: product.imageUrl,
          quantity: qty,
          unitPriceApplied: price,
          isWholesaleApplied: isWholesale,
          subtotal,
          commissionAmount,
          totalAmount: subtotal,
          status: 'held_in_escrow',
          paymentMethod,
          deliveryPin: generatePin4(),
          shippingCompany: null,
          shippingReceiptUrl: null,
          disputeReason: null,
          createdAt: nowIso,
          updatedAt: nowIso,
        });
        stockDeductions[product.id] = (stockDeductions[product.id] || 0) + qty;
      }

      setState((prev) => ({
        ...prev,
        orders: [...newOrders, ...prev.orders],
        cartItems: [],
        products: prev.products.map((p) => {
          const dec = stockDeductions[p.id];
          if (!dec) return p;
          const nextStock = Math.max(0, p.stockQty - dec);
          return {
            ...p,
            stockQty: nextStock,
            isActive: nextStock > 0 ? p.isActive : false,
          };
        }),
      }));
      showToast(
        `${newOrders.length} commande(s) enregistrée(s) avec protection Escrow !`,
        'success'
      );
      return { ok: true, count: newOrders.length };
    },
    [currentUser, state.cartItems, state.products, showToast]
  );

  const shipOrder = useCallback(
    (orderId: string, shippingCompany: string, receiptUrl: string) => {
      setState((prev) => ({
        ...prev,
        orders: prev.orders.map((o) =>
          o.id === orderId
            ? {
                ...o,
                status: 'shipped',
                shippingCompany,
                shippingReceiptUrl: receiptUrl.trim() || null,
                updatedAt: new Date().toISOString(),
              }
            : o
        ),
      }));
      showToast('Commande marquée comme expédiée.', 'success');
    },
    [showToast]
  );

  const confirmOrderDelivery = useCallback(
    (orderId: string, pin: string): AuthResult => {
      const order = state.orders.find((o) => o.id === orderId);
      if (!order) return { ok: false, error: 'Commande introuvable.' };
      if (order.deliveryPin !== pin.trim()) {
        return { ok: false, error: 'Code PIN de livraison incorrect (4 chiffres).' };
      }
      setState((prev) => ({
        ...prev,
        orders: prev.orders.map((o) =>
          o.id === orderId
            ? { ...o, status: 'delivered', updatedAt: new Date().toISOString() }
            : o
        ),
      }));
      showToast('Livraison confirmée ! Les fonds Escrow sont libérés.', 'success');
      return { ok: true };
    },
    [state.orders, showToast]
  );

  const disputeOrder = useCallback(
    (orderId: string, reason: string) => {
      setState((prev) => ({
        ...prev,
        orders: prev.orders.map((o) =>
          o.id === orderId
            ? {
                ...o,
                status: 'disputed',
                disputeReason: reason.trim() || 'Colis non conforme ou non reçu',
                updatedAt: new Date().toISOString(),
              }
            : o
        ),
      }));
      showToast('Litige ouvert. Notre équipe admin examinera la commande.', 'info');
    },
    [showToast]
  );

  // Buy Requests
  const createBuyRequest = useCallback(
    (payload: {
      title: string;
      description: string;
      category: string;
      city: string;
      quantity: string;
      maxBudget: number | null;
    }): AuthResult => {
      if (!currentUser) return { ok: false, error: 'Veuillez vous connecter.' };
      if (payload.title.trim().length < 3) {
        return { ok: false, error: 'Veuillez préciser ce que vous recherchez.' };
      }
      const req: BuyRequest = {
        id: generateId('req'),
        userId: currentUser.id,
        title: payload.title.trim(),
        description: payload.description.trim(),
        category: payload.category,
        city: payload.city,
        quantity: payload.quantity.trim() || 'À préciser',
        maxBudget: payload.maxBudget && payload.maxBudget > 0 ? Math.round(payload.maxBudget) : null,
        createdAt: new Date().toISOString(),
      };
      setState((prev) => ({
        ...prev,
        buyRequests: [req, ...prev.buyRequests],
      }));
      showToast('Demande d’achat publiée !', 'success');
      return { ok: true };
    },
    [currentUser, showToast]
  );

  const deleteBuyRequest = useCallback(
    (requestId: string) => {
      setState((prev) => ({
        ...prev,
        buyRequests: prev.buyRequests.filter((r) => r.id !== requestId),
      }));
      showToast('Demande supprimée.', 'info');
    },
    [showToast]
  );

  // Reviews
  const submitVendorReview = useCallback(
    (vendorId: string, rating: number, comment: string): AuthResult => {
      if (!currentUser) return { ok: false, error: 'Connectez-vous pour noter ce vendeur.' };
      if (currentUser.id === vendorId) {
        return { ok: false, error: 'Vous ne pouvez pas noter votre propre boutique.' };
      }
      const cleanRating = Math.min(5, Math.max(1, Math.round(rating)));
      const cleanComment = comment.trim().slice(0, 400);

      setState((prev) => {
        const existingIndex = prev.vendorReviews.findIndex(
          (r) => r.vendorId === vendorId && r.reviewerId === currentUser.id
        );
        if (existingIndex >= 0) {
          const updated = [...prev.vendorReviews];
          updated[existingIndex] = {
            ...updated[existingIndex],
            rating: cleanRating,
            comment: cleanComment,
            createdAt: new Date().toISOString(),
          };
          return { ...prev, vendorReviews: updated };
        }
        const newReview: VendorReview = {
          id: generateId('rev'),
          vendorId,
          reviewerId: currentUser.id,
          reviewerName: currentUser.fullName,
          rating: cleanRating,
          comment: cleanComment,
          createdAt: new Date().toISOString(),
        };
        return { ...prev, vendorReviews: [newReview, ...prev.vendorReviews] };
      });
      showToast('Merci pour votre avis !', 'success');
      return { ok: true };
    },
    [currentUser, showToast]
  );

  // Subscriptions & Vouchers
  const extendUserSubIso = (user: User, durationDays: number): string => {
    const base =
      user.subscriptionExpiresAt && new Date(user.subscriptionExpiresAt).getTime() > Date.now()
        ? new Date(user.subscriptionExpiresAt).getTime()
        : Date.now();
    return new Date(base + durationDays * 24 * 60 * 60 * 1000).toISOString();
  };

  const redeemActivationCode = useCallback(
    (rawCode: string): AuthResult => {
      if (!currentUser) return { ok: false, error: 'Connectez-vous pour activer un code.' };
      const normalized = rawCode.trim().toUpperCase();
      if (!normalized) return { ok: false, error: 'Entrez un code d’activation (ex: BBK-XXXX-XXXX).' };

      const codeObj = state.activationCodes.find((c) => c.code.toUpperCase() === normalized);
      if (!codeObj) {
        return { ok: false, error: 'Code introuvable. Vérifiez la saisie ou contactez le support.' };
      }
      if (codeObj.isUsed) {
        return { ok: false, error: 'Ce code d’activation a déjà été utilisé.' };
      }

      const nowIso = new Date().toISOString();
      setState((prev) => ({
        ...prev,
        activationCodes: prev.activationCodes.map((c) =>
          c.id === codeObj.id
            ? {
                ...c,
                isUsed: true,
                usedByUserId: currentUser.id,
                usedByName: currentUser.fullName,
                usedAt: nowIso,
              }
            : c
        ),
        users: prev.users.map((u) => {
          if (u.id !== currentUser.id) return u;
          return {
            ...u,
            isVerified: true,
            subscriptionStatus: 'active',
            subscriptionExpiresAt: extendUserSubIso(u, codeObj.durationDays),
            role: u.role === 'individual' ? 'merchant' : u.role,
          };
        }),
        adminLogs: appendLog(prev, 'Activation de code', `${codeObj.code} → ${currentUser.fullName}`),
      }));
      showToast(`Abonnement Premium activé (+${codeObj.durationDays} jours) !`, 'success');
      return { ok: true };
    },
    [currentUser, state.activationCodes, appendLog, showToast]
  );

  const submitSubscriptionRequest = useCallback(
    (payload: {
      planId: SubscriptionPlanId;
      paymentMethod: 'Orange Money' | 'Wave';
      payerPhoneOrRef: string;
    }): AuthResult => {
      if (!currentUser) return { ok: false, error: 'Veuillez vous connecter.' };
      if (payload.payerPhoneOrRef.trim().length < 6) {
        return { ok: false, error: 'Indiquez le numéro payeur ou la référence de transaction.' };
      }
      const plan = OFFICIAL_PLANS.find((p) => p.id === payload.planId);
      if (!plan) return { ok: false, error: 'Formule invalide.' };

      const req: SubscriptionRequest = {
        id: generateId('sub'),
        userId: currentUser.id,
        userName: currentUser.fullName,
        userPhone: currentUser.phone,
        planId: plan.id,
        planLabel: plan.label,
        amountFcfa: plan.priceFcfa,
        paymentMethod: payload.paymentMethod,
        payerPhoneOrRef: payload.payerPhoneOrRef.trim(),
        status: 'pending',
        adminNote: null,
        createdAt: new Date().toISOString(),
        reviewedAt: null,
      };
      setState((prev) => ({
        ...prev,
        subscriptionRequests: [req, ...prev.subscriptionRequests],
      }));
      showToast('Demande envoyée ! Validation admin sous quelques minutes.', 'success');
      return { ok: true };
    },
    [currentUser, showToast]
  );

  // Admin actions
  const adminApproveSubRequest = useCallback(
    (requestId: string) => {
      const req = state.subscriptionRequests.find((r) => r.id === requestId);
      if (!req) return;
      const plan = OFFICIAL_PLANS.find((p) => p.id === req.planId);
      const days = plan?.durationDays || 30;
      const nowIso = new Date().toISOString();

      setState((prev) => ({
        ...prev,
        subscriptionRequests: prev.subscriptionRequests.map((r) =>
          r.id === requestId ? { ...r, status: 'approved', reviewedAt: nowIso } : r
        ),
        users: prev.users.map((u) => {
          if (u.id !== req.userId) return u;
          return {
            ...u,
            isVerified: true,
            subscriptionStatus: 'active',
            subscriptionExpiresAt: extendUserSubIso(u, days),
            role: u.role === 'individual' ? 'merchant' : u.role,
          };
        }),
        adminLogs: appendLog(prev, 'Abonnement approuvé', `${req.userName} (${req.planLabel})`),
      }));
      showToast(`Abonnement validé pour ${req.userName}.`, 'success');
    },
    [state.subscriptionRequests, appendLog, showToast]
  );

  const adminRejectSubRequest = useCallback(
    (requestId: string, reason = 'Paiement non vérifié') => {
      const req = state.subscriptionRequests.find((r) => r.id === requestId);
      if (!req) return;
      setState((prev) => ({
        ...prev,
        subscriptionRequests: prev.subscriptionRequests.map((r) =>
          r.id === requestId
            ? { ...r, status: 'rejected', adminNote: reason, reviewedAt: new Date().toISOString() }
            : r
        ),
        adminLogs: appendLog(prev, 'Abonnement refusé', `${req.userName} (${req.planLabel})`),
      }));
      showToast('Demande d’abonnement refusée.', 'info');
    },
    [state.subscriptionRequests, appendLog, showToast]
  );

  const adminGenerateCode = useCallback(
    (planId: SubscriptionPlanId): ActivationCode => {
      const plan = OFFICIAL_PLANS.find((p) => p.id === planId) || OFFICIAL_PLANS[0];
      const newCode: ActivationCode = {
        id: generateId('cod'),
        code: generateVoucherCode(),
        planId: plan.id,
        durationDays: plan.durationDays,
        priceFcfa: plan.priceFcfa,
        isUsed: false,
        usedByUserId: null,
        usedByName: null,
        usedAt: null,
        createdAt: new Date().toISOString(),
      };
      setState((prev) => ({
        ...prev,
        activationCodes: [newCode, ...prev.activationCodes],
        adminLogs: appendLog(prev, 'Code généré', `${newCode.code} (${plan.label})`),
      }));
      showToast(`Code ${newCode.code} créé.`, 'success');
      return newCode;
    },
    [appendLog, showToast]
  );

  const adminDeleteCode = useCallback(
    (codeId: string) => {
      setState((prev) => {
        const target = prev.activationCodes.find((c) => c.id === codeId);
        return {
          ...prev,
          activationCodes: prev.activationCodes.filter((c) => c.id !== codeId),
          adminLogs: target ? appendLog(prev, 'Code supprimé', target.code) : prev.adminLogs,
        };
      });
      showToast('Code supprimé.', 'info');
    },
    [appendLog, showToast]
  );

  const adminToggleSuspendUser = useCallback(
    (userId: string) => {
      setState((prev) => {
        const target = prev.users.find((u) => u.id === userId);
        if (!target || target.role === 'super_admin') return prev;
        const nextSuspended = !target.isSuspended;
        return {
          ...prev,
          users: prev.users.map((u) =>
            u.id === userId
              ? {
                  ...u,
                  isSuspended: nextSuspended,
                  subscriptionStatus: nextSuspended ? 'suspended' : 'active',
                }
              : u
          ),
          adminLogs: appendLog(
            prev,
            nextSuspended ? 'Compte suspendu' : 'Compte réactivé',
            target.fullName
          ),
        };
      });
      showToast('Statut du compte mis à jour.', 'info');
    },
    [appendLog, showToast]
  );

  const adminExtendUserSubscription = useCallback(
    (userId: string, days: number) => {
      setState((prev) => {
        const target = prev.users.find((u) => u.id === userId);
        if (!target) return prev;
        return {
          ...prev,
          users: prev.users.map((u) =>
            u.id === userId
              ? {
                  ...u,
                  isVerified: true,
                  isSuspended: false,
                  subscriptionStatus: 'active',
                  subscriptionExpiresAt: extendUserSubIso(u, days),
                }
              : u
          ),
          adminLogs: appendLog(prev, `Abonnement +${days}j`, target.fullName),
        };
      });
      showToast(`Abonnement prolongé de ${days} jours.`, 'success');
    },
    [appendLog, showToast]
  );

  const adminDeleteUser = useCallback(
    (userId: string) => {
      setState((prev) => {
        const target = prev.users.find((u) => u.id === userId);
        if (!target || target.role === 'super_admin') return prev;
        return {
          ...prev,
          users: prev.users.filter((u) => u.id !== userId),
          products: prev.products.filter((p) => p.sellerId !== userId),
          buyRequests: prev.buyRequests.filter((r) => r.userId !== userId),
          adminLogs: appendLog(prev, 'Utilisateur supprimé', target.fullName),
        };
      });
      showToast('Compte utilisateur supprimé.', 'info');
    },
    [appendLog, showToast]
  );

  const adminToggleModerateProduct = useCallback(
    (productId: string) => {
      setState((prev) => {
        const target = prev.products.find((p) => p.id === productId);
        if (!target) return prev;
        const hide = !target.isModeratedHidden;
        return {
          ...prev,
          products: prev.products.map((p) =>
            p.id === productId ? { ...p, isModeratedHidden: hide } : p
          ),
          adminLogs: appendLog(prev, hide ? 'Produit masqué' : 'Produit restauré', target.title),
        };
      });
      showToast('Visibilité du produit mise à jour.', 'info');
    },
    [appendLog, showToast]
  );

  const adminDeleteProduct = useCallback(
    (productId: string) => {
      setState((prev) => {
        const target = prev.products.find((p) => p.id === productId);
        return {
          ...prev,
          products: prev.products.filter((p) => p.id !== productId),
          adminLogs: target ? appendLog(prev, 'Produit supprimé (admin)', target.title) : prev.adminLogs,
        };
      });
      showToast('Produit supprimé par la modération.', 'info');
    },
    [appendLog, showToast]
  );

  const adminResolveDispute = useCallback(
    (orderId: string, resolution: 'refund_buyer' | 'release_seller') => {
      setState((prev) => {
        const target = prev.orders.find((o) => o.id === orderId);
        if (!target) return prev;
        const nextStatus = resolution === 'refund_buyer' ? 'refunded' : 'delivered';
        return {
          ...prev,
          orders: prev.orders.map((o) =>
            o.id === orderId ? { ...o, status: nextStatus, updatedAt: new Date().toISOString() } : o
          ),
          adminLogs: appendLog(
            prev,
            resolution === 'refund_buyer' ? 'Litige remboursé acheteur' : 'Litige libéré vendeur',
            target.reference
          ),
        };
      });
      showToast('Décision d’arbitrage appliquée.', 'success');
    },
    [appendLog, showToast]
  );

  const adminUpdateAnnouncement = useCallback(
    (message: string, isActive: boolean) => {
      setState((prev) => ({
        ...prev,
        announcement: {
          ...prev.announcement,
          message: message.trim(),
          isActive,
          updatedAt: new Date().toISOString(),
        },
        adminLogs: appendLog(
          prev,
          'Annonce globale mise à jour',
          isActive ? message.trim() : 'Désactivée'
        ),
      }));
      showToast('Bannière d’annonce mise à jour.', 'success');
    },
    [appendLog, showToast]
  );

  const value: StoreContextValue = {
    users: state.users,
    currentUser,
    products: state.products,
    cartItems: state.cartItems,
    orders: state.orders,
    buyRequests: state.buyRequests,
    vendorReviews: state.vendorReviews,
    activationCodes: state.activationCodes,
    subscriptionRequests: state.subscriptionRequests,
    adminLogs: state.adminLogs,
    announcement: state.announcement,
    favoriteIds: state.favoriteIds,
    recentlyViewedIds: state.recentlyViewedIds,
    darkModeEnabled: state.darkModeEnabled,
    toasts,
    activeTab,
    setActiveTab,
    guestTab,
    setGuestTab,
    selectedProductId,
    openProductDetail,
    closeProductDetail,
    selectedSellerId,
    openSellerStore,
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
    openPublishModal,
    closePublishModal,
    editingProduct,
    openEditProductModal,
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
    showToast,
    dismissToast,
    toggleDarkMode,
    getUserById,
    getProductById,
    getSellerStats,
    getSellerReviews,
    getUserProducts,
    isFavorite,
    toggleFavorite,
    trackWhatsappClick,
    login,
    register,
    logout,
    deleteCurrentAccount,
    updateCurrentUserProfile,
    createProduct,
    updateProduct,
    toggleProductStock,
    deleteProduct,
    addToCart,
    updateCartQuantity,
    removeFromCart,
    clearCart,
    checkoutCart,
    shipOrder,
    confirmOrderDelivery,
    disputeOrder,
    createBuyRequest,
    deleteBuyRequest,
    submitVendorReview,
    redeemActivationCode,
    submitSubscriptionRequest,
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
  };

  return <StoreContext.Provider value={value}>{children}</StoreContext.Provider>;
};

export function useStore(): StoreContextValue {
  const ctx = useContext(StoreContext);
  if (!ctx) {
    throw new Error('useStore must be used inside StoreProvider');
  }
  return ctx;
}
