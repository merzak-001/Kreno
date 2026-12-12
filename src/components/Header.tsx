'use client';

import React, { useState, useEffect } from 'react';
import { Search, UserPlus, Sun, Moon, History, Menu, RefreshCw, Languages } from 'lucide-react';
import { useKreno } from '@/context/KrenoContext';
import { useLanguage } from '@/context/LanguageContext';
import { AuditLogModal } from '@/components/AuditLogModal';

interface HeaderProps {
  onOpenRegister: () => void;
  onOpenSidebar?: () => void;
}

export function Header({ onOpenRegister, onOpenSidebar }: HeaderProps) {
  const {
    searchQuery,
    setSearchQuery,
    theme,
    setTheme,
    userRole,
    syncStatus,
    pendingSyncCount,
    isOnline,
    lastSyncedAt,
    refreshFromSupabase,
  } = useKreno();
  const { lang, isRtl, toggleLang, t, tr } = useLanguage();
  const isOwner = userRole === 'owner';
  const [isAuditOpen, setIsAuditOpen] = useState(false);
  const [mounted, setMounted] = useState(false);

  useEffect(() => {
    setMounted(true);
  }, []);

  const toggleTheme = () => {
    setTheme(theme === 'dark' ? 'light' : 'dark');
  };

  return (
    <>
      <header className="h-16 bg-surface/95 dark:bg-surface/90 backdrop-blur-md border-b border-border-subtle px-4 sm:px-6 lg:px-8 flex items-center justify-between gap-3 sticky top-0 z-30 transition-colors w-full">
        {/* Mobile Menu Button + Search Input */}
        <div className="flex items-center gap-3 flex-1 max-w-md">
          {onOpenSidebar && (
            <button
              onClick={onOpenSidebar}
              className="p-2 rounded-lg border border-border-subtle bg-surface hover:bg-slate-100 dark:hover:bg-surface-hover text-slate-600 dark:text-slate-300 transition lg:hidden cursor-pointer shrink-0"
              aria-label={t('nav.openMenu')}
            >
              <Menu className="w-4 h-4" />
            </button>
          )}
          <div className="relative w-full">
            <Search
              className={`w-4 h-4 text-slate-400 absolute top-1/2 -translate-y-1/2 pointer-events-none ${
                isRtl ? 'right-3.5' : 'left-3.5'
              }`}
            />
            <input
              type="text"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder={t('header.search')}
              className="w-full pe-4 ps-10 py-2 bg-slate-100/80 dark:bg-surface-elevated border border-border-subtle rounded-lg text-xs font-normal focus:outline-none focus:ring-2 focus:ring-blue-600/20 focus:border-blue-600 transition-colors text-slate-900 dark:text-slate-100 placeholder-slate-400"
            />
          </div>
        </div>

        {/* Action Buttons, Language Switcher & Theme Switcher */}
        <div className="flex items-center gap-2 shrink-0">
          {/* Live Sync Status Pill */}
          <button
            onClick={() => refreshFromSupabase()}
            title={tr('Cliquer pour synchroniser maintenant avec Supabase & Android', 'اضغط للمزامنة الآن مع Supabase وتطبيق أندرويد')}
            className={`inline-flex items-center gap-1.5 px-2.5 py-1.5 rounded-lg border text-[11px] font-semibold transition cursor-pointer ${
              !isOnline
                ? 'bg-amber-50 dark:bg-amber-950/40 text-amber-700 dark:text-amber-300 border-amber-200 dark:border-amber-800'
                : syncStatus === 'synced' && pendingSyncCount === 0
                ? 'bg-emerald-50 dark:bg-emerald-950/40 text-emerald-700 dark:text-emerald-300 border-emerald-200 dark:border-emerald-800'
                : syncStatus === 'syncing'
                ? 'bg-sky-50 dark:bg-sky-950/40 text-sky-700 dark:text-sky-300 border-sky-200 dark:border-sky-800'
                : syncStatus === 'error' || pendingSyncCount > 0
                ? 'bg-rose-50 dark:bg-rose-950/40 text-rose-700 dark:text-rose-300 border-rose-200 dark:border-rose-800'
                : 'bg-slate-100 dark:bg-surface-elevated text-slate-500 border-border-subtle'
            }`}
          >
            <RefreshCw className={`w-3 h-3 ${syncStatus === 'syncing' ? 'animate-spin' : ''}`} />
            <span className="hidden md:inline">
              {!isOnline
                ? pendingSyncCount > 0
                  ? tr(`Hors ligne (${pendingSyncCount} en attente)`, `غير متصل (${pendingSyncCount} بالانتظار)`)
                  : t('header.offlineLocal')
                : syncStatus === 'syncing'
                ? t('header.syncing')
                : pendingSyncCount > 0
                ? tr(`À synchro (${pendingSyncCount})`, `للمزامنة (${pendingSyncCount})`)
                : syncStatus === 'synced'
                ? lastSyncedAt
                  ? `${t('header.synced')} • ${lastSyncedAt}`
                  : t('header.synced')
                : syncStatus === 'error'
                ? t('header.retrySync')
                : t('header.localMode')}
            </span>
          </button>

          {/* Language Switcher (FR <-> العربية) */}
          <button
            onClick={toggleLang}
            className="inline-flex items-center gap-1.5 px-2.5 py-2 rounded-lg border border-border-subtle bg-surface hover:bg-slate-100 dark:hover:bg-surface-hover text-slate-700 dark:text-slate-200 transition cursor-pointer text-xs font-semibold"
            title={lang === 'fr' ? 'التبديل إلى اللغة العربية' : 'Passer en Français'}
          >
            <Languages className="w-3.5 h-3.5 text-primary" />
            <span>{lang === 'fr' ? 'العربية' : 'FR'}</span>
          </button>

          {/* Audit Log Button (Owner only) */}
          {isOwner && (
            <button
              onClick={() => setIsAuditOpen(true)}
              className="flex items-center gap-1.5 px-3 py-2 rounded-lg border border-border-subtle bg-surface hover:bg-slate-100 dark:hover:bg-surface-hover text-slate-700 dark:text-slate-300 transition cursor-pointer text-xs font-medium"
              title={t('header.auditLog')}
            >
              <History className="w-3.5 h-3.5 text-slate-500 dark:text-slate-400" />
              <span className="hidden lg:inline">{t('header.auditLog')}</span>
            </button>
          )}

          {/* Dark / Light Mode Toggle Button */}
          <button
            onClick={toggleTheme}
            className="p-2 rounded-lg border border-border-subtle bg-surface hover:bg-slate-100 dark:hover:bg-surface-hover text-slate-600 dark:text-slate-300 transition cursor-pointer"
            title={mounted && theme === 'dark' ? t('header.lightMode') : t('header.darkMode')}
          >
            {mounted && theme === 'dark' ? (
              <Sun className="w-4 h-4 text-amber-400" />
            ) : (
              <Moon className="w-4 h-4 text-slate-600" />
            )}
          </button>

          {/* Quick Student Register Button */}
          <button
            onClick={onOpenRegister}
            className="flex items-center gap-2 bg-blue-600 hover:bg-blue-700 active:scale-[0.98] text-white px-3.5 py-2 rounded-lg text-xs font-medium shadow-xs transition-colors cursor-pointer"
          >
            <UserPlus className="w-3.5 h-3.5" />
            <span className="hidden sm:inline">{t('header.newDossier')}</span>
          </button>
        </div>
      </header>

      {/* Audit Log Modal */}
      {isOwner && (
        <AuditLogModal
          isOpen={isAuditOpen}
          onClose={() => setIsAuditOpen(false)}
        />
      )}
    </>
  );
}
