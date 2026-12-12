'use client';

import React, { useState, useEffect, Suspense } from 'react';
import { useParams, useRouter } from 'next/navigation';
import Link from 'next/link';
import { DateInput } from '@/components/DateInput';
import { StudentAgendaView } from '@/components/StudentAgendaView';
import { 
  ArrowLeft, 
  User, 
  Award, 
  Calendar, 
  Printer, 
  DollarSign, 
  CheckCircle2, 
  XCircle, 
  Clock, 
  Plus, 
  FileText,
  Phone,
  Mail,
  MapPin,
  CalendarDays,
  ShieldCheck, 
  Edit2,
  Trash2,
  CreditCard,
  ChevronRight,
  ChevronDown,
  Receipt,
  FileCheck2,
  AlertCircle,
  Sparkles,
  BookOpen,
  Car,
  Compass,
  Check,
  Building2,
  Layers
} from 'lucide-react';
import { useKreno } from '@/context/KrenoContext';
import { useLanguage } from '@/context/LanguageContext';
import { ExamModal } from '@/components/ExamModal';
import { PrintModal } from '@/components/PrintModal';
import { PaymentModal } from '@/components/PaymentModal';
import { EditStudentModal } from '@/components/EditStudentModal';
import { ConfirmModal } from '@/components/ConfirmModal';
import { CandidateAvailabilityModal } from '@/components/CandidateAvailabilityModal';
import { ExamType, ExamResult, getCategoryBadgeClass } from '@/types/kreno';

function CandidateProfileContent() {
  const params = useParams();
  const router = useRouter();
  const { students, school, updateStudent, deleteStudent, deletePayment, deleteScheduleSlot, resolveScheduleSlot, userRole } = useKreno();
  const { tr, isRtl } = useLanguage();
  const isOwner = userRole === 'owner';

  const candidateId = params.id as string;
  const candidate = students.find(s => s.id === candidateId);

  // Training filter & collapse states
  const [trainingFilter, setTrainingFilter] = useState<'all' | 'code' | 'creneau' | 'circulation'>('all');
  const [showAllLessons, setShowAllLessons] = useState(false);

  const [isExamModalOpen, setIsExamModalOpen] = useState(false);
  const [isPrintModalOpen, setIsPrintModalOpen] = useState(false);
  const [isPaymentModalOpen, setIsPaymentModalOpen] = useState(false);
  const [isEditModalOpen, setIsEditModalOpen] = useState(false);
  const [isAvailabilityModalOpen, setIsAvailabilityModalOpen] = useState(false);
  const [showAddSessionForm, setShowAddSessionForm] = useState(false);

  // Quick 1h lesson form states
  const [newSessionDate, setNewSessionDate] = useState('');
  const [newSessionHour, setNewSessionHour] = useState('09:00');
  const [newSessionType, setNewSessionType] = useState<'code' | 'creneau' | 'circulation'>('circulation');

  useEffect(() => {
    if (!newSessionDate) {
      setNewSessionDate(new Date().toISOString().split('T')[0]);
    }
  }, [newSessionDate]);

  const [confirmModal, setConfirmModal] = useState<{
    isOpen: boolean;
    title: string;
    message: string;
    warningNote?: string;
    confirmText?: string;
    onConfirm: () => void;
  }>({
    isOpen: false,
    title: '',
    message: '',
    onConfirm: () => {},
  });

  if (!candidate) {
    return (
      <div className="bg-surface p-12 rounded-2xl border border-border-subtle text-center space-y-4">
        <h3 className="text-base font-semibold text-slate-800 dark:text-slate-200">{tr('Candidat Introuvable', 'المترشح غير موجود')}</h3>
        <p className="text-xs text-slate-500">{tr("Le dossier demandé n'existe pas ou a été supprimé.", 'الملف المطلوب غير موجود أو تم حذفه.')}</p>
        <Link href="/candidates" className="px-4 py-2 bg-blue-600 text-white rounded-lg text-xs font-medium inline-flex items-center gap-2">
          <ArrowLeft className={`w-4 h-4 ${isRtl ? 'rotate-180' : ''}`} /> {tr('Retour au Registre des Candidats', 'العودة إلى سجل المترشحين')}
        </Link>
      </div>
    );
  }

  // Financial calculations
  const totalContractPrice = candidate.total_package_price || 0;
  const totalPaid = candidate.amount_paid || 0;
  const balanceRemaining = Math.max(0, totalContractPrice - totalPaid);
  const percentPaid = totalContractPrice > 0 ? Math.min(100, Math.round((totalPaid / totalContractPrice) * 100)) : 100;

  // Exam step attempts & pass statuses
  const codeAttempts = candidate.exams.filter(e => e.exam_type === 'code');
  const creneauAttempts = candidate.exams.filter(e => e.exam_type === 'creneau');
  const circulationAttempts = candidate.exams.filter(e => e.exam_type === 'circulation');

  const codePassed = codeAttempts.some(e => e.result === 'passed');
  const creneauPassed = creneauAttempts.some(e => e.result === 'passed');
  const circulationPassed = circulationAttempts.some(e => e.result === 'passed');

  // Training calculations
  const allSlots = candidate.schedule_slots || [];
  const completedSlots = allSlots.filter(s => s.status === 'completed');
  const codeSlots = allSlots.filter(s => s.type === 'code');
  const creneauSlots = allSlots.filter(s => s.type === 'creneau');
  const circulationSlots = allSlots.filter(s => s.type === 'circulation');

  const filteredSlots = trainingFilter === 'all' 
    ? allSlots 
    : allSlots.filter(s => s.type === trainingFilter);

  const displayedSlots = showAllLessons ? filteredSlots : filteredSlots.slice(0, 8);

  // Handle add custom 1h session
  const handleAddSession = (e: React.FormEvent) => {
    e.preventDefault();
    const alreadyBookedSameHour = allSlots.some(
      (s) =>
        s.status !== 'cancelled' &&
        s.status !== 'absent' &&
        s.date === newSessionDate &&
        s.time_start === newSessionHour
    );
    if (alreadyBookedSameHour) {
      alert(
        tr(
          `Impossible : ce candidat a déjà une séance programmée le ${newSessionDate} à ${newSessionHour}.`,
          `تعذر الإضافة: لدى هذا المترشح حصة مبرمجة بالفعل يوم ${newSessionDate} على الساعة ${newSessionHour}.`
        )
      );
      return;
    }

    const [startH] = newSessionHour.split(':').map(Number);
    const endH = startH + 1;
    const timeEnd = `${endH < 10 ? '0' : ''}${endH}:00`;

    const newSlot = {
      id: `sc-manual-${Date.now()}`,
      student_id: candidate.id,
      student_name: `${candidate.first_name} ${candidate.last_name}`,
      category: candidate.requested_category,
      date: newSessionDate,
      time_start: newSessionHour,
      time_end: timeEnd,
      type: newSessionType,
      instructor_name: newSessionType === 'code' ? 'M. Amine' : 'M. Khaled',
      status: 'scheduled' as const,
      notes: tr('Séance ajoutée manuellement (1h)', 'حصة مضافة يدوياً (1 سا)'),
    };

    const updatedSlots = [...allSlots, newSlot];
    updateStudent(candidate.id, { schedule_slots: updatedSlots });
    setShowAddSessionForm(false);
  };

  return (
    <div className="space-y-6 w-full pb-16">
      
      {/* 1. TOP BAR: Back Navigation + Primary Fast Actions */}
      <div className="flex items-center justify-between flex-wrap gap-3">
        <Link 
          href="/candidates"
          className="inline-flex items-center gap-2 px-3.5 py-2 bg-surface hover:bg-slate-100 dark:hover:bg-surface-elevated text-slate-700 dark:text-slate-200 rounded-lg text-xs font-medium transition border border-border-subtle shadow-xs cursor-pointer"
        >
          <ArrowLeft className={`w-3.5 h-3.5 text-blue-600 ${isRtl ? 'rotate-180' : ''}`} />
          <span>{tr('Registre des candidats', 'سجل المترشحين')}</span>
        </Link>

        <div className="flex items-center gap-2 flex-wrap">
          <button
            onClick={() => setIsEditModalOpen(true)}
            className="flex items-center gap-1.5 px-3 py-2 bg-surface hover:bg-slate-100 dark:hover:bg-surface-elevated text-slate-700 dark:text-slate-200 rounded-lg text-xs font-medium transition shadow-xs cursor-pointer border border-border-subtle"
            title={tr("Modifier l'état civil ou les informations", 'تعديل الحالة المدنية أو المعلومات')}
          >
            <Edit2 className="w-3.5 h-3.5 text-slate-500" />
            <span>{tr('Modifier Dossier', 'تعديل الملف')}</span>
          </button>

          <button
            onClick={() => setIsPaymentModalOpen(true)}
            className="flex items-center gap-1.5 px-3.5 py-2 bg-emerald-600 hover:bg-emerald-700 active:scale-[0.98] text-white rounded-lg text-xs font-medium transition shadow-xs cursor-pointer"
          >
            <CreditCard className="w-3.5 h-3.5" />
            <span>{tr('Encaisser', 'تحصيل دفعة')}</span>
          </button>

          <button
            onClick={() => setIsExamModalOpen(true)}
            className="flex items-center gap-1.5 px-3.5 py-2 bg-blue-600 hover:bg-blue-700 active:scale-[0.98] text-white rounded-lg text-xs font-medium transition shadow-xs cursor-pointer"
          >
            <Award className="w-3.5 h-3.5" />
            <span>{tr('Programmer Examen', 'برمجة امتحان')}</span>
          </button>

          <button
            onClick={() => setIsPrintModalOpen(true)}
            className="flex items-center gap-1.5 px-3.5 py-2 bg-slate-900 hover:bg-slate-800 dark:bg-slate-700 dark:hover:bg-slate-600 text-white rounded-lg text-xs font-medium transition shadow-xs cursor-pointer"
          >
            <Printer className="w-3.5 h-3.5" />
            <span>{tr('Imprimer Dossier A4', 'طباعة ملف A4')}</span>
          </button>

          {isOwner && (
            <button
              onClick={() => {
                setConfirmModal({
                  isOpen: true,
                  title: tr('Supprimer le dossier candidat', 'حذف ملف المترشح'),
                  message: tr(
                    `Êtes-vous certain de vouloir supprimer définitivement le dossier de ${candidate.first_name} ${candidate.last_name} (${candidate.dossier_number}) ?`,
                    `هل أنت متأكد من الحذف النهائي لملف ${candidate.first_name} ${candidate.last_name} (${candidate.dossier_number})؟`
                  ),
                  warningNote: tr('Tous les examens, versements et séances seront définitivement effacés.', 'سيتم مسح جميع الامتحانات والدفعات والحصص نهائياً.'),
                  confirmText: tr('Supprimer définitivement', 'حذف نهائي'),
                  onConfirm: () => {
                    deleteStudent(candidate.id);
                    setConfirmModal(prev => ({ ...prev, isOpen: false }));
                    router.push('/candidates');
                  },
                });
              }}
              className="p-2 hover:bg-rose-100 dark:hover:bg-rose-950/60 text-slate-400 hover:text-rose-600 dark:hover:text-rose-400 rounded-lg transition cursor-pointer border border-transparent hover:border-rose-200"
              title={tr('Supprimer définitivement', 'حذف نهائي')}
            >
              <Trash2 className="w-4 h-4" />
            </button>
          )}
        </div>
      </div>

      {/* 2. CANDIDATE PROFILE HEADER BANNER */}
      <div className="bg-surface p-6 rounded-2xl border border-border-subtle shadow-xs">
        <div className="flex items-center justify-between flex-wrap gap-6">
          <div className="flex items-center gap-4">
            {candidate.photo_url ? (
              // eslint-disable-next-line @next/next/no-img-element
              <img
                src={candidate.photo_url}
                alt={`${candidate.first_name} ${candidate.last_name}`}
                className="w-16 h-16 rounded-2xl object-cover border border-border-subtle shrink-0"
              />
            ) : (
              <div className="w-16 h-16 rounded-2xl bg-blue-600 text-white flex items-center justify-center text-xl font-semibold shrink-0">
                {candidate.first_name[0]}{candidate.last_name[0]}
              </div>
            )}
            <div>
              <div className="flex items-center gap-2 mb-1 flex-wrap">
                <span className={`px-2.5 py-0.5 rounded-md font-medium text-xs border ${getCategoryBadgeClass(candidate.requested_category)}`}>
                  {tr('Catégorie', 'صنف')} {candidate.requested_category}
                </span>
                <span className="font-mono text-xs text-slate-600 dark:text-slate-300 bg-slate-100 dark:bg-surface-elevated px-2.5 py-0.5 rounded-md border border-border-subtle font-medium">
                  {candidate.dossier_number}
                </span>
                {candidate.registration_number && (
                  <span className="font-mono text-xs text-slate-400 font-medium">
                    • {tr('N° Daïra:', 'رقم الدائرة:')} {candidate.registration_number}
                  </span>
                )}
              </div>
              <h1 className="text-xl font-semibold text-slate-900 dark:text-white flex items-center gap-2.5">
                <span>{candidate.first_name} {candidate.last_name}</span>
                {candidate.first_name_ar && candidate.last_name_ar && (
                  <span className="text-sm font-normal text-slate-400">
                    ({candidate.first_name_ar} {candidate.last_name_ar})
                  </span>
                )}
              </h1>
              <p className="text-xs text-slate-500 dark:text-slate-400 mt-1 flex items-center gap-3 flex-wrap">
                <span>{tr('Inscrit le', 'مسجل بتاريخ')} <strong className="text-slate-700 dark:text-slate-300 font-medium font-mono">{candidate.deposit_date}</strong></span>
                <span>•</span>
                <span>{tr(`Né(e) le ${candidate.birth_date} à ${candidate.birth_commune} (${candidate.birth_wilaya})`, `المولود(ة) في ${candidate.birth_date} بـ ${candidate.birth_commune} (${candidate.birth_wilaya})`)}</span>
                <span>•</span>
                <span className="font-mono font-medium text-blue-600 dark:text-blue-400">{tr('Groupe', 'فصيلة الدم')} {candidate.blood_type || tr('Non renseigné', 'غير محدد')}</span>
              </p>
            </div>
          </div>

          {/* Quick Metrics Cards */}
          <div className="flex items-center gap-4 text-xs">
            <div className="px-4 py-2.5 bg-slate-50/70 dark:bg-surface-elevated rounded-lg border border-border-subtle text-end">
              <span className="text-[11px] text-slate-400 block font-medium">{tr('Épreuve en cours', 'الاختبار الحالي')}</span>
              {circulationPassed ? (
                <span className="inline-flex items-center gap-1.5 text-emerald-600 dark:text-emerald-400 font-semibold text-xs">
                  <CheckCircle2 className="w-3.5 h-3.5" /> {tr('Permis Obtenu', 'رخصة محصلة')}
                </span>
              ) : creneauPassed ? (
                <span className="inline-flex items-center gap-1.5 text-amber-600 dark:text-amber-400 font-semibold text-xs">
                  <Clock className="w-3.5 h-3.5" /> {tr('3. Circulation', '3. السياقة')}
                </span>
              ) : codePassed ? (
                <span className="inline-flex items-center gap-1.5 text-purple-600 dark:text-purple-400 font-semibold text-xs">
                  <Clock className="w-3.5 h-3.5" /> {tr('2. Créneau', '2. الركن (الكرينو)')}
                </span>
              ) : (
                <span className="inline-flex items-center gap-1.5 text-blue-600 dark:text-blue-400 font-semibold text-xs">
                  <Clock className="w-3.5 h-3.5" /> {tr('1. Code', '1. قانون المرور')}
                </span>
              )}
            </div>

            <div className="px-4 py-2.5 bg-slate-50/70 dark:bg-surface-elevated rounded-lg border border-border-subtle text-end font-mono">
              <span className="text-[11px] text-slate-400 block font-sans font-medium">{tr('Formation (30h)', 'التكوين (30 ساعة)')}</span>
              <span className="text-slate-900 dark:text-white font-medium text-xs">
                {completedSlots.length} / {allSlots.length || 30}{tr('h faites', ' سا منجزة')}
              </span>
            </div>

            <div className="px-4 py-2.5 bg-slate-50/70 dark:bg-surface-elevated rounded-lg border border-border-subtle text-end font-mono">
              <span className="text-[11px] text-slate-400 block font-sans font-medium">{tr('État Forfait', 'وضعية المبلغ الإجمالي')}</span>
              {balanceRemaining === 0 ? (
                <span className="text-emerald-600 dark:text-emerald-400 font-medium text-xs">{tr('Soldé (100%)', 'مسدد (100%)')}</span>
              ) : (
                <span className="text-amber-600 dark:text-amber-400 font-medium text-xs">
                  {tr('Reste', 'الباقي')} {balanceRemaining.toLocaleString()} {tr('DZD', 'دج')}
                </span>
              )}
            </div>
          </div>
        </div>
      </div>

      {/* SECTION 1: ÉTAT CIVIL & IDENTIFICATION */}
      <section className="bg-surface p-6 rounded-2xl border border-border-subtle shadow-xs space-y-4">
        <div className="flex items-center justify-between border-b border-border-subtle pb-3">
          <div className="flex items-center gap-2.5">
            <div className="w-8 h-8 rounded-lg bg-blue-50 dark:bg-blue-950/60 text-blue-600 dark:text-blue-400 flex items-center justify-center font-medium">
              <User className="w-4 h-4" />
            </div>
            <div>
              <h2 className="font-semibold text-sm text-slate-900 dark:text-white">{tr('1. État Civil & Données Personnelles', '1. الحالة المدنية والبيانات الشخصية')}</h2>
              <p className="text-[11px] text-slate-400">{tr('Coordonnées et filiation officielle du candidat', 'بيانات الاتصال والنسب الرسمي للمترشح')}</p>
            </div>
          </div>
          <button 
            onClick={() => setIsEditModalOpen(true)}
            className="text-xs text-blue-600 hover:text-blue-700 font-medium cursor-pointer"
          >
            {tr('Modifier', 'تعديل')}
          </button>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4 text-xs">
          <div className="p-3 bg-slate-50/70 dark:bg-surface-elevated/60 rounded-lg border border-border-subtle">
            <span className="text-slate-400 block text-[11px] mb-0.5">{tr('N° Identité Nationale (NIN) :', 'رقم التعريف الوطني (NIN) :')}</span>
            <strong className="font-mono text-slate-900 dark:text-white font-medium">{candidate.nin}</strong>
          </div>

          <div className="p-3 bg-slate-50/70 dark:bg-surface-elevated/60 rounded-lg border border-border-subtle">
            <span className="text-slate-400 block text-[11px] mb-0.5">{tr('Téléphone :', 'رقم الهاتف :')}</span>
            <strong className="font-mono text-slate-900 dark:text-white font-medium">{candidate.phone_number}</strong>
          </div>

          <div className="p-3 bg-slate-50/70 dark:bg-surface-elevated/60 rounded-lg border border-border-subtle">
            <span className="text-slate-400 block text-[11px] mb-0.5">{tr('Date et Lieu de Naissance :', 'تاريخ ومكان الميلاد :')}</span>
            <span className="text-slate-800 dark:text-slate-200 font-medium">
              {candidate.birth_date} • {candidate.birth_commune} ({candidate.birth_wilaya})
            </span>
          </div>

          <div className="p-3 bg-slate-50/70 dark:bg-surface-elevated/60 rounded-lg border border-border-subtle">
            <span className="text-slate-400 block text-[11px] mb-0.5">{tr('Groupe Sanguin & Situation :', 'فصيلة الدم والحالة العائلية :')}</span>
            <span className="text-slate-800 dark:text-slate-200 font-medium">
              <span className="font-mono text-blue-600 dark:text-blue-400 font-semibold">{candidate.blood_type || 'O+'}</span> • {candidate.marital_status || tr('Célibataire', 'أعزب / عزباء')}
            </span>
          </div>

          <div className="p-3 bg-slate-50/70 dark:bg-surface-elevated/60 rounded-lg border border-border-subtle">
            <span className="text-slate-400 block text-[11px] mb-0.5">{tr('Prénom du Père :', 'اسم الأب :')}</span>
            <span className="text-slate-800 dark:text-slate-200 font-medium">{candidate.father_name || tr('Non renseigné', 'غير محدد')}</span>
          </div>

          <div className="p-3 bg-slate-50/70 dark:bg-surface-elevated/60 rounded-lg border border-border-subtle">
            <span className="text-slate-400 block text-[11px] mb-0.5">{tr('Nom & Prénom de la Mère :', 'الاسم الكامل للأم :')}</span>
            <span className="text-slate-800 dark:text-slate-200 font-medium">{candidate.mother_full_name || tr('Non renseignée', 'غير محدد')}</span>
          </div>

          <div className="sm:col-span-2 p-3 bg-slate-50/70 dark:bg-surface-elevated/60 rounded-lg border border-border-subtle">
            <span className="text-slate-400 block text-[11px] mb-0.5">{tr('Adresse de Résidence :', 'عنوان الإقامة :')}</span>
            <span className="text-slate-800 dark:text-slate-200 font-medium">
              {candidate.address_details || tr('Cité principale', 'الحي الرئيسي')}, {candidate.address_commune || candidate.birth_commune} ({candidate.address_wilaya || candidate.birth_wilaya})
            </span>
          </div>
        </div>
      </section>

      {/* SECTION 2: CYCLE OFFICIEL DES 3 EXAMENS */}
      <section className="bg-surface p-6 rounded-2xl border border-border-subtle shadow-xs space-y-4">
        <div className="flex items-center justify-between border-b border-border-subtle pb-3">
          <div className="flex items-center gap-2.5">
            <div className="w-8 h-8 rounded-lg bg-blue-50 dark:bg-blue-950/60 text-blue-600 dark:text-blue-400 flex items-center justify-center font-medium">
              <Award className="w-4 h-4" />
            </div>
            <div>
              <h2 className="font-semibold text-sm text-slate-900 dark:text-white">{tr("2. Cycle des 3 Examens d'État", '2. مسار امتحانات الدولة الثلاثة')}</h2>
              <p className="text-[11px] text-slate-400">{tr('Code théorique, Manœuvres (Créneau) et Conduite routière (max 15 tentatives par épreuve)', 'قانون المرور النظري، المناورات (الركن) والسياقة في الطريق (بحد أقصى 15 محاولة لكل اختبار)')}</p>
            </div>
          </div>
          <button
            onClick={() => setIsExamModalOpen(true)}
            className="px-3 py-1.5 bg-blue-600 hover:bg-blue-700 text-white rounded-lg text-xs font-medium transition flex items-center gap-1.5 cursor-pointer shadow-xs"
          >
            <Plus className="w-3.5 h-3.5" />
            <span>{tr('Programmer un Examen', 'برمجة امتحان')}</span>
          </button>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
          
          {/* 1. Code */}
          <div className={`p-4 rounded-lg border transition-colors ${
            codePassed 
              ? 'bg-emerald-50/40 dark:bg-emerald-950/20 border-emerald-200 dark:border-emerald-800/60' 
              : 'bg-slate-50/70 dark:bg-surface-elevated border-border-subtle'
          }`}>
            <div className="flex justify-between items-start mb-2">
              <span className="px-2 py-0.5 rounded text-[11px] font-medium bg-blue-100 dark:bg-blue-950 text-blue-800 dark:text-blue-300">
                {tr('Étape 1 : Théorie', 'المرحلة 1 : النظري')}
              </span>
              {codePassed ? (
                <span className="inline-flex items-center gap-1 text-[11px] font-medium text-emerald-600 dark:text-emerald-400">
                  <CheckCircle2 className="w-3.5 h-3.5" /> {tr('Validé', 'مقبول')}
                </span>
              ) : (
                <span className="text-[11px] font-medium text-amber-600 dark:text-amber-400">{tr('En cours', 'جاري')}</span>
              )}
            </div>

            <h4 className="font-semibold text-sm text-slate-900 dark:text-white">{tr('Code de la Route', 'قانون المرور')}</h4>
            <p className="text-[11px] text-slate-500 dark:text-slate-400 mt-0.5">{tr('Examen théorique des priorités et de la signalisation.', 'الامتحان النظري للأولويات وإشارات المرور.')}</p>

            <div className="mt-3 pt-3 border-t border-border-subtle space-y-1.5 text-xs">
              <div className="flex justify-between text-[11px] text-slate-500 font-medium">
                <span>{tr('Historique tentatives :', 'سجل المحاولات :')}</span>
                <strong className="font-mono text-slate-900 dark:text-white font-medium">{codeAttempts.length} / 15</strong>
              </div>
              {codeAttempts.map(a => (
                <div key={a.id} className="flex justify-between items-center text-[11px] bg-white dark:bg-surface p-2 rounded-lg border border-border-subtle">
                  <div>
                    <span className="font-medium text-slate-800 dark:text-slate-200 block">{tr('Tentative', 'المحاولة')} #{a.attempt_number}</span>
                    <span className="text-[11px] text-slate-400 font-mono">{a.exam_date || tr('Date non fixée', 'تاريخ غير محدد')}</span>
                  </div>
                  <span className={`px-2 py-0.5 rounded font-medium text-[11px] ${
                    a.result === 'passed' ? 'bg-emerald-100 text-emerald-800 dark:bg-emerald-950/60 dark:text-emerald-300' :
                    a.result === 'failed' ? 'bg-rose-100 text-rose-800 dark:bg-rose-950/60 dark:text-rose-300' :
                    'bg-slate-200 text-slate-700 dark:bg-slate-800 dark:text-slate-300'
                  }`}>
                    {a.result === 'passed' ? tr('Admis', 'ناجح') : a.result === 'failed' ? tr('Ajourné', 'مؤجل') : tr('Programmé', 'مبرمج')}
                  </span>
                </div>
              ))}
            </div>
          </div>

          {/* 2. Créneau */}
          <div className={`p-4 rounded-lg border transition-colors ${
            creneauPassed 
              ? 'bg-emerald-50/40 dark:bg-emerald-950/20 border-emerald-200 dark:border-emerald-800/60' 
              : 'bg-slate-50/70 dark:bg-surface-elevated border-border-subtle'
          }`}>
            <div className="flex justify-between items-start mb-2">
              <span className="px-2 py-0.5 rounded text-[11px] font-medium bg-purple-100 dark:bg-purple-950 text-purple-800 dark:text-purple-300">
                {tr('Étape 2 : Manœuvres', 'المرحلة 2 : المناورات')}
              </span>
              {creneauPassed ? (
                <span className="inline-flex items-center gap-1 text-[11px] font-medium text-emerald-600 dark:text-emerald-400">
                  <CheckCircle2 className="w-3.5 h-3.5" /> {tr('Validé', 'مقبول')}
                </span>
              ) : !codePassed ? (
                <span className="text-[11px] font-medium text-slate-400">{tr('Verrouillé', 'مقفل')}</span>
              ) : (
                <span className="text-[11px] font-medium text-amber-600 dark:text-amber-400">{tr('En cours', 'جاري')}</span>
              )}
            </div>

            <h4 className="font-semibold text-sm text-slate-900 dark:text-white">{tr('Créneau & Piste', 'الركن (الكرينو) والمضمار')}</h4>
            <p className="text-[11px] text-slate-500 dark:text-slate-400 mt-0.5">{tr('Stationnement entre piquets et marche arrière.', 'الركن بين الأعمدة والسير إلى الخلف.')}</p>

            <div className="mt-3 pt-3 border-t border-border-subtle space-y-1.5 text-xs">
              <div className="flex justify-between text-[11px] text-slate-500 font-medium">
                <span>{tr('Historique tentatives :', 'سجل المحاولات :')}</span>
                <strong className="font-mono text-slate-900 dark:text-white font-medium">{creneauAttempts.length} / 15</strong>
              </div>
              {creneauAttempts.map(a => (
                <div key={a.id} className="flex justify-between items-center text-[11px] bg-white dark:bg-surface p-2 rounded-lg border border-border-subtle">
                  <div>
                    <span className="font-medium text-slate-800 dark:text-slate-200 block">{tr('Tentative', 'المحاولة')} #{a.attempt_number}</span>
                    <span className="text-[11px] text-slate-400 font-mono">{a.exam_date || tr('Date non fixée', 'تاريخ غير محدد')}</span>
                  </div>
                  <span className={`px-2 py-0.5 rounded font-medium text-[11px] ${
                    a.result === 'passed' ? 'bg-emerald-100 text-emerald-800 dark:bg-emerald-950/60 dark:text-emerald-300' :
                    a.result === 'failed' ? 'bg-rose-100 text-rose-800 dark:bg-rose-950/60 dark:text-rose-300' :
                    'bg-slate-200 text-slate-700 dark:bg-slate-800 dark:text-slate-300'
                  }`}>
                    {a.result === 'passed' ? tr('Admis', 'ناجح') : a.result === 'failed' ? tr('Ajourné', 'مؤجل') : tr('Programmé', 'مبرمج')}
                  </span>
                </div>
              ))}
              {creneauAttempts.length === 0 && (
                <p className="text-[11px] text-slate-400 italic py-1">
                  {!codePassed ? tr('Déblocage automatique après validation du code', 'يفتح تلقائياً بعد النجاح في قانون المرور') : tr('Prêt pour programmation', 'جاهز للبرمجة')}
                </p>
              )}
            </div>
          </div>

          {/* 3. Circulation */}
          <div className={`p-4 rounded-lg border transition-colors ${
            circulationPassed 
              ? 'bg-emerald-50/40 dark:bg-emerald-950/20 border-emerald-200 dark:border-emerald-800/60' 
              : 'bg-slate-50/70 dark:bg-surface-elevated border-border-subtle'
          }`}>
            <div className="flex justify-between items-start mb-2">
              <span className="px-2 py-0.5 rounded text-[11px] font-medium bg-emerald-100 dark:bg-emerald-950 text-emerald-800 dark:text-emerald-300">
                {tr('Étape 3 : Conduite', 'المرحلة 3 : السياقة')}
              </span>
              {circulationPassed ? (
                <span className="inline-flex items-center gap-1 text-[11px] font-medium text-emerald-600 dark:text-emerald-400">
                  <CheckCircle2 className="w-3.5 h-3.5" /> {tr('Validé', 'مقبول')}
                </span>
              ) : !creneauPassed ? (
                <span className="text-[11px] font-medium text-slate-400">{tr('Verrouillé', 'مقفل')}</span>
              ) : (
                <span className="text-[11px] font-medium text-amber-600 dark:text-amber-400">{tr('En cours', 'جاري')}</span>
              )}
            </div>

            <h4 className="font-semibold text-sm text-slate-900 dark:text-white">{tr('Circulation Routière', 'السياقة في الطريق')}</h4>
            <p className="text-[11px] text-slate-500 dark:text-slate-400 mt-0.5">{tr("Épreuve finale sur voie publique avec l'ingénieur d'État.", 'الاختبار النهائي في الطريق العمومي مع مهندس الدولة.')}</p>

            <div className="mt-3 pt-3 border-t border-border-subtle space-y-1.5 text-xs">
              <div className="flex justify-between text-[11px] text-slate-500 font-medium">
                <span>{tr('Historique tentatives :', 'سجل المحاولات :')}</span>
                <strong className="font-mono text-slate-900 dark:text-white font-medium">{circulationAttempts.length} / 15</strong>
              </div>
              {circulationAttempts.map(a => (
                <div key={a.id} className="flex justify-between items-center text-[11px] bg-white dark:bg-surface p-2 rounded-lg border border-border-subtle">
                  <div>
                    <span className="font-medium text-slate-800 dark:text-slate-200 block">{tr('Tentative', 'المحاولة')} #{a.attempt_number}</span>
                    <span className="text-[11px] text-slate-400 font-mono">{a.exam_date || tr('Date non fixée', 'تاريخ غير محدد')}</span>
                  </div>
                  <span className={`px-2 py-0.5 rounded font-medium text-[11px] ${
                    a.result === 'passed' ? 'bg-emerald-100 text-emerald-800 dark:bg-emerald-950/60 dark:text-emerald-300' :
                    a.result === 'failed' ? 'bg-rose-100 text-rose-800 dark:bg-rose-950/60 dark:text-rose-300' :
                    'bg-slate-200 text-slate-700 dark:bg-slate-800 dark:text-slate-300'
                  }`}>
                    {a.result === 'passed' ? tr('Admis', 'ناجح') : a.result === 'failed' ? tr('Ajourné', 'مؤجل') : tr('Programmé', 'مبرمج')}
                  </span>
                </div>
              ))}
              {circulationAttempts.length === 0 && (
                <p className="text-[11px] text-slate-400 italic py-1">
                  {!creneauPassed ? tr("Bloqué tant que le créneau n'est pas validé", 'مقفل حتى النجاح في الركن (الكرينو)') : tr('Prêt pour circuit final', 'جاهز للاختبار النهائي')}
                </p>
              )}
            </div>
          </div>

        </div>
      </section>

      {/* SECTION 3: PROGRAMME DE FORMATION 30 HEURES */}
      <section className="bg-surface p-6 rounded-2xl border border-border-subtle shadow-xs space-y-4">
        <div className="flex items-center justify-between border-b border-border-subtle pb-3 flex-wrap gap-2">
          <div className="flex items-center gap-2.5">
            <div className="w-8 h-8 rounded-lg bg-purple-50 dark:bg-purple-950/60 text-purple-600 dark:text-purple-400 flex items-center justify-center font-medium">
              <CalendarDays className="w-4 h-4" />
            </div>
            <div>
              <h2 className="font-semibold text-sm text-slate-900 dark:text-white">{tr('3. Programme Réglementaire de 30 Heures', '3. البرنامج القانوني للتكوين (30 ساعة)')}</h2>
              <p className="text-[11px] text-slate-400">{tr('10h Code théorique • 10h Créneau • 10h Circulation (1h fixe par séance)', '10 سا قانون المرور • 10 سا الركن • 10 سا السياقة (ساعة واحدة لكل حصة)')}</p>
            </div>
          </div>
          
          <div className="flex items-center gap-2 flex-wrap">
            <button
              onClick={() => setIsAvailabilityModalOpen(true)}
              className="px-3 py-1.5 bg-blue-600 hover:bg-blue-700 text-white rounded-lg text-xs font-medium transition flex items-center gap-1.5 cursor-pointer shadow-xs"
            >
              <Sparkles className="w-3.5 h-3.5" />
              <span>{tr('Modifier Disponibilités (Reflow 30h)', 'تعديل الأوقات المتاحة (إعادة توزيع 30 سا)')}</span>
            </button>
            <button
              onClick={() => setShowAddSessionForm(!showAddSessionForm)}
              className="px-3 py-1.5 bg-slate-100 hover:bg-slate-200 dark:bg-surface-elevated text-slate-700 dark:text-slate-300 rounded-lg text-xs font-medium transition flex items-center gap-1 cursor-pointer border border-border-subtle"
            >
              <Plus className="w-3.5 h-3.5" />
              <span>{tr('Ajouter 1h manuelle', 'إضافة حصة يدوياً (1 سا)')}</span>
            </button>
          </div>
        </div>

        {/* Wide Weekly Agenda for this Candidate */}
        <StudentAgendaView student={candidate} slots={displayedSlots} />

        {/* 4 Summary Mini Cards / Filters */}
        <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 text-xs">
          <button
            onClick={() => setTrainingFilter('all')}
            className={`p-3 rounded-lg border text-start transition cursor-pointer ${
              trainingFilter === 'all'
                ? 'border-blue-600 bg-blue-50/50 dark:bg-blue-950/40 shadow-xs'
                : 'border-border-subtle bg-slate-50/50 dark:bg-surface-elevated/40'
            }`}
          >
            <span className="text-[11px] text-slate-400 block font-medium">{tr('Toutes les séances', 'جميع الحصص')}</span>
            <strong className="text-sm font-semibold text-slate-900 dark:text-white font-mono">{allSlots.length} {tr('heures', 'ساعة')}</strong>
          </button>

          <button
            onClick={() => setTrainingFilter('code')}
            className={`p-3 rounded-lg border text-start transition cursor-pointer ${
              trainingFilter === 'code'
                ? 'border-blue-600 bg-blue-50/50 dark:bg-blue-950/40 shadow-xs'
                : 'border-border-subtle bg-slate-50/50 dark:bg-surface-elevated/40'
            }`}
          >
            <span className="text-[11px] text-blue-600 dark:text-blue-400 block font-medium">{tr('1. Code Théorique', '1. قانون المرور')}</span>
            <strong className="text-sm font-semibold text-slate-900 dark:text-white font-mono">{codeSlots.length} / 10{tr('h', 'سا')}</strong>
          </button>

          <button
            onClick={() => setTrainingFilter('creneau')}
            className={`p-3 rounded-lg border text-start transition cursor-pointer ${
              trainingFilter === 'creneau'
                ? 'border-purple-600 bg-purple-50/50 dark:bg-purple-950/40 shadow-xs'
                : 'border-border-subtle bg-slate-50/50 dark:bg-surface-elevated/40'
            }`}
          >
            <span className="text-[11px] text-purple-600 dark:text-purple-400 block font-medium">{tr('2. Créneau & Piste', '2. الركن (الكرينو)')}</span>
            <strong className="text-sm font-semibold text-slate-900 dark:text-white font-mono">{creneauSlots.length} / 10{tr('h', 'سا')}</strong>
          </button>

          <button
            onClick={() => setTrainingFilter('circulation')}
            className={`p-3 rounded-lg border text-start transition cursor-pointer ${
              trainingFilter === 'circulation'
                ? 'border-emerald-600 bg-emerald-50/50 dark:bg-emerald-950/40 shadow-xs'
                : 'border-border-subtle bg-slate-50/50 dark:bg-surface-elevated/40'
            }`}
          >
            <span className="text-[11px] text-emerald-600 dark:text-emerald-400 block font-medium">{tr('3. Circulation', '3. السياقة')}</span>
            <strong className="text-sm font-semibold text-slate-900 dark:text-white font-mono">{circulationSlots.length} / 10{tr('h', 'سا')}</strong>
          </button>
        </div>

        {/* Quick 1h lesson form */}
        {showAddSessionForm && (
          <form onSubmit={handleAddSession} className="bg-slate-50 dark:bg-surface-elevated p-4 rounded-lg border border-border-subtle space-y-3 text-xs animate-in fade-in duration-150">
            <h4 className="font-semibold text-slate-900 dark:text-white">{tr('Enregistrer une heure de cours manuelle :', 'تسجيل حصة تكوين يدوياً :')}</h4>
            <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
              <div>
                <label className="block text-slate-500 text-[11px] mb-1 font-medium">{tr('Date :', 'التاريخ :')}</label>
                <DateInput
                  required
                  value={newSessionDate}
                  onChange={setNewSessionDate}
                  className="w-full px-2.5 py-1.5 bg-white dark:bg-surface border border-border-subtle rounded-lg font-medium"
                />
              </div>
              <div>
                <label className="block text-slate-500 text-[11px] mb-1 font-medium">{tr('Heure (1h) :', 'الساعة (1 سا) :')}</label>
                <select
                  value={newSessionHour}
                  onChange={(e) => setNewSessionHour(e.target.value)}
                  className="w-full px-2.5 py-1.5 bg-white dark:bg-surface border border-border-subtle rounded-lg font-medium"
                >
                  <option value="08:00">08:00 - 09:00 ({tr('1h', '1سا')})</option>
                  <option value="09:00">09:00 - 10:00 ({tr('1h', '1سا')})</option>
                  <option value="10:00">10:00 - 11:00 ({tr('1h', '1سا')})</option>
                  <option value="11:00">11:00 - 12:00 ({tr('1h', '1سا')})</option>
                  <option value="14:00">14:00 - 15:00 ({tr('1h', '1سا')})</option>
                  <option value="15:00">15:00 - 16:00 ({tr('1h', '1سا')})</option>
                </select>
              </div>
              <div>
                <label className="block text-slate-500 text-[11px] mb-1 font-medium">{tr('Discipline :', 'المادة :')}</label>
                <select
                  value={newSessionType}
                  onChange={(e) => setNewSessionType(e.target.value as any)}
                  className="w-full px-2.5 py-1.5 bg-white dark:bg-surface border border-border-subtle rounded-lg font-medium"
                >
                  <option value="code">{tr('Code théorique', 'قانون المرور النظري')}</option>
                  <option value="creneau">{tr('Créneau / Piste', 'الركن (الكرينو)')}</option>
                  <option value="circulation">{tr('Circulation routière', 'السياقة في الطريق')}</option>
                </select>
              </div>
            </div>
            <div className="flex justify-end gap-2 pt-1">
              <button
                type="button"
                onClick={() => setShowAddSessionForm(false)}
                className="px-3 py-1.5 text-slate-500 hover:text-slate-700 text-xs font-medium cursor-pointer"
              >
                {tr('Annuler', 'إلغاء')}
              </button>
              <button
                type="submit"
                className="px-4 py-1.5 bg-blue-600 hover:bg-blue-700 text-white rounded-lg font-medium shadow-xs cursor-pointer"
              >
                {tr("Confirmer l'heure", 'تأكيد الحصة')}
              </button>
            </div>
          </form>
        )}

        {/* List of training slots */}
        <div className="space-y-2">
          {displayedSlots.length > 0 ? (
            displayedSlots.map((slot, idx) => (
              <div 
                key={slot.id} 
                className="p-3 bg-slate-50/70 dark:bg-surface-elevated/70 rounded-lg border border-border-subtle flex items-center justify-between text-xs hover:border-blue-400/40 transition"
              >
                <div className="flex items-center gap-3">
                  <span className="w-8 h-8 rounded-lg bg-blue-50 dark:bg-blue-950/60 text-blue-700 dark:text-blue-300 font-mono font-medium flex items-center justify-center text-xs">
                    #{idx + 1}
                  </span>
                  <div>
                    <div className="flex items-center gap-2 flex-wrap">
                      <strong className="text-slate-900 dark:text-white font-medium capitalize">
                        {slot.type === 'code' ? tr('Code théorique', 'قانون المرور النظري') : slot.type === 'creneau' ? tr('Créneau sur piste', 'الركن (الكرينو)') : tr('Conduite en circulation', 'السياقة في الطريق')}
                      </strong>
                      <span className="font-mono text-blue-600 dark:text-blue-400 text-xs font-medium">
                        {slot.time_start} - {slot.time_end} ({tr('1h', '1سا')})
                      </span>
                      {slot.billing_type === 'free_makeup' && (
                        <span className="px-2 py-0.5 rounded-full bg-emerald-100 dark:bg-emerald-950/60 text-emerald-700 dark:text-emerald-300 text-[11px] font-semibold border border-emerald-200 dark:border-emerald-800">
                          {tr('Offerte (École)', 'مجانية (المدرسة)')}
                        </span>
                      )}
                      {slot.billing_type === 'paid_extra' && (
                        <span className="px-2 py-0.5 rounded-full bg-rose-100 dark:bg-rose-950/60 text-rose-700 dark:text-rose-300 text-[11px] font-semibold border border-rose-200 dark:border-rose-800">
                          {tr('Payante', 'مدفوعة')} (+{slot.extra_fee || 0} {tr('DZD', 'دج')})
                        </span>
                      )}
                    </div>
                    <p className="text-[11px] text-slate-500 dark:text-slate-400">
                      {tr('Date :', 'التاريخ :')} <span className="font-mono">{slot.date}</span> • {tr('Moniteur :', 'المدرب :')} <strong className="text-slate-700 dark:text-slate-300 font-medium">{slot.instructor_name}</strong>
                    </p>
                  </div>
                </div>

                <div className="flex items-center gap-2 flex-wrap">
                  {slot.status === 'scheduled' && (
                    <div className="flex items-center gap-1">
                      <button
                        onClick={() => resolveScheduleSlot(candidate.id, slot.id, 'completed')}
                        className="px-2 py-0.5 rounded-lg bg-emerald-50 hover:bg-emerald-100 text-emerald-700 border border-emerald-200 text-[11px] font-semibold cursor-pointer"
                        title={tr('Marquer Effectuée', 'تحديد كمنجزة')}
                      >
                        {tr('✓ Fait', '✓ منجزة')}
                      </button>
                      <button
                        onClick={() => resolveScheduleSlot(candidate.id, slot.id, 'absent_student')}
                        className="px-2 py-0.5 rounded-lg bg-amber-50 hover:bg-amber-100 text-amber-800 border border-amber-200 text-[11px] font-semibold cursor-pointer"
                        title={tr('Absent candidat : compté sur lui + 1h payante ajoutée', 'غياب المترشح: تحتسب عليه + تضاف ساعة تعويضية مدفوعة')}
                      >
                        {tr('Absent', 'غائب')}
                      </button>
                      <button
                        onClick={() => resolveScheduleSlot(candidate.id, slot.id, 'cancelled_school')}
                        className="px-2 py-0.5 rounded-lg bg-slate-100 hover:bg-blue-50 text-slate-600 hover:text-blue-700 border border-border-subtle text-[11px] font-semibold cursor-pointer"
                        title={tr("Annulée par l'école : +1h gratuite offerte", 'ملغاة من المدرسة: +1 سا مجانية تعويضية')}
                      >
                        {tr('École', 'المدرسة')}
                      </button>
                    </div>
                  )}
                  <span className={`px-2.5 py-0.5 rounded-full font-medium text-[11px] border ${
                    slot.status === 'completed'
                      ? 'bg-emerald-50 dark:bg-emerald-950/40 text-emerald-700 dark:text-emerald-300 border-emerald-200 dark:border-emerald-800/60'
                      : slot.status === 'absent'
                      ? 'bg-amber-50 dark:bg-amber-950/40 text-amber-800 dark:text-amber-300 border-amber-200 dark:border-amber-800/60'
                      : slot.status === 'cancelled'
                      ? 'bg-slate-100 dark:bg-surface-elevated text-slate-500 border-border-subtle'
                      : 'bg-blue-50 dark:bg-blue-950/40 text-blue-700 dark:text-blue-300 border-blue-200 dark:border-blue-800/60'
                  }`}>
                    {slot.status === 'completed' ? tr('Effectuée', 'منجزة') : slot.status === 'absent' ? tr('Absent (Candidat)', 'غائب (المترشح)') : slot.status === 'cancelled' ? tr('Annulée (École)', 'ملغاة (المدرسة)') : tr('Programmée', 'مبرمجة')}
                  </span>
                  {slot.status !== 'scheduled' && (
                    <button
                      onClick={() => resolveScheduleSlot(candidate.id, slot.id, 'scheduled')}
                      className="px-2 py-0.5 rounded-lg bg-slate-100 hover:bg-blue-50 text-slate-600 hover:text-blue-700 border border-border-subtle text-[11px] font-medium cursor-pointer"
                      title={tr('Remettre en Programmée', 'إعادة إلى مبرمجة')}
                    >
                      ↺
                    </button>
                  )}
                  <button
                    onClick={() => deleteScheduleSlot(candidate.id, slot.id)}
                    className="p-1 hover:bg-rose-100 dark:hover:bg-rose-950/40 text-slate-400 hover:text-rose-600 rounded transition cursor-pointer"
                    title={tr('Supprimer cette heure', 'حذف هذه الحصة')}
                  >
                    <Trash2 className="w-3.5 h-3.5" />
                  </button>
                </div>
              </div>
            ))
          ) : (
            <p className="text-xs text-slate-400 py-6 text-center italic bg-slate-50/50 dark:bg-surface-elevated/40 rounded-lg border border-border-subtle">
              {tr('Aucune séance trouvée pour ce filtre.', 'لا توجد حصص لهذا الفلتر.')}
            </p>
          )}

          {filteredSlots.length > 8 && (
            <div className="text-center pt-2">
              <button
                onClick={() => setShowAllLessons(!showAllLessons)}
                className="inline-flex items-center gap-1.5 px-4 py-2 bg-slate-100 dark:bg-surface-elevated hover:bg-slate-200 dark:hover:bg-slate-800 text-slate-700 dark:text-slate-200 rounded-lg text-xs font-medium transition cursor-pointer border border-border-subtle"
              >
                <span>{showAllLessons ? tr('Réduire la liste', 'تقليص القائمة') : tr(`Voir l'ensemble des 30 heures (${filteredSlots.length} leçons)`, `عرض كامل الـ 30 ساعة (${filteredSlots.length} حصة)`)}</span>
                <ChevronDown className={`w-3.5 h-3.5 transition-transform ${showAllLessons ? 'rotate-180' : ''}`} />
              </button>
            </div>
          )}
        </div>
      </section>

      {/* SECTION 4: SITUATION FINANCIÈRE & QUITTANCES */}
      <section className="bg-surface p-6 rounded-2xl border border-border-subtle shadow-xs space-y-4">
        <div className="flex items-center justify-between border-b border-border-subtle pb-3">
          <div className="flex items-center gap-2.5">
            <div className="w-8 h-8 rounded-lg bg-emerald-50 dark:bg-emerald-950/60 text-emerald-600 dark:text-emerald-400 flex items-center justify-center font-medium">
              <DollarSign className="w-4 h-4" />
            </div>
            <div>
              <h2 className="font-semibold text-sm text-slate-900 dark:text-white">{tr('4. Situation Financière & Reçus', '4. الوضعية المالية والوصولات')}</h2>
              <p className="text-[11px] text-slate-400">{tr('Règlement du forfait et historique des quittances', 'تسديد المبلغ الإجمالي وسجل الوصولات')}</p>
            </div>
          </div>
          <button
            onClick={() => setIsPaymentModalOpen(true)}
            className="px-3.5 py-1.5 bg-emerald-600 hover:bg-emerald-700 text-white rounded-lg text-xs font-medium transition flex items-center gap-1.5 cursor-pointer shadow-xs"
          >
            <Plus className="w-3.5 h-3.5" />
            <span>{tr('Nouveau Versement', 'دفعة جديدة')}</span>
          </button>
        </div>

        {/* Financial 3-box summary */}
        <div className="grid grid-cols-1 sm:grid-cols-3 gap-3 font-mono">
          <div className="p-4 bg-slate-50/70 dark:bg-surface-elevated rounded-lg border border-border-subtle">
            <span className="text-[11px] text-slate-400 font-sans block font-medium ">{tr('Prix Total Forfait', 'المبلغ الإجمالي')}</span>
            <strong className="text-base font-semibold text-slate-900 dark:text-white">{totalContractPrice.toLocaleString()} {tr('DZD', 'دج')}</strong>
          </div>
          <div className="p-4 bg-emerald-50/60 dark:bg-emerald-950/40 rounded-lg border border-emerald-200 dark:border-emerald-800/60">
            <span className="text-[11px] text-emerald-800 dark:text-emerald-300 font-sans block font-medium ">{tr('Total Encaissé', 'مجموع المحصل')}</span>
            <strong className="text-base font-semibold text-emerald-700 dark:text-emerald-300">+{totalPaid.toLocaleString()} {tr('DZD', 'دج')}</strong>
          </div>
          <div className="p-4 bg-amber-50/60 dark:bg-amber-950/40 rounded-lg border border-amber-200 dark:border-amber-800/60">
            <span className="text-[11px] text-amber-800 dark:text-amber-300 font-sans block font-medium ">{tr('Reste à Payer', 'الباقي للدفع')}</span>
            <strong className="text-base font-semibold text-amber-700 dark:text-amber-300">{balanceRemaining.toLocaleString()} {tr('DZD', 'دج')}</strong>
          </div>
        </div>

        {/* List of payments */}
        <div className="space-y-2 pt-1">
          <span className="text-[11px] font-medium text-slate-500 block">{tr('Historique des Quittances / Reçus :', 'سجل الوصولات / الدفعات :')}</span>
          {(candidate.payments || []).length > 0 ? (
            candidate.payments.map(p => (
              <div key={p.id} className="p-3.5 bg-slate-50/70 dark:bg-surface-elevated rounded-lg border border-border-subtle flex items-center justify-between text-xs">
                <div>
                  <div className="flex items-center gap-2">
                    <span className="font-mono font-medium text-slate-900 dark:text-white">{p.receipt_number || tr('Reçu', 'وصل')}</span>
                    <span className="text-[11px] px-2 py-0.5 rounded bg-slate-200 dark:bg-slate-800 text-slate-700 dark:text-slate-300 font-medium capitalize">
                      {p.method}
                    </span>
                  </div>
                  <span className="text-[11px] text-slate-400 font-mono">{tr('Date :', 'التاريخ :')} {p.date} • {p.notes || p.type}</span>
                </div>

                <div className="flex items-center gap-3">
                  <strong className="font-mono text-emerald-600 dark:text-emerald-400 text-sm font-semibold">
                    +{p.amount.toLocaleString()} {tr('DZD', 'دج')}
                  </strong>
                  {isOwner && (
                    <button
                      onClick={() => {
                        setConfirmModal({
                          isOpen: true,
                          title: tr('Annuler ce versement', 'إلغاء هذه الدفعة'),
                          message: tr(
                            `Êtes-vous certain de vouloir annuler le versement de ${p.amount.toLocaleString()} DZD (${p.receipt_number || p.date}) ?`,
                            `هل أنت متأكد من إلغاء الدفعة بقيمة ${p.amount.toLocaleString()} دج (${p.receipt_number || p.date})؟`
                          ),
                          warningNote: tr('Le total versé sera mis à jour en conséquence.', 'سيتم تحديث المبلغ المدفوع الإجمالي تلقائياً.'),
                          confirmText: tr('Annuler le versement', 'إلغاء الدفعة'),
                          onConfirm: () => {
                            deletePayment(candidate.id, p.id);
                            setConfirmModal(prev => ({ ...prev, isOpen: false }));
                          },
                        });
                      }}
                      className="p-1 hover:bg-rose-100 dark:hover:bg-rose-950/40 text-slate-400 hover:text-rose-600 rounded transition cursor-pointer"
                      title={tr('Annuler ce versement', 'إلغاء هذه الدفعة')}
                    >
                      <Trash2 className="w-3.5 h-3.5" />
                    </button>
                  )}
                </div>
              </div>
            ))
          ) : (
            <p className="text-xs text-slate-400 py-4 text-center italic bg-slate-50/50 dark:bg-surface-elevated/40 rounded-lg border border-border-subtle">
              {tr('Aucun versement enregistré pour le moment.', 'لا توجد دفعة مسجلة حتى الآن.')}
            </p>
          )}
        </div>
      </section>

      {/* SECTION 5: DOCUMENTS RÉGLEMENTAIRES A4 */}
      <section className="bg-surface p-6 rounded-2xl border border-border-subtle shadow-xs space-y-4">
        <div className="flex items-center justify-between border-b border-border-subtle pb-3">
          <div className="flex items-center gap-2.5">
            <div className="w-8 h-8 rounded-lg bg-slate-100 dark:bg-surface-elevated text-slate-700 dark:text-slate-300 flex items-center justify-center font-medium">
              <Printer className="w-4 h-4" />
            </div>
            <div>
              <h2 className="font-semibold text-sm text-slate-900 dark:text-white">{tr('5. Documents Réglementaires A4 Conformes', '5. الوثائق القانونية A4 المطابقة')}</h2>
              <p className="text-[11px] text-slate-400">{tr("Pré-remplis avec les données de l'élève et de l'auto-école pour impression immédiate", 'مملوءة مسبقاً ببيانات المترشح ومدرسة السياقة للطباعة الفورية')}</p>
            </div>
          </div>
          <button
            onClick={() => setIsPrintModalOpen(true)}
            className="text-xs text-blue-600 hover:text-blue-700 font-medium cursor-pointer"
          >
            {tr('Visionneuse A4 complète', 'عارض A4 الكامل')}
          </button>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3 text-xs">
          <div 
            onClick={() => setIsPrintModalOpen(true)}
            className="p-4 rounded-lg border border-border-subtle bg-slate-50/60 dark:bg-surface-elevated hover:border-blue-500 cursor-pointer transition flex items-center justify-between group"
          >
            <div>
              <strong className="text-slate-900 dark:text-white block group-hover:text-blue-600 font-medium text-xs mb-0.5">
                {tr('1. Formulaire Daïra', '1. استمارة الدائرة')}
              </strong>
              <span className="text-[11px] text-slate-400">{tr('Esti-mara officielle', 'الاستمارة الرسمية')}</span>
            </div>
            <Printer className="w-4 h-4 text-slate-400 group-hover:text-blue-600 shrink-0 ms-2" />
          </div>

          <div 
            onClick={() => setIsPrintModalOpen(true)}
            className="p-4 rounded-lg border border-border-subtle bg-slate-50/60 dark:bg-surface-elevated hover:border-emerald-500 cursor-pointer transition flex items-center justify-between group"
          >
            <div>
              <strong className="text-slate-900 dark:text-white block group-hover:text-emerald-600 font-medium text-xs mb-0.5">
                {tr('2. Certificat Médical', '2. الشهادة الطبية')}
              </strong>
              <span className="text-[11px] text-slate-400">{tr('Arrêté nov. 1984', 'قرار نوفمبر 1984')}</span>
            </div>
            <Printer className="w-4 h-4 text-slate-400 group-hover:text-emerald-600 shrink-0 ms-2" />
          </div>

          <div 
            onClick={() => setIsPrintModalOpen(true)}
            className="p-4 rounded-lg border border-border-subtle bg-slate-50/60 dark:bg-surface-elevated hover:border-amber-500 cursor-pointer transition flex items-center justify-between group"
          >
            <div>
              <strong className="text-slate-900 dark:text-white block group-hover:text-amber-600 font-medium text-xs mb-0.5">
                {tr('3. Contrat Type', '3. العقد النموذجي')}
              </strong>
              <span className="text-[11px] text-slate-400">{tr('Arrêté 2019 (J.O. 18)', 'قرار 2019 (ج.ر 18)')}</span>
            </div>
            <Printer className="w-4 h-4 text-slate-400 group-hover:text-amber-600 shrink-0 ms-2" />
          </div>

          <div 
            onClick={() => setIsPrintModalOpen(true)}
            className="p-4 rounded-lg border border-border-subtle bg-slate-50/60 dark:bg-surface-elevated hover:border-purple-500 cursor-pointer transition flex items-center justify-between group"
          >
            <div>
              <strong className="text-slate-900 dark:text-white block group-hover:text-purple-600 font-medium text-xs mb-0.5">
                {tr('4. Livret Pédagogique', '4. الدفتر البيداغوجي')}
              </strong>
              <span className="text-[11px] text-slate-400">{tr('Suivi 30h de conduite', 'متابعة 30 ساعة سياقة')}</span>
            </div>
            <Printer className="w-4 h-4 text-slate-400 group-hover:text-purple-600 shrink-0 ms-2" />
          </div>
        </div>
      </section>

      {/* Global Modals */}
      <ExamModal
        isOpen={isExamModalOpen}
        onClose={() => setIsExamModalOpen(false)}
        student={candidate}
      />

      <PrintModal
        isOpen={isPrintModalOpen}
        onClose={() => setIsPrintModalOpen(false)}
        student={candidate}
      />

      <PaymentModal
        isOpen={isPaymentModalOpen}
        onClose={() => setIsPaymentModalOpen(false)}
        student={candidate}
      />

      <EditStudentModal
        isOpen={isEditModalOpen}
        onClose={() => setIsEditModalOpen(false)}
        student={candidate}
      />

      <ConfirmModal
        isOpen={confirmModal.isOpen}
        title={confirmModal.title}
        message={confirmModal.message}
        warningNote={confirmModal.warningNote}
        confirmText={confirmModal.confirmText}
        onConfirm={confirmModal.onConfirm}
        onCancel={() => setConfirmModal(prev => ({ ...prev, isOpen: false }))}
      />

      <CandidateAvailabilityModal
        isOpen={isAvailabilityModalOpen}
        onClose={() => setIsAvailabilityModalOpen(false)}
        student={candidate}
      />
    </div>
  );
}

export default function CandidateDetailPage() {
  const { tr } = useLanguage();
  return (
    <Suspense fallback={<div className="p-8 text-center text-xs text-slate-400">{tr('Chargement du profil candidat...', 'جاري تحميل ملف المترشح...')}</div>}>
      <CandidateProfileContent />
    </Suspense>
  );
}
