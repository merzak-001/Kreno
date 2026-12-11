---
name: nextjs-app-router-best-practices
description: "Best practices and engineering patterns for Next.js App Router with React 19, Turbopack, and Tailwind CSS. Use when building or refactoring routes, page layouts, client/server boundaries, server actions, route handlers, error boundaries, or resolving hydration issues."
---

# Next.js App Router & React 19 Best Practices

Comprehensive guide for developing high-performance, resilient applications using Next.js 16+ App Router and React 19.

## 1. Client vs Server Component Boundaries
- **Default to Server Components**: Keep pages and layout wrappers as Server Components where feasible.
- **Isolate Client Boundaries**: Add `'use client'` only on interactive leaf components (modals, forms, tabs, filter toggles, local state management).
- **Wrap Dynamic Routes with Suspense**: Always wrap pages depending on `useParams()`, `useSearchParams()`, or asynchronous route parameters with `<Suspense fallback={...}>` to avoid prerender build errors.

## 2. Preventing Hydration Errors
- **Date & Random Values**: Do not calculate `new Date()` or random IDs directly in initial JSX render without syncing in `useEffect` or providing a stable initial string.
- **Browser-Only APIs**: Wrap `localStorage`, `window`, and `document` calls in `useEffect` or `typeof window !== 'undefined'` checks.

## 3. Route & Link Hygiene
- Use `<Link href="...">` with prefetching where sensible, but handle programmatic transitions using `router.push()` cleanly.
- Keep route segments clean: `/candidates`, `/candidates/[id]`, `/schedule`, `/vehicles`, `/finances`, `/settings`.
