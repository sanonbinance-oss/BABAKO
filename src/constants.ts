import type { SubscriptionPlan, UserRole } from './types';

export const APP_VERSION = '1.0.0';
export const SUPPORT_WHATSAPP_RAW = '22607452674';
export const SUPPORT_WHATSAPP_DISPLAY = '+226 07 45 26 74';
export const COMMISSION_RATE = 0.03;
export const FREE_PRODUCT_QUOTA = 3;
export const TRIAL_DURATION_DAYS = 7;

export const STORAGE_KEY = 'babako_marketplace_state_v1';

export const BURKINA_CITIES: string[] = [
  'Tout le Burkina',
  'Ouagadougou',
  'Bobo-Dioulasso',
  'Koudougou',
  'Banfora',
  'Ouahigouya',
  'Tenkodogo',
  "Fada N'Gourma",
  'Kaya',
];

export const FORM_CITIES: string[] = BURKINA_CITIES.filter((c) => c !== 'Tout le Burkina');

export const CATEGORIES: string[] = [
  'Tout',
  'Alimentation & Vivres',
  'Habillement & Bazin',
  'Téléphones & Électronique',
  'Cosmétiques & Beauté',
  'Quincaillerie & Construction',
  'Moto & Pièces',
  'Maison & Meubles',
];

export const PRODUCT_CATEGORIES: string[] = CATEGORIES.filter((c) => c !== 'Tout');

export const ROLE_LABELS: Record<UserRole, { full: string; badge: string; short: string }> = {
  individual: {
    full: 'Particulier / Acheteur',
    badge: 'Particulier',
    short: 'Particuliers',
  },
  merchant: {
    full: 'Commerçant / Revendeur',
    badge: 'Commerçant',
    short: 'Commerçants',
  },
  wholesaler: {
    full: 'Grossiste / Fournisseur',
    badge: 'Grossiste',
    short: 'Grossistes',
  },
  super_admin: {
    full: 'Super-Admin',
    badge: 'Admin',
    short: 'Admin',
  },
};

export const ROLE_FILTERS: Array<{ value: 'all' | UserRole; label: string }> = [
  { value: 'all', label: 'Tous' },
  { value: 'wholesaler', label: 'Grossistes' },
  { value: 'merchant', label: 'Commerçants' },
  { value: 'individual', label: 'Particuliers' },
];

export const SHIPPING_COMPANIES: string[] = [
  'TSR',
  'STAF',
  'Rakieta',
  'Retrait sur place',
];

export const OFFICIAL_PLANS: SubscriptionPlan[] = [
  {
    id: '1_month',
    label: '1 Mois',
    tag: 'Découverte',
    durationDays: 30,
    priceFcfa: 1500,
    originalPriceFcfa: 2000,
  },
  {
    id: '3_months',
    label: '3 Mois',
    tag: 'Populaire',
    durationDays: 90,
    priceFcfa: 4000,
    originalPriceFcfa: 5500,
    popular: true,
  },
  {
    id: '6_months',
    label: '6 Mois',
    tag: 'Grossiste',
    durationDays: 180,
    priceFcfa: 7500,
    originalPriceFcfa: 10000,
  },
  {
    id: '1_year',
    label: '1 An',
    tag: 'VIP / Pro',
    durationDays: 365,
    priceFcfa: 12000,
    originalPriceFcfa: 18000,
    note: 'Soit 1 000 FCFA / mois',
  },
];

export const LOGO_URL = '/assets/images/ic_fasogros_logo.jpg';
export const FALLBACK_PRODUCT_IMAGES = {
  agro: '/assets/images/img_prod_agro.jpg',
  electronics: '/assets/images/img_prod_electronics.jpg',
  solar: '/assets/images/img_prod_solar.jpg',
  textile: '/assets/images/img_prod_textile.jpg',
};
