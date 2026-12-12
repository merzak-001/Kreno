'use client';

import React, { useState, useMemo } from 'react';
import Link from 'next/link';
import {
  UserCheck,
  Plus,
  Edit2,
  Trash2,
  Phone,
  CalendarDays,
  Check,
  X,
  Sliders,
  Users,
} from 'lucide-react';
import { useKreno } from '@/context/KrenoContext';
import { useLanguage } from '@/context/LanguageContext';
import {
  LicenseCategory,
  Mentor,
  SessionDiscipline,
  getCategoryBadgeClass,
  getDisciplineMeta,
} from '@/types/kreno';

const ALL_CATEGORIES: LicenseCategory[] = [
  'A1',
  'A',
  'B',
  'BE',
  'C1',
  'C1E',
  'C',
  'CE',
  'D',
  'DE',
  'F',
];

const DISCIPLINES: { id: SessionDiscipline; labelFr: string; labelAr: string; badgeClass: string }[] = [
  {
    id: 'code',
    labelFr: '1. Code théorique',
    labelAr: '1. قانون المرور (النظري)',
    badgeClass: getDisciplineMeta('code').badgeClass,
  },
  {
    id: 'creneau',
    labelFr: '2. Créneau / Piste',
    labelAr: '2. المناورة / الحظيرة',
    badgeClass: getDisciplineMeta('creneau').badgeClass,
  },
  {
    id: 'circulation',
    labelFr: '3. Circulation / Route',
    labelAr: '3. السياقة في الطريق',
    badgeClass: getDisciplineMeta('circulation').badgeClass,
  },
];

export default function MentorsPage() {
  const {
    mentors,
    addMentor,
    updateMentor,
    deleteMentor,
    students,
    settings,
    updateSettings,
    getSlotCapacityLimit,
    userRole,
  } = useKreno();
  const { tr } = useLanguage();
  const isOwner = userRole === 'owner';

  const [isModalOpen, setIsModalOpen] = useState(false);
  const [editingMentor, setEditingMentor] = useState<Mentor | null>(null);

  const [name, setName] = useState('');
  const [phone, setPhone] = useState('');
  const [specialties, setSpecialties] = useState<SessionDiscipline[]>(['creneau', 'circulation']);
  const [licenseCategories, setLicenseCategories] = useState<LicenseCategory[]>(['B']);
  const [isActive, setIsActive] = useState(true);

  const mentorSlotCounts = useMemo(() => {
    const map = new Map<string, { scheduled: number; completed: number }>();
    students.forEach((st) => {
      (st.schedule_slots || []).forEach((slot) => {
        const entry = map.get(slot.instructor_name) || { scheduled: 0, completed: 0 };
        if (slot.status === 'scheduled') entry.scheduled += 1;
        if (slot.status === 'completed') entry.completed += 1;
        map.set(slot.instructor_name, entry);
      });
    });
    return map;
  }, [students]);

  const openAddModal = () => {
    setEditingMentor(null);
    setName('');
    setPhone('');
    setSpecialties(['creneau', 'circulation']);
    setLicenseCategories(['B']);
    setIsActive(true);
    setIsModalOpen(true);
  };

  const openEditModal = (m: Mentor) => {
    setEditingMentor(m);
    setName(m.name);
    setPhone(m.phone || '');
    setSpecialties(m.specialties);
    setLicenseCategories(m.license_categories);
    setIsActive(m.is_active);
    setIsModalOpen(true);
  };

  const toggleSpecialty = (sp: SessionDiscipline) => {
    setSpecialties((prev) =>
      prev.includes(sp) ? prev.filter((item) => item !== sp) : [...prev, sp]
    );
  };

  const toggleCategory = (cat: LicenseCategory) => {
    setLicenseCategories((prev) =>
      prev.includes(cat) ? prev.filter((item) => item !== cat) : [...prev, cat]
    );
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!name.trim() || specialties.length === 0 || licenseCategories.length === 0) return;

    if (editingMentor) {
      updateMentor(editingMentor.id, {
        name: name.trim(),
        phone: phone.trim(),
        specialties,
        license_categories: licenseCategories,
        is_active: isActive,
      });
    } else {
      addMentor({
        name: name.trim(),
        phone: phone.trim(),
        specialties,
        license_categories: licenseCategories,
        is_active: isActive,
      });
    }
    setIsModalOpen(false);
  };

  const handleCapacityChange = (
    cat: LicenseCategory,
    discipline: SessionDiscipline,
    val: number
  ) => {
    const cleanVal = Math.max(1, Math.min(30, Number.isFinite(val) ? val : 1));
    const currentRules = settings.capacity_rules || {};
    const existingForCat = currentRules[cat] || {
      code: getSlotCapacityLimit('code', cat),
      creneau: getSlotCapacityLimit('creneau', cat),
      circulation: getSlotCapacityLimit('circulation', cat),
    };
    updateSettings({
      capacity_rules: {
        ...currentRules,
        [cat]: {
          ...existingForCat,
          [discipline]: cleanVal,
        },
      },
    });
  };

  return (
    <div className="space-y-6 w-full">
      {/* Header Banner */}
      <div className="bg-surface p-6 rounded-2xl border border-border-subtle shadow-xs flex items-center justify-between flex-wrap gap-4 transition-colors">
        <div>
          <div className="flex items-center gap-2 mb-1">
            <span className="text-xs font-semibold px-2.5 py-0.5 rounded-md bg-blue-50 dark:bg-blue-950/60 text-blue-700 dark:text-blue-300 border border-blue-200 dark:border-blue-900">
              {tr('Équipe Pédagogique', 'الفريق البيداغوجي')}
            </span>
            <span className="text-xs text-slate-400 font-medium font-mono">
              • {mentors.filter((m) => m.is_active).length} {tr('moniteur(s) actif(s)', 'مدرب(ين) نشط(ين)')}
            </span>
          </div>
          <h1 className="text-xl font-semibold text-slate-900 dark:text-white">
            {tr('Moniteurs & Limites de Capacité Horaire', 'المدربون وحدود الطاقة الاستيعابية الساعية')}
          </h1>
          <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
            {tr(
              'Chaque moniteur ajouté dispose de son propre onglet dans le planning. Définissez les limites horaires par discipline et par catégorie de permis.',
              'لكل مدرب مضاف جدول خاص به في التخطيط. حدّد الطاقة الاستيعابية الساعية حسب نوع الحصة وصنف رخصة السياقة.'
            )}
          </p>
        </div>

        {isOwner ? (
          <button
            onClick={openAddModal}
            className="px-4 py-2.5 bg-blue-600 hover:bg-blue-700 active:scale-[0.98] text-white rounded-lg text-xs font-semibold transition flex items-center gap-1.5 cursor-pointer shadow-xs"
          >
            <Plus className="w-4 h-4" />
            <span>{tr('Ajouter un moniteur', 'إضافة مدرب')}</span>
          </button>
        ) : (
          <span className="px-3 py-1.5 rounded-lg bg-slate-100 dark:bg-surface-elevated border border-border-subtle text-[11px] font-semibold text-slate-500">
            {tr('Lecture seule (Gérant requis pour modifier)', 'للقراءة فقط (يتطلب صلاحية المسير للتعديل)')}
          </span>
        )}
      </div>

      {/* Mentors Grid */}
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5">
        {mentors.map((mentor) => {
          const stats = mentorSlotCounts.get(mentor.name) || { scheduled: 0, completed: 0 };
          return (
            <div
              key={mentor.id}
              className={`bg-surface p-5 rounded-2xl border border-border-subtle shadow-xs flex flex-col justify-between space-y-4 transition ${
                !mentor.is_active ? 'opacity-60' : ''
              }`}
            >
              <div className="space-y-3">
                <div className="flex items-start justify-between gap-2">
                  <div className="flex items-center gap-3">
                    <div className="w-10 h-10 rounded-lg bg-blue-50 dark:bg-blue-950/60 text-blue-600 dark:text-blue-400 flex items-center justify-center font-semibold text-sm">
                      <UserCheck className="w-5 h-5" />
                    </div>
                    <div>
                      <h3 className="font-semibold text-sm text-slate-900 dark:text-white">
                        {mentor.name}
                      </h3>
                      <div className="flex items-center gap-1.5 text-[11px] text-slate-400 font-mono">
                        <Phone className="w-3 h-3" />
                        <span>{mentor.phone || tr('Non renseigné', 'غير محدد')}</span>
                      </div>
                    </div>
                  </div>

                  <span
                    className={`px-2 py-0.5 rounded-full text-[11px] font-semibold border ${
                      mentor.is_active
                        ? 'bg-emerald-50 dark:bg-emerald-950/40 text-emerald-700 dark:text-emerald-300 border-emerald-200 dark:border-emerald-800'
                        : 'bg-slate-100 dark:bg-surface-elevated text-slate-500 border-border-subtle'
                    }`}
                  >
                    {mentor.is_active ? tr('Actif', 'نشط') : tr('Inactif', 'غير نشط')}
                  </span>
                </div>

                {/* Specialties */}
                <div>
                  <span className="text-[11px] text-slate-400 font-semibold block mb-1.5">
                    {tr('Disciplines enseignées', 'التخصصات المُدرَّسة')}
                  </span>
                  <div className="flex flex-wrap gap-1.5">
                    {DISCIPLINES.filter((d) => mentor.specialties.includes(d.id)).map((d) => (
                      <span
                        key={d.id}
                        className={`px-2 py-0.5 rounded-md text-[11px] font-semibold border ${d.badgeClass}`}
                      >
                        {tr(d.labelFr, d.labelAr)}
                      </span>
                    ))}
                  </div>
                </div>

                {/* License Categories */}
                <div>
                  <span className="text-[11px] text-slate-400 font-semibold block mb-1.5">
                    {tr('Catégories de permis', 'أصناف رخص السياقة')}
                  </span>
                  <div className="flex flex-wrap gap-1">
                    {mentor.license_categories.map((cat) => (
                      <span
                        key={cat}
                        className={`px-1.5 py-0.5 rounded text-[11px] border ${getCategoryBadgeClass(cat)}`}
                      >
                        {cat}
                      </span>
                    ))}
                  </div>
                </div>

                {/* Workload Stats */}
                <div className="pt-2 border-t border-border-subtle flex items-center justify-between text-xs text-slate-500">
                  <span>{tr('Séances planifiées :', 'الحصص المبرمجة:')} <strong className="font-mono text-slate-900 dark:text-white">{stats.scheduled}{tr('h', ' سا')}</strong></span>
                  <span>{tr('Effectuées :', 'المنجزة:')} <strong className="font-mono text-emerald-600">{stats.completed}{tr('h', ' سا')}</strong></span>
                </div>
              </div>

              {/* Actions */}
              <div className="flex items-center justify-between gap-2 pt-2 border-t border-border-subtle">
                <Link
                  href={`/schedule?mentor=${encodeURIComponent(mentor.name)}`}
                  className="flex-1 px-3 py-2 bg-blue-50 hover:bg-blue-100 dark:bg-blue-950/50 dark:hover:bg-blue-900/50 text-blue-700 dark:text-blue-300 rounded-lg text-xs font-semibold transition flex items-center justify-center gap-1.5 border border-blue-200 dark:border-blue-800/60"
                >
                  <CalendarDays className="w-3.5 h-3.5" />
                  <span>{tr('Voir son planning', 'عرض جدول أعماله')}</span>
                </Link>
                {isOwner && (
                  <>
                    <button
                      onClick={() => openEditModal(mentor)}
                      className="p-2 rounded-lg border border-border-subtle hover:bg-slate-100 dark:hover:bg-surface-elevated text-slate-600 dark:text-slate-300 transition cursor-pointer"
                      title={tr('Modifier', 'تعديل')}
                    >
                      <Edit2 className="w-3.5 h-3.5" />
                    </button>
                    <button
                      onClick={() => deleteMentor(mentor.id)}
                      className="p-2 rounded-lg border border-border-subtle hover:bg-rose-50 text-slate-400 hover:text-rose-600 transition cursor-pointer"
                      title={tr('Supprimer', 'حذف')}
                    >
                      <Trash2 className="w-3.5 h-3.5" />
                    </button>
                  </>
                )}
              </div>
            </div>
          );
        })}
      </div>

      {/* Hourly Capacity Limits Matrix by Type & License Category */}
      <div className="bg-surface p-6 rounded-2xl border border-border-subtle shadow-xs space-y-4">
        <div className="flex items-center justify-between flex-wrap gap-2 border-b border-border-subtle pb-3">
          <div className="flex items-center gap-2.5">
            <div className="w-8 h-8 rounded-lg bg-purple-50 dark:bg-purple-950/60 text-purple-600 dark:text-purple-400 flex items-center justify-center">
              <Sliders className="w-4 h-4" />
            </div>
            <div>
              <h2 className="font-semibold text-sm text-slate-900 dark:text-white">
                {tr('Limites de Capacité par Heure (Type de Séance & Permis)', 'حدود الطاقة الاستيعابية بالساعة (نوع الحصة وصنف الرخصة)')}
              </h2>
              <p className="text-[11px] text-slate-400">
                {tr(
                  "Nombre maximum de candidats qu'un moniteur peut prendre en charge sur une même heure selon la discipline et la catégorie de permis.",
                  'العدد الأقصى للمترشحين الذين يمكن للمدرب التكفل بهم في نفس الساعة حسب نوع الحصة وصنف الرخصة.'
                )}
              </p>
            </div>
          </div>
          <span className="inline-flex items-center gap-1 text-[11px] font-medium px-2.5 py-1 rounded-lg bg-slate-100 dark:bg-surface-elevated text-slate-600 dark:text-slate-300">
            <Users className="w-3.5 h-3.5" />
            <span>{tr('Appliqué au générateur automatique et au planning', 'مطبّق على المولّد التلقائي وجدول الحصص')}</span>
          </span>
        </div>

        <div className="overflow-x-auto">
          <table className="w-full text-start text-xs">
            <thead className="bg-slate-50 dark:bg-surface-elevated/70 text-slate-500 dark:text-slate-400 border-b border-border-subtle text-[11px] font-semibold ">
              <tr>
                <th className="py-2.5 px-4 text-start">{tr('Catégorie de Permis', 'صنف الرخصة')}</th>
                <th className="py-2.5 px-4 text-start text-sky-600 dark:text-sky-400">{tr('1. Code (candidats / h)', '1. قانون المرور (مترشح / سا)')}</th>
                <th className="py-2.5 px-4 text-start text-orange-600 dark:text-orange-400">{tr('2. Créneau (candidats / h)', '2. المناورة (مترشح / سا)')}</th>
                <th className="py-2.5 px-4 text-start text-emerald-600 dark:text-emerald-400">{tr('3. Circulation (candidats / h)', '3. السياقة (مترشح / سا)')}</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-border-subtle">
              {ALL_CATEGORIES.map((cat) => (
                <tr key={cat} className="hover:bg-slate-50/70 dark:hover:bg-surface-elevated/40">
                  <td className="py-2.5 px-4">
                    <span className={`px-2 py-0.5 rounded text-xs border ${getCategoryBadgeClass(cat)}`}>
                      {tr('Permis', 'صنف')} {cat}
                    </span>
                  </td>
                  {(['code', 'creneau', 'circulation'] as SessionDiscipline[]).map((disc) => (
                    <td key={disc} className="py-2.5 px-4">
                      <input
                        type="number"
                        min={1}
                        max={30}
                        disabled={!isOwner}
                        value={getSlotCapacityLimit(disc, cat)}
                        onChange={(e) => handleCapacityChange(cat, disc, Number(e.target.value))}
                        className="w-24 px-2.5 py-1.5 bg-slate-50 dark:bg-surface-elevated border border-border-subtle rounded-lg font-mono font-semibold text-slate-900 dark:text-white disabled:opacity-60 disabled:cursor-not-allowed"
                      />
                    </td>
                  ))}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      {/* Add / Edit Mentor Modal */}
      {isModalOpen && (
        <div className="fixed inset-0 bg-slate-950/60 backdrop-blur-xs z-50 flex items-center justify-center p-4">
          <div className="bg-surface w-full max-w-lg rounded-2xl border border-border-subtle shadow-xl overflow-hidden">
            <div className="p-5 border-b border-border-subtle flex items-center justify-between">
              <h3 className="font-semibold text-sm text-slate-900 dark:text-white">
                {editingMentor ? `${tr('Modifier', 'تعديل')} ${editingMentor.name}` : tr('Nouveau Moniteur', 'مدرب جديد')}
              </h3>
              <button
                onClick={() => setIsModalOpen(false)}
                className="p-1.5 rounded-lg text-slate-400 hover:bg-slate-100 dark:hover:bg-surface-elevated cursor-pointer"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <form onSubmit={handleSubmit} className="p-5 space-y-4 text-xs">
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                  <label className="block text-slate-500 text-[11px] mb-1 font-medium">{tr('Nom du moniteur *', 'اسم المدرب *')}</label>
                  <input
                    type="text"
                    required
                    placeholder={tr('Ex: M. Karim', 'مثال: السيد كريم')}
                    value={name}
                    onChange={(e) => setName(e.target.value)}
                    className="w-full px-3 py-2 bg-slate-50 dark:bg-surface-elevated border border-border-subtle rounded-lg font-medium"
                  />
                </div>
                <div>
                  <label className="block text-slate-500 text-[11px] mb-1 font-medium">{tr('Téléphone', 'رقم الهاتف')}</label>
                  <input
                    type="text"
                    placeholder="0550 12 34 56"
                    value={phone}
                    onChange={(e) => setPhone(e.target.value)}
                    className="w-full px-3 py-2 bg-slate-50 dark:bg-surface-elevated border border-border-subtle rounded-lg font-mono"
                  />
                </div>
              </div>

              <div>
                <label className="block text-slate-500 text-[11px] mb-1.5 font-medium">
                  {tr('Spécialités (Disciplines enseignées) *', 'التخصصات (الحصص المُدرَّسة) *')}
                </label>
                <div className="flex flex-wrap gap-2">
                  {DISCIPLINES.map((d) => {
                    const selected = specialties.includes(d.id);
                    return (
                      <button
                        type="button"
                        key={d.id}
                        onClick={() => toggleSpecialty(d.id)}
                        className={`px-3 py-1.5 rounded-lg border font-medium transition cursor-pointer inline-flex items-center gap-1.5 ${
                          selected
                            ? 'bg-blue-600 text-white border-blue-600'
                            : 'bg-slate-50 dark:bg-surface-elevated text-slate-600 dark:text-slate-300 border-border-subtle'
                        }`}
                      >
                        {selected && <Check className="w-3 h-3" />}
                        <span>{tr(d.labelFr, d.labelAr)}</span>
                      </button>
                    );
                  })}
                </div>
              </div>

              <div>
                <label className="block text-slate-500 text-[11px] mb-1.5 font-medium">
                  {tr('Catégories de permis autorisées *', 'أصناف الرخص المسموح بتدريسها *')}
                </label>
                <div className="flex flex-wrap gap-1.5">
                  {ALL_CATEGORIES.map((cat) => {
                    const selected = licenseCategories.includes(cat);
                    return (
                      <button
                        type="button"
                        key={cat}
                        onClick={() => toggleCategory(cat)}
                        className={`px-2.5 py-1 rounded-lg border font-semibold transition cursor-pointer ${
                          selected
                            ? 'bg-slate-900 dark:bg-white text-white dark:text-slate-900 border-slate-900'
                            : 'bg-slate-50 dark:bg-surface-elevated text-slate-600 dark:text-slate-300 border-border-subtle'
                        }`}
                      >
                        {cat}
                      </button>
                    );
                  })}
                </div>
              </div>

              <label className="flex items-center gap-2 cursor-pointer pt-1">
                <input
                  type="checkbox"
                  checked={isActive}
                  onChange={(e) => setIsActive(e.target.checked)}
                  className="rounded border-border-subtle"
                />
                <span className="font-medium text-slate-700 dark:text-slate-200">
                  {tr(
                    'Moniteur actif (disponible dans la génération automatique du planning)',
                    'مدرب نشط (متاح في التوليد التلقائي لجدول الحصص)'
                  )}
                </span>
              </label>

              <div className="flex justify-end gap-2 pt-3 border-t border-border-subtle">
                <button
                  type="button"
                  onClick={() => setIsModalOpen(false)}
                  className="px-4 py-2 rounded-lg border border-border-subtle text-slate-600 hover:bg-slate-100 dark:hover:bg-surface-elevated font-medium cursor-pointer"
                >
                  {tr('Annuler', 'إلغاء')}
                </button>
                <button
                  type="submit"
                  className="px-4 py-2 rounded-lg bg-blue-600 hover:bg-blue-700 text-white font-semibold cursor-pointer shadow-xs"
                >
                  {editingMentor ? tr('Enregistrer', 'حفظ') : tr('Ajouter le moniteur', 'إضافة المدرب')}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
