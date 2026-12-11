---
name: tailwind-v4-design-system
description: "Standards and patterns for Tailwind CSS v4 design systems, semantic CSS variables, typography hierarchy, and accessible dark/light modes. Use when styling components, managing theme tokens, adjusting letter-spacing, or refactoring layouts."
---

# Tailwind CSS v4 Design System Guidelines

Best practices for enterprise SaaS design systems using Tailwind CSS v4 and modern CSS variables.

## 1. Semantic Color Token Architecture
Reference CSS variables defined in `@theme` rather than hardcoding raw Tailwind hex codes:
- Backgrounds: `var(--bg-canvas)`, `var(--bg-surface)`, `var(--bg-surface-elevated)`
- Borders: `var(--border-subtle)`, `var(--border-strong)`
- Brand Accents: `var(--primary)`, `var(--emerald-accent)`, `var(--amber-accent)`

## 2. Typography & Hierarchy (Anti-Boldness)
- Avoid overusing `font-black` (900) and `font-extrabold` (800) for standard labels and body items.
- Standard Hierarchy:
  - Page Titles (H1): `text-xl` or `text-2xl`, `font-semibold`
  - Section Headings (H2/H3): `text-sm` or `text-base`, `font-semibold`
  - Body Text: `text-xs` or `text-sm`, `font-normal` (400)
  - Data Values & Badges: `font-medium` (500) or `font-semibold` (600)
- Use subtle negative letter spacing (`tracking-tight` or `-0.01em`) on large numbers and metric displays for clean executive readability.
