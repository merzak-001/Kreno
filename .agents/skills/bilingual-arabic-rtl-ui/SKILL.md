---
name: bilingual-arabic-rtl-ui
description: "Design and technical guidelines for bilingual (French and Arabic) interfaces with Right-to-Left (RTL) typography. Use when handling Arabic text inputs, civil registry data, bilingual PDF/A4 documents, or designing dual-language layouts."
---

# Bilingual Arabic & French (RTL/LTR) UI Guidelines

Rules for managing dual-language French and Arabic data in modern web applications.

## 1. Dual-Language Input Fields
- Always provide separate inputs for legal names:
  - First Name Latin: `first_name` (e.g. `Yassine`)
  - First Name Arabic: `first_name_ar` (e.g. `ياسين`)
  - Last Name Latin: `last_name` (e.g. `Boussaha`)
  - Last Name Arabic: `last_name_ar` (e.g. `بوساحة`)
- Explicitly set `dir="rtl"` and `lang="ar"` on Arabic text containers to ensure correct text rendering and punctuation placement.

## 2. Typography & Fonts
- Use modern system-supported Arabic fonts (e.g., `'Segoe UI', 'Noto Sans Arabic', Tahoma, sans-serif`).
- Keep font weights balanced (prefer regular 400 and medium 500; avoid extreme bolding which degrades Arabic letterforms).
- Ensure numeric data (NIN, phone numbers, prices) always retain standard Western Arabic numerals (`0-9`) with `dir="ltr"` so numbers do not flip incorrectly.
