export type UserRole = 'owner' | 'secretary';
export type ThemeMode = 'light' | 'dark';

export type LicenseCategory = 
  | 'A1' | 'A' | 'B' | 'BE' 
  | 'C1' | 'C1E' | 'C' | 'CE' 
  | 'D' | 'DE' | 'F';

export type ExamType = 'code' | 'creneau' | 'circulation';
export type SessionDiscipline = 'code' | 'creneau' | 'circulation';
export type ExamResult = 'pending' | 'passed' | 'failed' | 'absent_excused' | 'absent_unexcused';

export interface Mentor {
  id: string;
  name: string;
  phone?: string;
  specialties: SessionDiscipline[];
  license_categories: LicenseCategory[];
  is_active: boolean;
}

export interface DisciplineCapacity {
  code: number;
  creneau: number;
  circulation: number;
}

export type LicenseCapacityRules = Partial<Record<LicenseCategory, DisciplineCapacity>>;

export interface Ingenieur {
  id: string;
  name: string;
  title?: string;
  phone?: string;
  is_active: boolean;
}

export interface ExamCenter {
  id: string;
  name: string;
  commune?: string;
  is_active: boolean;
}

export interface ExamRecord {
  id: string;
  student_id: string;
  exam_type: ExamType;
  attempt_number: number;
  exam_date?: string;
  examiner_name?: string;
  exam_center?: string;
  result: ExamResult;
  fee_amount: number;      // Droits d'examen payables à chaque passage (ex: 2000 DZD)
  fee_paid: boolean;       // Statut de paiement des frais d'examen
  notes?: string;
}

export interface ExamSessionCandidateSelection {
  student_id: string;
  exam_type: ExamType;
  fee_amount: number;
  fee_paid: boolean;
}

export interface PaymentRecord {
  id: string;
  student_id: string;
  amount: number;
  date: string;
  type: 'initial_deposit' | 'installment' | 'exam_fee';
  method: 'especes' | 'virement' | 'cheque';
  receipt_number?: string;
  notes?: string;
}

export interface ScheduleSlot {
  id: string;
  student_id: string;
  student_name: string;
  category: LicenseCategory;
  date: string;         // YYYY-MM-DD
  time_start: string;   // e.g. "08:00"
  time_end: string;     // e.g. "09:00" (1-hour unit)
  type: 'code' | 'creneau' | 'circulation';
  instructor_name: string;
  status: 'scheduled' | 'completed' | 'absent' | 'cancelled';
  fault?: 'student' | 'school';
  billing_type?: 'package' | 'free_makeup' | 'paid_extra';
  extra_fee?: number;
  compensation_for_slot_id?: string;
  compensated_by_slot_id?: string;
  notes?: string;
}

export type DayOfWeek = 'saturday' | 'sunday' | 'monday' | 'tuesday' | 'wednesday' | 'thursday' | 'friday';

export interface UnavailablePeriod {
  id: string;
  date: string;
  period: 'full_day' | 'morning' | 'afternoon';
  reason: string;
}

export interface SchoolSettings {
  working_days: DayOfWeek[];          // Par défaut: Samedi au Jeudi
  start_hour: string;                 // Par défaut: "08:00"
  end_hour: string;                   // Par défaut: "17:00"
  slot_duration_hours: number;        // Par défaut: 1 (unité de 1 heure)
  lunch_break_start: string;          // Par défaut: "12:00"
  lunch_break_end: string;            // Par défaut: "14:00"
  libre_hour?: string;                // Heure libre réservée (ex: "16:00" sur 7h)
  max_hours_per_day?: number;         // Max heures utilisées par jour (défaut: 6)
  candidates_per_vehicle?: number;    // Max candidats simultanés par véhicule en pratique (défaut: 3)
  capacity_rules?: LicenseCapacityRules; // Limites horaires par type (code/creneau/circulation) et par permis
  extra_theory_hour_fee?: number;     // Tarif heure supplémentaire code (défaut: 800 DZD)
  extra_practical_hour_fee?: number;  // Tarif heure supplémentaire pratique (défaut: 1500 DZD)
  standard_exam_fee: number;          // Par défaut: 2000 DZD
  category_exam_fees?: Partial<Record<LicenseCategory, number>>; // Frais d'examen par catégorie
  unavailable_periods: UnavailablePeriod[];
  owner_pin?: string;                 // Code PIN pour déverrouiller le mode Gérant (défaut: "1234")
}

export interface ContractDetails {
  theory_hours?: number;          // Default 15
  theory_hour_rate?: number;      // Default 800 DZD
  practical_hours?: number;       // Default 20
  practical_hour_rate?: number;   // Default 1500 DZD
  contract_city?: string;         // Lieu de signature
  contract_date?: string;         // Date de signature
  guardian_name?: string;         // Nom du tuteur légal
  guardian_surname?: string;      // Prénom du tuteur
  guardian_birth_date?: string;   // Date de naissance
  guardian_birth_place?: string;  // Lieu de naissance
  guardian_address?: string;      // Adresse du tuteur
  guardian_phone?: string;        // Téléphone du tuteur
}

export interface HeldLicense {
  category: LicenseCategory;
  license_number: string;
  obtained_date: string;          // YYYY-MM-DD
  expiry_date?: string;           // YYYY-MM-DD
  issuing_authority?: string;     // ex: Wilaya de Sétif
}

export interface Student {
  id: string;
  school_id: string;
  dossier_number: string;
  registration_number?: string;
  deposit_date: string;
  
  // Identification
  nin: string;
  photo_url?: string;
  blood_type?: string;
  first_name: string;
  last_name: string;
  first_name_ar?: string;
  last_name_ar?: string;
  gender: 'Homme' | 'Femme';
  birth_date: string;
  birth_commune?: string;
  birth_wilaya?: string;
  
  // Family
  father_name?: string;
  mother_full_name?: string;
  marital_status: 'Celibataire' | 'Marie' | 'Divorce' | 'Veuf';
  
  // Contact
  address_wilaya?: string;
  address_commune?: string;
  address_details?: string;
  phone_number: string;
  email?: string;
  
  // Course & Finances
  requested_category: LicenseCategory;
  total_package_price: number;
  amount_paid: number;
  
  // Contract specific settings
  contract_details?: ContractDetails;

  // Previously held licenses (for C, C1, D, BE, CE, DE, etc.)
  held_licenses?: HeldLicense[];

  // Weekly availability preferences for 30h scheduling & reflow
  availability?: {
    days: DayOfWeek[];
    time: 'morning' | 'afternoon' | 'any';
    start_date?: string;
    max_per_day?: number;
  };

  // Historique & Progression
  exams: ExamRecord[];
  payments: PaymentRecord[];
  schedule_slots: ScheduleSlot[];
  
  created_at?: string;
}

export interface School {
  id: string;
  name: string;
  agrement_number: string;
  agrement_date: string;
  owner_name: string;
  commercial_name: string;
  wilaya: string;
  daira: string;
  commune: string;
  address: string;
  phone: string;
  email: string;
  insurance_policy_number: string;
}

export interface Vehicle {
  id: string;
  brand: string;
  model: string;
  plate_number: string;
  category: LicenseCategory;
  technical_control_expiry: string;
  insurance_expiry: string;
  is_active: boolean;
}

// Audit Log Entry
export interface AuditLogEntry {
  id: string;
  timestamp: string;
  user_role: UserRole;
  action: 'create' | 'update' | 'delete' | 'cancel_payment' | 'add_payment' | 'record_result' | 'toggle_fee' | 'create_session' | 'delete_session';
  target_type: 'candidate' | 'payment' | 'exam' | 'session' | 'schedule' | 'settings';
  target_id: string;
  target_name: string;
  details: string;
}

// Distinct, friendly modern color badge mappings matching our SaaS Moderne UI tokens
export function getCategoryBadgeClass(category: LicenseCategory | string): string {
  switch (category) {
    case 'A1':
    case 'A':
      return 'bg-blue-50 text-blue-700 border-blue-200 dark:bg-blue-950/50 dark:text-blue-300 dark:border-blue-800/60 font-bold';
    case 'B':
      return 'bg-emerald-50 text-emerald-800 border-emerald-200 dark:bg-emerald-950/50 dark:text-emerald-300 dark:border-emerald-800/60 font-bold';
    case 'BE':
      return 'bg-cyan-50 text-cyan-800 border-cyan-200 dark:bg-cyan-950/50 dark:text-cyan-300 dark:border-cyan-800/60 font-bold';
    case 'C1':
    case 'C1E':
    case 'C':
    case 'CE':
      return 'bg-amber-50 text-amber-800 border-amber-200 dark:bg-amber-950/50 dark:text-amber-300 dark:border-amber-800/60 font-bold';
    case 'D':
    case 'DE':
      return 'bg-orange-50 text-orange-800 border-orange-200 dark:bg-orange-950/50 dark:text-orange-300 dark:border-orange-800/60 font-bold';
    case 'F':
      return 'bg-rose-50 text-rose-800 border-rose-200 dark:bg-rose-950/50 dark:text-rose-300 dark:border-rose-800/60 font-bold';
    default:
      return 'bg-slate-100 text-slate-800 border-slate-200 dark:bg-surface dark:text-slate-300 dark:border-border-subtle font-bold';
  }
}

export function getCategoryDotClass(category: LicenseCategory | string): string {
  switch (category) {
    case 'A1':
    case 'A':
      return 'bg-blue-500';
    case 'B':
      return 'bg-emerald-500';
    case 'BE':
      return 'bg-cyan-500';
    case 'C1':
    case 'C1E':
    case 'C':
    case 'CE':
      return 'bg-amber-500';
    case 'D':
    case 'DE':
      return 'bg-orange-500';
    case 'F':
      return 'bg-rose-500';
    default:
      return 'bg-slate-500';
  }
}

export function getDisciplineMeta(type: SessionDiscipline) {
  switch (type) {
    case 'code':
      return {
        label: 'Code',
        fullLabel: 'Code théorique',
        dotClass: 'bg-sky-500',
        borderLeftClass: 'border-l-sky-600',
        cardClass: 'bg-sky-50/95 dark:bg-sky-950/40 border-sky-300 dark:border-sky-700/70 hover:border-sky-500',
        pillClass: 'bg-sky-600 text-white shadow-2xs',
        badgeClass: 'bg-sky-50 dark:bg-sky-950/60 text-sky-700 dark:text-sky-300 border-sky-200 dark:border-sky-800',
      };
    case 'creneau':
      return {
        label: 'Créneau',
        fullLabel: 'Créneau sur piste',
        dotClass: 'bg-orange-500',
        borderLeftClass: 'border-l-orange-500',
        cardClass: 'bg-orange-50/95 dark:bg-orange-950/40 border-orange-300 dark:border-orange-700/70 hover:border-orange-500',
        pillClass: 'bg-orange-500 text-white shadow-2xs',
        badgeClass: 'bg-orange-50 dark:bg-orange-950/60 text-orange-700 dark:text-orange-300 border-orange-200 dark:border-orange-800',
      };
    case 'circulation':
      return {
        label: 'Route',
        fullLabel: 'Circulation routière',
        dotClass: 'bg-emerald-500',
        borderLeftClass: 'border-l-emerald-600',
        cardClass: 'bg-emerald-50/95 dark:bg-emerald-950/40 border-emerald-300 dark:border-emerald-700/70 hover:border-emerald-500',
        pillClass: 'bg-emerald-600 text-white shadow-2xs',
        badgeClass: 'bg-emerald-50 dark:bg-emerald-950/60 text-emerald-700 dark:text-emerald-300 border-emerald-200 dark:border-emerald-800',
      };
  }
}
