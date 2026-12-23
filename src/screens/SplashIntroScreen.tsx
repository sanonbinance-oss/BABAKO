import React, { useEffect, useState } from 'react';
import { LOGO_URL } from '../constants';

interface SplashIntroScreenProps {
  onFinish: () => void;
}

export const SplashIntroScreen: React.FC<SplashIntroScreenProps> = ({ onFinish }) => {
  const [progress, setProgress] = useState(0);

  useEffect(() => {
    const start = Date.now();
    const duration = 1550;
    const timer = window.setInterval(() => {
      const elapsed = Date.now() - start;
      const pct = Math.min(100, (elapsed / duration) * 100);
      setProgress(pct);
      if (elapsed >= duration) {
        window.clearInterval(timer);
        onFinish();
      }
    }, 30);
    return () => window.clearInterval(timer);
  }, [onFinish]);

  return (
    <div
      onClick={onFinish}
      className="fixed inset-0 z-[150] flex flex-col items-center justify-center bg-gradient-to-br from-[#0F766E] via-[#115E59] to-[#134E4A] text-white cursor-pointer select-none px-6"
    >
      <div className="relative flex items-center justify-center mb-6">
        <div className="absolute w-36 h-36 rounded-full bg-[#D97706]/40 blur-2xl animate-pulse-halo" />
        <div className="relative w-24 h-24 rounded-3xl overflow-hidden shadow-2xl border-2 border-white/25 bg-white">
          <img
            src={LOGO_URL}
            alt="Logo BABAKO"
            className="w-full h-full object-cover"
          />
        </div>
      </div>

      <h1 className="font-display font-extrabold text-4xl tracking-tight text-white">
        BABAKO
      </h1>
      <p className="text-[#CCFBF1] font-semibold text-sm tracking-wide mt-1.5">
        Détail • Gros • Burkina Faso
      </p>
      <p className="text-white/75 text-xs text-center max-w-xs mt-3 leading-relaxed">
        La marketplace B2B/B2C des grossistes, commerçants et acheteurs à Ouaga, Bobo et partout au Faso.
      </p>

      <div className="w-52 h-1.5 rounded-full bg-white/20 overflow-hidden mt-8">
        <div
          className="h-full rounded-full bg-[#FBBF24] transition-all duration-75"
          style={{ width: `${progress}%` }}
        />
      </div>
      <span className="text-[11px] text-white/60 mt-3">Touchez pour passer</span>
    </div>
  );
};
