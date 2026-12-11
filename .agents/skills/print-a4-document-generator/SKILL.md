---
name: print-a4-document-generator
description: "Guidelines and CSS styling rules for generating pixel-perfect A4 printable administrative documents in web apps. Use when building or styling print templates, medical certificates, contracts, official registration sheets, handling CSS @page rules, and preventing multi-page clipping."
---

# A4 Document Generator & CSS Print Guidelines

Rules for generating pristine, professional A4 administrative documents ready for physical desktop printing.

## 1. Print CSS Media Queries
Always define strict `@media print` rules:
```css
@media print {
  body {
    background: white !important;
    color: black !important;
  }
  /* Hide non-printable application chrome */
  header, nav, aside, .no-print, button {
    display: none !important;
  }
  @page {
    size: A4 portrait;
    margin: 10mm;
  }
  .a4-sheet {
    width: 210mm;
    min-height: 297mm;
    margin: 0 auto;
    page-break-after: always;
    break-after: page;
  }
}
```

## 2. Official Algerian Auto-École Documents
1. **Formulaire d'inscription Daïra (Esti-mara)**: Candidate identity photo placeholder, full civil status, NIN, categories, and school legal approval number (*N° d'Agrément*).
2. **Certificat d'Aptitude Médicale (Arrêté nov. 1984)**: Visual acuity (OD/OG), auditory capacity, cardiovascular checks, and doctor seal area.
3. **Contrat d'Enseignement Type (Arrêté 2019 / J.O. N° 18)**: Contract clauses, total package price in DZD, installment schedule, and dual signatures.
4. **Livret Pédagogique d'Apprentissage**: Grid of 30 hourly sessions, dates, vehicle plate numbers, instructor signatures, and candidate countersignatures.
