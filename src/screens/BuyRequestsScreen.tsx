import React, { useMemo, useState } from 'react';
import {
  FileSearch,
  MapPin,
  MessageCircle,
  Plus,
  Search,
  Trash2,
  X,
  Calendar,
  Package,
  Banknote,
} from 'lucide-react';
import { BURKINA_CITIES, FORM_CITIES, PRODUCT_CATEGORIES } from '../constants';
import { useStore } from '../context/StoreContext';
import { buildWhatsappUrl, formatDateFr, formatFcfa } from '../utils/format';
import { ConfirmDialog } from '../components/Common';

export const BuyRequestsScreen: React.FC = () => {
  const {
    buyRequests,
    currentUser,
    getUserById,
    createBuyRequest,
    deleteBuyRequest,
  } = useStore();

  const [query, setQuery] = useState('');
  const [cityFilter, setCityFilter] = useState('Tout le Burkina');
  const [showCreate, setShowCreate] = useState(false);
  const [confirmDeleteId, setConfirmDeleteId] = useState<string | null>(null);

  // Create form
  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [category, setCategory] = useState(PRODUCT_CATEGORIES[0]);
  const [city, setCity] = useState(currentUser?.city || 'Ouagadougou');
  const [quantity, setQuantity] = useState('');
  const [maxBudget, setMaxBudget] = useState('');
  const [error, setError] = useState('');

  const filteredRequests = useMemo(() => {
    const q = query.trim().toLowerCase();
    return buyRequests
      .filter((r) => {
        if (cityFilter !== 'Tout le Burkina' && r.city !== cityFilter) return false;
        if (q) {
          const hay = `${r.title} ${r.description} ${r.category} ${r.city}`.toLowerCase();
          if (!hay.includes(q)) return false;
        }
        return true;
      })
      .sort((a, b) => b.createdAt.localeCompare(a.createdAt));
  }, [buyRequests, query, cityFilter]);

  const handleCreate = (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    const res = createBuyRequest({
      title,
      description,
      category,
      city,
      quantity,
      maxBudget: maxBudget ? Number(maxBudget) : null,
    });
    if (!res.ok) {
      setError(res.error || 'Veuillez vérifier votre demande.');
      return;
    }
    setTitle('');
    setDescription('');
    setQuantity('');
    setMaxBudget('');
    setShowCreate(false);
  };

  return (
    <div className="min-h-screen bg-[#F8F9FA] dark:bg-[#0B1220] pb-24">
      <div className="max-w-3xl mx-auto">
        <header className="bg-gradient-to-br from-[#0F766E] via-[#115E59] to-[#134E4A] text-white px-4 pt-5 pb-5 rounded-b-[1.75rem] shadow-md sticky top-0 z-30">
          <div className="flex items-center justify-between gap-3 mb-3.5">
            <div>
              <h1 className="font-display font-extrabold text-xl leading-none">
                Demandes d’achat
              </h1>
              <p className="text-[11px] text-[#CCFBF1] mt-1">
                Trouvez des fournisseurs ou répondez aux besoins clients
              </p>
            </div>
            <button
              type="button"
              onClick={() => setShowCreate(true)}
              className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-xl bg-[#D97706] hover:bg-[#B45309] text-white text-xs font-bold shadow-sm transition-colors cursor-pointer whitespace-nowrap shrink-0"
            >
              <Plus className="w-4 h-4" />
              Publier
            </button>
          </div>

          <div className="flex items-center gap-2 bg-white dark:bg-[#111827] rounded-2xl px-3.5 py-2.5 shadow-sm">
            <Search className="w-4 h-4 text-slate-400 shrink-0" />
            <input
              type="text"
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              placeholder="Rechercher une demande (sucre, panneaux, wax...)"
              className="flex-1 bg-transparent text-sm text-slate-900 dark:text-slate-100 placeholder:text-slate-400 focus:outline-none"
            />
            {query ? (
              <button
                type="button"
                onClick={() => setQuery('')}
                className="p-0.5 text-slate-400 cursor-pointer"
              >
                <X className="w-4 h-4" />
              </button>
            ) : null}
          </div>
        </header>

        <main className="px-4 py-4 space-y-4">
          {/* City filter chips */}
          <div className="flex gap-2 overflow-x-auto no-scrollbar -mx-4 px-4">
            {BURKINA_CITIES.map((c) => {
              const active = cityFilter === c;
              return (
                <button
                  key={c}
                  type="button"
                  onClick={() => setCityFilter(c)}
                  className={`px-3.5 py-1.5 rounded-full text-xs font-semibold whitespace-nowrap shrink-0 cursor-pointer border transition-colors ${
                    active
                      ? 'bg-[#0F766E] border-[#0F766E] text-white'
                      : 'bg-white dark:bg-[#111827] border-slate-200 dark:border-slate-800 text-slate-600 dark:text-slate-300'
                  }`}
                >
                  {c === 'Tout le Burkina' ? 'Toutes' : c}
                </button>
              );
            })}
          </div>

          {filteredRequests.length === 0 ? (
            <div className="rounded-3xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 p-8 text-center">
              <FileSearch className="w-10 h-10 text-slate-300 dark:text-slate-600 mx-auto mb-2.5" />
              <h3 className="font-display font-bold text-base text-slate-900 dark:text-slate-100">
                Aucune demande dans cette sélection
              </h3>
              <p className="text-xs text-slate-500 dark:text-slate-400 mt-1">
                Soyez le premier à publier ce que vous recherchez !
              </p>
            </div>
          ) : (
            <div className="space-y-3">
              {filteredRequests.map((req) => {
                const author = getUserById(req.userId);
                const canDelete =
                  currentUser &&
                  (currentUser.id === req.userId || currentUser.role === 'super_admin');
                const waMsg = `Bonjour ${author?.fullName || ''}, j’ai vu votre demande d’achat sur BABAKO : "${req.title}" (${req.quantity}). Je peux vous faire une proposition.`;

                return (
                  <article
                    key={req.id}
                    className="rounded-2xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 p-4 shadow-xs space-y-3"
                  >
                    <div className="flex items-start justify-between gap-2">
                      <div>
                        <span className="inline-block px-2 py-0.5 rounded-full bg-[#CCFBF1] dark:bg-[#134E4A] text-[#0F766E] dark:text-[#CCFBF1] text-[10px] font-bold mb-1.5">
                          {req.category}
                        </span>
                        <h3 className="font-display font-bold text-sm sm:text-base text-slate-900 dark:text-slate-100 leading-snug">
                          {req.title}
                        </h3>
                      </div>
                      {canDelete ? (
                        <button
                          type="button"
                          onClick={() => setConfirmDeleteId(req.id)}
                          aria-label="Supprimer la demande"
                          className="p-2 rounded-xl text-red-500 hover:bg-red-50 dark:hover:bg-red-900/30 transition-colors cursor-pointer shrink-0"
                        >
                          <Trash2 className="w-4 h-4" />
                        </button>
                      ) : null}
                    </div>

                    {req.description ? (
                      <p className="text-xs text-slate-600 dark:text-slate-300 leading-relaxed">
                        {req.description}
                      </p>
                    ) : null}

                    <div className="flex flex-wrap gap-2 text-[11px]">
                      <span className="inline-flex items-center gap-1 px-2.5 py-1 rounded-lg bg-slate-100 dark:bg-slate-800 text-slate-700 dark:text-slate-300 font-medium">
                        <MapPin className="w-3 h-3 text-[#0F766E] dark:text-[#2DD4BF]" />
                        {req.city}
                      </span>
                      <span className="inline-flex items-center gap-1 px-2.5 py-1 rounded-lg bg-slate-100 dark:bg-slate-800 text-slate-700 dark:text-slate-300 font-medium">
                        <Package className="w-3 h-3 text-[#0F766E] dark:text-[#2DD4BF]" />
                        {req.quantity}
                      </span>
                      {req.maxBudget ? (
                        <span className="inline-flex items-center gap-1 px-2.5 py-1 rounded-lg bg-[#FEF3C7] dark:bg-amber-900/40 text-[#B45309] dark:text-amber-300 font-bold">
                          <Banknote className="w-3 h-3" />
                          Budget max : {formatFcfa(req.maxBudget)}
                        </span>
                      ) : null}
                    </div>

                    <div className="pt-2 border-t border-slate-100 dark:border-slate-800 flex items-center justify-between gap-2 flex-wrap">
                      <div className="text-[11px] text-slate-500 dark:text-slate-400">
                        <div className="font-semibold text-slate-700 dark:text-slate-200">
                          {author?.fullName || 'Acheteur BABAKO'}
                        </div>
                        <div className="inline-flex items-center gap-1 mt-0.5">
                          <Calendar className="w-3 h-3" />
                          {formatDateFr(req.createdAt)}
                        </div>
                      </div>

                      {author ? (
                        <a
                          href={buildWhatsappUrl(author.phone, waMsg)}
                          target="_blank"
                          rel="noopener noreferrer"
                          className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-xl bg-[#25D366] hover:brightness-95 text-[#052E16] text-xs font-extrabold transition-all whitespace-nowrap shrink-0"
                        >
                          <MessageCircle className="w-4 h-4" />
                          Répondre sur WhatsApp
                        </a>
                      ) : null}
                    </div>
                  </article>
                );
              })}
            </div>
          )}
        </main>
      </div>

      {/* Create Buy Request Modal */}
      {showCreate ? (
        <div className="fixed inset-0 z-[95] bg-black/60 backdrop-blur-xs flex items-end sm:items-center justify-center p-0 sm:p-4">
          <div className="animate-fade-up w-full sm:max-w-md max-h-[90vh] flex flex-col rounded-t-3xl sm:rounded-3xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 overflow-hidden shadow-2xl">
            <div className="px-5 py-4 bg-gradient-to-r from-[#0F766E] to-[#115E59] text-white flex items-center justify-between">
              <h2 className="font-display font-bold text-base">Publier une demande d’achat</h2>
              <button
                type="button"
                onClick={() => setShowCreate(false)}
                className="p-1.5 rounded-full hover:bg-white/15 cursor-pointer"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            <form onSubmit={handleCreate} className="overflow-y-auto p-5 space-y-3.5">
              <div>
                <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">
                  Que recherchez-vous ? *
                </label>
                <input
                  type="text"
                  value={title}
                  onChange={(e) => setTitle(e.target.value)}
                  placeholder="Ex: 50 cartons de savon local"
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
                    {PRODUCT_CATEGORIES.map((c) => (
                      <option key={c} value={c}>
                        {c}
                      </option>
                    ))}
                  </select>
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">
                    Ville de livraison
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
                    Quantité souhaitée
                  </label>
                  <input
                    type="text"
                    value={quantity}
                    onChange={(e) => setQuantity(e.target.value)}
                    placeholder="Ex: 20 sacs"
                    className="w-full rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-900 px-3 py-2.5 text-sm text-slate-900 dark:text-slate-100 focus:outline-none focus:ring-2 focus:ring-[#0F766E]"
                  />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">
                    Budget max (FCFA)
                  </label>
                  <input
                    type="number"
                    min={0}
                    value={maxBudget}
                    onChange={(e) => setMaxBudget(e.target.value)}
                    placeholder="Optionnel"
                    className="w-full rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-900 px-3 py-2.5 text-sm text-slate-900 dark:text-slate-100 focus:outline-none focus:ring-2 focus:ring-[#0F766E]"
                  />
                </div>
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">
                  Détails complémentaires
                </label>
                <textarea
                  value={description}
                  onChange={(e) => setDescription(e.target.value)}
                  rows={3}
                  placeholder="Délai souhaité, marque, transporteur préféré..."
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
                className="w-full py-3 rounded-xl bg-[#0F766E] hover:bg-[#115E59] text-white font-display font-bold text-sm cursor-pointer"
              >
                Diffuser ma demande
              </button>
            </form>
          </div>
        </div>
      ) : null}

      <ConfirmDialog
        open={Boolean(confirmDeleteId)}
        title="Supprimer cette demande ?"
        message="Cette action retirera définitivement votre demande d’achat du fil public."
        confirmLabel="Supprimer"
        destructive
        onCancel={() => setConfirmDeleteId(null)}
        onConfirm={() => {
          if (confirmDeleteId) deleteBuyRequest(confirmDeleteId);
          setConfirmDeleteId(null);
        }}
      />
    </div>
  );
};
