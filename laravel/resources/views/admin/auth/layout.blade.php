<!doctype html>
<html lang="en">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <meta name="csrf-token" content="{{ csrf_token() }}">
    <title>@yield('title', 'Admin access') · Cyvora</title>
    <link rel="stylesheet" href="{{ asset('admin.css') }}">
</head>
<body class="auth-page">
    <main class="auth-shell">
        <section class="auth-visual" aria-label="Cyvora administration">
            <a class="brand brand-auth brand-on-dark" href="{{ route('admin.login') }}">
                <span class="brand-mark">C</span>
                <span class="brand-copy"><strong>CYVORA</strong><small>ADMINISTRATION</small></span>
            </a>
            <div class="auth-visual-copy">
                <span class="auth-kicker">Privileged workspace</span>
                <h2>Protect users.<br>Manage with confidence.</h2>
                <p>Server-authorized tools for account, family, intelligence, and security operations.</p>
            </div>
            <div class="auth-security"><span class="security-dot"></span><span>Encrypted session</span><small>Role-based access · MFA verification</small></div>
        </section>
        <section class="auth-card">
            @if (session('status'))
                <div class="notice notice-success" role="status">{{ session('status') }}</div>
            @endif
            @if ($errors->any())
                <div class="notice notice-error" role="alert">
                    <ul>
                        @foreach ($errors->all() as $error)
                            <li>{{ $error }}</li>
                        @endforeach
                    </ul>
                </div>
            @endif
            @yield('content')
        </section>
    </main>
</body>
</html>
