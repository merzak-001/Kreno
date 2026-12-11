import React from 'react';

interface KrenoLogoProps {
  className?: string;
}

export function KrenoLogo({ className = 'w-10 h-10' }: KrenoLogoProps) {
  return (
    <svg
      xmlns="http://www.w3.org/2000/svg"
      viewBox="0 0 64 64"
      fill="none"
      className={className}
      aria-label="Logo Kreno"
    >
      <rect width="64" height="64" rx="14" fill="#2563EB" />
      <path d="M22 18V46" stroke="white" strokeWidth="5.5" strokeLinecap="round" />
      <path
        d="M42 19L26 32L43 45"
        stroke="white"
        strokeWidth="5.5"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  );
}
