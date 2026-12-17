@extends('website.layout')

@section('robots', 'noindex, nofollow')

@section('main')
    <main class="page-shell legal-shell">
        @unless ($__env->hasSection('approved'))
            <aside class="draft-notice" role="note">
                <strong>Draft — not approved for publication.</strong>
                This page is not legal advice. Confirm all statements and obtain appropriate legal review before publishing or relying on it.
            </aside>
        @endunless
        @if ($__env->hasSection('approved'))
            <p class="eyebrow">Cyvora · Legal</p>
        @else
            <p class="eyebrow">Cyvora · Legal draft</p>
        @endif
        <h1>@yield('heading')</h1>
        <p class="policy-summary">@yield('summary')</p>
        <p class="policy-version">@yield('version', 'Version: Draft 0.1 · Effective date: Not set')</p>
        <article class="legal-content">
            @yield('content')
        </article>
        @unless ($__env->hasSection('approved'))
            <p class="page-lead legal-footnote">
                This draft is provided for review only. Confirm that its provisions match Cyvora’s actual product, operations, and data practices before publication.
            </p>
        @endunless
    </main>
@endsection
