'use client';

import React, { useState } from 'react';
import { ShieldCheck, Lock, KeyRound, CheckCircle2, AlertTriangle } from 'lucide-react';
import { useKreno } from '@/context/KrenoContext';
import { useLanguage } from '@/context/LanguageContext';

export default function SecurityPage() {
  const { userRole, authEmail, settings, updateSettings } = useKreno();
  const { tr } = useLanguage();
  const isOwner = userRole === 'owner';

  // Password form state
  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [pwLoading, setPwLoading] = useState(false);
  const [pwFeedback, setPwFeedback] = useState<{ ok: boolean; text: string } | null>(null);

  // PIN form state
  const [currentPin, setCurrentPin] = useState('');
  const [newPin, setNewPin] = useState('');
  const [confirmPin, setConfirmPin] = useState('');
  const [pinFeedback, setPinFeedback] = useState<{ ok: boolean; text: string } | null>(null);

  if (!isOwner) {
    return (
      <div className="bg-surface p-10 rounded-2xl border border-border-subtle text-center space-y-2 max-w-md mx-auto mt-10">
        <ShieldCheck className="w-8 h-8 text-amber-500 mx-auto" />
        <h2 className="text-base font-semibold text-slate-900 dark:text-white">
          {tr('Accès réservé au Gérant', 'وصول مخصص للمسير فقط')}
        </h2>
        <p className="text-xs text-slate-500">
          {tr(
            "Seul le Gérant de l'auto-école peut consulter ou modifier le mot de passe et le code PIN.",
            'يحق لمسير مدرسة السياقة فقط الاطلاع على كلمة المرور والرمز السري أو تعديلهما.'
          )}
        </p>
      </div>
    );
  }

  const handlePasswordSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setPwFeedback(null);
    if (newPassword !== confirmPassword) {
      setPwFeedback({
        ok: false,
        text: tr('Les deux nouveaux mots de passe ne correspondent pas.', 'كلمتا المرور الجديدتان غير متطابقتين.'),
      });
      return;
    }
    setPwLoading(true);
    try {
      const res = await fetch('/api/auth/change-password', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ currentPassword, newPassword }),
      });
      const data = await res.json();
      if (!res.ok) {
        setPwFeedback({ ok: false, text: data.error || tr('Erreur lors de la mise à jour.', 'حدث خطأ أثناء التحديث.') });
      } else {
        setPwFeedback({ ok: true, text: tr('Mot de passe modifié avec succès.', 'تم تغيير كلمة المرور بنجاح.') });
        setCurrentPassword('');
        setNewPassword('');
        setConfirmPassword('');
      }
    } catch {
      setPwFeedback({ ok: false, text: tr('Impossible de contacter le serveur.', 'تعذّر الاتصال بالخادم.') });
    } finally {
      setPwLoading(false);
    }
  };

  const handlePinSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setPinFeedback(null);
    const activePin = (settings.owner_pin || '1234').trim();
    if (currentPin.trim() !== activePin) {
      setPinFeedback({ ok: false, text: tr('Code PIN actuel incorrect.', 'الرمز السري الحالي غير صحيح.') });
      return;
    }
    if (newPin.trim().length < 4) {
      setPinFeedback({
        ok: false,
        text: tr('Le nouveau code PIN doit contenir au moins 4 caractères.', 'يجب أن يحتوي الرمز السري الجديد على 4 أحرف على الأقل.'),
      });
      return;
    }
    if (newPin.trim() !== confirmPin.trim()) {
      setPinFeedback({
        ok: false,
        text: tr('Les deux nouveaux codes PIN ne correspondent pas.', 'الرمزان السريان الجديدان غير متطابقين.'),
      });
      return;
    }
    updateSettings({ owner_pin: newPin.trim() });
    setPinFeedback({ ok: true, text: tr('Code PIN Gérant mis à jour avec succès.', 'تم تحديث الرمز السري للمسير بنجاح.') });
    setCurrentPin('');
    setNewPin('');
    setConfirmPin('');
  };

  return (
    <div className="space-y-6 max-w-4xl">
      <div className="bg-surface p-6 rounded-2xl border border-border-subtle shadow-xs flex items-center justify-between flex-wrap gap-4">
        <div>
          <div className="flex items-center gap-2 mb-1">
            <span className="text-xs font-semibold px-2.5 py-0.5 rounded-md bg-amber-50 dark:bg-amber-950/60 text-amber-700 dark:text-amber-300 border border-amber-200 dark:border-amber-900">
              {tr('Gérant uniquement', 'للمسير فقط')}
            </span>
            {authEmail && (
              <span className="text-xs text-slate-400 font-mono">{authEmail}</span>
            )}
          </div>
          <h1 className="text-xl font-semibold text-slate-900 dark:text-white">
            {tr('Sécurité, Mot de passe & Code PIN', 'الأمان، كلمة المرور والرمز السري')}
          </h1>
          <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
            {tr(
              'Modifiez votre mot de passe de connexion et votre code PIN de bascule Gérant.',
              'قم بتغيير كلمة مرور تسجيل الدخول والرمز السري الخاص بالتبديل إلى وضع المسير.'
            )}
          </p>
        </div>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
        {/* 1. Change Owner Login Password */}
        <div className="bg-surface p-6 rounded-2xl border border-border-subtle shadow-xs space-y-4">
          <div className="flex items-center gap-2.5 border-b border-border-subtle pb-3">
            <div className="w-8 h-8 rounded-lg bg-blue-50 dark:bg-blue-950/60 text-blue-600 dark:text-blue-400 flex items-center justify-center">
              <Lock className="w-4 h-4" />
            </div>
            <div>
              <h2 className="font-semibold text-sm text-slate-900 dark:text-white">
                {tr('Changer mon mot de passe', 'تغيير كلمة المرور')}
              </h2>
              <p className="text-[11px] text-slate-400">
                {tr("Mot de passe de connexion à l'application", 'كلمة المرور الخاصة بتسجيل الدخول للتطبيق')}
              </p>
            </div>
          </div>

          <form onSubmit={handlePasswordSubmit} className="space-y-3 text-xs">
            <div>
              <label className="block font-semibold text-slate-600 dark:text-slate-300 mb-1">
                {tr('Mot de passe actuel', 'كلمة المرور الحالية')}
              </label>
              <input
                type="password"
                required
                value={currentPassword}
                onChange={(e) => setCurrentPassword(e.target.value)}
                className="w-full px-3 py-2 rounded-lg border border-border-subtle bg-slate-50 dark:bg-surface-elevated"
              />
            </div>
            <div>
              <label className="block font-semibold text-slate-600 dark:text-slate-300 mb-1">
                {tr('Nouveau mot de passe (min. 6 caractères)', 'كلمة المرور الجديدة (6 أحرف على الأقل)')}
              </label>
              <input
                type="password"
                required
                minLength={6}
                value={newPassword}
                onChange={(e) => setNewPassword(e.target.value)}
                className="w-full px-3 py-2 rounded-lg border border-border-subtle bg-slate-50 dark:bg-surface-elevated"
              />
            </div>
            <div>
              <label className="block font-semibold text-slate-600 dark:text-slate-300 mb-1">
                {tr('Confirmer le nouveau mot de passe', 'تأكيد كلمة المرور الجديدة')}
              </label>
              <input
                type="password"
                required
                minLength={6}
                value={confirmPassword}
                onChange={(e) => setConfirmPassword(e.target.value)}
                className="w-full px-3 py-2 rounded-lg border border-border-subtle bg-slate-50 dark:bg-surface-elevated"
              />
            </div>

            {pwFeedback && (
              <div
                className={`p-2.5 rounded-lg border text-[11px] font-semibold flex items-center gap-2 ${
                  pwFeedback.ok
                    ? 'bg-emerald-50 dark:bg-emerald-950/30 border-emerald-200 text-emerald-700 dark:text-emerald-300'
                    : 'bg-amber-50 dark:bg-amber-950/30 border-amber-200 text-amber-800 dark:text-amber-200'
                }`}
              >
                {pwFeedback.ok ? <CheckCircle2 className="w-4 h-4 shrink-0" /> : <AlertTriangle className="w-4 h-4 shrink-0" />}
                <span>{pwFeedback.text}</span>
              </div>
            )}

            <button
              type="submit"
              disabled={pwLoading}
              className="w-full py-2.5 rounded-lg bg-blue-600 hover:bg-blue-700 disabled:opacity-50 text-white font-semibold cursor-pointer transition"
            >
              {pwLoading ? tr('Mise à jour...', 'جارٍ التحديث...') : tr('Enregistrer le mot de passe', 'حفظ كلمة المرور')}
            </button>
          </form>
        </div>

        {/* 2. Change Owner PIN */}
        <div className="bg-surface p-6 rounded-2xl border border-border-subtle shadow-xs space-y-4">
          <div className="flex items-center gap-2.5 border-b border-border-subtle pb-3">
            <div className="w-8 h-8 rounded-lg bg-amber-50 dark:bg-amber-950/60 text-amber-600 dark:text-amber-400 flex items-center justify-center">
              <KeyRound className="w-4 h-4" />
            </div>
            <div>
              <h2 className="font-semibold text-sm text-slate-900 dark:text-white">
                {tr('Changer le Code PIN Gérant', 'تغيير الرمز السري للمسير')}
              </h2>
              <p className="text-[11px] text-slate-400">
                {tr('Utilisé pour quitter le mode Secrétaire', 'يُستخدم للخروج من وضع السكرتارية')}
              </p>
            </div>
          </div>

          <form onSubmit={handlePinSubmit} className="space-y-3 text-xs">
            <div>
              <label className="block font-semibold text-slate-600 dark:text-slate-300 mb-1">
                {tr('Code PIN actuel', 'الرمز السري الحالي')}
              </label>
              <input
                type="password"
                required
                value={currentPin}
                onChange={(e) => setCurrentPin(e.target.value)}
                placeholder="••••"
                className="w-full px-3 py-2 rounded-lg border border-border-subtle bg-slate-50 dark:bg-surface-elevated font-mono"
              />
            </div>
            <div>
              <label className="block font-semibold text-slate-600 dark:text-slate-300 mb-1">
                {tr('Nouveau Code PIN (min. 4 caractères)', 'الرمز السري الجديد (4 أحرف على الأقل)')}
              </label>
              <input
                type="password"
                required
                minLength={4}
                maxLength={12}
                value={newPin}
                onChange={(e) => setNewPin(e.target.value)}
                placeholder="••••"
                className="w-full px-3 py-2 rounded-lg border border-border-subtle bg-slate-50 dark:bg-surface-elevated font-mono"
              />
            </div>
            <div>
              <label className="block font-semibold text-slate-600 dark:text-slate-300 mb-1">
                {tr('Confirmer le nouveau Code PIN', 'تأكيد الرمز السري الجديد')}
              </label>
              <input
                type="password"
                required
                minLength={4}
                maxLength={12}
                value={confirmPin}
                onChange={(e) => setConfirmPin(e.target.value)}
                placeholder="••••"
                className="w-full px-3 py-2 rounded-lg border border-border-subtle bg-slate-50 dark:bg-surface-elevated font-mono"
              />
            </div>

            {pinFeedback && (
              <div
                className={`p-2.5 rounded-lg border text-[11px] font-semibold flex items-center gap-2 ${
                  pinFeedback.ok
                    ? 'bg-emerald-50 dark:bg-emerald-950/30 border-emerald-200 text-emerald-700 dark:text-emerald-300'
                    : 'bg-amber-50 dark:bg-amber-950/30 border-amber-200 text-amber-800 dark:text-amber-200'
                }`}
              >
                {pinFeedback.ok ? <CheckCircle2 className="w-4 h-4 shrink-0" /> : <AlertTriangle className="w-4 h-4 shrink-0" />}
                <span>{pinFeedback.text}</span>
              </div>
            )}

            <button
              type="submit"
              className="w-full py-2.5 rounded-lg bg-amber-600 hover:bg-amber-700 text-white font-semibold cursor-pointer transition"
            >
              {tr('Mettre à jour le Code PIN', 'تحديث الرمز السري')}
            </button>
          </form>
        </div>
      </div>
    </div>
  );
}
