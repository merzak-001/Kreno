'use client';

import React, { useState, useEffect } from 'react';
import { X, Award, CheckCircle, XCircle, AlertCircle, Calendar, MapPin, User, DollarSign } from 'lucide-react';
import { Student, ExamType, ExamResult } from '@/types/kreno';
import { useKreno } from '@/context/KrenoContext';
import { useLanguage } from '@/context/LanguageContext';
import { useEscapeKey } from '@/hooks/useEscapeKey';
import { DateInput } from '@/components/DateInput';

interface ExamModalProps {
  isOpen: boolean;
  onClose: () => void;
  student: Student | null;
  initialType?: ExamType;
  initialMode?: 'program' | 'result';
}

export function ExamModal({
  isOpen,
  onClose,
  student,
  initialType = 'code',
  initialMode = 'program'
}: ExamModalProps) {
  const { programExam, recordExamResult, settings } = useKreno();
  const { tr } = useLanguage();

  const [mode, setMode] = useState<'program' | 'result'>(initialMode);
  const [examType, setExamType] = useState<ExamType>(initialType);
  const [examDate, setExamDate] = useState<string>('2026-11-28');
  const [examCenter, setExamCenter] = useState<string>('Centre Aïn Oulmene');
  const [examinerName, setExaminerName] = useState<string>('Ing. Makhloufi');
  const [feeAmount, setFeeAmount] = useState<number>(settings.standard_exam_fee || 2000);
  const [feePaid, setFeePaid] = useState<boolean>(true);
  const [result, setResult] = useState<ExamResult>('passed');
  const [notes, setNotes] = useState<string>('');

  useEffect(() => {
    if (initialType) setExamType(initialType);
    if (initialMode) setMode(initialMode);
  }, [initialType, initialMode, isOpen]);

  useEscapeKey(isOpen, onClose);

  if (!isOpen || !student) return null;

  // Progression check
  const hasPassedCode = student.exams.some(e => e.exam_type === 'code' && e.result === 'passed');
  const hasPassedCreneau = student.exams.some(e => e.exam_type === 'creneau' && e.result === 'passed');

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();

    if (mode === 'program') {
      programExam(
        student.id,
        examType,
        examDate,
        examCenter,
        feeAmount,
        feePaid,
        examinerName
      );
    } else {
      recordExamResult(
        student.id,
        examType,
        result,
        examDate,
        examinerName,
        notes
      );
    }

    onClose();
  };

  return (
    <div className="fixed inset-0 z-50 bg-slate-950/70 backdrop-blur-xs flex items-center justify-center p-4">
      <div className="bg-surface rounded-2xl w-full max-w-lg shadow-2xl border border-border-subtle overflow-hidden text-slate-900 dark:text-slate-100 animate-in fade-in zoom-in-95 duration-150">
        {/* Header */}
        <div className="px-6 py-4 border-b border-border-subtle flex items-center justify-between bg-surface">
          <div className="flex items-center gap-3">
            <div className="w-10 h-10 rounded-lg bg-primary-subtle text-primary border border-primary-subtle-border flex items-center justify-center font-semibold">
              <Award className="w-5 h-5" />
            </div>
            <div>
              <h2 className="text-sm font-semibold text-slate-900 dark:text-slate-200">
                {mode === 'program'
                  ? tr("Programmer une Épreuve d'Examen", 'برمجة امتحان')
                  : tr("Enregistrer le Résultat d'Examen", 'تسجيل نتيجة الامتحان')}
              </h2>
              <p className="text-xs text-slate-500 dark:text-slate-400">
                {tr('Candidat:', 'المترشح:')} <strong className="text-slate-800 dark:text-slate-200">{student.first_name} {student.last_name}</strong> ({student.dossier_number})
              </p>
            </div>
          </div>
          <button
            onClick={onClose}
            className="p-1.5 text-slate-400 hover:text-slate-600 dark:hover:text-slate-200 rounded-lg hover:bg-slate-100 dark:hover:bg-slate-800 transition cursor-pointer"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Mode Toggle Buttons */}
        <div className="p-6 pb-2 space-y-4">
          <div className="flex p-1 bg-slate-100 dark:bg-slate-900/60 rounded-lg text-xs font-semibold">
            <button
              type="button"
              onClick={() => setMode('program')}
              className={`flex-1 py-2 rounded-lg transition cursor-pointer ${mode === 'program'
                  ? 'bg-surface text-slate-900 dark:text-slate-200 shadow-xs'
                  : 'text-slate-500 hover:text-slate-800 dark:text-slate-400'
                }`}
            >
              {tr("1. Programmer l'Examen & Frais", '1. برمجة الامتحان والحقوق')}
            </button>
            <button
              type="button"
              onClick={() => setMode('result')}
              className={`flex-1 py-2 rounded-lg transition cursor-pointer ${mode === 'result'
                  ? 'bg-surface text-slate-900 dark:text-slate-200 shadow-xs'
                  : 'text-slate-500 hover:text-slate-800 dark:text-slate-400'
                }`}
            >
              {tr('2. Saisir le Résultat Officiel', '2. إدخال النتيجة الرسمية')}
            </button>
          </div>

          <form onSubmit={handleSubmit} className="space-y-4">
            {/* Exam Stage Selector */}
            <div>
              <label className="block text-xs font-medium text-slate-700 dark:text-slate-300 mb-1.5">
                {tr("Épreuve d'examen (Cycle séquentiel obligatoire):", 'اختبار الامتحان (مسار تسلسلي إلزامي):')}
              </label>
              <div className="grid grid-cols-3 gap-2">
                <button
                  type="button"
                  onClick={() => setExamType('code')}
                  className={`py-2 px-2 rounded-lg border text-xs font-semibold transition flex flex-col items-center gap-0.5 cursor-pointer ${examType === 'code'
                      ? 'border-primary bg-primary-subtle text-primary ring-1 ring-primary/20'
                      : 'border-border-subtle bg-surface text-slate-700 dark:text-slate-300 hover:bg-slate-50 dark:hover:bg-slate-800'
                    }`}
                >
                  <span>{tr('1. Code', '1. قانون المرور')}</span>
                  <span className="text-[11px] font-normal text-slate-500 dark:text-slate-400">{tr('Théorique', 'نظري')}</span>
                </button>

                <button
                  type="button"
                  onClick={() => setExamType('creneau')}
                  disabled={!hasPassedCode}
                  className={`py-2 px-2 rounded-lg border text-xs font-semibold transition flex flex-col items-center gap-0.5 ${!hasPassedCode
                      ? 'opacity-40 cursor-not-allowed bg-slate-100 dark:bg-slate-900/30 border-border-subtle text-slate-400'
                      : examType === 'creneau'
                        ? 'border-primary bg-primary-subtle text-primary ring-1 ring-primary/20 cursor-pointer'
                        : 'border-border-subtle bg-surface text-slate-700 dark:text-slate-300 hover:bg-slate-50 dark:hover:bg-slate-800 cursor-pointer'
                    }`}
                >
                  <span>{tr('2. Créneau', '2. الركن')}</span>
                  <span className="text-[11px] font-normal text-slate-500 dark:text-slate-400">{tr('Manoeuvres', 'مناورات')}</span>
                </button>

                <button
                  type="button"
                  onClick={() => setExamType('circulation')}
                  disabled={!hasPassedCreneau}
                  className={`py-2 px-2 rounded-lg border text-xs font-semibold transition flex flex-col items-center gap-0.5 ${!hasPassedCreneau
                      ? 'opacity-40 cursor-not-allowed bg-slate-100 dark:bg-slate-900/30 border-border-subtle text-slate-400'
                      : examType === 'circulation'
                        ? 'border-primary bg-primary-subtle text-primary ring-1 ring-primary/20 cursor-pointer'
                        : 'border-border-subtle bg-surface text-slate-700 dark:text-slate-300 hover:bg-slate-50 dark:hover:bg-slate-800 cursor-pointer'
                    }`}
                >
                  <span>{tr('3. Conduite', '3. السياقة')}</span>
                  <span className="text-[11px] font-normal text-slate-500 dark:text-slate-400">{tr('Circulation', 'في حركة المرور')}</span>
                </button>
              </div>
            </div>

            {/* Date & Center */}
            <div className="grid grid-cols-2 gap-4">
              <div>
                <label className="block text-xs font-medium text-slate-700 dark:text-slate-300 mb-1">
                  {tr("Date de l'examen:", 'تاريخ الامتحان:')}
                </label>
                <DateInput
                  value={examDate}
                  onChange={setExamDate}
                  className="w-full px-3 py-2 bg-slate-50 dark:bg-slate-900/50 border border-border-subtle rounded-lg text-xs font-medium text-slate-900 dark:text-slate-200 focus:ring-2 focus:ring-primary/20 focus:border-primary focus:outline-none"
                  required
                />
              </div>

              <div>
                <label className="block text-xs font-medium text-slate-700 dark:text-slate-300 mb-1">
                  {tr("Centre d'examen / Piste:", 'مركز الامتحان / المضمار:')}
                </label>
                <input
                  type="text"
                  value={examCenter}
                  onChange={(e) => setExamCenter(e.target.value)}
                  placeholder={tr('ex: Centre Aïn Oulmene', 'مثال: مركز عين ولمان')}
                  className="w-full px-3 py-2 bg-slate-50 dark:bg-slate-900/50 border border-border-subtle rounded-lg text-xs font-medium text-slate-900 dark:text-slate-200 focus:ring-2 focus:ring-primary/20 focus:border-primary focus:outline-none"
                  required
                />
              </div>
            </div>

            {/* Examiner */}
            <div>
              <label className="block text-xs font-medium text-slate-700 dark:text-slate-300 mb-1">
                {tr("Nom de l'Ingénieur d'État (Examinateur):", 'اسم مهندس الدولة (الممتحن):')}
              </label>
              <input
                type="text"
                value={examinerName}
                onChange={(e) => setExaminerName(e.target.value)}
                placeholder={tr('ex: Ing. Makhloufi', 'مثال: المهندس مخلوفي')}
                className="w-full px-3 py-2 bg-slate-50 dark:bg-slate-900/50 border border-border-subtle rounded-lg text-xs font-medium text-slate-900 dark:text-slate-200 focus:ring-2 focus:ring-primary/20 focus:border-primary focus:outline-none"
              />
            </div>

            {/* Mode-specific Fields */}
            {mode === 'program' ? (
              /* Program Fields: Fee and Fee Paid status */
              <div className="p-4 bg-slate-50 dark:bg-slate-900/50 rounded-lg border border-border-subtle space-y-3">
                <div className="flex items-center justify-between">
                  <span className="text-xs font-medium text-slate-700 dark:text-slate-300 flex items-center gap-1.5">
                    <DollarSign className="w-4 h-4 text-primary" />
                    {tr("Frais d'Examen Officiels:", 'حقوق الامتحان الرسمية:')}
                  </span>
                  <div className="flex items-center gap-2">
                    <input
                      type="number"
                      value={feeAmount}
                      onChange={(e) => setFeeAmount(Number(e.target.value))}
                      className="w-24 px-2 py-1 bg-surface border border-border-subtle rounded-lg font-mono text-xs font-semibold text-end text-slate-900 dark:text-slate-200"
                    />
                    <span className="text-xs font-semibold text-slate-500">{tr('DZD', 'دج')}</span>
                  </div>
                </div>

                <label className="flex items-center gap-3 pt-2 border-t border-border-subtle cursor-pointer">
                  <input
                    type="checkbox"
                    checked={feePaid}
                    onChange={(e) => setFeePaid(e.target.checked)}
                    className="w-4 h-4 text-primary rounded focus:ring-primary"
                  />
                  <span className="text-xs font-medium text-slate-800 dark:text-slate-200">
                    {tr("Frais d'examen réglés par le candidat (Encaissés au bureau)", 'حقوق الامتحان مدفوعة من طرف المترشح (محصّلة في المكتب)')}
                  </span>
                </label>
              </div>
            ) : (
              /* Result Fields: Result & Notes */
              <div className="space-y-3">
                <div>
                  <label className="block text-xs font-medium text-slate-700 dark:text-slate-300 mb-1.5">
                    {tr('Verdict Officiel de la Commission:', 'القرار الرسمي للجنة الامتحان:')}
                  </label>
                  <div className="grid grid-cols-3 gap-2">
                    <button
                      type="button"
                      onClick={() => setResult('passed')}
                      className={`py-2 px-2 rounded-lg border text-xs font-semibold transition flex items-center justify-center gap-1.5 cursor-pointer ${result === 'passed'
                          ? 'border-emerald-500/50 bg-emerald-50 dark:bg-emerald-950/40 text-emerald-700 dark:text-emerald-300 ring-1 ring-emerald-500/20'
                          : 'border-border-subtle bg-surface text-slate-600 dark:text-slate-400 hover:bg-slate-50 dark:hover:bg-slate-800'
                        }`}
                    >
                      <CheckCircle className="w-3.5 h-3.5 text-emerald-600 dark:text-emerald-400" />
                      {tr('Admis (Succès)', 'ناجح')}
                    </button>
                    <button
                      type="button"
                      onClick={() => setResult('failed')}
                      className={`py-2 px-2 rounded-lg border text-xs font-semibold transition flex items-center justify-center gap-1.5 cursor-pointer ${result === 'failed'
                          ? 'border-rose-500/50 bg-rose-50 dark:bg-rose-950/40 text-rose-700 dark:text-rose-300 ring-1 ring-rose-500/20'
                          : 'border-border-subtle bg-surface text-slate-600 dark:text-slate-400 hover:bg-slate-50 dark:hover:bg-slate-800'
                        }`}
                    >
                      <XCircle className="w-3.5 h-3.5 text-rose-600 dark:text-rose-400" />
                      {tr('Ajourné (Échec)', 'راسب / مؤجّل')}
                    </button>
                    <button
                      type="button"
                      onClick={() => setResult('absent_unexcused')}
                      className={`py-2 px-2 rounded-lg border text-xs font-semibold transition flex items-center justify-center gap-1.5 cursor-pointer ${result === 'absent_unexcused'
                          ? 'border-amber-500/50 bg-amber-50 dark:bg-amber-950/40 text-amber-700 dark:text-amber-300 ring-1 ring-amber-500/20'
                          : 'border-border-subtle bg-surface text-slate-600 dark:text-slate-400 hover:bg-slate-50 dark:hover:bg-slate-800'
                        }`}
                    >
                      <AlertCircle className="w-3.5 h-3.5 text-amber-600 dark:text-amber-400" />
                      {tr('Absent', 'غائب')}
                    </button>
                  </div>
                </div>

                <div>
                  <label className="block text-xs font-medium text-slate-700 dark:text-slate-300 mb-1">
                    {tr("Observations de l'examinateur (facultatif):", 'ملاحظات الممتحن (اختياري):')}
                  </label>
                  <input
                    type="text"
                    value={notes}
                    onChange={(e) => setNotes(e.target.value)}
                    placeholder={tr('ex: Faute de priorité au rond-point ou Manoeuvre réussie', 'مثال: خطأ في الأولوية بمحور الدوران أو مناورة ناجحة')}
                    className="w-full px-3 py-2 bg-slate-50 dark:bg-slate-900/50 border border-border-subtle rounded-lg text-xs text-slate-900 dark:text-slate-200 focus:ring-2 focus:ring-primary/20 focus:border-primary focus:outline-none"
                  />
                </div>
              </div>
            )}

            {/* Submit buttons */}
            <div className="pt-2 flex items-center justify-end gap-3">
              <button
                type="button"
                onClick={onClose}
                className="px-4 py-2 border border-border-subtle text-slate-600 dark:text-slate-400 rounded-lg text-xs font-medium hover:bg-slate-100 dark:hover:bg-slate-800 transition cursor-pointer"
              >
                {tr('Annuler', 'إلغاء')}
              </button>
              <button
                type="submit"
                className="px-5 py-2.5 bg-primary hover:bg-primary-hover text-white rounded-lg text-xs font-semibold shadow-xs transition cursor-pointer flex items-center gap-1.5"
              >
                <CheckCircle className="w-4 h-4" />
                {mode === 'program' ? tr('Valider la Programmation', 'تأكيد البرمجة') : tr('Enregistrer le Résultat', 'حفظ النتيجة')}
              </button>
            </div>
          </form>
        </div>
      </div>
    </div>
  );
}
