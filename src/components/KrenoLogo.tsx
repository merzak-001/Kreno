import React from 'react';

interface KrenoLogoProps {
  className?: string;
}

export function KrenoLogo({ className = 'w-10 h-10' }: KrenoLogoProps) {
  return (
    <svg
      xmlns="http://www.w3.org/2000/svg"
      viewBox="0 0 108 108"
      fill="none"
      className={className}
      aria-label="Logo Kreno"
    >
      <defs>
        <linearGradient id="krenoLogoBg" x1="12" y1="10" x2="98" y2="102" gradientUnits="userSpaceOnUse">
          <stop offset="0%" stopColor="#0F172A" />
          <stop offset="55%" stopColor="#1E3A8A" />
          <stop offset="100%" stopColor="#2563EB" />
        </linearGradient>
      </defs>
      <rect width="108" height="108" rx="24" fill="url(#krenoLogoBg)" />
      <circle cx="88" cy="20" r="28" fill="#38BDF8" fillOpacity="0.12" />
      {/* Outer steering wheel ring */}
      <circle cx="54" cy="54" r="30" stroke="#FFFFFF" strokeWidth="5.2" />
      {/* Top sky-cyan road arc */}
      <path d="M34 42 A23 23 0 0 1 74 42" stroke="#38BDF8" strokeWidth="2.4" strokeLinecap="round" />
      {/* Stylized K + steering hub fusion */}
      <rect x="42" y="38" width="5.6" height="32" rx="1.5" fill="#FFFFFF" />
      <path d="M48 54 L65 39" stroke="#FFFFFF" strokeWidth="5.6" strokeLinecap="round" />
      <path d="M50 53 L66 69" stroke="#38BDF8" strokeWidth="5.6" strokeLinecap="round" />
      <circle cx="44.8" cy="54" r="3.4" fill="#38BDF8" />
    </svg>
  );
}
