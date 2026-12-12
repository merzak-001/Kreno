'use client';

import React, { useState } from 'react';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { KrenoLogo } from '@/components/KrenoLogo';
import { useLanguage } from '@/context/LanguageContext';
import {
  Lock,
  Mail,
  LogIn,
  Eye,
  EyeOff,
  ArrowLeft,
  ShieldCheck,
  CheckCircle2,
  Languages,
} from 'lucide-react';

export default function LoginPage() {
  const router = useRouter();
  const { tr, isRtl, lang, toggleLang } = useLanguage();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [isLoading, setIsLoading] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setIsLoading(true);

    try {
      const res = await fetch('/api/auth/login', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ email, password }),
      });

      const data = await res.json();
      if (!res.ok) {
        setError(data.error || tr('Identifiants invalides.', 'بيانات الدخول غير صحيحة.'));
        setIsLoading(false);
        return;
      }

      router.push(data.redirectTo || '/dashboard');
      router.refresh();
    } catch {
      setError(tr('Impossible de contacter le serveur.', 'تعذّر الاتصال بالخادم.'));
      setIsLoading(false);
    }
  };

  return (
    <div className="min-h-screen w-full grid grid-cols-1 lg:grid-cols-12 bg-slate-950 text-slate-100">
      {/* Left Brand & Visual Panel */}
      <div className="hidden lg:flex lg:col-span-7 relative flex-col justify-between p-10 overflow-hidden border-e border-white/10 bg-slate-900">
        <div className="flex items-center justify-between">
          <Link href="/" className="flex items-center gap-2.5 group">
            <KrenoLogo className="w-10 h-10 rounded-lg" />
            <div>
              <span className="font-semibold text-lg text-white block leading-none">Kreno</span>
              <span className="text-[11px] text-slate-400">
                {tr('Gestion auto-école', 'تسيير مدرسة السياقة')}
              </span>
            </div>
          </Link>

          <Link
            href="/"
            className="inline-flex items-center gap-1.5 text-xs font-medium text-slate-300 hover:text-white px-3 py-1.5 rounded-lg bg-white/5 hover:bg-white/10 border border-white/10 transition"
          >
            <ArrowLeft className={`w-3.5 h-3.5 ${isRtl ? 'rotate-180' : ''}`} />
            <span>{tr("Retour à l'accueil", 'العودة إلى الرئيسية')}</span>
          </Link>
        </div>

        <div className="my-auto py-8 space-y-6 max-w-xl">
          <div className="rounded-2xl overflow-hidden border border-white/10 bg-slate-900">
            {/* eslint-disable-next-line @next/next/no-img-element */}
            <img
              src="/images/hero-kreno.jpg"
              alt="Kreno Auto-École"
              className="w-full h-64 object-cover"
            />
          </div>

          <div className="space-y-3">
            <h2 className="text-2xl font-medium text-white">
              {tr(
                'Dossiers, planning 30 h et examens de votre auto-école',
                'ملفات المترشحين، برنامج 30 ساعة وامتحانات مدرستك للسياقة'
              )}
            </h2>
            <p className="text-sm text-slate-300 leading-relaxed">
              {tr(
                'Connectez-vous avec votre compte gérant ou secrétariat.',
                'سجّل الدخول باستخدام حساب المسير أو السكرتارية.'
              )}
            </p>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5 pt-2 text-xs text-slate-300">
              <div className="flex items-center gap-2">
                <CheckCircle2 className="w-4 h-4 text-slate-400 shrink-0" />
                <span>{tr('Session mémorisée sur ce poste', 'الجلسة محفوظة على هذا الجهاز')}</span>
              </div>
              <div className="flex items-center gap-2">
                <CheckCircle2 className="w-4 h-4 text-slate-400 shrink-0" />
                <span>{tr('Accès séparés gérant et secrétaire', 'صلاحيات منفصلة للمسير والسكرتير')}</span>
              </div>
            </div>
          </div>
        </div>

        <div className="text-xs text-slate-500">
          {tr(
            'Kreno Auto-École • Connexion chiffrée Supabase Auth',
            'Kreno • اتصال مشفّر عبر Supabase Auth'
          )}
        </div>
      </div>

      {/* Right Login Form Panel */}
      <div className="lg:col-span-5 flex flex-col justify-center items-center p-6 sm:p-10 bg-slate-950">
        <div className="w-full max-w-md space-y-6">
          <div className="flex items-center justify-between lg:hidden">
            <Link href="/" className="flex items-center gap-2">
              <KrenoLogo className="w-9 h-9 rounded-lg" />
              <span className="font-semibold text-base text-white">Kreno</span>
            </Link>
            <Link
              href="/"
              className="inline-flex items-center gap-1 text-xs text-slate-400 hover:text-white"
            >
              <ArrowLeft className={`w-3.5 h-3.5 ${isRtl ? 'rotate-180' : ''}`} />
              <span>{tr('Accueil', 'الرئيسية')}</span>
            </Link>
          </div>

          <div className="bg-slate-900 rounded-2xl border border-white/10 p-7 sm:p-8 space-y-6">
            <div className="flex items-start justify-between gap-3">
              <div className="space-y-1.5">
                <h1 className="text-2xl font-medium text-white">
                  {tr('Connexion', 'تسجيل الدخول')}
                </h1>
                <p className="text-xs text-slate-400">
                  {tr('Identifiants fournis par votre auto-école', 'بيانات الدخول المقدّمة من مدرسة السياقة')}
                </p>
              </div>
              <button
                type="button"
                onClick={toggleLang}
                className="inline-flex items-center gap-1.5 px-2.5 py-1.5 rounded-lg bg-white/5 hover:bg-white/10 border border-white/10 text-xs font-medium text-slate-200 transition cursor-pointer shrink-0"
                title={tr('Passer en arabe', 'التبديل إلى الفرنسية')}
              >
                <Languages className="w-3.5 h-3.5 text-blue-400" />
                <span>{lang === 'fr' ? 'العربية' : 'FR'}</span>
              </button>
            </div>

            <form onSubmit={handleSubmit} className="space-y-4 text-xs">
              <div>
                <label className="block font-semibold text-slate-300 mb-1.5">
                  {tr('Adresse email', 'البريد الإلكتروني')}
                </label>
                <div className="relative">
                  <Mail className="w-4 h-4 text-slate-400 absolute start-3.5 top-1/2 -translate-y-1/2" />
                  <input
                    type="email"
                    required
                    autoFocus
                    value={email}
                    onChange={(e) => setEmail(e.target.value)}
                    placeholder="gerant@autoecole.dz"
                    className="w-full ps-10 pe-3.5 py-3 rounded-lg border border-white/10 bg-slate-950/80 text-white font-medium placeholder:text-slate-500 focus:outline-none focus:ring-2 focus:ring-blue-500/40 focus:border-blue-500 transition-colors"
                  />
                </div>
              </div>

              <div>
                <label className="block font-semibold text-slate-300 mb-1.5">
                  {tr('Mot de passe', 'كلمة المرور')}
                </label>
                <div className="relative">
                  <Lock className="w-4 h-4 text-slate-400 absolute start-3.5 top-1/2 -translate-y-1/2" />
                  <input
                    type={showPassword ? 'text' : 'password'}
                    required
                    value={password}
                    onChange={(e) => setPassword(e.target.value)}
                    placeholder="••••••••"
                    className="w-full ps-10 pe-10 py-3 rounded-lg border border-white/10 bg-slate-950/80 text-white font-medium placeholder:text-slate-500 focus:outline-none focus:ring-2 focus:ring-blue-500/40 focus:border-blue-500 transition"
                  />
                  <button
                    type="button"
                    onClick={() => setShowPassword((prev) => !prev)}
                    className="absolute end-3 top-1/2 -translate-y-1/2 text-slate-400 hover:text-slate-200 cursor-pointer"
                    aria-label={showPassword ? tr('Masquer', 'إخفاء') : tr('Afficher', 'إظهار')}
                  >
                    {showPassword ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
                  </button>
                </div>
              </div>

              {error && (
                <div className="p-3 rounded-lg bg-rose-500/10 border border-rose-500/30 text-rose-300 font-semibold">
                  {error}
                </div>
              )}

              <button
                type="submit"
                disabled={isLoading}
                className="w-full py-3 rounded-lg bg-blue-600 hover:bg-blue-500 disabled:opacity-50 text-white font-semibold flex items-center justify-center gap-2 transition-colors cursor-pointer"
              >
                <LogIn className="w-4 h-4" />
                <span>{isLoading ? tr('Connexion en cours', 'جارٍ تسجيل الدخول...') : tr('Se connecter', 'تسجيل الدخول')}</span>
              </button>
            </form>

            <div className="pt-3 border-t border-white/10 text-[11px] text-slate-400 text-center">
              {tr(
                'La première connexion nécessite internet. La session reste ensuite ouverte sur ce poste jusqu’à la déconnexion.',
                'يتطلب تسجيل الدخول لأول مرة اتصالاً بالإنترنت، ثم تبقى الجلسة مفتوحة على هذا الجهاز حتى تسجيل الخروج.'
              )}
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
