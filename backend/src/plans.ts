// Forfaits Premium officiels : le prix est TOUJOURS décidé ici, jamais par l'application.
export const OFFICIAL_PREMIUM_PLANS: Record<string, { code: string; name: string; amount_fcfa: number; duration_days: number }> = {
  '1_month': { code: '1_month', name: '1 Mois (Découverte)', amount_fcfa: 1500, duration_days: 30 },
  '3_months': { code: '3_months', name: '3 Mois (Populaire)', amount_fcfa: 4000, duration_days: 90 },
  '6_months': { code: '6_months', name: '6 Mois (Grossiste)', amount_fcfa: 7500, duration_days: 180 },
  '1_year': { code: '1_year', name: '1 An (VIP / Pro)', amount_fcfa: 12000, duration_days: 365 },
};
