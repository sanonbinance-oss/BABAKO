import React, { useState } from 'react';
import {
  BadgeCheck,
  Crown,
  Minus,
  Plus,
  Star,
  ImageOff,
  X,
  Upload,
  Check,
  ChevronRight,
  Lock,
  Phone,
  MapPin,
  Store,
  User as UserIcon,
  AlertCircle,
} from 'lucide-react';
import type { Product, UserRole } from '../types';
import {
  FALLBACK_PRODUCT_IMAGES,
  FORM_CITIES,
  PRODUCT_CATEGORIES,
  ROLE_LABELS,
} from '../constants';
import { useStore } from '../context/StoreContext';
import { compressImageFileToDataUri } from '../utils/format';

export const RoleBadge: React.FC<{ role: UserRole; compact?: boolean }> = ({ role, compact }) => {
  const styles: Record<UserRole, string> = {
    wholesaler: 'bg-amber-100 text-amber-800 dark:bg-amber-900/40 dark:text-amber-200',
    merchant: 'bg-teal-100 text-teal-800 dark:bg-teal-900/40 dark:text-teal-200',
    individual: 'bg-slate-100 text-slate-700 dark:bg-slate-800 dark:text-slate-300',
    super_admin: 'bg-emerald-900 text-white dark:bg-emerald-400 dark:text-emerald-950',
  };

  return (
    <span
      className={`inline-flex items-center px-2 py-0.5 rounded-full font-semibold whitespace-nowrap shrink-0 ${
        compact ? 'text-[10px]' : 'text-[11px]'
      } ${styles[role]}`}
    >
      {ROLE_LABELS[role].badge}
    </span>
  );
};

export const VerifiedBadge: React.FC<{ label?: boolean }> = ({ label }) => (
  <span className="inline-flex items-center gap-1 text-[#15803D] dark:text-[#4ADE80] whitespace-nowrap shrink-0">
    <BadgeCheck className="w-4 h-4 fill-[#DCFCE7] dark:fill-[#14532D]" />
    {label ? <span className="text-[11px] font-bold">Vérifié</span> : null}
  </span>
);

export const StarRatingBadge: React.FC<{ rating: number; count?: number; size?: 'sm' | 'md' }> = ({
  rating,
  count,
  size = 'sm',
}) => {
  if (rating <= 0 && !count) return null;
  return (
    <span
      className={`inline-flex items-center gap-1 rounded-full bg-amber-50 dark:bg-amber-900/30 text-amber-700 dark:text-amber-300 font-bold whitespace-nowrap shrink-0 ${
        size === 'sm' ? 'px-1.5 py-0.5 text-[11px]' : 'px-2.5 py-1 text-xs'
      }`}
    >
      <Star className={`${size === 'sm' ? 'w-3 h-3' : 'w-3.5 h-3.5'} fill-amber-500 text-amber-500`} />
      {rating > 0 ? rating.toFixed(1) : '—'}
      {typeof count === 'number' && count > 0 ? (
        <span className="font-medium opacity-80">({count})</span>
      ) : null}
    </span>
  );
};

export const QuantityStepper: React.FC<{
  value: number;
  min?: number;
  max?: number;
  onChange: (next: number) => void;
  size?: 'sm' | 'md';
}> = ({ value, min = 1, max = 9999, onChange, size = 'md' }) => {
  const btnCls =
    size === 'sm'
      ? 'w-7 h-7 rounded-lg flex items-center justify-center'
      : 'w-9 h-9 rounded-xl flex items-center justify-center';
  return (
    <div className="inline-flex items-center gap-1 bg-slate-100 dark:bg-slate-800 rounded-xl p-1 border border-slate-200 dark:border-slate-700">
      <button
        type="button"
        onClick={() => onChange(Math.max(min, value - 1))}
        disabled={value <= min}
        aria-label="Diminuer la quantité"
        className={`${btnCls} bg-white dark:bg-slate-900 text-slate-700 dark:text-slate-200 disabled:opacity-40 cursor-pointer hover:bg-slate-50 dark:hover:bg-slate-700 transition-colors`}
      >
        <Minus className="w-3.5 h-3.5" />
      </button>
      <span
        className={`font-bold text-slate-900 dark:text-slate-100 text-center tabular-nums ${
          size === 'sm' ? 'min-w-[26px] text-xs' : 'min-w-[34px] text-sm'
        }`}
      >
        {value}
      </span>
      <button
        type="button"
        onClick={() => onChange(Math.min(max, value + 1))}
        disabled={value >= max}
        aria-label="Augmenter la quantité"
        className={`${btnCls} bg-[#0F766E] text-white disabled:opacity-40 cursor-pointer hover:bg-[#115E59] transition-colors`}
      >
        <Plus className="w-3.5 h-3.5" />
      </button>
    </div>
  );
};

export const ProductImage: React.FC<{
  src: string;
  alt: string;
  className?: string;
}> = ({ src, alt, className = '' }) => {
  const [failed, setFailed] = useState(false);

  if (failed || !src) {
    return (
      <div
        className={`flex flex-col items-center justify-center bg-slate-100 dark:bg-slate-800 text-slate-400 dark:text-slate-500 ${className}`}
      >
        <ImageOff className="w-7 h-7 mb-1" />
        <span className="text-[11px] font-medium px-2 text-center">Photo indisponible</span>
      </div>
    );
  }

  return (
    <img
      src={src}
      alt={alt}
      referrerPolicy="no-referrer"
      onError={() => setFailed(true)}
      className={`object-cover ${className}`}
      loading="lazy"
    />
  );
};

export const PremiumGoldCtaBanner: React.FC<{
  title?: string;
  subtitle?: string;
  onClick: () => void;
}> = ({
  title = 'Passez en Boutique Premium',
  subtitle = 'Annonces illimitées • Badge Vérifié • Dès 1 500 FCFA/mois',
  onClick,
}) => (
  <button
    type="button"
    onClick={onClick}
    className="w-full text-left rounded-2xl p-3.5 bg-gradient-to-r from-[#D97706] via-[#B45309] to-[#92400E] text-white shadow-md shadow-amber-900/15 flex items-center gap-3 hover:brightness-105 active:scale-[0.99] transition-all cursor-pointer"
  >
    <div className="w-10 h-10 rounded-xl bg-white/20 flex items-center justify-center shrink-0">
      <Crown className="w-5 h-5 text-amber-100" />
    </div>
    <div className="flex-1 min-w-0">
      <div className="font-display font-bold text-sm leading-tight truncate">{title}</div>
      <div className="text-[11px] text-amber-100 mt-0.5 truncate">{subtitle}</div>
    </div>
    <ChevronRight className="w-5 h-5 text-amber-100 shrink-0" />
  </button>
);

export const ShimmerGrid: React.FC<{ count?: number }> = ({ count = 4 }) => (
  <div className="grid grid-cols-2 gap-3">
    {Array.from({ length: count }).map((_, i) => (
      <div
        key={i}
        className="rounded-2xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 overflow-hidden"
      >
        <div className="aspect-square animate-shimmer" />
        <div className="p-3 space-y-2">
          <div className="h-3.5 w-3/4 rounded-md animate-shimmer" />
          <div className="h-4 w-1/2 rounded-md animate-shimmer" />
          <div className="h-3 w-2/3 rounded-md animate-shimmer" />
        </div>
      </div>
    ))}
  </div>
);

export const ConfirmDialog: React.FC<{
  open: boolean;
  title: string;
  message: string;
  confirmLabel?: string;
  cancelLabel?: string;
  destructive?: boolean;
  onConfirm: () => void;
  onCancel: () => void;
}> = ({
  open,
  title,
  message,
  confirmLabel = 'Confirmer',
  cancelLabel = 'Annuler',
  destructive = false,
  onConfirm,
  onCancel,
}) => {
  if (!open) return null;
  return (
    <div className="fixed inset-0 z-[100] bg-black/60 backdrop-blur-xs flex items-center justify-center p-4">
      <div className="animate-fade-up w-full max-w-sm rounded-3xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 p-5 shadow-2xl">
        <h3 className="font-display font-bold text-lg text-slate-900 dark:text-slate-100">
          {title}
        </h3>
        <p className="text-sm text-slate-600 dark:text-slate-300 mt-2 leading-relaxed">{message}</p>
        <div className="flex items-center gap-2.5 mt-5">
          <button
            type="button"
            onClick={onCancel}
            className="flex-1 py-2.5 px-4 rounded-xl bg-slate-100 dark:bg-slate-800 text-slate-700 dark:text-slate-200 font-semibold text-sm hover:bg-slate-200 dark:hover:bg-slate-700 transition-colors cursor-pointer"
          >
            {cancelLabel}
          </button>
          <button
            type="button"
            onClick={onConfirm}
            className={`flex-1 py-2.5 px-4 rounded-xl font-semibold text-sm text-white transition-colors cursor-pointer ${
              destructive
                ? 'bg-[#DC2626] hover:bg-red-700'
                : 'bg-[#0F766E] hover:bg-[#115E59]'
            }`}
          >
            {confirmLabel}
          </button>
        </div>
      </div>
    </div>
  );
};

export const RateVendorModal: React.FC<{
  open: boolean;
  vendorId: string;
  vendorName: string;
  onClose: () => void;
}> = ({ open, vendorId, vendorName, onClose }) => {
  const { submitVendorReview } = useStore();
  const [rating, setRating] = useState(5);
  const [comment, setComment] = useState('');
  const [error, setError] = useState('');

  if (!open) return null;

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const res = submitVendorReview(vendorId, rating, comment);
    if (!res.ok) {
      setError(res.error || 'Impossible d’enregistrer votre avis.');
      return;
    }
    setComment('');
    setRating(5);
    setError('');
    onClose();
  };

  return (
    <div className="fixed inset-0 z-[100] bg-black/60 backdrop-blur-xs flex items-end sm:items-center justify-center p-0 sm:p-4">
      <form
        onSubmit={handleSubmit}
        className="animate-fade-up w-full sm:max-w-md rounded-t-3xl sm:rounded-3xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 p-5 shadow-2xl"
      >
        <div className="flex items-center justify-between mb-4">
          <h3 className="font-display font-bold text-lg text-slate-900 dark:text-slate-100">
            Noter {vendorName}
          </h3>
          <button
            type="button"
            onClick={onClose}
            className="p-1.5 rounded-full hover:bg-slate-100 dark:hover:bg-slate-800 cursor-pointer"
          >
            <X className="w-5 h-5 text-slate-500" />
          </button>
        </div>

        <div className="flex items-center justify-center gap-2 py-3">
          {[1, 2, 3, 4, 5].map((star) => (
            <button
              key={star}
              type="button"
              onClick={() => setRating(star)}
              className="p-1 transition-transform hover:scale-110 cursor-pointer"
              aria-label={`${star} étoile${star > 1 ? 's' : ''}`}
            >
              <Star
                className={`w-9 h-9 ${
                  star <= rating
                    ? 'fill-amber-400 text-amber-500'
                    : 'text-slate-300 dark:text-slate-600'
                }`}
              />
            </button>
          ))}
        </div>

        <textarea
          value={comment}
          onChange={(e) => setComment(e.target.value)}
          maxLength={400}
          rows={3}
          placeholder="Partagez votre expérience d’achat (qualité, rapidité, prix)..."
          className="w-full rounded-2xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-900 px-3.5 py-2.5 text-sm text-slate-900 dark:text-slate-100 focus:outline-none focus:ring-2 focus:ring-[#0F766E]"
        />
        <div className="text-[11px] text-slate-400 text-right mt-1">{comment.length}/400</div>

        {error ? (
          <div className="mt-2 text-xs text-red-600 dark:text-red-400 font-medium">{error}</div>
        ) : null}

        <button
          type="submit"
          className="w-full mt-4 py-3 rounded-xl bg-[#0F766E] hover:bg-[#115E59] text-white font-bold text-sm transition-colors cursor-pointer"
        >
          Publier mon avis
        </button>
      </form>
    </div>
  );
};

export const AuthCard: React.FC<{ initialMode?: 'login' | 'register'; onSuccess?: () => void }> = ({
  initialMode = 'register',
  onSuccess,
}) => {
  const { login, register } = useStore();
  const [mode, setMode] = useState<'login' | 'register'>(initialMode);
  const [fullName, setFullName] = useState('');
  const [role, setRole] = useState<'individual' | 'merchant' | 'wholesaler'>('merchant');
  const [city, setCity] = useState('Ouagadougou');
  const [phone, setPhone] = useState('+226');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');

  const quickDemoAccounts = [
    { label: 'Grossiste', phone: '+22670123456', pass: 'demo' },
    { label: 'Commerçant', phone: '+22665889900', pass: 'demo' },
    { label: 'Acheteur', phone: '+22654112233', pass: 'demo' },
    { label: 'Admin', phone: '+22607452674', pass: 'admin' },
  ];

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    if (mode === 'login') {
      const res = login(phone, password);
      if (!res.ok) {
        setError(res.error || 'Connexion impossible.');
        return;
      }
    } else {
      const res = register({ fullName, phone, password, role, city });
      if (!res.ok) {
        setError(res.error || 'Inscription impossible.');
        return;
      }
    }
    onSuccess?.();
  };

  return (
    <div className="rounded-3xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 p-5 shadow-sm">
      <div className="grid grid-cols-2 p-1 rounded-2xl bg-slate-100 dark:bg-slate-800 mb-5">
        <button
          type="button"
          onClick={() => {
            setMode('register');
            setError('');
          }}
          className={`py-2.5 rounded-xl text-sm font-bold transition-all cursor-pointer ${
            mode === 'register'
              ? 'bg-white dark:bg-[#111827] text-[#0F766E] dark:text-[#2DD4BF] shadow-xs'
              : 'text-slate-600 dark:text-slate-400'
          }`}
        >
          Inscription
        </button>
        <button
          type="button"
          onClick={() => {
            setMode('login');
            setError('');
          }}
          className={`py-2.5 rounded-xl text-sm font-bold transition-all cursor-pointer ${
            mode === 'login'
              ? 'bg-white dark:bg-[#111827] text-[#0F766E] dark:text-[#2DD4BF] shadow-xs'
              : 'text-slate-600 dark:text-slate-400'
          }`}
        >
          Connexion
        </button>
      </div>

      <form onSubmit={handleSubmit} className="space-y-3.5">
        {mode === 'register' ? (
          <>
            <div>
              <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">
                Nom complet ou nom de boutique
              </label>
              <div className="relative">
                <UserIcon className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
                <input
                  type="text"
                  value={fullName}
                  onChange={(e) => setFullName(e.target.value)}
                  placeholder="Ex: Boutique Faso Étoile"
                  className="w-full rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-900 pl-9 pr-3 py-2.5 text-sm text-slate-900 dark:text-slate-100 focus:outline-none focus:ring-2 focus:ring-[#0F766E]"
                />
              </div>
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1.5">
                Type de profil
              </label>
              <div className="grid grid-cols-3 gap-2">
                {(['wholesaler', 'merchant', 'individual'] as const).map((r) => (
                  <button
                    key={r}
                    type="button"
                    onClick={() => setRole(r)}
                    className={`py-2 px-2 rounded-xl border text-[11px] font-bold transition-all cursor-pointer text-center ${
                      role === r
                        ? 'border-[#0F766E] bg-[#CCFBF1]/60 dark:bg-[#134E4A] text-[#0F766E] dark:text-[#CCFBF1]'
                        : 'border-slate-200 dark:border-slate-700 text-slate-600 dark:text-slate-300'
                    }`}
                  >
                    {ROLE_LABELS[r].badge}
                  </button>
                ))}
              </div>
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">
                Ville principale
              </label>
              <div className="relative">
                <MapPin className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
                <input
                  type="text"
                  value={city}
                  onChange={(e) => setCity(e.target.value)}
                  placeholder="Ouagadougou"
                  className="w-full rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-900 pl-9 pr-3 py-2.5 text-sm text-slate-900 dark:text-slate-100 focus:outline-none focus:ring-2 focus:ring-[#0F766E]"
                />
              </div>
              <div className="flex flex-wrap gap-1.5 mt-2">
                {FORM_CITIES.slice(0, 5).map((c) => (
                  <button
                    key={c}
                    type="button"
                    onClick={() => setCity(c)}
                    className={`px-2.5 py-1 rounded-full text-[11px] font-medium cursor-pointer transition-colors ${
                      city === c
                        ? 'bg-[#0F766E] text-white'
                        : 'bg-slate-100 dark:bg-slate-800 text-slate-600 dark:text-slate-300'
                    }`}
                  >
                    {c}
                  </button>
                ))}
              </div>
            </div>
          </>
        ) : null}

        <div>
          <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">
            Téléphone WhatsApp (+226)
          </label>
          <div className="relative">
            <Phone className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
            <input
              type="tel"
              value={phone}
              onChange={(e) => setPhone(e.target.value)}
              placeholder="+226 70 12 34 56"
              className="w-full rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-900 pl-9 pr-3 py-2.5 text-sm text-slate-900 dark:text-slate-100 focus:outline-none focus:ring-2 focus:ring-[#0F766E]"
            />
          </div>
        </div>

        <div>
          <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">
            Mot de passe ou code PIN (min. 4 caractères)
          </label>
          <div className="relative">
            <Lock className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
            <input
              type="password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="••••"
              className="w-full rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-900 pl-9 pr-3 py-2.5 text-sm text-slate-900 dark:text-slate-100 focus:outline-none focus:ring-2 focus:ring-[#0F766E]"
            />
          </div>
        </div>

        {error ? (
          <div className="flex items-start gap-2 rounded-xl bg-red-50 dark:bg-red-900/30 border border-red-200 dark:border-red-800 px-3 py-2.5 text-xs font-medium text-red-700 dark:text-red-300">
            <AlertCircle className="w-4 h-4 shrink-0 mt-0.5" />
            <span>{error}</span>
          </div>
        ) : null}

        <button
          type="submit"
          className="w-full py-3 rounded-xl bg-[#0F766E] hover:bg-[#115E59] text-white font-display font-bold text-sm shadow-md shadow-[#0F766E]/20 transition-all cursor-pointer"
        >
          {mode === 'register' ? 'Créer mon compte gratuitement' : 'Se connecter'}
        </button>
      </form>

      {mode === 'login' ? (
        <div className="mt-4 pt-4 border-t border-slate-100 dark:border-slate-800">
          <div className="text-[11px] font-semibold text-slate-500 dark:text-slate-400 mb-2">
            Accès rapide démo (pré-remplir) :
          </div>
          <div className="grid grid-cols-2 sm:grid-cols-4 gap-1.5">
            {quickDemoAccounts.map((acc) => (
              <button
                key={acc.label}
                type="button"
                onClick={() => {
                  setPhone(acc.phone);
                  setPassword(acc.pass);
                  setError('');
                }}
                className="py-1.5 px-2 rounded-lg bg-slate-100 dark:bg-slate-800 hover:bg-[#CCFBF1] dark:hover:bg-[#134E4A] text-[11px] font-semibold text-slate-700 dark:text-slate-200 transition-colors cursor-pointer whitespace-nowrap"
              >
                {acc.label}
              </button>
            ))}
          </div>
        </div>
      ) : null}
    </div>
  );
};

export const ProductFormModal: React.FC<{
  open: boolean;
  editingProduct: Product | null;
  onClose: () => void;
}> = ({ open, editingProduct, onClose }) => {
  const { currentUser, createProduct, updateProduct } = useStore();

  const [title, setTitle] = useState(editingProduct?.title || '');
  const [description, setDescription] = useState(editingProduct?.description || '');
  const [category, setCategory] = useState(editingProduct?.category || PRODUCT_CATEGORIES[0]);
  const [city, setCity] = useState(editingProduct?.city || currentUser?.city || 'Ouagadougou');
  const [unitPrice, setUnitPrice] = useState(editingProduct ? String(editingProduct.unitPrice) : '');
  const [originalPrice, setOriginalPrice] = useState(
    editingProduct?.originalPrice ? String(editingProduct.originalPrice) : ''
  );
  const [wholesalePrice, setWholesalePrice] = useState(
    editingProduct?.wholesalePrice ? String(editingProduct.wholesalePrice) : ''
  );
  const [moq, setMoq] = useState(editingProduct ? String(editingProduct.moq) : '5');
  const [stockQty, setStockQty] = useState(editingProduct ? String(editingProduct.stockQty) : '20');
  const [imageUrl, setImageUrl] = useState(
    editingProduct?.imageUrl || FALLBACK_PRODUCT_IMAGES.agro
  );
  const [cashOnDelivery, setCashOnDelivery] = useState(editingProduct?.cashOnDelivery ?? true);
  const [error, setError] = useState('');
  const [uploading, setUploading] = useState(false);

  React.useEffect(() => {
    if (open) {
      setTitle(editingProduct?.title || '');
      setDescription(editingProduct?.description || '');
      setCategory(editingProduct?.category || PRODUCT_CATEGORIES[0]);
      setCity(editingProduct?.city || currentUser?.city || 'Ouagadougou');
      setUnitPrice(editingProduct ? String(editingProduct.unitPrice) : '');
      setOriginalPrice(editingProduct?.originalPrice ? String(editingProduct.originalPrice) : '');
      setWholesalePrice(editingProduct?.wholesalePrice ? String(editingProduct.wholesalePrice) : '');
      setMoq(editingProduct ? String(editingProduct.moq) : '5');
      setStockQty(editingProduct ? String(editingProduct.stockQty) : '20');
      setImageUrl(editingProduct?.imageUrl || FALLBACK_PRODUCT_IMAGES.agro);
      setCashOnDelivery(editingProduct?.cashOnDelivery ?? true);
      setError('');
    }
  }, [open, editingProduct, currentUser?.city]);

  if (!open) return null;

  const handleFileChange = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setUploading(true);
    try {
      const dataUri = await compressImageFileToDataUri(file, 800, 0.75);
      setImageUrl(dataUri);
    } catch {
      setError('Impossible de traiter cette image.');
    } finally {
      setUploading(false);
    }
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    const payload = {
      title,
      description,
      category,
      city,
      unitPrice: Number(unitPrice),
      originalPrice: originalPrice ? Number(originalPrice) : null,
      wholesalePrice: wholesalePrice ? Number(wholesalePrice) : null,
      moq: Number(moq) || 1,
      stockQty: Number(stockQty) >= 0 ? Number(stockQty) : 0,
      imageUrl,
      cashOnDelivery,
    };
    const res = editingProduct
      ? updateProduct(editingProduct.id, payload)
      : createProduct(payload);
    if (!res.ok) {
      setError(res.error || 'Veuillez vérifier les champs saisis.');
    }
  };

  const presetImages = [
    { label: 'Vivres', url: FALLBACK_PRODUCT_IMAGES.agro },
    { label: 'Électro', url: FALLBACK_PRODUCT_IMAGES.electronics },
    { label: 'Solaire', url: FALLBACK_PRODUCT_IMAGES.solar },
    { label: 'Bazin', url: FALLBACK_PRODUCT_IMAGES.textile },
  ];

  return (
    <div className="fixed inset-0 z-[95] bg-black/60 backdrop-blur-xs flex items-end sm:items-center justify-center p-0 sm:p-4">
      <div className="animate-fade-up w-full sm:max-w-lg max-h-[92vh] flex flex-col rounded-t-3xl sm:rounded-3xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 shadow-2xl overflow-hidden">
        <div className="px-5 py-4 border-b border-slate-100 dark:border-slate-800 flex items-center justify-between bg-gradient-to-r from-[#0F766E] to-[#115E59] text-white">
          <div className="flex items-center gap-2">
            <Store className="w-5 h-5" />
            <h2 className="font-display font-bold text-base">
              {editingProduct ? 'Modifier l’annonce' : 'Publier un produit'}
            </h2>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="p-1.5 rounded-full hover:bg-white/15 cursor-pointer"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="overflow-y-auto p-5 space-y-4">
          {/* Image picker */}
          <div>
            <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-2">
              Photo du produit
            </label>
            <div className="flex items-center gap-3">
              <div className="w-20 h-20 rounded-2xl overflow-hidden border border-slate-200 dark:border-slate-700 shrink-0">
                <ProductImage src={imageUrl} alt="Aperçu" className="w-full h-full" />
              </div>
              <div className="flex-1 space-y-2">
                <label className="inline-flex items-center gap-2 px-3 py-2 rounded-xl bg-[#CCFBF1] dark:bg-[#134E4A] text-[#0F766E] dark:text-[#CCFBF1] text-xs font-bold cursor-pointer hover:opacity-90 transition-opacity">
                  <Upload className="w-4 h-4" />
                  {uploading ? 'Traitement...' : 'Importer une photo'}
                  <input type="file" accept="image/*" onChange={handleFileChange} className="hidden" />
                </label>
                <div className="flex flex-wrap gap-1.5">
                  {presetImages.map((img) => (
                    <button
                      key={img.label}
                      type="button"
                      onClick={() => setImageUrl(img.url)}
                      className={`px-2 py-1 rounded-lg text-[10px] font-semibold cursor-pointer border ${
                        imageUrl === img.url
                          ? 'border-[#0F766E] bg-[#0F766E]/10 text-[#0F766E] dark:text-[#2DD4BF]'
                          : 'border-slate-200 dark:border-slate-700 text-slate-500'
                      }`}
                    >
                      {img.label}
                    </button>
                  ))}
                </div>
              </div>
            </div>
          </div>

          <div>
            <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">
              Titre de l’article *
            </label>
            <input
              type="text"
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              placeholder="Ex: Sac de riz parfumé 50 kg"
              className="w-full rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-900 px-3 py-2.5 text-sm text-slate-900 dark:text-slate-100 focus:outline-none focus:ring-2 focus:ring-[#0F766E]"
            />
          </div>

          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">
                Catégorie
              </label>
              <select
                value={category}
                onChange={(e) => setCategory(e.target.value)}
                className="w-full rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-900 px-3 py-2.5 text-sm text-slate-900 dark:text-slate-100 focus:outline-none focus:ring-2 focus:ring-[#0F766E]"
              >
                {PRODUCT_CATEGORIES.map((cat) => (
                  <option key={cat} value={cat}>
                    {cat}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">
                Ville
              </label>
              <select
                value={city}
                onChange={(e) => setCity(e.target.value)}
                className="w-full rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-900 px-3 py-2.5 text-sm text-slate-900 dark:text-slate-100 focus:outline-none focus:ring-2 focus:ring-[#0F766E]"
              >
                {FORM_CITIES.map((c) => (
                  <option key={c} value={c}>
                    {c}
                  </option>
                ))}
              </select>
            </div>
          </div>

          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">
                Prix détail (FCFA) *
              </label>
              <input
                type="number"
                min={0}
                value={unitPrice}
                onChange={(e) => setUnitPrice(e.target.value)}
                placeholder="25000"
                className="w-full rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-900 px-3 py-2.5 text-sm text-slate-900 dark:text-slate-100 focus:outline-none focus:ring-2 focus:ring-[#0F766E]"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">
                Ancien prix barré (Promo)
              </label>
              <input
                type="number"
                min={0}
                value={originalPrice}
                onChange={(e) => setOriginalPrice(e.target.value)}
                placeholder="Optionnel"
                className="w-full rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-900 px-3 py-2.5 text-sm text-slate-900 dark:text-slate-100 focus:outline-none focus:ring-2 focus:ring-[#0F766E]"
              />
            </div>
          </div>

          <div className="grid grid-cols-3 gap-2.5">
            <div>
              <label className="block text-[11px] font-semibold text-slate-700 dark:text-slate-300 mb-1">
                Prix gros (FCFA)
              </label>
              <input
                type="number"
                min={0}
                value={wholesalePrice}
                onChange={(e) => setWholesalePrice(e.target.value)}
                placeholder="Optionnel"
                className="w-full rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-900 px-2.5 py-2 text-sm text-slate-900 dark:text-slate-100 focus:outline-none focus:ring-2 focus:ring-[#0F766E]"
              />
            </div>
            <div>
              <label className="block text-[11px] font-semibold text-slate-700 dark:text-slate-300 mb-1">
                Quantité min. gros
              </label>
              <input
                type="number"
                min={1}
                value={moq}
                onChange={(e) => setMoq(e.target.value)}
                className="w-full rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-900 px-2.5 py-2 text-sm text-slate-900 dark:text-slate-100 focus:outline-none focus:ring-2 focus:ring-[#0F766E]"
              />
            </div>
            <div>
              <label className="block text-[11px] font-semibold text-slate-700 dark:text-slate-300 mb-1">
                Stock disponible
              </label>
              <input
                type="number"
                min={0}
                value={stockQty}
                onChange={(e) => setStockQty(e.target.value)}
                className="w-full rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-900 px-2.5 py-2 text-sm text-slate-900 dark:text-slate-100 focus:outline-none focus:ring-2 focus:ring-[#0F766E]"
              />
            </div>
          </div>

          <button
            type="button"
            onClick={() => setCashOnDelivery((v) => !v)}
            className="w-full flex items-center justify-between rounded-xl border border-slate-200 dark:border-slate-700 px-3.5 py-2.5 cursor-pointer bg-slate-50 dark:bg-slate-900"
          >
            <span className="text-xs font-semibold text-slate-800 dark:text-slate-200">
              Paiement à la livraison accepté
            </span>
            <span
              className={`w-5 h-5 rounded-md flex items-center justify-center border ${
                cashOnDelivery
                  ? 'bg-[#0F766E] border-[#0F766E] text-white'
                  : 'border-slate-300 dark:border-slate-600'
              }`}
            >
              {cashOnDelivery ? <Check className="w-3.5 h-3.5" /> : null}
            </span>
          </button>

          <div>
            <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">
              Description détaillée
            </label>
            <textarea
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              rows={3}
              placeholder="Origine, dimensions, garantie, options d’expédition (TSR, STAF, Rakieta)..."
              className="w-full rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-900 px-3 py-2 text-sm text-slate-900 dark:text-slate-100 focus:outline-none focus:ring-2 focus:ring-[#0F766E]"
            />
          </div>

          {error ? (
            <div className="rounded-xl bg-red-50 dark:bg-red-900/30 border border-red-200 dark:border-red-800 px-3 py-2 text-xs text-red-700 dark:text-red-300 font-medium">
              {error}
            </div>
          ) : null}

          <button
            type="submit"
            className="w-full py-3 rounded-xl bg-[#0F766E] hover:bg-[#115E59] text-white font-display font-bold text-sm shadow-md shadow-[#0F766E]/20 transition-colors cursor-pointer"
          >
            {editingProduct ? 'Enregistrer les modifications' : 'Publier maintenant'}
          </button>
        </form>
      </div>
    </div>
  );
};
