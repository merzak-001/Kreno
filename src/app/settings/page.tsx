'use client';

import React, { useState } from 'react';
import { 
  Settings as SettingsIcon, 
  Clock, 
  Calendar, 
  Check, 
  Plus, 
  Trash2, 
  AlertTriangle,
  Building,
  ShieldCheck,
  Languages,
  DollarSign,
  UserPlus,
} from 'lucide-react';
import { useKreno } from '@/context/KrenoContext';
import { useLanguage } from '@/context/LanguageContext';
import { DayOfWeek } from '@/types/kreno';
import { DateInput } from '@/components/DateInput';

export default function SettingsPage() {
  const { 
    settings, 
    updateSettings, 
    addUnavailablePeriod, 
    removeUnavailablePeriod, 
    school, 
    setSchool, 
    userRole,
    lang,
    setLang
  } = useKreno();
  const { tr } = useLanguage();
  const isOwner = userRole === 'owner';

  // State for adding unavailable period
  const [unDate, setUnDate] = useState('2026-12-01');
  const [unPeriod, setUnPeriod] = useState<'full_day' | 'morning' | 'afternoon'>('full_day');
  const [unReason, setUnReason] = useState('Fermeture exceptionnelle');

  // State for creating a Secretary account linked to this school
  const [secName, setSecName] = useState('');
  const [secEmail, setSecEmail] = useState('');
  const [secPassword, setSecPassword] = useState('');
  const [secLoading, setSecLoading] = useState(false);
  const [secFeedback, setSecFeedback] = useState<{ ok: boolean; text: string } | null>(null);

  const handleCreateSecretary = async (e: React.FormEvent) => {
    e.preventDefault();
    setSecFeedback(null);
    setSecLoading(true);
    try {
      const res = await fetch('/api/auth/create-secretary', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          fullName: secName,
          email: secEmail,
          password: secPassword,
        }),
      });
      const data = await res.json();
      if (!res.ok) {
        setSecFeedback({ ok: false, text: data.error || tr('Erreur lors de la création.', 'حدث خطأ أثناء إنشاء الحساب.') });
      } else {
        setSecFeedback({
          ok: true,
          text: tr(
            `Compte Secrétaire créé pour ${data.secretary.email}.`,
            `تم إنشاء حساب السكرتير بنجاح للبريد ${data.secretary.email}.`
          ),
        });
        setSecName('');
        setSecEmail('');
        setSecPassword('');
      }
    } catch {
      setSecFeedback({ ok: false, text: tr('Impossible de contacter le serveur.', 'تعذّر الاتصال بالخادم.') });
    } finally {
      setSecLoading(false);
    }
  };

  const daysList: { id: DayOfWeek; label: string }[] = [
    { id: 'saturday', label: tr('Samedi', 'السبت') },
    { id: 'sunday', label: tr('Dimanche', 'الأحد') },
    { id: 'monday', label: tr('Lundi', 'الإثنين') },
    { id: 'tuesday', label: tr('Mardi', 'الثلاثاء') },
    { id: 'wednesday', label: tr('Mercredi', 'الأربعاء') },
    { id: 'thursday', label: tr('Jeudi', 'الخميس') },
    { id: 'friday', label: tr('Vendredi (Jour de Repos Hebdomadaire)', 'الجمعة (يوم الراحة الأسبوعي)') },
  ];

  const formatPeriodLabel = (p: string) => {
    if (p === 'full_day') return tr('Journée entière', 'اليوم كامل');
    if (p === 'morning') return tr('Matinée', 'الفترة الصباحية');
    if (p === 'afternoon') return tr('Après-midi', 'الفترة المسائية');
    return p;
  };

  if (!isOwner) {
    return (
      <div className="bg-surface p-12 rounded-2xl border border-border-subtle text-center space-y-3 shadow-xs">
        <h3 className="text-base font-semibold text-slate-800 dark:text-slate-200">
          {tr('Accès Restreint', 'وصول مقيد')}
        </h3>
        <p className="text-xs text-slate-500 dark:text-slate-400">
          {tr(
            "Seul le Propriétaire (Gérant de l'auto-école) peut modifier les paramètres généraux, jours ouvrables et tarifs.",
            'يحق لصاحب مدرسة السياقة (المسير) فقط تعديل الإعدادات العامة وأيام العمل والتسعيرة.'
          )}
        </p>
      </div>
    );
  }

  const toggleDay = (day: DayOfWeek) => {
    let updated: DayOfWeek[];
    if (settings.working_days.includes(day)) {
      updated = settings.working_days.filter(d => d !== day);
    } else {
      updated = [...settings.working_days, day];
    }
    updateSettings({ working_days: updated });
  };

  const handleAddUnavailable = (e: React.FormEvent) => {
    e.preventDefault();
    if (!unDate || !unReason) return;
    addUnavailablePeriod({
      date: unDate,
      period: unPeriod,
      reason: unReason,
    });
    setUnReason('');
  };

  return (
    <div className="space-y-6 w-full">
      
      {/* Title */}
      <div className="bg-surface p-6 rounded-2xl border border-border-subtle shadow-xs flex items-center justify-between flex-wrap gap-4 transition-colors">
        <div>
          <div className="flex items-center gap-2 mb-1">
            <span className="text-xs font-semibold px-2.5 py-0.5 rounded-md bg-blue-50 dark:bg-blue-950/60 text-blue-700 dark:text-blue-300 border border-blue-200 dark:border-blue-900">
              {tr('Configuration Système', 'إعدادات النظام')}
            </span>
            <span className="text-xs text-slate-400 font-medium font-mono">
              • {tr('Gérance Auto-École', 'تسيير مدرسة السياقة')}
            </span>
          </div>
          <h1 className="text-xl font-semibold text-slate-900 dark:text-white">
            {tr('Paramètres Généraux & Réglementaires', 'الإعدادات العامة والتنظيمية')}
          </h1>
          <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
            {tr(
              "Informations de l'agrément ministériel, planning d'ouverture hebdomadaire et grille des frais.",
              'معلومات الاعتماد الوزاري، أيام العمل الأسبوعية، وجدول التسعيرة.'
            )}
          </p>
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">

        {/* 1. School Information Card */}
        <div className="bg-surface p-6 rounded-2xl border border-border-subtle shadow-xs space-y-4">
          <div className="flex items-center gap-2.5 border-b border-border-subtle pb-3">
            <div className="w-8 h-8 rounded-lg bg-blue-50 dark:bg-blue-950/60 text-blue-600 dark:text-blue-400 flex items-center justify-center font-medium">
              <Building className="w-4 h-4" />
            </div>
            <div>
              <h3 className="font-semibold text-sm text-slate-900 dark:text-white">
                {tr('Agrément & Établissement', 'الاعتماد ومعلومات المؤسسة')}
              </h3>
              <p className="text-[11px] text-slate-400">
                {tr('Coordonnées imprimées sur les bordereaux et formulaires Daïra', 'البيانات المطبوعة على الجداول واستمارات الدائرة')}
              </p>
            </div>
          </div>

          <div className="space-y-3 text-xs">
            <div>
              <label className="block text-slate-400 text-[11px] mb-1">{tr('Raison Sociale / Nom :', 'تسمية مدرسة السياقة:')}</label>
              <input 
                type="text" 
                value={school.name}
                onChange={(e) => setSchool(prev => ({ ...prev, name: e.target.value }))}
                className="w-full px-3 py-2 bg-slate-50 dark:bg-surface-elevated border border-border-subtle rounded-lg font-medium text-slate-900 dark:text-white"
              />
            </div>

            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="block text-slate-400 text-[11px] mb-1">{tr("N° d'Agrément :", 'رقم الاعتماد:')}</label>
                <input 
                  type="text" 
                  value={school.agrement_number}
                  onChange={(e) => setSchool(prev => ({ ...prev, agrement_number: e.target.value }))}
                  className="w-full px-3 py-2 bg-slate-50 dark:bg-surface-elevated border border-border-subtle rounded-lg font-mono font-medium text-slate-900 dark:text-white"
                />
              </div>
              <div>
                <label className="block text-slate-400 text-[11px] mb-1">{tr("Date d'Agrément :", 'تاريخ الاعتماد:')}</label>
                <DateInput 
                  value={school.agrement_date || '2021-04-15'}
                  onChange={(val) => setSchool(prev => ({ ...prev, agrement_date: val }))}
                  className="w-full px-3 py-2 bg-slate-50 dark:bg-surface-elevated border border-border-subtle rounded-lg font-medium text-slate-900 dark:text-white"
                />
              </div>
            </div>

            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="block text-slate-400 text-[11px] mb-1">{tr('Gérant / Propriétaire :', 'المسير / المالك:')}</label>
                <input 
                  type="text" 
                  value={school.owner_name}
                  onChange={(e) => setSchool(prev => ({ ...prev, owner_name: e.target.value }))}
                  className="w-full px-3 py-2 bg-slate-50 dark:bg-surface-elevated border border-border-subtle rounded-lg font-medium text-slate-900 dark:text-white"
                />
              </div>
              <div>
                <label className="block text-slate-400 text-[11px] mb-1">{tr("Téléphone de l'école :", 'هاتف المدرسة:')}</label>
                <input 
                  type="text" 
                  value={school.phone}
                  onChange={(e) => setSchool(prev => ({ ...prev, phone: e.target.value }))}
                  className="w-full px-3 py-2 bg-slate-50 dark:bg-surface-elevated border border-border-subtle rounded-lg font-mono font-medium text-slate-900 dark:text-white"
                />
              </div>
            </div>

            <div>
              <label className="block text-slate-400 text-[11px] mb-1">{tr('Adresse complète :', 'العنوان الكامل:')}</label>
              <input 
                type="text" 
                value={school.address}
                onChange={(e) => setSchool(prev => ({ ...prev, address: e.target.value }))}
                className="w-full px-3 py-2 bg-slate-50 dark:bg-surface-elevated border border-border-subtle rounded-lg font-medium text-slate-900 dark:text-white"
              />
            </div>

            <div>
              <label className="block text-slate-400 text-[11px] mb-1">
                {tr('Code PIN Gérant (pour quitter le mode Secrétaire) :', 'الرمز السري للمسير (للخروج من وضع السكرتارية):')}
              </label>
              <input
                type="password"
                maxLength={12}
                value={settings.owner_pin ?? '1234'}
                onChange={(e) => updateSettings({ owner_pin: e.target.value })}
                placeholder="1234"
                className="w-48 px-3 py-2 bg-slate-50 dark:bg-surface-elevated border border-border-subtle rounded-lg font-mono font-semibold text-slate-900 dark:text-white"
              />
            </div>
          </div>
        </div>

        {/* 1b. Create Secretary Account (Owner Only) */}
        <div className="bg-surface p-6 rounded-2xl border border-border-subtle shadow-xs space-y-4">
          <div className="flex items-center gap-2.5 border-b border-border-subtle pb-3">
            <div className="w-8 h-8 rounded-lg bg-emerald-50 dark:bg-emerald-950/60 text-emerald-600 dark:text-emerald-400 flex items-center justify-center font-medium">
              <UserPlus className="w-4 h-4" />
            </div>
            <div>
              <h3 className="font-semibold text-sm text-slate-900 dark:text-white">
                {tr('Créer un Compte Secrétaire', 'إنشاء حساب سكرتير(ة)')}
              </h3>
              <p className="text-[11px] text-slate-400">
                {tr(
                  'Le secrétaire créé sera lié automatiquement à votre auto-école sans accès aux finances ni aux paramètres.',
                  'يرتبط الحساب تلقائياً بمدرسة السياقة دون صلاحية الوصول إلى المالية أو الإعدادات.'
                )}
              </p>
            </div>
          </div>

          <form onSubmit={handleCreateSecretary} className="space-y-3 text-xs">
            <div>
              <label className="block text-slate-400 text-[11px] mb-1">{tr('Nom complet :', 'الاسم الكامل:')}</label>
              <input
                type="text"
                value={secName}
                onChange={(e) => setSecName(e.target.value)}
                placeholder={tr('Ex: Nadia Mansouri', 'مثال: نادية منصوري')}
                className="w-full px-3 py-2 bg-slate-50 dark:bg-surface-elevated border border-border-subtle rounded-lg font-medium text-slate-900 dark:text-white"
              />
            </div>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              <div>
                <label className="block text-slate-400 text-[11px] mb-1">{tr('Email de connexion :', 'البريد الإلكتروني لتسجيل الدخول:')}</label>
                <input
                  type="email"
                  required
                  value={secEmail}
                  onChange={(e) => setSecEmail(e.target.value)}
                  placeholder="secretaire@autoecole.dz"
                  className="w-full px-3 py-2 bg-slate-50 dark:bg-surface-elevated border border-border-subtle rounded-lg font-medium text-slate-900 dark:text-white"
                />
              </div>
              <div>
                <label className="block text-slate-400 text-[11px] mb-1">{tr('Mot de passe (min. 6) :', 'كلمة المرور (6 أحرف على الأقل):')}</label>
                <input
                  type="password"
                  required
                  minLength={6}
                  value={secPassword}
                  onChange={(e) => setSecPassword(e.target.value)}
                  placeholder="••••••"
                  className="w-full px-3 py-2 bg-slate-50 dark:bg-surface-elevated border border-border-subtle rounded-lg font-medium text-slate-900 dark:text-white"
                />
              </div>
            </div>

            {secFeedback && (
              <div
                className={`p-2.5 rounded-lg border text-[11px] font-semibold ${
                  secFeedback.ok
                    ? 'bg-emerald-50 dark:bg-emerald-950/30 border-emerald-200 dark:border-emerald-800 text-emerald-700 dark:text-emerald-300'
                    : 'bg-amber-50 dark:bg-amber-950/30 border-amber-200 dark:border-amber-800 text-amber-800 dark:text-amber-200'
                }`}
              >
                {secFeedback.text}
              </div>
            )}

            <button
              type="submit"
              disabled={secLoading}
              className="px-4 py-2 rounded-lg bg-emerald-600 hover:bg-emerald-700 disabled:opacity-50 text-white font-semibold transition cursor-pointer inline-flex items-center gap-1.5"
            >
              <UserPlus className="w-3.5 h-3.5" />
              <span>{secLoading ? tr('Création...', 'جارٍ الإنشاء...') : tr('Créer le compte Secrétaire', 'إنشاء حساب السكرتير')}</span>
            </button>
          </form>
        </div>

        {/* 2. Working Days Schedule */}
        <div className="bg-surface p-6 rounded-2xl border border-border-subtle shadow-xs space-y-4">
          <div className="flex items-center gap-2.5 border-b border-border-subtle pb-3">
            <div className="w-8 h-8 rounded-lg bg-purple-50 dark:bg-purple-950/60 text-purple-600 dark:text-purple-400 flex items-center justify-center font-medium">
              <Calendar className="w-4 h-4" />
            </div>
            <div>
              <h3 className="font-semibold text-sm text-slate-900 dark:text-white">
                {tr("Jours Ouvrables de l'Établissement", 'أيام العمل في المؤسسة')}
              </h3>
              <p className="text-[11px] text-slate-400">
                {tr('Jours pris en compte par le générateur automatique de 30 heures', 'الأيام المعتمدة في المولّد التلقائي لبرنامج 30 ساعة')}
              </p>
            </div>
          </div>

          <div className="space-y-2 text-xs">
            {daysList.map(d => {
              const isOpen = settings.working_days.includes(d.id);
              return (
                <div 
                  key={d.id}
                  onClick={() => toggleDay(d.id)}
                  className={`p-3 rounded-lg border flex items-center justify-between cursor-pointer transition ${
                    isOpen 
                      ? 'bg-blue-50/50 dark:bg-blue-950/30 border-blue-300 dark:border-blue-900' 
                      : 'bg-slate-50/50 dark:bg-surface-elevated border-border-subtle opacity-60'
                  }`}
                >
                  <span className="font-medium text-slate-900 dark:text-white">{d.label}</span>
                  <span className={`px-2.5 py-0.5 rounded text-[11px] font-medium border ${
                    isOpen 
                      ? 'bg-blue-600 text-white border-blue-600' 
                      : 'bg-slate-200 dark:bg-slate-800 text-slate-500 border-transparent'
                  }`}>
                    {isOpen ? tr('Ouvert', 'مفتوح') : tr('Fermé', 'مغلق')}
                  </span>
                </div>
              );
            })}
          </div>
        </div>

        {/* 2.5 Daily Planning Capacity (6h + 1h Libre) & Extra Hour Fees */}
        <div className="bg-surface p-6 rounded-2xl border border-border-subtle shadow-xs space-y-4 lg:col-span-2">
          <div className="flex items-center gap-2.5 border-b border-border-subtle pb-3">
            <div className="w-8 h-8 rounded-lg bg-emerald-50 dark:bg-emerald-950/60 text-emerald-600 dark:text-emerald-400 flex items-center justify-center font-medium">
              <Clock className="w-4 h-4" />
            </div>
            <div>
              <h3 className="font-semibold text-sm text-slate-900 dark:text-white">
                {tr(
                  'Planning Quotidien (6h / Jour : 08h–12h • 14h–16h) & Heures Supplémentaires',
                  'التوقيت اليومي (6 سا / يوم: 08:00–12:00 • 14:00–16:00) والساعات الإضافية'
                )}
              </h3>
              <p className="text-[11px] text-slate-400">
                {tr(
                  'Planning réduit à 6 heures par jour ; option de créneau libre et tarification automatique des absences candidat',
                  'تنظيم 6 ساعات يومياً مع خيار ساعة فراغ والتسعير التلقائي لحصص التعويض عند غياب المترشح'
                )}
              </p>
            </div>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-5 gap-4 text-xs">
            <div>
              <label className="block text-slate-400 text-[11px] mb-1">{tr('Heure Libre Quotidienne :', 'ساعة الفراغ اليومية:')}</label>
              <select
                value={settings.libre_hour || ''}
                onChange={(e) => updateSettings({ libre_hour: e.target.value })}
                className="w-full px-3 py-2 bg-slate-50 dark:bg-surface-elevated border border-border-subtle rounded-lg font-mono font-medium text-slate-900 dark:text-white"
              >
                <option value="">{tr('Aucune (6h complètes)', 'بدون (6 ساعات كاملة)')}</option>
                {['08:00', '09:00', '10:00', '11:00', '14:00', '15:00'].map((h) => (
                  <option key={h} value={h}>{h} ({tr('Libre', 'حرة')})</option>
                ))}
              </select>
            </div>
            <div>
              <label className="block text-slate-400 text-[11px] mb-1">{tr('Max Heures / Jour :', 'الحد الأقصى للساعات / يوم:')}</label>
              <input
                type="number"
                min={1}
                max={6}
                value={settings.max_hours_per_day ?? 6}
                onChange={(e) => updateSettings({ max_hours_per_day: Math.max(1, Math.min(6, Number(e.target.value) || 6)) })}
                className="w-full px-3 py-2 bg-slate-50 dark:bg-surface-elevated border border-border-subtle rounded-lg font-mono font-medium text-slate-900 dark:text-white"
              />
            </div>
            <div>
              <label className="block text-slate-400 text-[11px] mb-1">{tr('Candidats / Voiture :', 'مترشح / مركبة:')}</label>
              <input
                type="number"
                min={1}
                max={5}
                value={settings.candidates_per_vehicle ?? 3}
                onChange={(e) => updateSettings({ candidates_per_vehicle: Math.max(1, Math.min(5, Number(e.target.value) || 3)) })}
                className="w-full px-3 py-2 bg-slate-50 dark:bg-surface-elevated border border-border-subtle rounded-lg font-mono font-medium text-slate-900 dark:text-white"
              />
            </div>
            <div>
              <label className="block text-slate-400 text-[11px] mb-1">{tr('Tarif Heure Supp. Code (DZD) :', 'تسعيرة الساعة الإضافية للقانون (دج):')}</label>
              <input
                type="number"
                min={0}
                step={100}
                value={settings.extra_theory_hour_fee ?? 800}
                onChange={(e) => updateSettings({ extra_theory_hour_fee: Number(e.target.value) || 0 })}
                className="w-full px-3 py-2 bg-slate-50 dark:bg-surface-elevated border border-border-subtle rounded-lg font-mono font-medium text-slate-900 dark:text-white"
              />
            </div>
            <div>
              <label className="block text-slate-400 text-[11px] mb-1">{tr('Tarif Heure Supp. Pratique (DZD) :', 'تسعيرة الساعة الإضافية للتطبيق (دج):')}</label>
              <input
                type="number"
                min={0}
                step={100}
                value={settings.extra_practical_hour_fee ?? 1500}
                onChange={(e) => updateSettings({ extra_practical_hour_fee: Number(e.target.value) || 0 })}
                className="w-full px-3 py-2 bg-slate-50 dark:bg-surface-elevated border border-border-subtle rounded-lg font-mono font-medium text-slate-900 dark:text-white"
              />
            </div>
          </div>
        </div>

        {/* 3. Exceptional Closures & Unavailable Days */}
        <div className="bg-surface p-6 rounded-2xl border border-border-subtle shadow-xs space-y-4 lg:col-span-2">
          <div className="flex items-center gap-2.5 border-b border-border-subtle pb-3">
            <div className="w-8 h-8 rounded-lg bg-amber-50 dark:bg-amber-950/60 text-amber-600 dark:text-amber-400 flex items-center justify-center font-medium">
              <AlertTriangle className="w-4 h-4" />
            </div>
            <div>
              <h3 className="font-semibold text-sm text-slate-900 dark:text-white">
                {tr('Fermetures Exceptionnelles & Jours Fériés', 'العطل الاستثنائية والأعياد الرسمية')}
              </h3>
              <p className="text-[11px] text-slate-400">
                {tr('Jours automatiquement exclus lors de la génération de plannings', 'أيام تُستثنى تلقائياً عند توليد جداول الحصص')}
              </p>
            </div>
          </div>

          {/* Add Closure Form */}
          <form onSubmit={handleAddUnavailable} className="bg-slate-50/70 dark:bg-surface-elevated/60 p-4 rounded-lg border border-border-subtle grid grid-cols-1 sm:grid-cols-4 gap-3 text-xs items-end">
            <div>
              <label className="block text-slate-500 text-[11px] mb-1 font-medium">{tr('Date de fermeture :', 'تاريخ الغلق:')}</label>
              <DateInput 
                required
                value={unDate}
                onChange={setUnDate}
                className="w-full px-2.5 py-1.5 bg-white dark:bg-surface border border-border-subtle rounded-lg font-medium"
              />
            </div>
            <div>
              <label className="block text-slate-500 text-[11px] mb-1 font-medium">{tr('Période :', 'الفترة:')}</label>
              <select
                value={unPeriod}
                onChange={(e) => setUnPeriod(e.target.value as any)}
                className="w-full px-2.5 py-1.5 bg-white dark:bg-surface border border-border-subtle rounded-lg font-medium"
              >
                <option value="full_day">{tr('Journée entière', 'اليوم كامل')}</option>
                <option value="morning">{tr('Matinée uniquement', 'الفترة الصباحية فقط')}</option>
                <option value="afternoon">{tr('Après-midi uniquement', 'الفترة المسائية فقط')}</option>
              </select>
            </div>
            <div>
              <label className="block text-slate-500 text-[11px] mb-1 font-medium">{tr('Motif :', 'السبب:')}</label>
              <input 
                type="text"
                required
                placeholder={tr('Ex: Fête nationale, Maintenance...', 'مثال: عيد وطني، صيانة...')}
                value={unReason}
                onChange={(e) => setUnReason(e.target.value)}
                className="w-full px-2.5 py-1.5 bg-white dark:bg-surface border border-border-subtle rounded-lg font-medium"
              />
            </div>
            <button
              type="submit"
              className="px-3.5 py-2 bg-blue-600 hover:bg-blue-700 active:scale-[0.98] text-white rounded-lg font-medium transition cursor-pointer text-xs"
            >
              {tr('Ajouter fermeture', 'إضافة عطلة / غلق')}
            </button>
          </form>

          {/* List of Closures */}
          <div className="space-y-2">
            {settings.unavailable_periods.map(period => (
              <div 
                key={period.id}
                className="p-3 bg-slate-50/70 dark:bg-surface-elevated rounded-lg border border-border-subtle flex items-center justify-between text-xs"
              >
                <div>
                  <span className="font-mono font-medium text-slate-900 dark:text-white me-3">{period.date}</span>
                  <span className="text-slate-600 dark:text-slate-300">{period.reason}</span>
                  <span className="text-[11px] text-slate-400 ms-2">({formatPeriodLabel(period.period)})</span>
                </div>
                <button
                  onClick={() => removeUnavailablePeriod(period.id)}
                  className="p-1 text-slate-400 hover:text-rose-600 rounded transition cursor-pointer"
                  title={tr('Supprimer', 'حذف')}
                >
                  <Trash2 className="w-3.5 h-3.5" />
                </button>
              </div>
            ))}
          </div>
        </div>

      </div>

    </div>
  );
}
