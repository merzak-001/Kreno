'use client';

import React, { createContext, useContext, useState, useEffect, useCallback } from 'react';
import { Language, TRANSLATIONS } from '@/lib/i18n/translations';
import { createClient } from '@/lib/supabase/client';

interface LanguageContextValue {
  lang: Language;
  isRtl: boolean;
  setLang: (next: Language) => void;
  toggleLang: () => void;
  t: (key: string) => string;
  tr: (fr: string, ar: string) => string;
}

const LanguageContext = createContext<LanguageContextValue>({
  lang: 'fr',
  isRtl: false,
  setLang: () => {},
  toggleLang: () => {},
  t: (key) => TRANSLATIONS[key]?.fr ?? key,
  tr: (fr) => fr,
});

function parseLanguage(val: unknown): Language | null {
  return val === 'ar' || val === 'fr' ? val : null;
}

export function LanguageProvider({ children }: { children: React.ReactNode }) {
  const [lang, setLangState] = useState<Language>('fr');

  // 1. Instant local restore (offline-first, zero flicker)
  useEffect(() => {
    try {
      const saved = parseLanguage(localStorage.getItem('kreno_lang'));
      if (saved) setLangState(saved);
    } catch {
      // ignore storage access errors
    }
  }, []);

  // 2. Sync saved language from the signed-in Supabase user account (user_metadata.preferred_language)
  useEffect(() => {
    let active = true;
    const supabase = createClient();

    const applyFromUser = (meta: Record<string, unknown> | undefined) => {
      if (!active) return;
      const accountLang = parseLanguage(meta?.preferred_language);
      if (accountLang) {
        setLangState(accountLang);
        try {
          localStorage.setItem('kreno_lang', accountLang);
        } catch {
          // ignore
        }
      }
    };

    supabase.auth
      .getUser()
      .then(({ data }) => applyFromUser(data.user?.user_metadata))
      .catch(() => {
        // offline fallback
      });

    const { data: listener } = supabase.auth.onAuthStateChange((_event, session) => {
      applyFromUser(session?.user?.user_metadata);
    });

    return () => {
      active = false;
      listener.subscription.unsubscribe();
    };
  }, []);

  // 3. Apply dir & lang to <html> whenever language changes
  useEffect(() => {
    const html = document.documentElement;
    html.lang = lang;
    html.dir = lang === 'ar' ? 'rtl' : 'ltr';
    try {
      localStorage.setItem('kreno_lang', lang);
    } catch {
      // ignore
    }
  }, [lang]);

  const persistToAccount = useCallback((next: Language) => {
    try {
      const supabase = createClient();
      supabase.auth.updateUser({ data: { preferred_language: next } }).catch(() => {
        // offline fallback: localStorage still retains preference
      });
    } catch {
      // ignore
    }
  }, []);

  const setLang = useCallback(
    (next: Language) => {
      setLangState(next);
      persistToAccount(next);
    },
    [persistToAccount]
  );

  const toggleLang = useCallback(() => {
    setLangState((prev) => {
      const next: Language = prev === 'fr' ? 'ar' : 'fr';
      persistToAccount(next);
      return next;
    });
  }, [persistToAccount]);

  const t = useCallback(
    (key: string) => {
      const entry = TRANSLATIONS[key];
      if (!entry) return key;
      return lang === 'ar' ? entry.ar : entry.fr;
    },
    [lang]
  );

  const tr = useCallback(
    (fr: string, ar: string) => (lang === 'ar' ? ar : fr),
    [lang]
  );

  return (
    <LanguageContext.Provider
      value={{
        lang,
        isRtl: lang === 'ar',
        setLang,
        toggleLang,
        t,
        tr,
      }}
    >
      {children}
    </LanguageContext.Provider>
  );
}

export function useLanguage() {
  return useContext(LanguageContext);
}
