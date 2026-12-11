'use client';

import React, { useState, useEffect } from 'react';
import { X, User, Save, FileText, ChevronDown, ChevronUp, AlertTriangle, CheckCircle } from 'lucide-react';
import { Student, LicenseCategory, ContractDetails, HeldLicense } from '@/types/kreno';
import { useKreno } from '@/context/KrenoContext';
import { useEscapeKey } from '@/hooks/useEscapeKey';
import { LICENSE_RULES, checkCirculationEligibility, formatDateFR } from '@/lib/licenseRules';
import { DateInput } from '@/components/DateInput';
import { HeldLicensesEditor } from '@/components/HeldLicensesEditor';

interface EditStudentModalProps {
  isOpen: boolean;
  onClose: () => void;
  student: Student | null;
}

export function EditStudentModal({ isOpen, onClose, student }: EditStudentModalProps) {
  const { updateStudent } = useKreno();
  const [showContractSection, setShowContractSection] = useState(false);
  const [errors, setErrors] = useState<Record<string, string>>({});

  const [formData, setFormData] = useState({
    first_name: '',
    last_name: '',
    first_name_ar: '',
    last_name_ar: '',
    nin: '',
    gender: 'Homme' as 'Homme' | 'Femme',
    blood_type: '',
    marital_status: 'Celibataire' as 'Celibataire' | 'Marie' | 'Divorce' | 'Veuf',
    father_name: '',
    mother_full_name: '',
    phone_number: '',
    email: '',
    requested_category: 'B' as LicenseCategory,
    birth_date: '',
    birth_commune: '',
    birth_wilaya: '',
    address_commune: '',
    address_wilaya: '',
    address_details: '',
    total_package_price: 40000,
  });

  const [contractData, setContractData] = useState<ContractDetails>({
    theory_hours: 15,
    theory_hour_rate: 800,
    practical_hours: 20,
    practical_hour_rate: 1500,
    contract_city: '',
    contract_date: '',
    guardian_name: '',
    guardian_surname: '',
    guardian_birth_date: '',
    guardian_birth_place: '',
    guardian_address: '',
    guardian_phone: '',
  });

  const [heldLicenses, setHeldLicenses] = useState<HeldLicense[]>([]);

  useEffect(() => {
    if (student && isOpen) {
      setErrors({});
      setFormData({
        first_name: student.first_name || '',
        last_name: student.last_name || '',
        first_name_ar: student.first_name_ar || '',
        last_name_ar: student.last_name_ar || '',
        nin: student.nin || '',
        gender: student.gender === 'Femme' ? 'Femme' : 'Homme',
        blood_type: student.blood_type || '',
        marital_status: student.marital_status || 'Celibataire',
        father_name: student.father_name || '',
        mother_full_name: student.mother_full_name || '',
        phone_number: student.phone_number || '',
        email: student.email || '',
        requested_category: student.requested_category || 'B',
        birth_date: student.birth_date || '',
        birth_commune: student.birth_commune || '',
        birth_wilaya: student.birth_wilaya || '',
        address_commune: student.address_commune || '',
        address_wilaya: student.address_wilaya || '',
        address_details: student.address_details || '',
        total_package_price: student.total_package_price || 40000,
      });

      setHeldLicenses(student.held_licenses ? [...student.held_licenses] : []);

      setContractData({
        theory_hours: student.contract_details?.theory_hours ?? 15,
        theory_hour_rate: student.contract_details?.theory_hour_rate ?? 800,
        practical_hours: student.contract_details?.practical_hours ?? 20,
        practical_hour_rate: student.contract_details?.practical_hour_rate ?? 1500,
        contract_city: student.contract_details?.contract_city || student.address_commune || '',
        contract_date: student.contract_details?.contract_date || student.deposit_date || '',
        guardian_name: student.contract_details?.guardian_name || '',
        guardian_surname: student.contract_details?.guardian_surname || '',
        guardian_birth_date: student.contract_details?.guardian_birth_date || '',
        guardian_birth_place: student.contract_details?.guardian_birth_place || '',
        guardian_address: student.contract_details?.guardian_address || '',
        guardian_phone: student.contract_details?.guardian_phone || '',
      });
    }
  }, [student, isOpen]);

  useEscapeKey(isOpen, onClose);

  if (!isOpen || !student) return null;

  const heldLicensesDraft: HeldLicense[] = heldLicenses.filter((l) => l.category);
  const rule = LICENSE_RULES[formData.requested_category];
  const eligibility = checkCirculationEligibility({
    requestedCategory: formData.requested_category,
    birthDate: formData.birth_date,
    heldLicenses: heldLicensesDraft,
  });

  const handleNinChange = (val: string) => {
    const clean = val.replace(/\D/g, '').slice(0, 18);
    const nextGender = clean.startsWith('2') ? 'Femme' : clean.startsWith('1') ? 'Homme' : formData.gender;
    setFormData((prev) => ({ ...prev, nin: clean, gender: nextGender }));
    if (errors.nin) setErrors((p) => ({ ...p, nin: '' }));
  };

  const validateForm = (): Record<string, string> => {
    const next: Record<string, string> = {};
    const ninDigits = formData.nin.replace(/\D/g, '');
    if (!ninDigits) next.nin = 'NIN obligatoire';
    else if (ninDigits.length !== 18) next.nin = `Le NIN doit contenir 18 chiffres (${ninDigits.length}/18)`;
    if (!formData.last_name.trim()) next.last_name = 'Nom obligatoire';
    if (!formData.first_name.trim()) next.first_name = 'Prénom obligatoire';
    if (!formData.birth_date.trim()) next.birth_date = 'Date de naissance obligatoire';
    const phoneDigits = formData.phone_number.replace(/\D/g, '');
    if (!phoneDigits) next.phone_number = 'Téléphone obligatoire';
    else if (phoneDigits.length < 9) next.phone_number = 'Téléphone invalide (min. 9 chiffres)';
    if (Number(formData.total_package_price) <= 0) next.total_package_price = 'Tarif forfait invalide';
    return next;
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const validationErrors = validateForm();
    if (Object.keys(validationErrors).length > 0) {
      setErrors(validationErrors);
      return;
    }

    updateStudent(student.id, {
      nin: formData.nin.replace(/\D/g, ''),
      first_name: formData.first_name.trim(),
      last_name: formData.last_name.trim(),
      first_name_ar: formData.first_name_ar.trim() || undefined,
      last_name_ar: formData.last_name_ar.trim() || undefined,
      gender: formData.gender,
      blood_type: formData.blood_type || undefined,
      marital_status: formData.marital_status,
      father_name: formData.father_name.trim(),
      mother_full_name: formData.mother_full_name.trim(),
      phone_number: formData.phone_number.trim(),
      email: formData.email.trim() || undefined,
      requested_category: formData.requested_category,
      birth_date: formData.birth_date.trim(),
      birth_commune: formData.birth_commune.trim(),
      birth_wilaya: formData.birth_wilaya.trim(),
      address_commune: formData.address_commune.trim(),
      address_wilaya: formData.address_wilaya.trim(),
      address_details: formData.address_details.trim(),
      total_package_price: Number(formData.total_package_price),
      contract_details: contractData,
      held_licenses: heldLicensesDraft.length > 0 ? heldLicensesDraft : undefined,
    });
    setErrors({});
    onClose();
  };

  const errorList = Object.values(errors).filter(Boolean);
  const inputCls = (hasErr?: string) =>
    `w-full px-2.5 py-1.5 rounded-lg border bg-slate-50 dark:bg-slate-900/50 text-xs text-slate-900 dark:text-slate-200 focus:outline-none focus:ring-2 transition-colors ${
      hasErr
        ? 'border-rose-400 focus:ring-rose-500/20 focus:border-rose-500'
        : 'border-border-subtle focus:ring-primary/20 focus:border-primary'
    }`;

  return (
    <div className="fixed inset-0 z-50 bg-slate-950/70 backdrop-blur-xs flex items-center justify-center p-3 overflow-y-auto">
      <div className="bg-surface rounded-2xl w-full max-w-6xl max-h-[95vh] overflow-y-auto shadow-2xl border border-border-subtle text-slate-900 dark:text-slate-100">
        {/* Header */}
        <div className="px-5 py-3 border-b border-border-subtle flex items-center justify-between sticky top-0 bg-surface/95 backdrop-blur-xs z-10">
          <div className="flex items-center gap-3 min-w-0">
            {student.photo_url ? (
              // eslint-disable-next-line @next/next/no-img-element
              <img
                src={student.photo_url}
                alt="Photo candidat"
                className="w-10 h-11 rounded-lg object-cover border border-border-subtle shrink-0"
              />
            ) : (
              <div className="w-9 h-9 rounded-lg bg-primary-subtle text-primary border border-primary-subtle-border flex items-center justify-center font-semibold shrink-0">
                <User className="w-4 h-4" />
              </div>
            )}
            <div className="min-w-0">
              <div className="flex items-center gap-2 flex-wrap">
                <h2 className="text-sm font-semibold text-slate-900 dark:text-slate-100">
                  Modifier le Dossier Candidat
                </h2>
                <span className="px-2 py-0.5 rounded-md bg-primary-subtle text-primary border border-primary-subtle-border text-[11px] font-mono font-semibold">
                  {student.dossier_number}
                </span>
              </div>
              <p className="text-[11px] text-slate-500 dark:text-slate-400 truncate">
                {student.first_name} {student.last_name} • Toutes les informations du dossier sont synchronisées
              </p>
            </div>
          </div>

          <button
            type="button"
            onClick={onClose}
            aria-label="Fermer la fenêtre"
            className="p-1.5 text-slate-400 hover:text-slate-600 dark:hover:text-slate-200 rounded-lg hover:bg-slate-100 dark:hover:bg-slate-800 transition cursor-pointer shrink-0"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Form */}
        <form onSubmit={handleSubmit} noValidate className="px-5 py-3.5 space-y-3">
          {errorList.length > 0 && (
            <div className="px-3 py-2 bg-rose-50 dark:bg-rose-950/40 border border-rose-200 dark:border-rose-800/60 text-rose-800 dark:text-rose-200 rounded-lg text-[11px] flex flex-wrap items-center gap-x-3 gap-y-0.5">
              <div className="flex items-center gap-1.5 font-semibold">
                <AlertTriangle className="w-3.5 h-3.5 text-rose-600 shrink-0" />
                <span>Champs à corriger :</span>
              </div>
              {errorList.map((err, i) => (
                <span key={i}>• {err}</span>
              ))}
            </div>
          )}

          {!eligibility.circulationEligible ? (
            <div className="px-3 py-2 rounded-lg bg-amber-50 dark:bg-amber-950/40 border border-amber-200 dark:border-amber-800/60 text-amber-900 dark:text-amber-300 text-[11px] flex items-center gap-2 font-medium">
              <AlertTriangle className="w-3.5 h-3.5 text-amber-600 shrink-0" />
              <span>
                Code &amp; Créneau autorisés • Circulation bloquée jusqu&apos;au {formatDateFR(eligibility.circulationUnlockDate || '') || 'conditions remplies'}
              </span>
            </div>
          ) : rule.prerequisite && heldLicensesDraft.some((l) => l.category === rule.prerequisite) ? (
            <div className="px-3 py-2 rounded-lg bg-emerald-50 dark:bg-emerald-950/40 border border-emerald-200 dark:border-emerald-800/60 text-emerald-900 dark:text-emerald-300 text-[11px] flex items-center gap-2 font-medium">
              <CheckCircle className="w-3.5 h-3.5 text-emerald-600 shrink-0" />
              <span>Conditions légales validées ({eligibility.age} ans) — Éligible Code, Créneau et Circulation.</span>
            </div>
          ) : null}

          {/* Section 1: Identité, État Civil & Coordonnées */}
          <div>
            <h3 className="text-[11px] font-semibold uppercase tracking-wider text-slate-500 dark:text-slate-400 mb-2 pb-1 border-b border-border-subtle flex items-center gap-2">
              <span className="w-1.5 h-1.5 rounded-full bg-primary"></span>
              Identité, État Civil et Coordonnées
            </h3>

            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-x-3 gap-y-2">
              <div>
                <div className="flex items-center justify-between mb-0.5">
                  <label className="text-[11px] font-semibold text-slate-700 dark:text-slate-300">NIN (18 chiffres) *</label>
                  <span className="text-[10px] font-mono text-slate-400">{formData.nin.length}/18</span>
                </div>
                <input
                  type="text"
                  maxLength={18}
                  value={formData.nin}
                  onChange={(e) => handleNinChange(e.target.value)}
                  className={`${inputCls(errors.nin)} font-mono`}
                />
              </div>

              <div>
                <label className="block text-[11px] font-semibold text-slate-700 dark:text-slate-300 mb-0.5">Nom (Français) *</label>
                <input
                  type="text"
                  value={formData.last_name}
                  onChange={(e) => setFormData({ ...formData, last_name: e.target.value })}
                  className={inputCls(errors.last_name)}
                />
              </div>

              <div>
                <label className="block text-[11px] font-semibold text-slate-700 dark:text-slate-300 mb-0.5">Prénom (Français) *</label>
                <input
                  type="text"
                  value={formData.first_name}
                  onChange={(e) => setFormData({ ...formData, first_name: e.target.value })}
                  className={inputCls(errors.first_name)}
                />
              </div>

              <div>
                <label className="block text-[11px] font-semibold text-slate-700 dark:text-slate-300 mb-0.5">Téléphone *</label>
                <input
                  type="tel"
                  value={formData.phone_number}
                  onChange={(e) => setFormData({ ...formData, phone_number: e.target.value })}
                  className={`${inputCls(errors.phone_number)} font-mono`}
                />
              </div>

              <div>
                <label className="block text-[11px] font-semibold text-slate-700 dark:text-slate-300 mb-0.5">اللقب (بالعربية)</label>
                <input
                  type="text"
                  dir="rtl"
                  value={formData.last_name_ar}
                  onChange={(e) => setFormData({ ...formData, last_name_ar: e.target.value })}
                  className={inputCls()}
                />
              </div>

              <div>
                <label className="block text-[11px] font-semibold text-slate-700 dark:text-slate-300 mb-0.5">الاسم (بالعربية)</label>
                <input
                  type="text"
                  dir="rtl"
                  value={formData.first_name_ar}
                  onChange={(e) => setFormData({ ...formData, first_name_ar: e.target.value })}
                  className={inputCls()}
                />
              </div>

              <div>
                <label className="block text-[11px] font-semibold text-slate-700 dark:text-slate-300 mb-0.5">Genre</label>
                <select
                  value={formData.gender}
                  onChange={(e) => setFormData({ ...formData, gender: e.target.value as 'Homme' | 'Femme' })}
                  className={inputCls()}
                >
                  <option value="Homme">Homme</option>
                  <option value="Femme">Femme</option>
                </select>
              </div>

              <div>
                <div className="flex items-center justify-between mb-0.5">
                  <label className="text-[11px] font-semibold text-slate-700 dark:text-slate-300">Date de Naissance *</label>
                  <span className="text-[10px] font-medium text-primary">{eligibility.age} ans</span>
                </div>
                <DateInput
                  value={formData.birth_date}
                  onChange={(val) => setFormData({ ...formData, birth_date: val })}
                  className={inputCls(errors.birth_date)}
                />
              </div>

              <div>
                <label className="block text-[11px] font-semibold text-slate-700 dark:text-slate-300 mb-0.5">Commune de Naissance</label>
                <input
                  type="text"
                  value={formData.birth_commune}
                  onChange={(e) => setFormData({ ...formData, birth_commune: e.target.value })}
                  className={inputCls()}
                />
              </div>

              <div>
                <label className="block text-[11px] font-semibold text-slate-700 dark:text-slate-300 mb-0.5">Wilaya de Naissance</label>
                <input
                  type="text"
                  value={formData.birth_wilaya}
                  onChange={(e) => setFormData({ ...formData, birth_wilaya: e.target.value })}
                  className={inputCls()}
                />
              </div>

              <div>
                <label className="block text-[11px] font-semibold text-slate-700 dark:text-slate-300 mb-0.5">Groupe Sanguin</label>
                <select
                  value={formData.blood_type}
                  onChange={(e) => setFormData({ ...formData, blood_type: e.target.value })}
                  className={`${inputCls()} font-semibold font-mono`}
                >
                  <option value="">Non renseigné</option>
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
                <label className="block text-[11px] font-semibold text-slate-700 dark:text-slate-300 mb-0.5">Situation Familiale</label>
                <select
                  value={formData.marital_status}
                  onChange={(e) => setFormData({ ...formData, marital_status: e.target.value as 'Celibataire' | 'Marie' | 'Divorce' | 'Veuf' })}
                  className={inputCls()}
                >
                  <option value="Celibataire">Célibataire</option>
                  <option value="Marie">Marié(e)</option>
                  <option value="Divorce">Divorcé(e)</option>
                  <option value="Veuf">Veuf / Veuve</option>
                </select>
              </div>

              <div>
                <label className="block text-[11px] font-semibold text-slate-700 dark:text-slate-300 mb-0.5">Prénom du Père</label>
                <input
                  type="text"
                  value={formData.father_name}
                  onChange={(e) => setFormData({ ...formData, father_name: e.target.value })}
                  className={inputCls()}
                />
              </div>

              <div>
                <label className="block text-[11px] font-semibold text-slate-700 dark:text-slate-300 mb-0.5">Nom &amp; Prénom de la Mère</label>
                <input
                  type="text"
                  value={formData.mother_full_name}
                  onChange={(e) => setFormData({ ...formData, mother_full_name: e.target.value })}
                  className={inputCls()}
                />
              </div>

              <div>
                <label className="block text-[11px] font-semibold text-slate-700 dark:text-slate-300 mb-0.5">Commune / Wilaya Résidence</label>
                <div className="grid grid-cols-2 gap-1.5">
                  <input
                    type="text"
                    value={formData.address_commune}
                    onChange={(e) => setFormData({ ...formData, address_commune: e.target.value })}
                    placeholder="Commune"
                    className={inputCls()}
                  />
                  <input
                    type="text"
                    value={formData.address_wilaya}
                    onChange={(e) => setFormData({ ...formData, address_wilaya: e.target.value })}
                    placeholder="Wilaya"
                    className={inputCls()}
                  />
                </div>
              </div>

              <div>
                <label className="block text-[11px] font-semibold text-slate-700 dark:text-slate-300 mb-0.5">Adresse Détaillée</label>
                <input
                  type="text"
                  value={formData.address_details}
                  onChange={(e) => setFormData({ ...formData, address_details: e.target.value })}
                  placeholder="Cité, rue, N°..."
                  className={inputCls()}
                />
              </div>
            </div>
          </div>

          {/* Section 2: Permis & Tarification */}
          <div>
            <h3 className="text-[11px] font-semibold uppercase tracking-wider text-slate-500 dark:text-slate-400 mb-2 pb-1 border-b border-border-subtle flex items-center gap-2">
              <span className="w-1.5 h-1.5 rounded-full bg-primary"></span>
              Permis Sollicité, Email &amp; Tarification
            </h3>

            <div className="grid grid-cols-1 md:grid-cols-4 gap-3">
              <div className="md:col-span-2">
                <label className="block text-[11px] font-semibold text-slate-700 dark:text-slate-300 mb-0.5">Catégorie du Permis *</label>
                <select
                  value={formData.requested_category}
                  onChange={(e) => setFormData({ ...formData, requested_category: e.target.value as LicenseCategory })}
                  className={`${inputCls()} font-semibold`}
                >
                  <option value="A1">Catégorie A1 (Moto légère)</option>
                  <option value="A">Catégorie A (Moto)</option>
                  <option value="B">Catégorie B (Tourisme)</option>
                  <option value="BE">Catégorie BE (Remorque)</option>
                  <option value="C1">Catégorie C1 (Poids moyen)</option>
                  <option value="C1E">Catégorie C1E</option>
                  <option value="C">Catégorie C (Poids lourd)</option>
                  <option value="CE">Catégorie CE (Semi-remorque)</option>
                  <option value="D">Catégorie D (Transport en commun)</option>
                  <option value="DE">Catégorie DE</option>
                  <option value="F">Catégorie F (Handicap)</option>
                </select>
              </div>

              <div>
                <label className="block text-[11px] font-semibold text-slate-700 dark:text-slate-300 mb-0.5">Email (Optionnel)</label>
                <input
                  type="email"
                  value={formData.email}
                  onChange={(e) => setFormData({ ...formData, email: e.target.value })}
                  placeholder="candidat@email.dz"
                  className={inputCls()}
                />
              </div>

              <div>
                <label className="block text-[11px] font-semibold text-slate-700 dark:text-slate-300 mb-0.5">Tarif Forfait (DZD) *</label>
                <input
                  type="number"
                  value={formData.total_package_price}
                  onChange={(e) => setFormData({ ...formData, total_package_price: Number(e.target.value) })}
                  className={`${inputCls(errors.total_package_price)} font-mono font-semibold`}
                />
              </div>
            </div>

            <HeldLicensesEditor
              heldLicenses={heldLicenses}
              onChange={setHeldLicenses}
              requestedCategory={formData.requested_category}
              birthDate={formData.birth_date}
            />
          </div>

          {/* Section Personnalisation du Contrat d'Enseignement (Page 1 & 2) */}
          <div className="border border-border-subtle rounded-xl overflow-hidden bg-slate-50/50 dark:bg-slate-900/20">
            <button
              type="button"
              onClick={() => setShowContractSection(!showContractSection)}
              className="w-full px-4 py-2.5 flex items-center justify-between text-left hover:bg-slate-100/60 dark:hover:bg-slate-800/40 transition cursor-pointer"
            >
              <div className="flex items-center gap-2">
                <FileText className="w-4 h-4 text-primary" />
                <span className="text-xs font-semibold text-slate-800 dark:text-slate-200">
                  Paramètres Spécifiques du Contrat (Page 1 &amp; Page 2)
                </span>
                <span className="text-[11px] bg-primary/10 text-primary px-2 py-0.5 rounded-full font-medium">
                  Tarification &amp; Tuteur
                </span>
              </div>
              {showContractSection ? (
                <ChevronUp className="w-4 h-4 text-slate-400" />
              ) : (
                <ChevronDown className="w-4 h-4 text-slate-400" />
              )}
            </button>

            {showContractSection && (
              <div className="p-4 pt-2 border-t border-border-subtle space-y-3 text-xs">
                <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 bg-white dark:bg-slate-900/50 p-3 rounded-lg border border-border-subtle">
                  <div>
                    <label className="block text-[11px] text-slate-500 mb-1">Heures Théoriques (Code)</label>
                    <input
                      type="number"
                      value={contractData.theory_hours ?? 15}
                      onChange={(e) => setContractData({ ...contractData, theory_hours: Number(e.target.value) })}
                      className="w-full px-2.5 py-1.5 rounded-lg border border-border-subtle bg-slate-50 dark:bg-slate-800 text-xs font-mono font-semibold"
                    />
                  </div>
                  <div>
                    <label className="block text-[11px] text-slate-500 mb-1">Prix Heure Théorie (DZD)</label>
                    <input
                      type="number"
                      value={contractData.theory_hour_rate ?? 800}
                      onChange={(e) => setContractData({ ...contractData, theory_hour_rate: Number(e.target.value) })}
                      className="w-full px-2.5 py-1.5 rounded-lg border border-border-subtle bg-slate-50 dark:bg-slate-800 text-xs font-mono font-semibold"
                    />
                  </div>
                  <div>
                    <label className="block text-[11px] text-slate-500 mb-1">Heures Pratiques (Conduite)</label>
                    <input
                      type="number"
                      value={contractData.practical_hours ?? 20}
                      onChange={(e) => setContractData({ ...contractData, practical_hours: Number(e.target.value) })}
                      className="w-full px-2.5 py-1.5 rounded-lg border border-border-subtle bg-slate-50 dark:bg-slate-800 text-xs font-mono font-semibold"
                    />
                  </div>
                  <div>
                    <label className="block text-[11px] text-slate-500 mb-1">Prix Heure Pratique (DZD)</label>
                    <input
                      type="number"
                      value={contractData.practical_hour_rate ?? 1500}
                      onChange={(e) => setContractData({ ...contractData, practical_hour_rate: Number(e.target.value) })}
                      className="w-full px-2.5 py-1.5 rounded-lg border border-border-subtle bg-slate-50 dark:bg-slate-800 text-xs font-mono font-semibold"
                    />
                  </div>
                </div>

                <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                  <div>
                    <label className="block text-[11px] font-semibold text-slate-700 dark:text-slate-300 mb-1">Lieu de Signature (حرر بـ)</label>
                    <input
                      type="text"
                      placeholder="Ex: Sétif / سطيف"
                      value={contractData.contract_city || ''}
                      onChange={(e) => setContractData({ ...contractData, contract_city: e.target.value })}
                      className="w-full px-3 py-1.5 rounded-lg border border-border-subtle bg-white dark:bg-slate-900/50 text-xs"
                    />
                  </div>
                  <div>
                    <label className="block text-[11px] font-semibold text-slate-700 dark:text-slate-300 mb-1">Date de Signature (بتاريخ)</label>
                    <DateInput
                      value={contractData.contract_date || ''}
                      onChange={(val) => setContractData({ ...contractData, contract_date: val })}
                      className="w-full px-3 py-1.5 rounded-lg border border-border-subtle bg-white dark:bg-slate-900/50 text-xs"
                    />
                  </div>
                </div>

                <div className="grid grid-cols-1 sm:grid-cols-3 gap-3 bg-white dark:bg-slate-900/50 p-3 rounded-lg border border-border-subtle">
                  <div>
                    <label className="block text-[11px] text-slate-500 mb-1">اللقب (Nom du Tuteur)</label>
                    <input
                      type="text"
                      value={contractData.guardian_surname || ''}
                      onChange={(e) => setContractData({ ...contractData, guardian_surname: e.target.value })}
                      className="w-full px-2.5 py-1.5 rounded-lg border border-border-subtle bg-slate-50 dark:bg-slate-800 text-xs"
                    />
                  </div>
                  <div>
                    <label className="block text-[11px] text-slate-500 mb-1">الاسم (Prénom du Tuteur)</label>
                    <input
                      type="text"
                      value={contractData.guardian_name || ''}
                      onChange={(e) => setContractData({ ...contractData, guardian_name: e.target.value })}
                      className="w-full px-2.5 py-1.5 rounded-lg border border-border-subtle bg-slate-50 dark:bg-slate-800 text-xs"
                    />
                  </div>
                  <div>
                    <label className="block text-[11px] text-slate-500 mb-1">الهاتف (Téléphone Tuteur)</label>
                    <input
                      type="text"
                      value={contractData.guardian_phone || ''}
                      onChange={(e) => setContractData({ ...contractData, guardian_phone: e.target.value })}
                      className="w-full px-2.5 py-1.5 rounded-lg border border-border-subtle bg-slate-50 dark:bg-slate-800 text-xs font-mono"
                    />
                  </div>
                  <div>
                    <label className="block text-[11px] text-slate-500 mb-1">المولود في (Date naissance)</label>
                    <input
                      type="text"
                      placeholder="JJ/MM/AAAA"
                      value={contractData.guardian_birth_date || ''}
                      onChange={(e) => setContractData({ ...contractData, guardian_birth_date: e.target.value })}
                      className="w-full px-2.5 py-1.5 rounded-lg border border-border-subtle bg-slate-50 dark:bg-slate-800 text-xs font-mono"
                    />
                  </div>
                  <div>
                    <label className="block text-[11px] text-slate-500 mb-1">بـ (Lieu de naissance)</label>
                    <input
                      type="text"
                      value={contractData.guardian_birth_place || ''}
                      onChange={(e) => setContractData({ ...contractData, guardian_birth_place: e.target.value })}
                      className="w-full px-2.5 py-1.5 rounded-lg border border-border-subtle bg-slate-50 dark:bg-slate-800 text-xs"
                    />
                  </div>
                  <div>
                    <label className="block text-[11px] text-slate-500 mb-1">العنوان (Adresse Tuteur)</label>
                    <input
                      type="text"
                      value={contractData.guardian_address || ''}
                      onChange={(e) => setContractData({ ...contractData, guardian_address: e.target.value })}
                      className="w-full px-2.5 py-1.5 rounded-lg border border-border-subtle bg-slate-50 dark:bg-slate-800 text-xs"
                    />
                  </div>
                </div>
              </div>
            )}
          </div>

          {/* Footer Actions */}
          <div className="pt-2.5 flex items-center justify-end gap-2.5 border-t border-border-subtle">
            <button
              type="button"
              onClick={onClose}
              className="px-4 py-2 rounded-lg border border-border-subtle bg-surface text-slate-700 dark:text-slate-300 text-xs font-semibold hover:bg-slate-100 dark:hover:bg-slate-800 transition cursor-pointer"
            >
              Annuler
            </button>
            <button
              type="submit"
              className="px-5 py-2 rounded-lg bg-primary hover:bg-primary-hover text-white text-xs font-semibold shadow-sm active:scale-[0.98] transition cursor-pointer flex items-center gap-2"
            >
              <Save className="w-4 h-4" />
              <span>Enregistrer les modifications</span>
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
