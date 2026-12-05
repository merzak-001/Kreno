'use client';

import React, { useMemo, useState } from 'react';
import Link from 'next/link';
import { ChevronRight, Plus, Calendar, Filter, TrendingUp, CreditCard, RotateCcw } from 'lucide-react';
import { useKreno } from '@/context/KrenoContext';
import { Student } from '@/types/kreno';
import { PaymentModal } from '@/components/PaymentModal';

const MONTHS = [
  { code: '01', label: 'Janvier', short: 'Jan' },
  { code: '02', label: 'Février', short: 'Fév' },
  { code: '03', label: 'Mars', short: 'Mar' },
  { code: '04', label: 'Avril', short: 'Avr' },
  { code: '05', label: 'Mai', short: 'Mai' },
  { code: '06', label: 'Juin', short: 'Juin' },
  { code: '07', label: 'Juillet', short: 'Juil' },
  { code: '08', label: 'Août', short: 'Août' },
  { code: '09', label: 'Septembre', short: 'Sep' },
  { code: '10', label: 'Octobre', short: 'Oct' },
  { code: '11', label: 'Novembre', short: 'Nov' },
  { code: '12', label: 'Décembre', short: 'Déc' },
];

export default function FinancesPage() {
  const { students, userRole } = useKreno();
  const isOwner = userRole === 'owner';

  const currentYear = String(new Date().getFullYear());
  const [selectedYear, setSelectedYear] = useState<string>(currentYear);
  const [selectedMonth, setSelectedMonth] = useState<string>('ALL');
  const [selectedMethod, setSelectedMethod] = useState<string>('ALL');
  const [selectedType, setSelectedType] = useState<string>('ALL');

  const [selectedStudent, setSelectedStudent] = useState<Student | null>(null);
  const [isPaymentOpen, setIsPaymentOpen] = useState(false);

  const allPayments = useMemo(() => {
    return students
      .flatMap((s) =>
        (s.payments || []).map((p) => ({
          ...p,
          studentName: `${s.first_name} ${s.last_name}`,
          dossierNumber: s.dossier_number,
          category: s.requested_category,
        }))
      )
      .sort((a, b) => b.date.localeCompare(a.date));
  }, [students]);

  const availableYears = useMemo(() => {
    const yrs = new Set<string>([currentYear]);
    allPayments.forEach((p) => {
      if (p.date && p.date.length >= 4) yrs.add(p.date.slice(0, 4));
    });
    return Array.from(yrs).sort((a, b) => b.localeCompare(a));
  }, [allPayments, currentYear]);

  const filteredPayments = useMemo(() => {
    return allPayments.filter((p) => {
      const yOk = selectedYear === 'ALL' || p.date.startsWith(selectedYear);
      const mOk = selectedMonth === 'ALL' || (p.date.length >= 7 && p.date.slice(5, 7) === selectedMonth);
      const methOk = selectedMethod === 'ALL' || p.method === selectedMethod;
      const typeOk = selectedType === 'ALL' || p.type === selectedType;
      return yOk && mOk && methOk && typeOk;
    });
  }, [allPayments, selectedYear, selectedMonth, selectedMethod, selectedType]);

  const chartYear = selectedYear === 'ALL' ? currentYear : selectedYear;
  const monthlyStats = useMemo(() => {
    return MONTHS.map((m) => {
      const prefix = `${chartYear}-${m.code}`;
      const rows = allPayments.filter(
        (p) =>
          p.date.startsWith(prefix) &&
          (selectedMethod === 'ALL' || p.method === selectedMethod) &&
          (selectedType === 'ALL' || p.type === selectedType)
      );
      const total = rows.reduce((acc, r) => acc + r.amount, 0);
      return { ...m, total, count: rows.length };
    });
  }, [allPayments, chartYear, selectedMethod, selectedType]);

  const maxMonthlyTotal = Math.max(1, ...monthlyStats.map((m) => m.total));

  if (!isOwner) {
    return (
      <div className="bg-surface p-12 rounded-2xl border border-border-subtle text-center space-y-3 shadow-xs">
        <h3 className="text-base font-semibold text-slate-800 dark:text-slate-200">Accès Restreint</h3>
        <p className="text-xs text-slate-500 dark:text-slate-400">
          Ce registre comptable et financier est strictement réservé au Propriétaire (Gérant).
        </p>
      </div>
    );
  }

  const totalContractRevenue = students.reduce((acc, s) => acc + (s.total_package_price || 0), 0);
  const totalCollectedAll = students.reduce((acc, s) => acc + (s.amount_paid || 0), 0);
  const totalOutstanding = Math.max(0, totalContractRevenue - totalCollectedAll);
  const recoveryRate = totalContractRevenue > 0 ? Math.round((totalCollectedAll / totalContractRevenue) * 100) : 0;

  const periodCollected = filteredPayments.reduce((acc, p) => acc + p.amount, 0);
  const avgPayment = filteredPayments.length > 0 ? Math.round(periodCollected / filteredPayments.length) : 0;

  const especesTotal = filteredPayments.filter((p) => p.method === 'especes').reduce((a, b) => a + b.amount, 0);
  const virementTotal = filteredPayments.filter((p) => p.method === 'virement').reduce((a, b) => a + b.amount, 0);
  const chequeTotal = filteredPayments.filter((p) => p.method === 'cheque').reduce((a, b) => a + b.amount, 0);

  const methodBreakdown = [
    { label: 'Espèces', amount: especesTotal, color: 'bg-emerald-500' },
    { label: 'Virement', amount: virementTotal, color: 'bg-blue-500' },
    { label: 'Chèque', amount: chequeTotal, color: 'bg-amber-500' },
  ];

  const hasFilters =
    selectedYear !== currentYear || selectedMonth !== 'ALL' || selectedMethod !== 'ALL' || selectedType !== 'ALL';

  const resetFilters = () => {
    setSelectedYear(currentYear);
    setSelectedMonth('ALL');
    setSelectedMethod('ALL');
    setSelectedType('ALL');
  };

  return (
    <div className="space-y-6 w-full">
      {/* Top Banner */}
      <div className="bg-surface p-6 rounded-2xl border border-border-subtle shadow-xs flex items-center justify-between flex-wrap gap-4 transition-colors">
        <div>
          <div className="flex items-center gap-2 mb-1">
            <span className="text-xs font-semibold px-2.5 py-0.5 rounded-md bg-emerald-50 dark:bg-emerald-950/60 text-emerald-700 dark:text-emerald-300 border border-emerald-200 dark:border-emerald-900">
              Tableau de Bord Finances
            </span>
            <span className="text-xs text-slate-400 font-medium font-mono">• Trésorerie & Facturation DZD</span>
          </div>
          <h1 className="text-xl font-semibold text-slate-900 dark:text-white">
            Registre Comptable & Recettes Financières
          </h1>
          <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
            Analyse par année, mois, méthode de paiement et suivi des soldes candidats.
          </p>
        </div>

        <div className="flex items-center gap-3">
          <div className="font-mono text-emerald-700 dark:text-emerald-300 font-semibold text-sm bg-emerald-50 dark:bg-emerald-950/50 px-4 py-2 rounded-xl border border-emerald-200 dark:border-emerald-800/60 shadow-2xs">
            Période : +{periodCollected.toLocaleString()} DZD
          </div>
          {students.length > 0 && (
            <button
              onClick={() => {
                setSelectedStudent(students[0]);
                setIsPaymentOpen(true);
              }}
              className="flex items-center gap-1.5 px-3.5 py-2 bg-blue-600 hover:bg-blue-700 active:scale-95 text-white rounded-xl text-xs font-medium transition shadow-xs shadow-blue-600/20 cursor-pointer"
            >
              <Plus className="w-4 h-4" />
              <span>Nouveau Versement</span>
            </button>
          )}
        </div>
      </div>

      {/* Filters Toolbar */}
      <div className="bg-surface p-4 rounded-2xl border border-border-subtle shadow-xs flex flex-wrap items-center gap-3">
        <div className="flex items-center gap-1.5 text-xs font-semibold text-slate-600 dark:text-slate-300 mr-1">
          <Filter className="w-3.5 h-3.5 text-blue-600" />
          <span>Filtres :</span>
        </div>

        <div className="flex items-center gap-1.5">
          <Calendar className="w-3.5 h-3.5 text-slate-400" />
          <select
            value={selectedYear}
            onChange={(e) => {
              setSelectedYear(e.target.value);
              if (e.target.value === 'ALL') setSelectedMonth('ALL');
            }}
            className="px-3 py-1.5 rounded-xl border border-border-subtle bg-slate-50 dark:bg-surface-elevated text-xs font-medium text-slate-800 dark:text-slate-100 focus:outline-none focus:ring-2 focus:ring-blue-500/30"
          >
            <option value="ALL">Toutes les années</option>
            {availableYears.map((yr) => (
              <option key={yr} value={yr}>
                Année {yr}
              </option>
            ))}
          </select>
        </div>

        <select
          value={selectedMonth}
          onChange={(e) => setSelectedMonth(e.target.value)}
          disabled={selectedYear === 'ALL'}
          className="px-3 py-1.5 rounded-xl border border-border-subtle bg-slate-50 dark:bg-surface-elevated text-xs font-medium text-slate-800 dark:text-slate-100 disabled:opacity-50 focus:outline-none focus:ring-2 focus:ring-blue-500/30"
        >
          <option value="ALL">Tous les mois</option>
          {MONTHS.map((m) => (
            <option key={m.code} value={m.code}>
              {m.label}
            </option>
          ))}
        </select>

        <select
          value={selectedMethod}
          onChange={(e) => setSelectedMethod(e.target.value)}
          className="px-3 py-1.5 rounded-xl border border-border-subtle bg-slate-50 dark:bg-surface-elevated text-xs font-medium text-slate-800 dark:text-slate-100 focus:outline-none focus:ring-2 focus:ring-blue-500/30"
        >
          <option value="ALL">Toutes les méthodes</option>
          <option value="especes">Espèces</option>
          <option value="virement">Virement</option>
          <option value="cheque">Chèque</option>
        </select>

        <select
          value={selectedType}
          onChange={(e) => setSelectedType(e.target.value)}
          className="px-3 py-1.5 rounded-xl border border-border-subtle bg-slate-50 dark:bg-surface-elevated text-xs font-medium text-slate-800 dark:text-slate-100 focus:outline-none focus:ring-2 focus:ring-blue-500/30"
        >
          <option value="ALL">Tous les types</option>
          <option value="initial_deposit">Versement initial</option>
          <option value="installment">Tranche</option>
          <option value="exam_fee">Frais d&apos;examen</option>
        </select>

        {hasFilters && (
          <button
            onClick={resetFilters}
            className="ml-auto inline-flex items-center gap-1 px-2.5 py-1.5 rounded-xl border border-border-subtle text-xs text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-surface-hover cursor-pointer"
          >
            <RotateCcw className="w-3 h-3" />
            <span>Réinitialiser</span>
          </button>
        )}
      </div>

      {/* KPI Cards */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4 font-mono">
        <div className="bg-surface p-5 rounded-2xl border border-border-subtle shadow-xs">
          <span className="text-[11px] text-emerald-700 dark:text-emerald-300 font-sans block font-semibold uppercase tracking-wider">
            Recettes (Période)
          </span>
          <h3 className="text-2xl font-semibold text-emerald-600 dark:text-emerald-400 mt-1.5">
            +{periodCollected.toLocaleString()} DZD
          </h3>
          <span className="text-[11px] text-slate-400 font-sans mt-0.5 block">
            {filteredPayments.length} versement(s) filtré(s)
          </span>
        </div>

        <div className="bg-surface p-5 rounded-2xl border border-border-subtle shadow-xs">
          <span className="text-[11px] text-blue-700 dark:text-blue-300 font-sans block font-semibold uppercase tracking-wider">
            Moyenne / Versement
          </span>
          <h3 className="text-2xl font-semibold text-blue-600 dark:text-blue-400 mt-1.5">
            {avgPayment.toLocaleString()} DZD
          </h3>
          <span className="text-[11px] text-slate-400 font-sans mt-0.5 block">Ticket moyen sur la période</span>
        </div>

        <div className="bg-surface p-5 rounded-2xl border border-border-subtle shadow-xs">
          <span className="text-[11px] text-amber-700 dark:text-amber-300 font-sans block font-semibold uppercase tracking-wider">
            Créances Globales
          </span>
          <h3 className="text-2xl font-semibold text-amber-600 dark:text-amber-400 mt-1.5">
            {totalOutstanding.toLocaleString()} DZD
          </h3>
          <span className="text-[11px] text-slate-400 font-sans mt-0.5 block">
            Recouvrement global : {recoveryRate}%
          </span>
        </div>

        <div className="bg-surface p-5 rounded-2xl border border-border-subtle shadow-xs">
          <span className="text-[11px] text-slate-500 dark:text-slate-400 font-sans block font-semibold uppercase tracking-wider">
            Total Forfaits
          </span>
          <h3 className="text-2xl font-semibold text-slate-900 dark:text-white mt-1.5">
            {totalContractRevenue.toLocaleString()} DZD
          </h3>
          <span className="text-[11px] text-slate-400 font-sans mt-0.5 block">
            {students.length} dossiers enregistrés
          </span>
        </div>
      </div>

      {/* Analytics Row: Monthly Chart + Method Breakdown */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <div className="lg:col-span-2 bg-surface p-5 rounded-2xl border border-border-subtle shadow-xs">
          <div className="flex items-center justify-between mb-4">
            <div className="flex items-center gap-2">
              <TrendingUp className="w-4 h-4 text-emerald-600" />
              <h3 className="font-semibold text-sm text-slate-900 dark:text-white">
                Évolution Mensuelle des Recettes ({chartYear})
              </h3>
            </div>
            <span className="text-[11px] text-slate-400">Cliquez un mois pour filtrer</span>
          </div>
          <div className="grid grid-cols-12 gap-2 items-end h-44 pt-4">
            {monthlyStats.map((m) => {
              const heightPct = m.total > 0 ? Math.max(10, Math.round((m.total / maxMonthlyTotal) * 100)) : 4;
              const active = selectedMonth === m.code && selectedYear === chartYear;
              return (
                <button
                  key={m.code}
                  type="button"
                  onClick={() => {
                    setSelectedYear(chartYear);
                    setSelectedMonth(active ? 'ALL' : m.code);
                  }}
                  title={`${m.label} ${chartYear}: ${m.total.toLocaleString()} DZD (${m.count} versements)`}
                  className="flex flex-col items-center justify-end h-full gap-1.5 group cursor-pointer"
                >
                  <div className="w-full flex items-end justify-center h-32">
                    <div
                      style={{ height: `${heightPct}%` }}
                      className={`w-full max-w-[26px] rounded-t-md transition-all ${
                        m.total <= 0
                          ? 'bg-slate-200 dark:bg-slate-800'
                          : active
                          ? 'bg-blue-600 shadow-sm shadow-blue-600/30'
                          : 'bg-emerald-500/85 group-hover:bg-emerald-600'
                      }`}
                    />
                  </div>
                  <span
                    className={`text-[10px] font-medium ${
                      active ? 'text-blue-600 font-bold' : 'text-slate-500 dark:text-slate-400'
                    }`}
                  >
                    {m.short}
                  </span>
                </button>
              );
            })}
          </div>
        </div>

        <div className="bg-surface p-5 rounded-2xl border border-border-subtle shadow-xs flex flex-col justify-between">
          <div>
            <div className="flex items-center gap-2 mb-4">
              <CreditCard className="w-4 h-4 text-blue-600" />
              <h3 className="font-semibold text-sm text-slate-900 dark:text-white">
                Répartition par Méthode
              </h3>
            </div>
            <div className="space-y-4">
              {methodBreakdown.map((item) => {
                const pct = periodCollected > 0 ? Math.round((item.amount / periodCollected) * 100) : 0;
                return (
                  <div key={item.label} className="space-y-1.5">
                    <div className="flex items-center justify-between text-xs">
                      <span className="font-medium text-slate-700 dark:text-slate-200">{item.label}</span>
                      <span className="font-mono text-slate-500 dark:text-slate-400">
                        {item.amount.toLocaleString()} DZD ({pct}%)
                      </span>
                    </div>
                    <div className="h-2 rounded-full bg-slate-100 dark:bg-surface-elevated overflow-hidden">
                      <div className={`h-full rounded-full ${item.color}`} style={{ width: `${pct}%` }} />
                    </div>
                  </div>
                );
              })}
            </div>
          </div>
          <div className="pt-4 mt-4 border-t border-border-subtle text-[11px] text-slate-400 flex justify-between font-mono">
            <span>Total encaissé (tout temps)</span>
            <strong className="text-slate-700 dark:text-slate-200">{totalCollectedAll.toLocaleString()} DZD</strong>
          </div>
        </div>
      </div>

      {/* Itemized Payments History */}
      <div className="bg-surface rounded-2xl border border-border-subtle shadow-xs overflow-hidden">
        <div className="p-5 border-b border-border-subtle flex items-center justify-between">
          <h3 className="font-semibold text-sm text-slate-900 dark:text-white">
            Historique des Quittances Émises
          </h3>
          <span className="text-xs text-slate-400 font-mono">
            {filteredPayments.length} / {allPayments.length} versements
          </span>
        </div>

        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs">
            <thead className="bg-slate-50 dark:bg-surface-elevated/70 text-slate-500 dark:text-slate-400 border-b border-border-subtle text-[10px] uppercase font-semibold tracking-wider">
              <tr>
                <th className="py-3 px-4">N° Quittance / Date</th>
                <th className="py-3 px-4">Candidat</th>
                <th className="py-3 px-4">Mode & Libellé</th>
                <th className="py-3 px-4 font-mono text-right">Montant Encaissé</th>
                <th className="py-3 px-4 text-right">Action</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-border-subtle font-sans">
              {filteredPayments.length === 0 ? (
                <tr>
                  <td colSpan={5} className="py-8 text-center text-slate-400 text-xs">
                    Aucun versement ne correspond aux filtres sélectionnés.
                  </td>
                </tr>
              ) : (
                filteredPayments.map((p) => (
                  <tr key={p.id} className="hover:bg-slate-50/70 dark:hover:bg-surface-elevated/50 transition">
                    <td className="py-3 px-4 font-mono">
                      <strong className="text-slate-900 dark:text-white block font-medium">
                        {p.receipt_number || 'Reçu'}
                      </strong>
                      <span className="text-[11px] text-slate-400">{p.date}</span>
                    </td>
                    <td className="py-3 px-4">
                      <span className="font-medium text-slate-900 dark:text-white block">{p.studentName}</span>
                      <span className="text-[11px] text-slate-400 font-mono">
                        {p.dossierNumber} • Cat. {p.category}
                      </span>
                    </td>
                    <td className="py-3 px-4">
                      <span className="px-2 py-0.5 rounded bg-slate-100 dark:bg-surface-elevated text-slate-700 dark:text-slate-300 font-medium text-[10px] capitalize">
                        {p.method}
                      </span>
                      <span className="text-[11px] text-slate-400 block mt-0.5">{p.notes || p.type}</span>
                    </td>
                    <td className="py-3 px-4 text-right font-mono">
                      <strong className="text-emerald-600 dark:text-emerald-400 font-medium text-sm">
                        +{p.amount.toLocaleString()} DZD
                      </strong>
                    </td>
                    <td className="py-3 px-4 text-right">
                      <Link
                        href={`/candidates/${p.student_id}`}
                        className="text-xs text-blue-600 hover:text-blue-700 font-medium inline-flex items-center gap-1"
                      >
                        <span>Fiche</span>
                        <ChevronRight className="w-3.5 h-3.5" />
                      </Link>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>

      {/* Payment Modal */}
      {selectedStudent && (
        <PaymentModal
          isOpen={isPaymentOpen}
          onClose={() => setIsPaymentOpen(false)}
          student={selectedStudent}
        />
      )}
    </div>
  );
}
