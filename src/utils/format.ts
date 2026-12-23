import type { OrderStatus, Product, SubscriptionStatus, User } from '../types';
import { FREE_PRODUCT_QUOTA } from '../constants';

export function formatFcfa(amount: number): string {
  const rounded = Math.round(Number.isFinite(amount) ? amount : 0);
  return `${rounded.toString().replace(/\B(?=(\d{3})+(?!\d))/g, ' ')} FCFA`;
}

export function formatCompactNumber(num: number): string {
  if (num >= 1000) {
    return `${(num / 1000).toFixed(1).replace('.0', '')}k`;
  }
  return String(num);
}

export function formatDateFr(iso: string): string {
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) return iso;
  return date.toLocaleDateString('fr-FR', {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
  });
}

export function formatDateTimeFr(iso: string): string {
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) return iso;
  return date.toLocaleDateString('fr-FR', {
    day: '2-digit',
    month: 'short',
    hour: '2-digit',
    minute: '2-digit',
  });
}

export function normalizeBurkinaPhone(raw: string): string {
  const cleaned = raw.replace(/[^\d+]/g, '');
  if (cleaned.startsWith('+226')) return cleaned;
  if (cleaned.startsWith('226') && cleaned.length >= 11) return `+${cleaned}`;
  const digits = cleaned.replace(/\D/g, '');
  if (digits.length === 8) return `+226${digits}`;
  return cleaned.startsWith('+') ? cleaned : `+226${digits}`;
}

export function phoneToWhatsappDigits(phone: string): string {
  const normalized = normalizeBurkinaPhone(phone);
  return normalized.replace(/\D/g, '');
}

export function buildWhatsappUrl(phone: string, message: string): string {
  const digits = phoneToWhatsappDigits(phone);
  return `https://wa.me/${digits}?text=${encodeURIComponent(message)}`;
}

export function buildTelUrl(phone: string): string {
  return `tel:${normalizeBurkinaPhone(phone)}`;
}

export function getDiscountPercent(product: Product): number | null {
  if (!product.originalPrice || product.originalPrice <= product.unitPrice) return null;
  const pct = Math.round(((product.originalPrice - product.unitPrice) / product.originalPrice) * 100);
  return pct > 0 ? pct : null;
}

export function getEffectiveUnitPrice(product: Product, quantity: number): { price: number; isWholesale: boolean } {
  if (product.wholesalePrice && product.wholesalePrice > 0 && quantity >= product.moq) {
    return { price: product.wholesalePrice, isWholesale: true };
  }
  return { price: product.unitPrice, isWholesale: false };
}

export function getDaysRemaining(expiresAt: string | null): number {
  if (!expiresAt) return 0;
  const diff = new Date(expiresAt).getTime() - Date.now();
  return Math.ceil(diff / (1000 * 60 * 60 * 24));
}

export function isSellerRole(role: User['role']): boolean {
  return role === 'merchant' || role === 'wholesaler';
}

export function getEffectiveSubscriptionStatus(user: User): SubscriptionStatus {
  if (user.role === 'super_admin') return 'active';
  if (user.isSuspended || user.subscriptionStatus === 'suspended') return 'suspended';
  if (user.subscriptionStatus === 'active' || user.subscriptionStatus === 'trial') {
    if (user.subscriptionExpiresAt && new Date(user.subscriptionExpiresAt).getTime() <= Date.now()) {
      return 'expired';
    }
    return user.subscriptionStatus;
  }
  return user.subscriptionStatus;
}

export function hasUnlimitedListings(user: User): boolean {
  if (user.role === 'super_admin') return true;
  if (!isSellerRole(user.role)) return false;
  const status = getEffectiveSubscriptionStatus(user);
  return status === 'active' || status === 'trial';
}

export function getUserProductLimit(user: User): number | null {
  return hasUnlimitedListings(user) ? null : FREE_PRODUCT_QUOTA;
}

export function isExpiringSoon(user: User): boolean {
  if (!isSellerRole(user.role)) return false;
  const status = getEffectiveSubscriptionStatus(user);
  if (status !== 'active' && status !== 'trial') return false;
  const days = getDaysRemaining(user.subscriptionExpiresAt);
  return days > 0 && days <= 3;
}

export function generatePin4(): string {
  return Math.floor(1000 + Math.random() * 9000).toString();
}

export function generateVoucherCode(): string {
  const chars = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
  const part = () =>
    Array.from({ length: 4 }, () => chars[Math.floor(Math.random() * chars.length)]).join('');
  return `BBK-${part()}-${part()}`;
}

export function generateId(prefix: string): string {
  return `${prefix}_${Date.now().toString(36)}_${Math.random().toString(36).slice(2, 7)}`;
}

export function orderStatusMeta(status: OrderStatus): {
  label: string;
  bg: string;
  text: string;
} {
  switch (status) {
    case 'pending_payment':
      return { label: 'En attente', bg: 'bg-amber-100 dark:bg-amber-900/40', text: 'text-amber-800 dark:text-amber-200' };
    case 'held_in_escrow':
      return { label: 'Confirmée (Escrow)', bg: 'bg-teal-100 dark:bg-teal-900/40', text: 'text-teal-800 dark:text-teal-200' };
    case 'shipped':
      return { label: 'Expédiée', bg: 'bg-sky-100 dark:bg-sky-900/40', text: 'text-sky-800 dark:text-sky-200' };
    case 'delivered':
      return { label: 'Livrée', bg: 'bg-green-100 dark:bg-green-900/40', text: 'text-green-800 dark:text-green-200' };
    case 'disputed':
      return { label: 'En litige', bg: 'bg-red-100 dark:bg-red-900/40', text: 'text-red-800 dark:text-red-200' };
    case 'refunded':
      return { label: 'Remboursée', bg: 'bg-slate-200 dark:bg-slate-800', text: 'text-slate-700 dark:text-slate-300' };
    case 'cancelled':
      return { label: 'Annulée', bg: 'bg-slate-200 dark:bg-slate-800', text: 'text-slate-600 dark:text-slate-400' };
  }
}

export async function compressImageFileToDataUri(file: File, maxSize = 800, quality = 0.76): Promise<string> {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onerror = () => reject(new Error('Impossible de lire le fichier image.'));
    reader.onload = () => {
      const img = new Image();
      img.onerror = () => reject(new Error('Image invalide ou corrompue.'));
      img.onload = () => {
        let { width, height } = img;
        if (width > maxSize || height > maxSize) {
          const ratio = Math.min(maxSize / width, maxSize / height);
          width = Math.round(width * ratio);
          height = Math.round(height * ratio);
        }
        const canvas = document.createElement('canvas');
        canvas.width = width;
        canvas.height = height;
        const ctx = canvas.getContext('2d');
        if (!ctx) {
          resolve(reader.result as string);
          return;
        }
        ctx.fillStyle = '#FFFFFF';
        ctx.fillRect(0, 0, width, height);
        ctx.drawImage(img, 0, 0, width, height);
        resolve(canvas.toDataURL('image/jpeg', quality));
      };
      img.src = reader.result as string;
    };
    reader.readAsDataURL(file);
  });
}
