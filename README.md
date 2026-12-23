# BABAKO (React Web)

Marketplace B2B/B2C du Burkina Faso réécrite en **React + Vite + TypeScript + Tailwind CSS v4** à partir de l'application Android originale `BABAKO`.

## Fonctionnalités principales

- **Accueil & Guide invité** : présentation des profils (`Particulier`, `Commerçant`, `Grossiste`), guide en 4 étapes, inscription et connexion.
- **Catalogue intelligent** : recherche texte et vocale (Web Speech API), filtres par ville du Burkina, catégorie, rôle vendeur, `Prix Grossistes`, `Promos Flash` et `Paiement livraison`, carrousel promotionnel, bannière d'annonce globale, produits vus récemment et grille Bento 2 colonnes.
- **Fiche produit complète** : prix détail / promo / gros (MOQ), calculateur de marge revendeur, générateur d'affiche **Statut WhatsApp** (Canvas PNG téléchargeable), notation vendeur, bouton WhatsApp et appel direct.
- **Demandes d'achat** : fil public filtrable par ville avec publication et réponse directe sur WhatsApp.
- **Panier & Commandes Escrow** : application automatique du tarif gros, résumé WhatsApp, enregistrement de commande, choix du transporteur (`TSR`, `STAF`, `Rakieta`, `Retrait sur place`), validation de réception par code PIN à 4 chiffres et gestion des litiges.
- **Boutique / Compte vendeur** : suivi des abonnements officiels (`1 Mois`, `3 Mois`, `6 Mois`, `1 An`), activation de codes prépayés (`BBK-XXXX-XXXX`), statistiques vues/clics WhatsApp, gestion du stock, édition et suppression des annonces, mode clair/sombre.
- **Console Super-Admin** : tableau de bord, validation/refus des demandes d'abonnement, génération et suppression de codes `BBK`, modération des utilisateurs et produits, arbitrage des litiges, édition de la bannière globale et journaux d'audit.

## Mode local & persistance

Cette version web autonome utilise **`localStorage`** pour persister les utilisateurs, annonces, panier, commandes, avis, codes d'activation, demandes d'abonnement, favoris et thème.

Comptes de démonstration pré-remplissables depuis l'onglet **Connexion** :
- **Grossiste** : `+22670123456` / `demo`
- **Commerçant** : `+22665889900` / `demo`
- **Acheteur** : `+22654112233` / `demo`
- **Super-Admin** : `+22607452674` / `admin`

Codes d'activation prépayés de démonstration :
- `BBK-2026-1001` (1 Mois)
- `BBK-2026-3003` (3 Mois)

## Développement

```bash
npm install
npm run dev      # Serveur Vite sur http://0.0.0.0:3000
npm run lint     # Vérification TypeScript
npm run build    # Build de production
```
