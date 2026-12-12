'use client';

import React, { useState } from 'react';
import { X, Car } from 'lucide-react';
import { Vehicle, LicenseCategory } from '@/types/kreno';
import { useLanguage } from '@/context/LanguageContext';
import { useEscapeKey } from '@/hooks/useEscapeKey';
import { DateInput } from '@/components/DateInput';

interface VehicleModalProps {
  isOpen: boolean;
  onClose: () => void;
  onSave: (vehicle: Omit<Vehicle, 'id'>) => void;
  vehicleToEdit?: Vehicle | null;
}

export function VehicleModal({ isOpen, onClose, onSave, vehicleToEdit }: VehicleModalProps) {
  const { tr } = useLanguage();
  const [brand, setBrand] = useState(vehicleToEdit?.brand || '');
  const [model, setModel] = useState(vehicleToEdit?.model || '');
  const [plateNumber, setPlateNumber] = useState(vehicleToEdit?.plate_number || '');
  const [category, setCategory] = useState<LicenseCategory>(vehicleToEdit?.category || 'B');
  const [technicalControlExpiry, setTechnicalControlExpiry] = useState(vehicleToEdit?.technical_control_expiry || '');
  const [insuranceExpiry, setInsuranceExpiry] = useState(vehicleToEdit?.insurance_expiry || '');

  useEscapeKey(isOpen, onClose);

  // Sync state if editing
  React.useEffect(() => {
    if (vehicleToEdit) {
      setBrand(vehicleToEdit.brand);
      setModel(vehicleToEdit.model);
      setPlateNumber(vehicleToEdit.plate_number);
      setCategory(vehicleToEdit.category);
      setTechnicalControlExpiry(vehicleToEdit.technical_control_expiry);
      setInsuranceExpiry(vehicleToEdit.insurance_expiry);
    } else {
      setBrand('');
      setModel('');
      setPlateNumber('');
      setCategory('B');
      setTechnicalControlExpiry('');
      setInsuranceExpiry('');
    }
  }, [vehicleToEdit, isOpen]);

  if (!isOpen) return null;

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!brand || !model || !plateNumber) return;

    onSave({
      brand,
      model,
      plate_number: plateNumber,
      category,
      technical_control_expiry: technicalControlExpiry || '2027-01-01',
      insurance_expiry: insuranceExpiry || '2027-01-01',
      is_active: true,
    });
    onClose();
  };

  return (
    <div className="fixed inset-0 z-50 bg-slate-950/80 backdrop-blur-xs flex items-center justify-center p-4">
      <div className="bg-surface rounded-3xl w-full max-w-lg shadow-2xl border border-border-subtle overflow-hidden text-slate-900 dark:text-white flex flex-col animate-in fade-in zoom-in-95 duration-150">
        
        {/* Header */}
        <div className="px-6 py-5 border-b border-border-subtle flex items-center justify-between">
          <div className="flex items-center gap-3">
            <div className="w-10 h-10 rounded-lg bg-blue-50 dark:bg-blue-950/60 text-blue-600 dark:text-blue-400 border border-blue-200 dark:border-blue-800/60 flex items-center justify-center font-semibold">
              <Car className="w-5 h-5" />
            </div>
            <div>
              <h3 className="font-semibold text-sm text-slate-900 dark:text-white">
                {vehicleToEdit ? tr('Modifier le Véhicule', 'تعديل المركبة') : tr('Ajouter un Véhicule', 'إضافة مركبة')}
              </h3>
              <p className="text-xs text-slate-500 dark:text-slate-400">
                {tr("Parc automobile et dates d'échéance", 'حظيرة المركبات وتواريخ انتهاء الصلاحية')}
              </p>
            </div>
          </div>
          <button 
            onClick={onClose}
            className="p-2 text-slate-400 hover:text-slate-700 dark:hover:text-slate-200 rounded-lg hover:bg-slate-100 dark:hover:bg-surface-elevated transition cursor-pointer"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Form Body */}
        <form onSubmit={handleSubmit} className="p-6 space-y-4 text-xs">
          <div className="grid grid-cols-2 gap-4">
            <div>
              <label className="block text-slate-700 dark:text-slate-300 font-semibold mb-1">
                {tr('Marque (ex: Renault, Peugeot) *', 'العلامة (مثال: Renault, Peugeot) *')}
              </label>
              <input
                type="text"
                required
                value={brand}
                onChange={(e) => setBrand(e.target.value)}
                placeholder={tr('ex: Renault', 'مثال: Renault')}
                className="w-full px-3 py-2 bg-slate-50 dark:bg-surface-elevated border border-border-subtle rounded-lg text-slate-900 dark:text-white font-semibold"
              />
            </div>

            <div>
              <label className="block text-slate-700 dark:text-slate-300 font-semibold mb-1">
                {tr('Modèle (ex: Clio 4, 208) *', 'الطراز (مثال: Clio 4, 208) *')}
              </label>
              <input
                type="text"
                required
                value={model}
                onChange={(e) => setModel(e.target.value)}
                placeholder={tr('ex: Clio 4', 'مثال: Clio 4')}
                className="w-full px-3 py-2 bg-slate-50 dark:bg-surface-elevated border border-border-subtle rounded-lg text-slate-900 dark:text-white font-semibold"
              />
            </div>
          </div>

          <div className="grid grid-cols-2 gap-4">
            <div>
              <label className="block text-slate-700 dark:text-slate-300 font-semibold mb-1">
                {tr('Matricule / Immatriculation *', 'رقم الترقيم (اللوحة) *')}
              </label>
              <input
                type="text"
                required
                value={plateNumber}
                onChange={(e) => setPlateNumber(e.target.value)}
                placeholder="12456-118-19"
                className="w-full px-3 py-2 font-mono bg-slate-50 dark:bg-surface-elevated border border-border-subtle rounded-lg text-slate-900 dark:text-white font-semibold"
              />
            </div>

            <div>
              <label className="block text-slate-700 dark:text-slate-300 font-semibold mb-1">
                {tr('Catégorie de Permis *', 'صنف رخصة السياقة *')}
              </label>
              <select
                value={category}
                onChange={(e) => setCategory(e.target.value as LicenseCategory)}
                className="w-full px-3 py-2 bg-slate-50 dark:bg-surface-elevated border border-border-subtle rounded-lg text-slate-900 dark:text-white font-semibold"
              >
                <option value="B">{tr('Catégorie B (Tourisme)', 'صنف B (سياحي)')}</option>
                <option value="A">{tr('Catégorie A (Moto)', 'صنف A (دراجة نارية)')}</option>
                <option value="A1">{tr('Catégorie A1', 'صنف A1')}</option>
                <option value="BE">{tr('Catégorie BE (Remorque)', 'صنف BE (مقطورة)')}</option>
                <option value="C">{tr('Catégorie C (Poids Lourd)', 'صنف C (وزن ثقيل)')}</option>
                <option value="C1">{tr('Catégorie C1', 'صنف C1')}</option>
                <option value="CE">{tr('Catégorie CE', 'صنف CE')}</option>
                <option value="D">{tr('Catégorie D (Transport en commun)', 'صنف D (نقل جماعي)')}</option>
                <option value="F">{tr('Catégorie F', 'صنف F')}</option>
              </select>
            </div>
          </div>

          <div className="grid grid-cols-2 gap-4 pt-2 border-t border-border-subtle">
            <div>
              <label className="block text-slate-700 dark:text-slate-300 font-semibold mb-1">
                {tr('Validité Assurance :', 'صلاحية التأمين :')}
              </label>
              <DateInput
                value={insuranceExpiry}
                onChange={setInsuranceExpiry}
                className="w-full px-3 py-2 bg-slate-50 dark:bg-surface-elevated border border-border-subtle rounded-lg text-slate-900 dark:text-white font-semibold"
              />
            </div>

            <div>
              <label className="block text-slate-700 dark:text-slate-300 font-semibold mb-1">
                {tr('Contrôle Technique :', 'المراقبة التقنية :')}
              </label>
              <DateInput
                value={technicalControlExpiry}
                onChange={setTechnicalControlExpiry}
                className="w-full px-3 py-2 bg-slate-50 dark:bg-surface-elevated border border-border-subtle rounded-lg text-slate-900 dark:text-white font-semibold"
              />
            </div>
          </div>

          {/* Action buttons */}
          <div className="flex items-center justify-end gap-2.5 pt-4 border-t border-border-subtle">
            <button
              type="button"
              onClick={onClose}
              className="px-4 py-2 text-slate-600 dark:text-slate-400 hover:bg-slate-100 dark:hover:bg-surface-elevated rounded-lg font-semibold transition cursor-pointer"
            >
              {tr('Annuler', 'إلغاء')}
            </button>
            <button
              type="submit"
              className="px-5 py-2.5 bg-blue-600 hover:bg-blue-700 text-white rounded-lg font-semibold transition shadow-md cursor-pointer"
            >
              {vehicleToEdit ? tr('Mettre à jour', 'تحديث') : tr('Enregistrer le véhicule', 'حفظ المركبة')}
            </button>
          </div>
        </form>

      </div>
    </div>
  );
}
