'use client';

import React, { useState, useEffect, useCallback, Suspense } from 'react';
import { usePathname } from 'next/navigation';
import { Smartphone, UserPlus, X } from 'lucide-react';
import { Sidebar } from '@/components/Sidebar';
import { Header } from '@/components/Header';
import { RegisterModal, ScannedIdPrefill } from '@/components/RegisterModal';
import { CandidateAvailabilityModal } from '@/components/CandidateAvailabilityModal';
import { useKreno } from '@/context/KrenoContext';
import { useLanguage } from '@/context/LanguageContext';
import { Student } from '@/types/kreno';
import { createClient } from '@/lib/supabase/client';
import { isUuid } from '@/lib/supabase/krenoDb';

interface ScanDraftRow extends ScannedIdPrefill {
  id: string;
  created_at?: string;
}

export function AppLayout({ children }: { children: React.ReactNode }) {
  const pathname = usePathname();
  const [isRegisterOpen, setIsRegisterOpen] = useState(false);
  const [scannedPrefill, setScannedPrefill] = useState<ScannedIdPrefill | null>(null);
  const [activeDraftId, setActiveDraftId] = useState<string | null>(null);
  const [pendingDrafts, setPendingDrafts] = useState<ScanDraftRow[]>([]);
  const [isSidebarOpen, setIsSidebarOpen] = useState(false);
  const [newlyCreatedStudent, setNewlyCreatedStudent] = useState<Student | null>(null);
  const [isAvailabilityOpen, setIsAvailabilityOpen] = useState(false);
  const { addStudent, school } = useKreno();
  const { isRtl, t, tr } = useLanguage();

  const fetchPendingDrafts = useCallback(async (schoolId: string) => {
    if (!isUuid(schoolId)) return;
    try {
      const supabase = createClient();
      const { data, error } = await supabase
        .from('scan_drafts')
        .select('id, nin, first_name, last_name, first_name_ar, last_name_ar, birth_date, gender, birth_place, address, held_licenses, photo_url, created_at')
        .eq('school_id', schoolId)
        .eq('status', 'pending')
        .order('created_at', { ascending: false })
        .limit(10);
      if (!error && data) {
        const seen = new Set<string>();
        const unique = (data as ScanDraftRow[]).filter((d) => {
          const k = (d.nin || '').trim() || d.id;
          if (seen.has(k)) return false;
          seen.add(k);
          return true;
        });
        setPendingDrafts(unique);
      }
    } catch {
      // ignore if offline or table not yet migrated
    }
  }, []);

  const markDraftCompleted = useCallback(async (draftId: string) => {
    setPendingDrafts((prev) => prev.filter((d) => d.id !== draftId));
    try {
      const supabase = createClient();
      await supabase
        .from('scan_drafts')
        .update({ status: 'completed' })
        .eq('id', draftId);
    } catch {
      // ignore offline error
    }
  }, []);

  // Listen for NFC/MRZ drafts & live broadcasts from the Kreno Android app
  useEffect(() => {
    if (!isUuid(school.id)) return;
    fetchPendingDrafts(school.id);

    const supabase = createClient();
    const channel = supabase
      .channel(`nfc-scan-${school.id}`)
      .on('broadcast', { event: 'id_scanned' }, (msg) => {
        const payload = (msg.payload || {}) as ScannedIdPrefill;
        fetchPendingDrafts(school.id);
        setScannedPrefill(payload);
        setIsRegisterOpen(true);
      })
      .on(
        'postgres_changes',
        { event: '*', schema: 'public', table: 'scan_drafts', filter: `school_id=eq.${school.id}` },
        () => {
          fetchPendingDrafts(school.id);
        }
      )
      .subscribe();

    return () => {
      supabase.removeChannel(channel);
    };
  }, [school.id, fetchPendingDrafts]);

  if (pathname === '/' || pathname === '/login' || pathname === '/admin') {
    return <>{children}</>;
  }

  return (
    <div className="min-h-screen bg-[var(--background)] text-[var(--foreground)] font-sans flex antialiased transition-colors">
      {/* 1. Sidebar (Left in FR/LTR, Right in AR/RTL) */}
      <Suspense fallback={<div className={`hidden lg:block w-64 2xl:w-72 bg-slate-900 h-screen fixed top-0 ${isRtl ? 'right-0' : 'left-0'}`} />}>
        <Sidebar isOpen={isSidebarOpen} onClose={() => setIsSidebarOpen(false)} />
      </Suspense>

      {/* 2. Main Content */}
      <div className={`flex-1 flex flex-col min-w-0 w-full overflow-x-hidden ${isRtl ? 'lg:mr-64 2xl:mr-72' : 'lg:ml-64 2xl:ml-72'}`}>
        <Header onOpenRegister={() => setIsRegisterOpen(true)} onOpenSidebar={() => setIsSidebarOpen(true)} />

        {/* Pending NFC Drafts Banner (from Android Scanner) */}
        {pendingDrafts.length > 0 && (
          <div className="mx-4 sm:mx-6 lg:mx-8 mt-4 bg-emerald-50 dark:bg-emerald-950/40 border border-emerald-200 dark:border-emerald-800 rounded-2xl p-3.5 flex flex-col gap-2 shadow-2xs">
            <div className="flex items-center justify-between gap-2">
              <div className="flex items-center gap-2 text-xs font-semibold text-emerald-800 dark:text-emerald-200">
                <Smartphone className="w-4 h-4 text-emerald-600" />
                <span>
                  {tr(
                    `${pendingDrafts.length} brouillon(s) CNIBE scanné(s) depuis Android en attente de finalisation`,
                    `${pendingDrafts.length} مسودة ممسوحة من تطبيق أندرويد في انتظار الإكمال`
                  )}
                </span>
              </div>
            </div>
            <div className="flex flex-wrap gap-2">
              {pendingDrafts.map((draft) => (
                <div
                  key={draft.id}
                  className="inline-flex items-center gap-2 bg-white dark:bg-surface border border-emerald-200 dark:border-emerald-800/70 rounded-lg px-3 py-1.5 text-xs"
                >
                  <span className="font-semibold text-slate-800 dark:text-slate-100">
                    {`${draft.first_name || ''} ${draft.last_name || ''}`.trim() || tr('Candidat scanné', 'مترشح ممسوح')}
                  </span>
                  {draft.nin && <span className="font-mono text-[11px] text-slate-400">{draft.nin}</span>}
                  <button
                    type="button"
                    onClick={() => {
                      setActiveDraftId(draft.id);
                      setScannedPrefill(draft);
                      setIsRegisterOpen(true);
                    }}
                    className="inline-flex items-center gap-1 px-2.5 py-1 rounded-lg bg-emerald-600 hover:bg-emerald-700 text-white text-[11px] font-medium cursor-pointer"
                  >
                    <UserPlus className="w-3 h-3" />
                    <span>{t('common.complete')}</span>
                  </button>
                  <button
                    type="button"
                    onClick={() => markDraftCompleted(draft.id)}
                    title={t('common.ignore')}
                    className="p-1 rounded-lg text-slate-400 hover:text-rose-600 hover:bg-rose-50 dark:hover:bg-rose-950/40 cursor-pointer"
                  >
                    <X className="w-3.5 h-3.5" />
                  </button>
                </div>
              ))}
            </div>
          </div>
        )}

        <main className="p-4 sm:p-6 lg:p-8 flex-1 min-w-0 w-full">
          <Suspense
            fallback={
              <div className="min-h-[60vh] flex flex-col items-center justify-center gap-3">
                <div className="w-10 h-10 rounded-xl bg-blue-600 text-white font-bold text-lg flex items-center justify-center shadow-sm animate-pulse">
                  K
                </div>
                <div className="w-40 h-1.5 rounded-full bg-slate-200 dark:bg-slate-800 overflow-hidden">
                  <div className="w-1/2 h-full bg-blue-600 rounded-full animate-pulse" />
                </div>
                <p className="text-xs font-medium text-slate-500 dark:text-slate-400">{t('common.loading')}</p>
              </div>
            }
          >
            {children}
          </Suspense>
        </main>
      </div>

      {/* Quick Register Modal */}
      <RegisterModal
        isOpen={isRegisterOpen}
        onClose={() => {
          setIsRegisterOpen(false);
          setScannedPrefill(null);
          setActiveDraftId(null);
        }}
        prefillData={scannedPrefill}
        onSaveStudent={(data) => {
          const created = addStudent(data);
          if (activeDraftId) {
            markDraftCompleted(activeDraftId);
            setActiveDraftId(null);
          } else if (pendingDrafts.length > 0 && scannedPrefill?.nin) {
            const match = pendingDrafts.find((d) => d.nin === scannedPrefill.nin);
            if (match) markDraftCompleted(match.id);
          }
          setScannedPrefill(null);
          setNewlyCreatedStudent(created);
          setIsAvailabilityOpen(true);
        }}
      />

      {/* Post-Creation Availability & 30-Hour Auto-Scheduler Modal */}
      <CandidateAvailabilityModal
        isOpen={isAvailabilityOpen}
        onClose={() => setIsAvailabilityOpen(false)}
        student={newlyCreatedStudent}
      />
    </div>
  );
}
