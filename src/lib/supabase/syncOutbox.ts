import {
  dbDeleteMentor,
  dbDeleteStudent,
  dbDeleteVehicle,
  dbSaveSchoolAndSettings,
  dbUpsertEngineer,
  dbUpsertMentor,
  dbUpsertStudentFull,
  dbUpsertVehicle,
  isUuid,
} from '@/lib/supabase/krenoDb';
import { Ingenieur, Mentor, School, SchoolSettings, Student, Vehicle } from '@/types/kreno';

const OUTBOX_KEY = 'kreno_sync_outbox_v1';

export type OutboxItem =
  | { key: string; kind: 'upsert_student'; schoolId: string; payload: Student; queuedAt: number }
  | { key: string; kind: 'delete_student'; schoolId: string; payload: { id: string }; queuedAt: number }
  | { key: string; kind: 'upsert_mentor'; schoolId: string; payload: Mentor; queuedAt: number }
  | { key: string; kind: 'delete_mentor'; schoolId: string; payload: { id: string }; queuedAt: number }
  | { key: string; kind: 'upsert_vehicle'; schoolId: string; payload: Vehicle; queuedAt: number }
  | { key: string; kind: 'delete_vehicle'; schoolId: string; payload: { id: string }; queuedAt: number }
  | { key: string; kind: 'upsert_engineer'; schoolId: string; payload: Ingenieur; queuedAt: number }
  | { key: string; kind: 'save_school'; schoolId: string; payload: { school: School; settings: SchoolSettings }; queuedAt: number };

export function readOutbox(): OutboxItem[] {
  if (typeof window === 'undefined') return [];
  try {
    const raw = localStorage.getItem(OUTBOX_KEY);
    if (!raw) return [];
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
}

function writeOutbox(items: OutboxItem[]) {
  if (typeof window === 'undefined') return;
  try {
    localStorage.setItem(OUTBOX_KEY, JSON.stringify(items));
  } catch {
    // ignore quota errors
  }
}

export function enqueueOutbox(item: OutboxItem): number {
  const current = readOutbox().filter((existing) => existing.key !== item.key);
  current.push(item);
  writeOutbox(current);
  return current.length;
}

export function getOutboxCount(): number {
  return readOutbox().length;
}

async function executeItem(item: OutboxItem): Promise<boolean> {
  if (!isUuid(item.schoolId)) return true; // drop non-uuid demo items
  try {
    switch (item.kind) {
      case 'upsert_student':
        await dbUpsertStudentFull(item.schoolId, item.payload);
        return true;
      case 'delete_student':
        await dbDeleteStudent(item.schoolId, item.payload.id);
        return true;
      case 'upsert_mentor':
        await dbUpsertMentor(item.schoolId, item.payload);
        return true;
      case 'delete_mentor':
        await dbDeleteMentor(item.schoolId, item.payload.id);
        return true;
      case 'upsert_vehicle':
        await dbUpsertVehicle(item.schoolId, item.payload);
        return true;
      case 'delete_vehicle':
        await dbDeleteVehicle(item.schoolId, item.payload.id);
        return true;
      case 'upsert_engineer':
        await dbUpsertEngineer(item.schoolId, item.payload);
        return true;
      case 'save_school':
        await dbSaveSchoolAndSettings(item.payload.school, item.payload.settings);
        return true;
    }
  } catch {
    return false;
  }
}

export async function flushOutbox(): Promise<{ flushed: number; remaining: number }> {
  if (typeof navigator !== 'undefined' && !navigator.onLine) {
    return { flushed: 0, remaining: readOutbox().length };
  }
  const items = readOutbox();
  if (items.length === 0) return { flushed: 0, remaining: 0 };

  const remaining: OutboxItem[] = [];
  let flushed = 0;
  for (const item of items) {
    const ok = await executeItem(item);
    if (ok) {
      flushed += 1;
    } else {
      remaining.push(item);
    }
  }
  writeOutbox(remaining);
  return { flushed, remaining: remaining.length };
}
