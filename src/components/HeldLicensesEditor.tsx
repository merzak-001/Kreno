'use client';

import React from 'react';
import { Award, Plus, Trash2 } from 'lucide-react';
import { HeldLicense, LicenseCategory } from '@/types/kreno';
import { LICENSE_RULES, checkCirculationEligibility, formatDateFR } from '@/lib/licenseRules';
import { DateInput } from '@/components/DateInput';
import { useLanguage } from '@/context/LanguageContext';

const ALL_CATEGORIES: LicenseCategory[] = [
  'A1', 'A', 'B', 'BE', 'C1', 'C1E', 'C', 'CE', 'D', 'DE', 'F',
];

interface HeldLicensesEditorProps {
  heldLicenses: HeldLicense[];
  onChange: (next: HeldLicense[]) => void;
  requestedCategory: LicenseCategory;
  birthDate: string;
  defaultAuthority?: string;
}

export function HeldLicensesEditor({
  heldLicenses,
  onChange,
  requestedCategory,
  birthDate,
  defaultAuthority = 'Wilaya de Sétif',
}: HeldLicensesEditorProps) {
  const { tr } = useLanguage();
  const rule = LICENSE_RULES[requestedCategory];
  const eligibility = checkCirculationEligibility({
    requestedCategory,
    birthDate,
    heldLicenses,
  });

  const handleAdd = (categoryOverride?: LicenseCategory) => {
    const used = new Set(heldLicenses.map((l) => l.category));
    const fallback = ALL_CATEGORIES.find((c) => !used.has(c)) || 'B';
    const cat = categoryOverride || (rule.prerequisite && !used.has(rule.prerequisite) ? rule.prerequisite : fallback);
    const first = heldLicenses[0];
    onChange([
      ...heldLicenses,
      {
        category: cat,
        license_number: first?.license_number || '',
        obtained_date: '',
        expiry_date: first?.expiry_date || undefined,
        issuing_authority: first?.issuing_authority || defaultAuthority,
      },
    ]);
  };

  const updateAt = (idx: number, patch: Partial<HeldLicense>) => {
    onChange(heldLicenses.map((item, i) => (i === idx ? { ...item, ...patch } : item)));
  };

  const removeAt = (idx: number) => {
    onChange(heldLicenses.filter((_, i) => i !== idx));
  };

  const prereqEntry = rule.prerequisite
    ? heldLicenses.find((l) => l.category === rule.prerequisite)
    : undefined;

  return (
    <div className="mt-3 p-3 rounded-xl border border-border-subtle bg-slate-50/70 dark:bg-slate-900/40 space-y-2">
      <div className="flex items-center justify-between flex-wrap gap-2">
        <div className="flex items-center gap-2 text-xs font-semibold text-slate-800 dark:text-slate-200">
          <Award className="w-3.5 h-3.5 text-primary" />
          <span>{tr('Permis déjà obtenus (الأصناف المتحصل عليها من قبل)', 'الأصناف المتحصل عليها من قبل')}</span>
        </div>

        <div className="flex items-center gap-2">
          {rule.prerequisite && prereqEntry?.obtained_date && (
            <span
              className={`px-2 py-0.5 rounded-full text-[11px] font-semibold border ${
                eligibility.seniorityMet
                  ? 'bg-emerald-50 dark:bg-emerald-950/50 text-emerald-700 dark:text-emerald-300 border-emerald-200 dark:border-emerald-800'
                  : 'bg-amber-50 dark:bg-amber-950/50 text-amber-800 dark:text-amber-300 border-amber-200 dark:border-amber-800'
              }`}
            >
              {eligibility.seniorityMet
                ? tr(
                    `Ancienneté ${rule.prerequisite} (${rule.minSeniorityYears} ans) validée`,
                    `أقدمية صنف ${rule.prerequisite} (${rule.minSeniorityYears} سنوات) مستوفاة`
                  )
                : tr(
                    `2 ans atteints le ${formatDateFR(eligibility.seniorityUnlockDate || '')}`,
                    `تُستوفى السنتان بتاريخ ${formatDateFR(eligibility.seniorityUnlockDate || '')}`
                  )}
            </span>
          )}
          <button
            type="button"
            onClick={() => handleAdd()}
            className="inline-flex items-center gap-1 px-2.5 py-1 rounded-lg bg-primary-subtle text-primary border border-primary-subtle-border text-[11px] font-semibold hover:opacity-90 transition cursor-pointer"
          >
            <Plus className="w-3.5 h-3.5" />
            <span>{tr('Ajouter un permis', 'إضافة رخصة')}</span>
          </button>
        </div>
      </div>

      {rule.prerequisite && !prereqEntry && (
        <div className="flex items-center justify-between gap-2 px-3 py-1.5 rounded-lg bg-blue-50/80 dark:bg-blue-950/30 border border-blue-200 dark:border-blue-800/60 text-[11px] text-blue-900 dark:text-blue-200">
          <span>
            {tr('Prérequis pour', 'الشرط المسبق لصنف')} <strong>{requestedCategory}</strong> :{' '}
            {tr('Catégorie', 'صنف')} <strong>{rule.prerequisite}</strong> (+ {rule.minSeniorityYears}{' '}
            {tr("ans d'ancienneté", 'سنوات أقدمية')}).
          </span>
          <button
            type="button"
            onClick={() => handleAdd(rule.prerequisite)}
            className="shrink-0 px-2 py-0.5 rounded-md bg-blue-600 text-white font-semibold hover:bg-blue-700 cursor-pointer"
          >
            + {tr('Ajouter', 'إضافة')} {rule.prerequisite}
          </button>
        </div>
      )}

      {heldLicenses.length === 0 ? (
        <p className="text-[11px] text-slate-500 dark:text-slate-400">
          {tr(
            'Aucun permis antérieur renseigné. Rempli automatiquement par scan NFC du permis, ou cliquez sur « Ajouter un permis ».',
            'لم يتم إدخال أي رخصة سابقة. تُملأ تلقائياً عبر المسح NFC للرخصة أو بالنقر على « إضافة رخصة ».'
          )}
        </p>
      ) : (
        <div className={heldLicenses.length > 2 ? 'space-y-2 max-h-[176px] overflow-y-auto pe-1' : 'space-y-2'}>
          {heldLicenses.map((item, idx) => (
            <div
              key={`${item.category}-${idx}`}
              className="px-2.5 py-2 rounded-lg bg-white dark:bg-slate-900 border border-border-subtle grid grid-cols-1 sm:grid-cols-12 gap-2 items-end text-xs"
            >
              <div className="sm:col-span-2">
                <label className="block text-[10px] font-semibold text-slate-600 dark:text-slate-400 mb-0.5">
                  {tr('Catégorie', 'الصنف')}
                </label>
                <select
                  value={item.category}
                  onChange={(e) => updateAt(idx, { category: e.target.value as LicenseCategory })}
                  className="w-full px-2 py-1.5 bg-slate-50 dark:bg-slate-800 border border-border-subtle rounded-lg text-xs font-semibold"
                >
                  {ALL_CATEGORIES.map((c) => (
                    <option key={c} value={c}>{c}</option>
                  ))}
                </select>
              </div>

              <div className="sm:col-span-3">
                <label className="block text-[10px] font-semibold text-slate-600 dark:text-slate-400 mb-0.5">
                  {tr('N° Permis (الرقم)', 'رقم الرخصة')}
                </label>
                <input
                  type="text"
                  value={item.license_number}
                  onChange={(e) => updateAt(idx, { license_number: e.target.value })}
                  placeholder="19/124578"
                  className="w-full px-2 py-1.5 bg-slate-50 dark:bg-slate-800 border border-border-subtle rounded-lg text-xs font-mono"
                />
              </div>

              <div className="sm:col-span-2">
                <label className="block text-[10px] font-semibold text-slate-600 dark:text-slate-400 mb-0.5">
                  {tr('Date (التاريخ)', 'تاريخ الحصول')}
                </label>
                <DateInput
                  value={item.obtained_date}
                  onChange={(v) => updateAt(idx, { obtained_date: v })}
                  className="w-full px-2 py-1.5 bg-slate-50 dark:bg-slate-800 border border-border-subtle rounded-lg text-xs"
                />
              </div>

              <div className="sm:col-span-2">
                <label className="block text-[10px] font-semibold text-slate-600 dark:text-slate-400 mb-0.5">
                  {tr('Expiration', 'تاريخ الانتهاء')}
                </label>
                <DateInput
                  value={item.expiry_date || ''}
                  onChange={(v) => updateAt(idx, { expiry_date: v || undefined })}
                  className="w-full px-2 py-1.5 bg-slate-50 dark:bg-slate-800 border border-border-subtle rounded-lg text-xs"
                />
              </div>

              <div className="sm:col-span-2">
                <label className="block text-[10px] font-semibold text-slate-600 dark:text-slate-400 mb-0.5">
                  {tr('Autorité (هيئة الإصدار)', 'هيئة الإصدار')}
                </label>
                <input
                  type="text"
                  value={item.issuing_authority || ''}
                  onChange={(e) => updateAt(idx, { issuing_authority: e.target.value })}
                  placeholder={tr('Wilaya de Sétif', 'ولاية سطيف')}
                  className="w-full px-2 py-1.5 bg-slate-50 dark:bg-slate-800 border border-border-subtle rounded-lg text-xs"
                />
              </div>

              <div className="sm:col-span-1 flex justify-end">
                <button
                  type="button"
                  onClick={() => removeAt(idx)}
                  title={tr('Supprimer cette catégorie', 'حذف هذا الصنف')}
                  aria-label={tr('Supprimer cette catégorie', 'حذف هذا الصنف')}
                  className="p-1.5 rounded-lg text-slate-400 hover:text-rose-600 hover:bg-rose-50 dark:hover:bg-rose-950/40 transition cursor-pointer"
                >
                  <Trash2 className="w-4 h-4" />
                </button>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
