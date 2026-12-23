import React from 'react';
import {
  BadgeCheck,
  BookOpen,
  Compass,
  Crown,
  FileSearch,
  LogIn,
  MessageCircle,
  Moon,
  ShieldCheck,
  Store,
  Sun,
  TrendingUp,
  Truck,
  Users,
} from 'lucide-react';
import { LOGO_URL } from '../constants';
import { useStore } from '../context/StoreContext';
import { AuthCard } from '../components/Common';

export const GuestOnboardingScreen: React.FC = () => {
  const { guestTab, setGuestTab, darkModeEnabled, toggleDarkMode } = useStore();

  const steps = [
    {
      num: '01',
      title: 'Choisissez votre profil',
      desc: 'Particulier, Commerçant ou Grossiste. Les vendeurs bénéficient de 7 jours d’essai Premium offert.',
    },
    {
      num: '02',
      title: 'Explorez ou publiez vos stocks',
      desc: 'Parcourez les prix détail et gros par ville (Ouaga, Bobo, Koudougou...) ou ajoutez vos produits en 30 secondes.',
    },
    {
      num: '03',
      title: 'Négociez & commandez',
      desc: 'Contactez les fournisseurs directement sur WhatsApp ou enregistrez une commande sécurisée avec code PIN.',
    },
    {
      num: '04',
      title: 'Livraison partout au Faso',
      desc: 'Expéditions nationales via TSR, STAF, Rakieta ou retrait directement en boutique.',
    },
  ];

  const profiles = [
    {
      title: 'Particulier / Acheteur',
      badge: 'Gratuit',
      color: 'border-slate-200 dark:border-slate-700',
      perks: [
        'Accès à tout le catalogue national',
        'Favoris & historique des vues',
        'Demandes d’achat publiques',
        'Jusqu’à 3 annonces gratuites',
      ],
    },
    {
      title: 'Commerçant / Revendeur',
      badge: 'Essai 7 jours',
      color: 'border-[#0F766E]',
      perks: [
        'Boutique dédiée avec statistiques',
        'Annonces illimitées en Premium',
        'Affiches Statut WhatsApp en 1 clic',
        'Calculateur de marge revendeur',
      ],
    },
    {
      title: 'Grossiste / Fournisseur',
      badge: 'Pro B2B',
      color: 'border-[#D97706]',
      perks: [
        'Tarifs gros avec quantité min. (MOQ)',
        'Réponses aux demandes de devis',
        'Badge Vendeur Vérifié prioritaire',
        'Gestion commandes & expéditions',
      ],
    },
  ];

  return (
    <div className="min-h-screen bg-[#F8F9FA] dark:bg-[#0B1220] pb-24">
      <div className="max-w-3xl mx-auto">
        {guestTab === 'discover' ? (
          <div className="animate-fade-up">
            {/* Hero Gradient */}
            <header className="bg-gradient-to-br from-[#0F766E] via-[#115E59] to-[#134E4A] text-white px-5 pt-6 pb-8 rounded-b-[2rem] shadow-lg">
              <div className="flex items-center justify-between mb-6">
                <div className="flex items-center gap-3">
                  <div className="w-11 h-11 rounded-2xl overflow-hidden bg-white border border-white/25 shadow-md">
                    <img src={LOGO_URL} alt="BABAKO" className="w-full h-full object-cover" />
                  </div>
                  <div>
                    <div className="font-display font-extrabold text-xl leading-none">BABAKO</div>
                    <div className="text-[11px] text-[#CCFBF1] mt-0.5 font-medium">
                      Détail • Gros • Burkina Faso
                    </div>
                  </div>
                </div>
                <button
                  type="button"
                  onClick={toggleDarkMode}
                  aria-label="Basculer le thème"
                  className="p-2.5 rounded-xl bg-white/15 hover:bg-white/25 transition-colors cursor-pointer"
                >
                  {darkModeEnabled ? <Sun className="w-5 h-5" /> : <Moon className="w-5 h-5" />}
                </button>
              </div>

              <h1 className="font-display font-extrabold text-2xl sm:text-3xl leading-tight">
                Achetez en gros et revendez partout au Burkina Faso.
              </h1>
              <p className="text-sm text-[#CCFBF1] mt-2.5 leading-relaxed max-w-xl">
                Connectez-vous directement aux grossistes et boutiques vérifiés de Ouagadougou, Bobo-Dioulasso, Koudougou et plus encore.
              </p>

              <div className="flex flex-wrap gap-2.5 mt-6">
                <button
                  type="button"
                  onClick={() => setGuestTab('auth')}
                  className="flex-1 min-w-[160px] py-3 px-4 rounded-xl bg-[#D97706] hover:bg-[#B45309] text-white font-display font-bold text-sm shadow-md transition-colors cursor-pointer whitespace-nowrap"
                >
                  Créer mon compte
                </button>
                <button
                  type="button"
                  onClick={() => setGuestTab('guide')}
                  className="flex-1 min-w-[140px] py-3 px-4 rounded-xl bg-white/15 hover:bg-white/25 text-white font-semibold text-sm border border-white/20 transition-colors cursor-pointer whitespace-nowrap"
                >
                  Voir le guide
                </button>
              </div>
            </header>

            <main className="px-4 py-6 space-y-4">
              {/* Bento feature cards */}
              <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
                <div className="rounded-2xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 p-4">
                  <div className="w-10 h-10 rounded-xl bg-[#DCFCE7] dark:bg-[#14532D] text-[#15803D] dark:text-[#4ADE80] flex items-center justify-center mb-3">
                    <BadgeCheck className="w-5 h-5" />
                  </div>
                  <h2 className="font-display font-bold text-sm text-slate-900 dark:text-slate-100">
                    Vendeurs Vérifiés
                  </h2>
                  <p className="text-xs text-slate-600 dark:text-slate-400 mt-1 leading-relaxed">
                    Avis clients réels, badges de confiance et protection Escrow par code PIN à la livraison.
                  </p>
                </div>

                <div className="rounded-2xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 p-4">
                  <div className="w-10 h-10 rounded-xl bg-[#FEF3C7] dark:bg-[#78350F] text-[#B45309] dark:text-[#FBBF24] flex items-center justify-center mb-3">
                    <FileSearch className="w-5 h-5" />
                  </div>
                  <h2 className="font-display font-bold text-sm text-slate-900 dark:text-slate-100">
                    Demandes d’Achat
                  </h2>
                  <p className="text-xs text-slate-600 dark:text-slate-400 mt-1 leading-relaxed">
                    Publiez ce que vous recherchez et recevez les meilleures offres des fournisseurs locaux.
                  </p>
                </div>

                <div className="rounded-2xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 p-4">
                  <div className="w-10 h-10 rounded-xl bg-[#25D366]/15 text-[#15803D] dark:text-[#4ADE80] flex items-center justify-center mb-3">
                    <MessageCircle className="w-5 h-5" />
                  </div>
                  <h2 className="font-display font-bold text-sm text-slate-900 dark:text-slate-100">
                    WhatsApp Direct
                  </h2>
                  <p className="text-xs text-slate-600 dark:text-slate-400 mt-1 leading-relaxed">
                    Négociez les quantités en 1 clic et partagez des affiches pro pour vos Statuts WhatsApp.
                  </p>
                </div>
              </div>

              {/* 7-day trial CTA card */}
              <div className="rounded-3xl bg-gradient-to-r from-[#D97706] to-[#B45309] text-white p-5 shadow-md">
                <div className="flex items-start gap-3">
                  <div className="w-11 h-11 rounded-2xl bg-white/20 flex items-center justify-center shrink-0">
                    <Crown className="w-6 h-6" />
                  </div>
                  <div className="flex-1">
                    <h3 className="font-display font-bold text-base">
                      7 jours d’essai Premium offerts aux vendeurs
                    </h3>
                    <p className="text-xs text-amber-50 mt-1 leading-relaxed">
                      Publiez vos produits en illimité, affichez vos prix gros et attirez des revendeurs de tout le pays. Ensuite dès 1 500 FCFA / mois.
                    </p>
                    <button
                      type="button"
                      onClick={() => setGuestTab('auth')}
                      className="mt-3 px-4 py-2 rounded-xl bg-white text-[#B45309] font-bold text-xs cursor-pointer hover:bg-amber-50 transition-colors"
                    >
                      Ouvrir ma boutique →
                    </button>
                  </div>
                </div>
              </div>

              {/* Quick metrics strip */}
              <div className="grid grid-cols-3 gap-2.5">
                {[
                  { icon: <Store className="w-4 h-4" />, label: '8 villes couvertes' },
                  { icon: <Truck className="w-4 h-4" />, label: 'TSR • STAF • Rakieta' },
                  { icon: <ShieldCheck className="w-4 h-4" />, label: 'Escrow PIN 4 chiffres' },
                ].map((item) => (
                  <div
                    key={item.label}
                    className="rounded-2xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 p-3 flex flex-col items-center text-center gap-1.5"
                  >
                    <div className="text-[#0F766E] dark:text-[#2DD4BF]">{item.icon}</div>
                    <span className="text-[11px] font-semibold text-slate-700 dark:text-slate-300 leading-tight">
                      {item.label}
                    </span>
                  </div>
                ))}
              </div>
            </main>
          </div>
        ) : null}

        {guestTab === 'guide' ? (
          <div className="animate-fade-up px-4 py-6 space-y-5">
            <div className="rounded-3xl bg-gradient-to-br from-[#0F766E] to-[#134E4A] text-white p-5">
              <div className="flex items-center gap-2 text-[#CCFBF1] text-xs font-bold mb-1">
                <BookOpen className="w-4 h-4" />
                GUIDE PRATIQUE
              </div>
              <h1 className="font-display font-extrabold text-2xl">Comment fonctionne BABAKO ?</h1>
              <p className="text-xs text-[#CCFBF1] mt-1">
                Une plateforme simple pensée pour le commerce réel au Burkina Faso.
              </p>
            </div>

            <div className="space-y-3">
              {steps.map((s) => (
                <div
                  key={s.num}
                  className="rounded-2xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 p-4 flex gap-3.5"
                >
                  <div className="w-10 h-10 rounded-xl bg-[#CCFBF1] dark:bg-[#134E4A] text-[#0F766E] dark:text-[#2DD4BF] font-display font-extrabold text-sm flex items-center justify-center shrink-0">
                    {s.num}
                  </div>
                  <div>
                    <h3 className="font-display font-bold text-sm text-slate-900 dark:text-slate-100">
                      {s.title}
                    </h3>
                    <p className="text-xs text-slate-600 dark:text-slate-400 mt-1 leading-relaxed">
                      {s.desc}
                    </p>
                  </div>
                </div>
              ))}
            </div>

            <div className="space-y-3">
              <h2 className="font-display font-bold text-base text-slate-900 dark:text-slate-100 flex items-center gap-2">
                <Users className="w-4 h-4 text-[#0F766E] dark:text-[#2DD4BF]" />
                Comparez les 3 profils
              </h2>
              <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
                {profiles.map((p) => (
                  <div
                    key={p.title}
                    className={`rounded-2xl bg-white dark:bg-[#111827] border-2 ${p.color} p-4`}
                  >
                    <div className="inline-block px-2 py-0.5 rounded-full bg-slate-100 dark:bg-slate-800 text-[10px] font-bold text-slate-700 dark:text-slate-300 mb-2">
                      {p.badge}
                    </div>
                    <h3 className="font-display font-bold text-sm text-slate-900 dark:text-slate-100 mb-2">
                      {p.title}
                    </h3>
                    <ul className="space-y-1.5">
                      {p.perks.map((perk) => (
                        <li
                          key={perk}
                          className="text-xs text-slate-600 dark:text-slate-400 flex items-start gap-1.5"
                        >
                          <TrendingUp className="w-3.5 h-3.5 text-[#0F766E] dark:text-[#2DD4BF] shrink-0 mt-0.5" />
                          <span>{perk}</span>
                        </li>
                      ))}
                    </ul>
                  </div>
                ))}
              </div>
            </div>

            <button
              type="button"
              onClick={() => setGuestTab('auth')}
              className="w-full py-3.5 rounded-2xl bg-[#0F766E] hover:bg-[#115E59] text-white font-display font-bold text-sm shadow-md cursor-pointer"
            >
              Commencer maintenant
            </button>
          </div>
        ) : null}

        {guestTab === 'auth' ? (
          <div className="animate-fade-up px-4 py-6 space-y-4">
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-2.5">
                <img
                  src={LOGO_URL}
                  alt="BABAKO"
                  className="w-10 h-10 rounded-xl object-cover border border-slate-200 dark:border-slate-700"
                />
                <div>
                  <h1 className="font-display font-extrabold text-xl text-slate-900 dark:text-slate-100 leading-none">
                    Rejoindre BABAKO
                  </h1>
                  <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
                    Votre compte acheteur ou boutique en 30 secondes
                  </p>
                </div>
              </div>
              <button
                type="button"
                onClick={toggleDarkMode}
                aria-label="Basculer le thème"
                className="p-2 rounded-xl bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 text-slate-600 dark:text-slate-300 cursor-pointer"
              >
                {darkModeEnabled ? <Sun className="w-4 h-4" /> : <Moon className="w-4 h-4" />}
              </button>
            </div>

            <AuthCard initialMode="login" />
          </div>
        ) : null}
      </div>

      {/* 3-tab bottom bar for Guest */}
      <nav className="fixed bottom-0 left-0 right-0 z-40 bg-white/95 dark:bg-[#111827]/95 backdrop-blur-md border-t border-slate-200 dark:border-slate-800">
        <div className="max-w-3xl mx-auto h-16 px-4 grid grid-cols-3">
          {[
            { id: 'discover' as const, label: 'Découvrir', icon: <Compass className="w-5 h-5" /> },
            { id: 'guide' as const, label: 'Guide', icon: <BookOpen className="w-5 h-5" /> },
            { id: 'auth' as const, label: 'Connexion', icon: <LogIn className="w-5 h-5" /> },
          ].map((tab) => {
            const active = guestTab === tab.id;
            return (
              <button
                key={tab.id}
                type="button"
                onClick={() => setGuestTab(tab.id)}
                className={`flex flex-col items-center justify-center gap-1 cursor-pointer transition-colors ${
                  active
                    ? 'text-[#0F766E] dark:text-[#2DD4BF]'
                    : 'text-slate-500 dark:text-slate-400'
                }`}
              >
                {tab.icon}
                <span className={`text-[11px] ${active ? 'font-bold' : 'font-medium'}`}>
                  {tab.label}
                </span>
              </button>
            );
          })}
        </div>
      </nav>
    </div>
  );
};
