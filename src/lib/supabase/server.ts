import { createServerClient } from '@supabase/ssr'
import { cookies } from 'next/headers'

export async function createClient() {
  const cookieStore = await cookies()

  return createServerClient(
    process.env.NEXT_PUBLIC_SUPABASE_URL!,
    process.env.NEXT_PUBLIC_SUPABASE_ANON_KEY!,
    {
      cookies: {
        getAll() {
          return cookieStore.getAll()
        },
        setAll(cookiesToSet) {
          try {
            const isHttps = process.env.NEXT_PUBLIC_SITE_URL?.startsWith('https://') ?? false;
            cookiesToSet.forEach(({ name, value, options }) => {
              // Persist cookies across PC restarts (1 year default) and allow local HTTP (127.0.0.1)
              cookieStore.set(name, value, {
                ...options,
                sameSite: 'lax' as const,
                secure: isHttps,
                maxAge: options?.maxAge ?? 60 * 60 * 24 * 365,
              });
            })
          } catch {
            // The `setAll` method was called from a Server Component.
            // This can be ignored if you have middleware refreshing user sessions.
          }
        },
      },
    }
  )
}
