import { createServerClient } from '@supabase/ssr';
import { NextResponse, type NextRequest } from 'next/server';

export async function proxy(request: NextRequest) {
  let supabaseResponse = NextResponse.next({ request });

  const supabase = createServerClient(
    process.env.NEXT_PUBLIC_SUPABASE_URL!,
    process.env.NEXT_PUBLIC_SUPABASE_ANON_KEY!,
    {
      cookies: {
        getAll() {
          return request.cookies.getAll();
        },
        setAll(cookiesToSet) {
          const isHttps = request.nextUrl.protocol === 'https:';
          cookiesToSet.forEach(({ name, value }) => request.cookies.set(name, value));
          supabaseResponse = NextResponse.next({ request });
          cookiesToSet.forEach(({ name, value, options }) => {
            supabaseResponse.cookies.set(name, value, {
              ...options,
              sameSite: 'lax' as const,
              secure: isHttps,
              maxAge: options?.maxAge ?? 60 * 60 * 24 * 365,
            });
          });
        },
      },
    }
  );

  let user = null;
  try {
    const {
      data: { session },
    } = await supabase.auth.getSession();
    user = session?.user ?? null;
  } catch {
    user = null;
  }

  // Fallback to persistent local activation cookie when offline after PC restart
  let localSession: { email?: string; role?: string; schoolId?: string } | null = null;
  const rawLocalCookie = request.cookies.get('kreno_local_session')?.value;
  if (rawLocalCookie) {
    try {
      localSession = JSON.parse(rawLocalCookie);
    } catch {
      localSession = null;
    }
  }
  const isAuthenticated = Boolean(user || localSession?.email);

  const { pathname } = request.nextUrl;
  const isAdminSession = request.cookies.get('kreno_admin_session')?.value === '1';
  const isPublicRoute =
    pathname === '/' ||
    pathname === '/login' ||
    pathname.startsWith('/api/auth') ||
    pathname.startsWith('/api/admin');

  if (pathname.startsWith('/admin') && !isAdminSession) {
    const loginUrl = request.nextUrl.clone();
    loginUrl.pathname = '/login';
    return NextResponse.redirect(loginUrl);
  }

  if (pathname === '/login' && isAdminSession) {
    const adminUrl = request.nextUrl.clone();
    adminUrl.pathname = '/admin';
    return NextResponse.redirect(adminUrl);
  }

  if (!isAuthenticated && !isPublicRoute && !pathname.startsWith('/admin')) {
    const loginUrl = request.nextUrl.clone();
    loginUrl.pathname = '/login';
    return NextResponse.redirect(loginUrl);
  }

  if (isAuthenticated && pathname === '/login') {
    const dashUrl = request.nextUrl.clone();
    dashUrl.pathname = '/dashboard';
    return NextResponse.redirect(dashUrl);
  }

  // Server-side role guard: block secretary from owner-only routes
  const metaRole = user?.app_metadata?.role || user?.user_metadata?.role || localSession?.role;
  const isOwnerOnlyRoute =
    pathname.startsWith('/finances') ||
    pathname.startsWith('/settings') ||
    pathname.startsWith('/security');
  if (isAuthenticated && metaRole === 'secretary' && isOwnerOnlyRoute) {
    const dashUrl = request.nextUrl.clone();
    dashUrl.pathname = '/dashboard';
    return NextResponse.redirect(dashUrl);
  }

  return supabaseResponse;
}

export const config = {
  matcher: [
    '/((?!_next/static|_next/image|favicon.ico|.*\\.(?:svg|png|jpg|jpeg|gif|webp)$).*)',
  ],
};
