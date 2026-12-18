@php($admin = request()->attributes->get('admin'))
<!doctype html>
<html lang="en">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <meta name="csrf-token" content="{{ csrf_token() }}">
    <title>@yield('title', 'Overview') · Cyvora Super Admin</title>
    <link rel="stylesheet" href="{{ asset('admin.css') }}">
</head>
<body class="panel-page">
    <div class="app-shell">
        <aside class="sidebar" id="admin-sidebar">
            <a class="brand" href="{{ route('admin.dashboard') }}">
                <span class="brand-mark">C</span>
                <span class="brand-copy"><strong>CYVORA</strong><small>ADMINISTRATION</small></span>
            </a>
            <nav class="side-nav" aria-label="Administration">
                @if ($admin?->can('dashboard.view'))
                    <a class="nav-item {{ request()->routeIs('admin.dashboard') ? 'active' : '' }}" href="{{ route('admin.dashboard') }}" data-nav="overview"><span class="nav-icon" aria-hidden="true"><svg viewBox="0 0 24 24"><path d="M4 13h6V4H4v9Zm0 7h6v-4H4v4Zm10 0h6v-9h-6v9Zm0-16v4h6V4h-6Z"/></svg></span><span>Overview</span></a>
                @endif
                @if ($admin?->can('users.view') || $admin?->can('families.view') || $admin?->can('scans.view') || $admin?->can('users.delete.review'))
                    <div class="nav-section"><span>Operations</span></div>
                    @if ($admin?->can('users.view'))
                        <a class="nav-item {{ request()->routeIs('admin.users.*') ? 'active' : '' }}" href="{{ route('admin.users.index') }}"><span class="nav-icon" aria-hidden="true"><svg viewBox="0 0 24 24"><path d="M16 11c1.66 0 3-1.34 3-3s-1.34-3-3-3-3 1.34-3 3 1.34 3 3 3ZM8 11c1.66 0 3-1.34 3-3S9.66 5 8 5 5 6.34 5 8s1.34 3 3 3Zm0 2c-2.33 0-7 1.17-7 3.5V19h14v-2.5C15 14.17 10.33 13 8 13Zm8 0c-.29 0-.62.02-.97.05 1.16.84 1.97 1.97 1.97 3.45V19h6v-2.5c0-2.33-4.67-3.5-7-3.5Z"/></svg></span><span>Users</span></a>
                    @endif
                    @if ($admin?->can('families.view'))
                        <a class="nav-item {{ request()->routeIs('admin.families.*') ? 'active' : '' }}" href="{{ route('admin.families.index') }}"><span class="nav-icon" aria-hidden="true"><svg viewBox="0 0 24 24"><path d="M12 3 2 8l10 5 8-4v6h2V8l-10-5Zm-6 9v5l6 3 6-3v-5l-6 3-6-3Z"/></svg></span><span>Families</span></a>
                    @endif
                    @if ($admin?->can('scans.view'))
                        <a class="nav-item {{ request()->routeIs('admin.scans.*') ? 'active' : '' }}" href="{{ route('admin.scans.index') }}"><span class="nav-icon" aria-hidden="true"><svg viewBox="0 0 24 24"><path d="M3 5h18v2H3V5Zm0 12h18v2H3v-2Zm4-9h10v7H7V8Zm2 2v3h6v-3H9Z"/></svg></span><span>Scan history</span></a>
                        <a class="nav-item {{ request()->routeIs('admin.reports.*') ? 'active' : '' }}" href="{{ route('admin.reports.index') }}"><span class="nav-icon" aria-hidden="true"><svg viewBox="0 0 24 24"><path d="M5 3h14v18H5V3Zm3 4v2h8V7H8Zm0 4v2h8v-2H8Zm0 4v2h5v-2H8Z"/></svg></span><span>Reports</span></a>
                    @endif
                    @if ($admin?->can('users.delete.review'))
                        <a class="nav-item {{ request()->routeIs('admin.deletion-requests.*') ? 'active' : '' }}" href="{{ route('admin.deletion-requests.index') }}"><span class="nav-icon" aria-hidden="true"><svg viewBox="0 0 24 24"><path d="M9 3h6l1 2h4v2H4V5h4l1-2Zm-3 6h12l-1 12H7L6 9Zm3 2v7h2v-7H9Zm4 0v7h2v-7h-2Z"/></svg></span><span>Deletions</span></a>
                    @endif
                @endif
                @if ($admin?->can('intelligence.view') || $admin?->can('providers.view') || $admin?->can('analytics.view'))
                    <div class="nav-section"><span>Intelligence</span></div>
                    @if ($admin?->can('intelligence.view'))
                        <a class="nav-item {{ request()->routeIs('admin.intelligence.*') ? 'active' : '' }}" href="{{ route('admin.intelligence.index') }}"><span class="nav-icon" aria-hidden="true"><svg viewBox="0 0 24 24"><path d="M12 2a7 7 0 0 0-4 12.74V18h8v-3.26A7 7 0 0 0 12 2Zm-2 18h4v2h-4v-2Z"/></svg></span><span>Scam intelligence</span></a>
                    @endif
                    @if ($admin?->can('providers.view'))
                        <a class="nav-item {{ request()->routeIs('admin.providers.*') ? 'active' : '' }}" href="{{ route('admin.providers.index') }}"><span class="nav-icon" aria-hidden="true"><svg viewBox="0 0 24 24"><path d="M4 4h16v4H4V4Zm0 6h16v4H4v-4Zm0 6h16v4H4v-4Z"/></svg></span><span>AI providers</span></a>
                    @endif
                    @if ($admin?->can('analytics.view'))
                        <a class="nav-item {{ request()->routeIs('admin.usage.*') ? 'active' : '' }}" href="{{ route('admin.usage.index') }}"><span class="nav-icon" aria-hidden="true"><svg viewBox="0 0 24 24"><path d="M5 20V10h3v10H5Zm6 0V4h3v16h-3Zm6 0v-7h3v7h-3Z"/></svg></span><span>Usage analytics</span></a>
                    @endif
                @endif
                @if ($admin?->can('audit.view') || $admin?->can('admins.manage'))
                    <div class="nav-section"><span>Governance</span></div>
                    @if ($admin?->can('audit.view'))
                        <a class="nav-item {{ request()->routeIs('admin.security.*') ? 'active' : '' }}" href="{{ route('admin.security.index') }}"><span class="nav-icon" aria-hidden="true"><svg viewBox="0 0 24 24"><path d="M12 2 4 5v6c0 5.55 3.84 10.74 8 12 4.16-1.26 8-6.45 8-12V5l-8-3Zm-1 15-4-4 1.41-1.41L11 14.17l4.59-4.58L17 11l-6 6Z"/></svg></span><span>Security events</span></a>
                        <a class="nav-item {{ request()->routeIs('admin.audit.*') ? 'active' : '' }}" href="{{ route('admin.audit.index') }}"><span class="nav-icon" aria-hidden="true"><svg viewBox="0 0 24 24"><path d="M14 2H6v20h12V6l-4-4Zm1 18H8V4h5v5h5v11H15Z"/></svg></span><span>Audit log</span></a>
                    @endif
                    @if ($admin?->can('admins.manage'))
                        <a class="nav-item {{ request()->routeIs('admin.admins.*') ? 'active' : '' }}" href="{{ route('admin.admins.index') }}"><span class="nav-icon" aria-hidden="true"><svg viewBox="0 0 24 24"><path d="M12 12c2.21 0 4-1.79 4-4s-1.79-4-4-4-4 1.79-4 4 1.79 4 4 4Zm0 2c-4.42 0-8 2.24-8 5v1h16v-1c0-2.76-3.58-5-8-5Z"/></svg></span><span>Administrators</span></a>
                    @endif
                @endif
            </nav>
            <div class="sidebar-foot">
                <span class="security-dot"></span>
                <span><strong>Protected session</strong><small>MFA enforcement active</small></span>
            </div>
        </aside>
        <button class="nav-backdrop" type="button" aria-label="Close navigation" data-nav-backdrop></button>
        <div class="main-shell">
            <header class="topbar">
                <button class="nav-toggle" type="button" aria-label="Toggle navigation" aria-expanded="false" aria-controls="admin-sidebar" data-nav-toggle>☰</button>
                <form class="global-search" method="get" action="{{ route('admin.users.index') }}">
                    @if ($admin?->can('users.view'))
                        <label class="sr-only" for="global-search">Search users</label>
                        <input id="global-search" type="search" name="search" value="{{ request()->routeIs('admin.users.*') ? request('search') : '' }}" placeholder="Search users by email">
                        <button class="search-submit" type="submit">Search</button>
                    @endif
                </form>
                <details class="profile-menu">
                    <summary>
                        <span class="profile-avatar">{{ mb_strtoupper(mb_substr($admin?->email ?? 'A', 0, 1)) }}</span>
                        <span class="profile-label"><strong>{{ $admin?->email }}</strong><small>{{ $admin?->role->value }}</small></span>
                    </summary>
                    <div class="profile-popover">
                        <p>Signed in as <strong>{{ $admin?->role->value }}</strong></p>
                        <form method="post" action="{{ route('admin.logout') }}">
                            @csrf
                            <button class="button button-secondary button-wide" type="submit">Sign out</button>
                        </form>
                    </div>
                </details>
            </header>
            <main class="content">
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
            </main>
        </div>
    </div>
    <script src="{{ asset('admin.js') }}" defer></script>
</body>
</html>
