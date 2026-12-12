'use client';

import React, { useState, useEffect } from 'react';
import { X, CheckCircle, AlertTriangle, UserPlus } from 'lucide-react';
import { Student, LicenseCategory, HeldLicense } from '@/types/kreno';
import { useEscapeKey } from '@/hooks/useEscapeKey';
import { LICENSE_RULES, checkCirculationEligibility, formatDateFR } from '@/lib/licenseRules';
import { DateInput } from '@/components/DateInput';
import { HeldLicensesEditor } from '@/components/HeldLicensesEditor';
import { useLanguage } from '@/context/LanguageContext';

export interface ScannedIdPrefill {
  id?: string;
  nin?: string;
  first_name?: string;
  last_name?: string;
  first_name_ar?: string;
  last_name_ar?: string;
  birth_date?: string;
  gender?: 'Homme' | 'Femme';
  birth_place?: string;
  address?: string;
  held_licenses?: HeldLicense[];
  photo_url?: string;
}

interface RegisterModalProps {
  isOpen: boolean;
  onClose: () => void;
  onSaveStudent: (student: Omit<Student, 'id' | 'exams' | 'schedule_slots' | 'payments'>) => void;
  prefillData?: ScannedIdPrefill | null;
}

export function RegisterModal({ isOpen, onClose, onSaveStudent, prefillData }: RegisterModalProps) {
  const { tr } = useLanguage();
  const [nin, setNin] = useState('');
  const [firstName, setFirstName] = useState('');
  const [lastName, setLastName] = useState('');
  const [firstNameAr, setFirstNameAr] = useState('');
  const [lastNameAr, setLastNameAr] = useState('');
  const [gender, setGender] = useState<'Homme' | 'Femme'>('Homme');
  const [birthDate, setBirthDate] = useState('2004-01-01');
  const [birthCommune, setBirthCommune] = useState('Beidha Bordj');
  const [birthWilaya, setBirthWilaya] = useState('Setif');
  const [fatherName, setFatherName] = useState('');
  const [motherFullName, setMotherFullName] = useState('');
  const [bloodType, setBloodType] = useState('');
  const [maritalStatus, setMaritalStatus] = useState<'Celibataire' | 'Marie' | 'Divorce' | 'Veuf'>('Celibataire');
  const [phoneNumber, setPhoneNumber] = useState('');
  const [email, setEmail] = useState('');
  const [addressCommune, setAddressCommune] = useState('Beidha Bordj');
  const [addressWilaya, setAddressWilaya] = useState('Setif');
  const [addressDetails, setAddressDetails] = useState('');
  const [requestedCategory, setRequestedCategory] = useState<LicenseCategory>('B');
  const [totalPackagePrice, setTotalPackagePrice] = useState(40000);
  const [amountPaid, setAmountPaid] = useState(15000);

  const [heldLicenses, setHeldLicenses] = useState<HeldLicense[]>([]);
  const [photoUrl, setPhotoUrl] = useState('');
  const [errors, setErrors] = useState<Record<string, string>>({});

  useEscapeKey(isOpen, onClose);

  useEffect(() => {
    if (isOpen && prefillData) {
      setErrors({});
      if (prefillData.nin) {
        setNin(prefillData.nin);
        if (prefillData.nin[0] === '1') setGender('Homme');
        if (prefillData.nin[0] === '2') setGender('Femme');
      }
      if (prefillData.first_name) setFirstName(prefillData.first_name);
      if (prefillData.last_name) setLastName(prefillData.last_name);
      if (prefillData.first_name_ar) setFirstNameAr(prefillData.first_name_ar);
      if (prefillData.last_name_ar) setLastNameAr(prefillData.last_name_ar);
      if (prefillData.birth_date) setBirthDate(prefillData.birth_date);
      if (prefillData.gender) setGender(prefillData.gender);
      if (prefillData.birth_place) setBirthCommune(prefillData.birth_place);
      if (prefillData.address) setAddressDetails(prefillData.address);
      if (Array.isArray(prefillData.held_licenses) && prefillData.held_licenses.length > 0) {
        setHeldLicenses(prefillData.held_licenses);
      }
      setPhotoUrl(prefillData.photo_url || '');
      setBloodType('');
    } else if (isOpen && !prefillData) {
      setErrors({});
      setHeldLicenses([]);
      setPhotoUrl('');
    }
  }, [isOpen, prefillData]);

  if (!isOpen) return null;

  // Auto-detect gender from 18-digit Algerian NIN
  const handleNinChange = (val: string) => {
    const clean = val.replace(/\D/g, '').slice(0, 18);
    setNin(clean);
    if (clean.length >= 1) {
      if (clean[0] === '1') setGender('Homme');
      if (clean[0] === '2') setGender('Femme');
    }
    if (errors.nin) setErrors((prev) => ({ ...prev, nin: '' }));
  };

  const rule = LICENSE_RULES[requestedCategory];
  const heldLicensesDraft: HeldLicense[] = heldLicenses.filter((l) => l.category);
  const heldObtainedDate = rule.prerequisite
    ? heldLicensesDraft.find((l) => l.category === rule.prerequisite)?.obtained_date || ''
    : '';

  const eligibility = checkCirculationEligibility({
    requestedCategory,
    birthDate,
    heldLicenses: heldLicensesDraft,
  });
  const candidateAge = eligibility.age;

  const validateForm = (): Record<string, string> => {
    const next: Record<string, string> = {};
    const ninDigits = nin.replace(/\D/g, '');
    if (!ninDigits) next.nin = tr('NIN obligatoire', 'رقم التعريف الوطني (NIN) إجباري');
    else if (ninDigits.length !== 18) {
      next.nin = tr(
        `Le NIN doit contenir 18 chiffres (${ninDigits.length}/18)`,
        `يجب أن يتكون رقم التعريف الوطني من 18 رقماً (${ninDigits.length}/18)`
      );
    }
    if (!lastName.trim()) next.lastName = tr('Nom obligatoire', 'اللقب إجباري');
    if (!firstName.trim()) next.firstName = tr('Prénom obligatoire', 'الاسم إجباري');
    if (!birthDate.trim()) next.birthDate = tr('Date de naissance obligatoire', 'تاريخ الميلاد إجباري');
    if (!birthCommune.trim()) next.birthCommune = tr('Commune de naissance obligatoire', 'بلدية الميلاد إجبارية');
    const phoneDigits = phoneNumber.replace(/\D/g, '');
    if (!phoneDigits) next.phoneNumber = tr('Téléphone obligatoire', 'رقم الهاتف إجباري');
    else if (phoneDigits.length < 9) {
      next.phoneNumber = tr('Numéro invalide (min. 9 chiffres)', 'رقم الهاتف غير صالح (9 أرقام على الأقل)');
    }
    if (totalPackagePrice <= 0) next.totalPackagePrice = tr('Forfait invalide', 'مبلغ التسجيل غير صالح');
    if (amountPaid < 0 || amountPaid > totalPackagePrice) {
      next.amountPaid = tr('Acompte entre 0 et le forfait', 'الدفعة الأولى يجب أن تكون بين 0 وإجمالي التسجيل');
    }
    return next;
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const validationErrors = validateForm();
    if (Object.keys(validationErrors).length > 0) {
      setErrors(validationErrors);
      return;
    }

    const dossierNumber = `DOS-2026-${Math.floor(100 + Math.random() * 900)}`;

    onSaveStudent({
      school_id: 'school-1',
      dossier_number: dossierNumber,
      deposit_date: new Date().toISOString().split('T')[0],
      nin: nin.replace(/\D/g, ''),
      blood_type: bloodType || undefined,
      first_name: firstName.trim(),
      last_name: lastName.trim(),
      first_name_ar: firstNameAr.trim() || undefined,
      last_name_ar: lastNameAr.trim() || undefined,
      gender,
      birth_date: birthDate.trim(),
      birth_commune: birthCommune.trim(),
      birth_wilaya: birthWilaya.trim(),
      father_name: fatherName.trim(),
      mother_full_name: motherFullName.trim(),
      marital_status: maritalStatus,
      address_wilaya: addressWilaya.trim(),
      address_commune: addressCommune.trim(),
      address_details: addressDetails.trim(),
      phone_number: phoneNumber.trim(),
      email: email.trim() || undefined,
      requested_category: requestedCategory,
      total_package_price: Number(totalPackagePrice),
      amount_paid: Number(amountPaid),
      held_licenses: heldLicensesDraft.length > 0 ? heldLicensesDraft : undefined,
      photo_url: photoUrl || undefined,
    });

    setErrors({});
    onClose();
  };

  const errorList = Object.values(errors).filter(Boolean);
  const inputCls = (hasErr?: string) =>
    `w-full px-2.5 py-1.5 bg-slate-50 dark:bg-slate-900/50 border rounded-lg text-xs text-slate-900 dark:text-slate-200 focus:outline-none focus:ring-2 transition-colors ${
      hasErr
        ? 'border-rose-400 focus:ring-rose-500/20 focus:border-rose-500'
        : 'border-border-subtle focus:ring-primary/20 focus:border-primary'
    }`;

  return (
    <div 
      className="fixed inset-0 z-50 bg-slate-950/70 backdrop-blur-xs flex items-center justify-center p-3 overflow-y-auto"
    >
      <div className="bg-surface text-slate-900 dark:text-slate-100 rounded-2xl w-full max-w-6xl max-h-[95vh] overflow-y-auto shadow-2xl border border-border-subtle">
        {/* Header */}
        <div className="px-5 py-3 border-b border-border-subtle flex items-center justify-between sticky top-0 bg-surface/95 backdrop-blur-xs z-10">
          <div className="flex items-center gap-3 min-w-0">
            {photoUrl ? (
              // eslint-disable-next-line @next/next/no-img-element
              <img
                src={photoUrl}
                alt={tr('Photo candidat', 'صورة المترشح')}
                className="w-10 h-11 rounded-lg object-cover border border-border-subtle shrink-0"
              />
            ) : (
              <div className="w-9 h-9 rounded-lg bg-primary-subtle text-primary border border-primary-subtle-border flex items-center justify-center font-semibold shrink-0">
                <UserPlus className="w-4 h-4" />
              </div>
            )}
            <div className="min-w-0">
              <div className="flex items-center gap-2 flex-wrap">
                <h2 className="text-sm font-semibold text-slate-900 dark:text-slate-100">
                  {tr('Inscription Nouveau Candidat', 'تسجيل مترشح جديد')}
                </h2>
                {(firstNameAr || lastNameAr) && (
                  <span
                    dir="rtl"
                    className="px-2 py-0.5 rounded-md bg-slate-100 dark:bg-slate-800 text-slate-700 dark:text-slate-300 text-xs font-medium"
                  >
                    {[firstNameAr, lastNameAr].filter(Boolean).join(' ')}
                  </span>
                )}
              </div>
              <p className="text-[11px] text-slate-500 dark:text-slate-400 truncate">
                {tr(
                  'Création du dossier administratif et génération automatique du planning des séances de 1h',
                  'إنشاء الملف الإداري وتوليد جدول الحصص تلقائياً (حصة واحدة في الساعة)'
                )}
              </p>
            </div>
          </div>
          <button 
            type="button"
            onClick={onClose}
            aria-label={tr('Fermer la fenêtre', 'إغلاق النافذة')}
            className="p-1.5 text-slate-400 hover:text-slate-600 dark:hover:text-slate-200 rounded-lg hover:bg-slate-100 dark:hover:bg-slate-800 transition cursor-pointer shrink-0"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Form Body */}
        <form onSubmit={handleSubmit} noValidate className="px-5 py-3.5 space-y-3">
          {/* Validation Error Summary */}
          {errorList.length > 0 && (
            <div className="px-3 py-2 bg-rose-50 dark:bg-rose-950/40 border border-rose-200 dark:border-rose-800/60 text-rose-800 dark:text-rose-200 rounded-lg text-[11px] flex flex-wrap items-center gap-x-3 gap-y-0.5">
              <div className="flex items-center gap-1.5 font-semibold">
                <AlertTriangle className="w-3.5 h-3.5 text-rose-600 shrink-0" />
                <span>{tr('Champs à corriger avant enregistrement :', 'حقول يجب تصحيحها قبل الحفظ:')}</span>
              </div>
              {errorList.map((err, i) => (
                <span key={i}>• {err}</span>
              ))}
            </div>
          )}

          {/* Regulatory Eligibility Banner */}
          {(!eligibility.circulationEligible || eligibility.isMinor) ? (
            <div className="px-3 py-2 bg-amber-50 dark:bg-amber-950/40 border border-amber-200 dark:border-amber-800/60 text-amber-900 dark:text-amber-300 rounded-lg text-[11px] flex flex-wrap items-center gap-x-3 gap-y-0.5">
              <div className="flex items-center gap-1.5 font-semibold">
                <AlertTriangle className="w-3.5 h-3.5 text-amber-600 dark:text-amber-400 shrink-0" />
                <span>
                  {eligibility.circulationEligible
                    ? tr('Candidat mineur — Autorisation du tuteur légal requise', 'مترشح قاصر — يتطلب ترخيصاً من الولي الشرعي')
                    : tr(
                        `Code & Créneau autorisés • Circulation bloquée jusqu'au ${formatDateFR(eligibility.circulationUnlockDate || '') || 'conditions remplies'}`,
                        `القانون والمناورة مسموح بهما • امتحان السياقة مؤجّل إلى غاية ${formatDateFR(eligibility.circulationUnlockDate || '') || 'استيفاء الشروط'}`
                      )}
                </span>
              </div>
              {eligibility.blockingReasons.map((r, i) => (
                <span key={i} className="text-[11px] opacity-90">• {r}</span>
              ))}
            </div>
          ) : rule.prerequisite && heldObtainedDate ? (
            <div className="px-3 py-2 bg-emerald-50 dark:bg-emerald-950/40 border border-emerald-200 dark:border-emerald-800/60 text-emerald-900 dark:text-emerald-300 rounded-lg text-[11px] flex items-center gap-2 font-semibold">
              <CheckCircle className="w-3.5 h-3.5 text-emerald-600 dark:text-emerald-400 shrink-0" />
              <span>
                {tr(
                  `Conditions légales validées (${candidateAge} ans + ${rule.minSeniorityYears} ans d'ancienneté en ${rule.prerequisite}) — Éligible Code, Créneau et Circulation.`,
                  `الشروط القانونية مستوفاة (${candidateAge} سنة + أقدمية ${rule.minSeniorityYears} سنوات في صنف ${rule.prerequisite}) — مؤهّل للقانون والمناورة والسياقة.`
                )}
              </span>
            </div>
          ) : null}

          {/* Section 1: Identification */}
          <div>
            <h3 className="text-[11px] font-semibold uppercase tracking-wider text-slate-500 dark:text-slate-400 mb-2 pb-1 border-b border-border-subtle flex items-center gap-2">
              <span className="w-1.5 h-1.5 rounded-full bg-primary"></span>
              {tr('Identité, État Civil et Coordonnées', 'الهوية، الحالة المدنية ومعلومات الاتصال')}
            </h3>
            
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-x-3 gap-y-2">
              {/* Row 1: NIN, Nom, Prénom, Téléphone */}
              <div>
                <div className="flex items-center justify-between mb-0.5">
                  <label className="text-[11px] font-semibold text-slate-700 dark:text-slate-300">
                    {tr('NIN (18 chiffres) *', 'رقم التعريف الوطني (18 رقماً) *')}
                  </label>
                  <span className="text-[10px] font-mono text-slate-400">{nin.length}/18</span>
                </div>
                <input
                  type="text"
                  maxLength={18}
                  value={nin}
                  onChange={(e) => handleNinChange(e.target.value)}
                  placeholder="102198901234567890"
                  className={`${inputCls(errors.nin)} font-mono`}
                  required
                />
              </div>

              <div>
                <label className="block text-[11px] font-semibold text-slate-700 dark:text-slate-300 mb-0.5">
                  {tr('Nom de famille *', 'اللقب (باللاتينية) *')}
                </label>
                <input
                  type="text"
                  value={lastName}
                  onChange={(e) => { setLastName(e.target.value); if (errors.lastName) setErrors((p) => ({ ...p, lastName: '' })); }}
                  placeholder="Boussaha"
                  className={inputCls(errors.lastName)}
                  required
                />
              </div>

              <div>
                <label className="block text-[11px] font-semibold text-slate-700 dark:text-slate-300 mb-0.5">
                  {tr('Prénom *', 'الاسم (باللاتينية) *')}
                </label>
                <input
                  type="text"
                  value={firstName}
                  onChange={(e) => { setFirstName(e.target.value); if (errors.firstName) setErrors((p) => ({ ...p, firstName: '' })); }}
                  placeholder="Yassine"
                  className={inputCls(errors.firstName)}
                  required
                />
              </div>

              <div>
                <label className="block text-[11px] font-semibold text-slate-700 dark:text-slate-300 mb-0.5">
                  {tr('Téléphone *', 'رقم الهاتف *')}
                </label>
                <input
                  type="tel"
                  value={phoneNumber}
                  onChange={(e) => { setPhoneNumber(e.target.value); if (errors.phoneNumber) setErrors((p) => ({ ...p, phoneNumber: '' })); }}
                  placeholder="0661 00 00 00"
                  className={`${inputCls(errors.phoneNumber)} font-mono`}
                  required
                />
              </div>

              {/* Row 2: Nom AR, Prénom AR, Genre, Date de naissance */}
              <div>
                <label className="block text-[11px] font-semibold text-slate-700 dark:text-slate-300 mb-0.5">اللقب (بالعربية)</label>
                <input
                  type="text"
                  dir="rtl"
                  value={lastNameAr}
                  onChange={(e) => setLastNameAr(e.target.value)}
                  placeholder="اللقب"
                  className={inputCls()}
                />
              </div>

              <div>
                <label className="block text-[11px] font-semibold text-slate-700 dark:text-slate-300 mb-0.5">الاسم (بالعربية)</label>
                <input
                  type="text"
                  dir="rtl"
                  value={firstNameAr}
                  onChange={(e) => setFirstNameAr(e.target.value)}
                  placeholder="الاسم"
                  className={inputCls()}
                />
              </div>

              <div>
                <label className="block text-[11px] font-semibold text-slate-700 dark:text-slate-300 mb-0.5">
                  {tr('Genre', 'الجنس')}
                </label>
                <select
                  value={gender}
                  onChange={(e) => setGender(e.target.value as 'Homme' | 'Femme')}
                  className={inputCls()}
                >
                  <option value="Homme">{tr('Homme', 'ذكر')}</option>
                  <option value="Femme">{tr('Femme', 'أنثى')}</option>
                </select>
              </div>

              <div>
                <div className="flex items-center justify-between mb-0.5">
                  <label className="text-[11px] font-semibold text-slate-700 dark:text-slate-300">
                    {tr('Date de Naissance *', 'تاريخ الميلاد *')}
                  </label>
                  <span className="text-[10px] font-medium text-primary">{candidateAge} {tr('ans', 'سنة')}</span>
                </div>
                <DateInput
                  value={birthDate}
                  onChange={(v) => { setBirthDate(v); if (errors.birthDate) setErrors((p) => ({ ...p, birthDate: '' })); }}
                  className={inputCls(errors.birthDate)}
                  required
                />
              </div>

              {/* Row 3: Commune naissance, Wilaya naissance, Groupe sanguin, Situation familiale */}
              <div>
                <label className="block text-[11px] font-semibold text-slate-700 dark:text-slate-300 mb-0.5">
                  {tr('Commune de Naissance *', 'بلدية الميلاد *')}
                </label>
                <input
                  type="text"
                  value={birthCommune}
                  onChange={(e) => { setBirthCommune(e.target.value); if (errors.birthCommune) setErrors((p) => ({ ...p, birthCommune: '' })); }}
                  className={inputCls(errors.birthCommune)}
                  required
                />
              </div>

              <div>
                <label className="block text-[11px] font-semibold text-slate-700 dark:text-slate-300 mb-0.5">
                  {tr('Wilaya de Naissance', 'ولاية الميلاد')}
                </label>
                <input
                  type="text"
                  value={birthWilaya}
                  onChange={(e) => setBirthWilaya(e.target.value)}
                  className={inputCls()}
                />
              </div>

              <div>
                <label className="block text-[11px] font-semibold text-slate-700 dark:text-slate-300 mb-0.5">
                  {tr('Groupe Sanguin', 'فصيلة الدم')}
                </label>
                <select
                  value={bloodType}
                  onChange={(e) => setBloodType(e.target.value)}
                  className={`${inputCls()} font-semibold font-mono`}
                >
                  <option value="">{tr('Non renseigné', 'غير محدد')}</option>
                  <option value="O+">O+</option>
                  <option value="A+">A+</option>
                  <option value="B+">B+</option>
                  <option value="AB+">AB+</option>
                  <option value="O-">O-</option>
                  <option value="A-">A-</option>
                  <option value="B-">B-</option>
                  <option value="AB-">AB-</option>
                </select>
              </div>

              <div>
                <label className="block text-[11px] font-semibold text-slate-700 dark:text-slate-300 mb-0.5">
                  {tr('Situation Familiale', 'الحالة العائلية')}
                </label>
                <select
                  value={maritalStatus}
                  onChange={(e) => setMaritalStatus(e.target.value as 'Celibataire' | 'Marie' | 'Divorce' | 'Veuf')}
                  className={inputCls()}
                >
                  <option value="Celibataire">{tr('Célibataire', 'أعزب / عزباء')}</option>
                  <option value="Marie">{tr('Marié(e)', 'متزوج(ة)')}</option>
                  <option value="Divorce">{tr('Divorcé(e)', 'مطلق(ة)')}</option>
                  <option value="Veuf">{tr('Veuf / Veuve', 'أرمل(ة)')}</option>
                </select>
              </div>

              {/* Row 4: Père, Mère, Adresse (Commune + Détails) */}
              <div>
                <label className="block text-[11px] font-semibold text-slate-700 dark:text-slate-300 mb-0.5">
                  {tr('Prénom du Père', 'اسم الأب')}
                </label>
                <input
                  type="text"
                  value={fatherName}
                  onChange={(e) => setFatherName(e.target.value)}
                  placeholder={tr('Prénom du père', 'اسم الأب')}
                  className={inputCls()}
                />
              </div>

              <div>
                <label className="block text-[11px] font-semibold text-slate-700 dark:text-slate-300 mb-0.5">
                  {tr('Nom & Prénom de la Mère', 'لقب واسم الأم')}
                </label>
                <input
                  type="text"
                  value={motherFullName}
                  onChange={(e) => setMotherFullName(e.target.value)}
                  placeholder={tr('Nom complet de la mère', 'الاسم الكامل للأم')}
                  className={inputCls()}
                />
              </div>

              <div>
                <label className="block text-[11px] font-semibold text-slate-700 dark:text-slate-300 mb-0.5">
                  {tr('Commune / Wilaya Résidence', 'بلدية / ولاية الإقامة')}
                </label>
                <div className="grid grid-cols-2 gap-1.5">
                  <input
                    type="text"
                    value={addressCommune}
                    onChange={(e) => setAddressCommune(e.target.value)}
                    placeholder={tr('Commune', 'البلدية')}
                    className={inputCls()}
                  />
                  <input
                    type="text"
                    value={addressWilaya}
                    onChange={(e) => setAddressWilaya(e.target.value)}
                    placeholder={tr('Wilaya', 'الولاية')}
                    className={inputCls()}
                  />
                </div>
              </div>

              <div>
                <label className="block text-[11px] font-semibold text-slate-700 dark:text-slate-300 mb-0.5">
                  {tr('Adresse / Email', 'العنوان التفصيلي')}
                </label>
                <input
                  type="text"
                  value={addressDetails}
                  onChange={(e) => setAddressDetails(e.target.value)}
                  placeholder={tr('Cité, rue, N°...', 'الحي، الشارع، الرقم...')}
                  className={inputCls()}
                />
              </div>
            </div>
          </div>

          {/* Section 2: Catégorie & Tarification */}
          <div>
            <h3 className="text-[11px] font-semibold uppercase tracking-wider text-slate-500 dark:text-slate-400 mb-2 pb-1 border-b border-border-subtle flex items-center gap-2">
              <span className="w-1.5 h-1.5 rounded-full bg-primary"></span>
              {tr('Permis Sollicité et Modalités Financières', 'صنف الرخصة المطلوب والشروط المالية')}
            </h3>

            <div className="grid grid-cols-1 md:grid-cols-4 gap-3">
              <div className="md:col-span-2">
                <label className="block text-[11px] font-semibold text-slate-700 dark:text-slate-300 mb-0.5">
                  {tr('Catégorie de Permis *', 'صنف الرخصة *')}
                </label>
                <select
                  value={requestedCategory}
                  onChange={(e) => setRequestedCategory(e.target.value as LicenseCategory)}
                  className={`${inputCls()} font-semibold`}
                >
                  <option value="B">{tr('Catégorie B - Véhicule Léger / Tourisme', 'صنف B - سيارة سياحية / مركبة خفيفة')}</option>
                  <option value="A">{tr('Catégorie A - Moto Lourde', 'صنف A - دراجة نارية ثقيلة')}</option>
                  <option value="A1">{tr('Catégorie A1 - Moto Légère (dès 16 ans)', 'صنف A1 - دراجة نارية خفيفة (من 16 سنة)')}</option>
                  <option value="BE">{tr('Catégorie BE - Voiture + Remorque (B + 2 ans)', 'صنف BE - سيارة مع مقطورة (B + سنتان)')}</option>
                  <option value="C1">{tr('Catégorie C1 - Camion Moyen (B + 2 ans)', 'صنف C1 - شاحنة متوسطة (B + سنتان)')}</option>
                  <option value="C1E">{tr('Catégorie C1E - C1 + Remorque', 'صنف C1E - C1 مع مقطورة')}</option>
                  <option value="C">{tr('Catégorie C - Poids Lourd (B + 2 ans)', 'صنف C - وزن ثقيل (B + سنتان)')}</option>
                  <option value="CE">{tr('Catégorie CE - Semi-Remorque (C + 2 ans)', 'صنف CE - نصف مقطورة (C + سنتان)')}</option>
                  <option value="D">{tr('Catégorie D - Transport Voyageurs (B + 2 ans)', 'صنف D - نقل المسافرين (B + سنتان)')}</option>
                  <option value="DE">{tr('Catégorie DE - D + Remorque', 'صنف DE - D مع مقطورة')}</option>
                  <option value="F">{tr('Catégorie F - Véhicule Adapté', 'صنف F - مركبة مهيأة لذوي الاحتياجات الخاصة')}</option>
                </select>
              </div>

              <div>
                <label className="block text-[11px] font-semibold text-slate-700 dark:text-slate-300 mb-0.5">
                  {tr('Forfait Global (DZD)', 'المبلغ الإجمالي (دج)')}
                </label>
                <input
                  type="number"
                  value={totalPackagePrice}
                  onChange={(e) => setTotalPackagePrice(Number(e.target.value))}
                  className={`${inputCls(errors.totalPackagePrice)} font-semibold font-mono`}
                />
              </div>

              <div>
                <div className="flex items-center justify-between mb-0.5">
                  <label className="text-[11px] font-semibold text-slate-700 dark:text-slate-300">
                    {tr('1er Acompte (DZD)', 'الدفعة الأولى (دج)')}
                  </label>
                  <span className="text-[10px] font-mono text-slate-500">
                    {tr('Reste', 'المتبقي')}: {(totalPackagePrice - amountPaid).toLocaleString()}
                  </span>
                </div>
                <input
                  type="number"
                  value={amountPaid}
                  onChange={(e) => setAmountPaid(Number(e.target.value))}
                  className="w-full px-2.5 py-1.5 bg-primary-subtle border border-primary-subtle-border rounded-lg text-xs font-semibold text-primary dark:text-blue-300 focus:outline-none focus:ring-2 focus:ring-primary/20 focus:border-primary transition-colors font-mono"
                />
              </div>
            </div>

            <HeldLicensesEditor
              heldLicenses={heldLicenses}
              onChange={setHeldLicenses}
              requestedCategory={requestedCategory}
              birthDate={birthDate}
            />
          </div>

          {/* Footer Submit */}
          <div className="pt-2.5 border-t border-border-subtle flex items-center justify-end gap-2.5">
            <button
              type="button"
              onClick={onClose}
              className="px-4 py-2 rounded-lg text-slate-600 dark:text-slate-400 hover:bg-slate-100 dark:hover:bg-slate-800 text-xs font-medium transition cursor-pointer"
            >
              {tr('Annuler', 'إلغاء')}
            </button>
            <button
              type="submit"
              className="px-5 py-2 rounded-lg bg-primary hover:bg-primary-hover active:scale-[0.98] text-white text-xs font-semibold shadow-xs transition flex items-center gap-2 cursor-pointer"
            >
              <CheckCircle className="w-4 h-4" />
              <span>{tr("Valider l'Inscription & Générer le Planning", 'تأكيد التسجيل وتوليد جدول الحصص')}</span>
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
