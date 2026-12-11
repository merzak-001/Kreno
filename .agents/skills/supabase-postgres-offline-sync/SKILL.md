---
name: supabase-postgres-offline-sync
description: "Patterns and architecture for Supabase PostgreSQL data integration with local offline-first fallback. Use when integrating database tables, Row Level Security (RLS), real-time listeners, offline data caching in localStorage, and optimistic UI mutations."
---

# Supabase PostgreSQL & Offline-First Sync

Best practices for building offline-capable web applications backed by Supabase PostgreSQL.

## 1. Data Flow Architecture
1. **Initial Hydration**:
   - Check local state (`localStorage`) for instant render without network delay.
   - Fetch updated records from Supabase in background; if available, merge into state and update local storage.
2. **Optimistic Updates**:
   - Update UI and `localStorage` immediately.
   - Dispatch async network request to Supabase table (`students`, `schedule_slots`, `payments`, `vehicles`, `audit_logs`).
   - If network fails, queue the mutation or keep local state active until reconnection.

## 2. Table Schema & Column Conventions
- Use snake_case for PostgreSQL columns (`first_name`, `last_name`, `dossier_number`, `deposit_date`).
- Store timestamps in UTC ISO format (`YYYY-MM-DDTHH:mm:ssZ`).
- Use JSONB columns for flexible arrays when needed (e.g. `exams`, `payments`, `schedule_slots`) or normalized foreign key relationships.
