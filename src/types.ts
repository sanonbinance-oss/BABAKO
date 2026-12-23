export type UserRole = 'individual' | 'merchant' | 'wholesaler' | 'super_admin';

export type SubscriptionStatus = 'none' | 'trial' | 'active' | 'expired' | 'suspended';

export type OrderStatus =
  | 'pending_payment'
  | 'held_in_escrow'
  | 'shipped'
  | 'delivered'
  | 'disputed'
  | 'refunded'
  | 'cancelled';

export type SubscriptionRequestStatus = 'pending' | 'approved' | 'rejected';

export type AppTab = 'catalog' | 'requests' | 'cart' | 'account';
export type GuestTab = 'discover' | 'guide' | 'auth';

export interface User {
  id: string;
  phone: string;
  password: string;
  fullName: string;
  role: UserRole;
  city: string;
  isVerified: boolean;
  isSuspended: boolean;
  subscriptionStatus: SubscriptionStatus;
  subscriptionExpiresAt: string | null;
  rfqCredits: number;
  freeQuotaUsed?: number;
  avatarUrl?: string;
  shopDescription?: string;
  createdAt: string;
}

export interface Product {
  id: string;
  sellerId: string;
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
  extraImages?: string[];
  cashOnDelivery: boolean;
  isActive: boolean;
  isModeratedHidden?: boolean;
  viewsCount: number;
  whatsappClicks: number;
  createdAt: string;
}

export interface VendorReview {
  id: string;
  vendorId: string;
  reviewerId: string;
  reviewerName: string;
  rating: number;
  comment: string;
  createdAt: string;
}

export interface CartItem {
  productId: string;
  quantity: number;
}

export interface Order {
  id: string;
  reference: string;
  buyerId: string;
  sellerId: string;
  productId: string;
  productTitle: string;
  productImage: string;
  quantity: number;
  unitPriceApplied: number;
  isWholesaleApplied: boolean;
  subtotal: number;
  commissionAmount: number;
  totalAmount: number;
  status: OrderStatus;
  paymentMethod: 'Orange Money' | 'Wave' | 'WhatsApp / Livraison';
  deliveryPin: string;
  shippingCompany: string | null;
  shippingReceiptUrl: string | null;
  disputeReason: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface BuyRequest {
  id: string;
  userId: string;
  title: string;
  description: string;
  category: string;
  city: string;
  quantity: string;
  maxBudget: number | null;
  createdAt: string;
}

export interface ActivationCode {
  id: string;
  code: string;
  planId: SubscriptionPlanId;
  durationDays: number;
  priceFcfa: number;
  isUsed: boolean;
  usedByUserId: string | null;
  usedByName: string | null;
  usedAt: string | null;
  createdAt: string;
}

export type SubscriptionPlanId = '1_month' | '3_months' | '6_months' | '1_year';

export interface SubscriptionPlan {
  id: SubscriptionPlanId;
  label: string;
  tag: string;
  durationDays: number;
  priceFcfa: number;
  originalPriceFcfa: number;
  note?: string;
  popular?: boolean;
}

export interface SubscriptionRequest {
  id: string;
  userId: string;
  userName: string;
  userPhone: string;
  planId: SubscriptionPlanId;
  planLabel: string;
  amountFcfa: number;
  paymentMethod: 'Orange Money' | 'Wave';
  payerPhoneOrRef: string;
  status: SubscriptionRequestStatus;
  adminNote: string | null;
  createdAt: string;
  reviewedAt: string | null;
}

export interface AdminLog {
  id: string;
  actorName: string;
  action: string;
  target: string;
  createdAt: string;
}

export interface Announcement {
  id: string;
  message: string;
  isActive: boolean;
  updatedAt: string;
}

export interface ToastMessage {
  id: number;
  message: string;
  tone: 'success' | 'error' | 'info';
}

export interface SellerStats {
  averageRating: number;
  reviewCount: number;
  productCount: number;
  totalViews: number;
  totalWhatsappClicks: number;
}
