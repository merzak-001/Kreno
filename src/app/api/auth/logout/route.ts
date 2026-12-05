import { NextResponse } from 'next/server';
import { createClient } from '@/lib/supabase/server';

export async function POST() {
  try {
    const supabase = await createClient();
    await supabase.auth.signOut();
  } catch {
    // Allow local logout even while offline
  }
  const res = NextResponse.json({ ok: true });
  res.cookies.set('kreno_local_session', '', { path: '/', maxAge: 0 });
  res.cookies.set('kreno_admin_session', '', { path: '/', maxAge: 0 });
  return res;
}
