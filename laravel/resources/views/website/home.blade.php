@extends('website.layout')

@section('title', 'Official Cyvora App Website')
@section('meta-description', 'Discover Cyvora, the Android app for scam awareness, suspicious message and link analysis, optional device safety checks, and family protection.')

@section('main')
    <main class="page-shell">
        <section class="hero">
            <div class="hero-grid">
                <div>
                    <p class="eyebrow">The official Cyvora app website</p>
                    <h1>More confidence when something online feels wrong.</h1>
                    <p class="hero-copy">
                        Cyvora is an Android digital-safety app that helps you assess suspicious messages and links,
                        understand potential risks, and choose a safer next step.
                    </p>
                    <div class="actions">
                        <a class="button" href="{{ route('site.download.apk') }}">Download Android APK</a>
                        <a class="button" href="#app-features">Explore app features</a>
                        <a class="button button-secondary" href="{{ route('legal.privacy') }}">Privacy Policy</a>
                    </div>
                    <p class="page-lead hero-disclaimer">
                        Analysis is a helpful signal, not a guarantee. Always verify important requests independently.
                    </p>
                </div>
                <aside class="hero-visual" aria-label="Cyvora security and privacy">
                    <svg viewBox="0 0 120 132" fill="none" aria-hidden="true">
                        <path d="M60 7 105 24v34c0 29-19 51-45 66C34 109 15 87 15 58V24L60 7Z" fill="#fff" stroke="#0C7169" stroke-width="5"/>
                        <path d="m39 64 14 14 29-31" stroke="#0C7169" stroke-linecap="round" stroke-linejoin="round" stroke-width="7"/>
                    </svg>
                    <div>
                        <strong>Your security. Your privacy. Your control.</strong>
                        <p>Optional tools and clear choices, with device permissions controlled by you.</p>
                    </div>
                </aside>
            </div>
        </section>

        <section class="section" id="app-features">
            <p class="eyebrow">Inside the Cyvora app</p>
            <h2>Practical tools for everyday digital safety.</h2>
            <p class="section-intro">
                Cyvora brings scam-awareness tools and account safety information together in one Android app.
                Specific features may depend on your permissions, account, backend configuration, and availability.
            </p>
            <div class="feature-grid">
                <article class="card feature-card">
                    <span class="feature-label">Message and link checks</span>
                    <h3>Quick Scan</h3>
                    <p>Paste or share suspicious text or a link to review potential scam signals and receive an analysis to help guide your next step.</p>
                </article>
                <article class="card feature-card">
                    <span class="feature-label">Device safety signals</span>
                    <h3>Full Scan</h3>
                    <p>Review selected installed-app permission signals, available notification and caller metadata, and recent scan history. This is not an antivirus scan and does not inspect other apps’ code.</p>
                </article>
                <article class="card feature-card">
                    <span class="feature-label">Your security overview</span>
                    <h3>Dashboard, alerts, and history</h3>
                    <p>See your security overview, recent scans, and alerts in the app. What appears depends on the services and data available to your account.</p>
                </article>
                <article class="card feature-card">
                    <span class="feature-label">People you choose</span>
                    <h3>Family protection</h3>
                    <p>Create or join a family circle and manage membership. Only approved family information is shared; location monitoring is not available.</p>
                </article>
            </div>
        </section>

        <section class="section" id="how-it-helps">
            <p class="eyebrow">A clearer next step</p>
            <h2>Pause. Review. Decide.</h2>
            <p class="section-intro">
                Cyvora supports informed decisions; it cannot guarantee that a message, link, caller, or person is safe.
                Use analysis as one input and verify important details independently.
            </p>
            <div class="step-list">
                <article class="step-card">
                    <h3>Share only what you choose</h3>
                    <p>Paste or share the suspicious content you want checked. Avoid submitting passwords, verification codes, financial credentials, or information you are not authorized to share.</p>
                </article>
                <article class="step-card">
                    <h3>Review the risk signals</h3>
                    <p>Read the results and explanations carefully. Automated analysis may be inaccurate, incomplete, or unavailable.</p>
                </article>
                <article class="step-card">
                    <h3>Verify before taking action</h3>
                    <p>Contact people or organizations through a trusted channel before sending money, sharing data, or acting on an urgent request.</p>
                </article>
            </div>
        </section>

        <section class="section" id="privacy">
            <p class="eyebrow">Designed for informed choices</p>
            <h2>Permissions stay in your hands.</h2>
            <p class="section-intro">
                Background safety tools are optional. Android will ask you to grant the required permissions or roles,
                and you can manage them in your device settings.
            </p>
            <div class="feature-grid">
                <article class="card">
                    <h3>Notification checks are opt-in</h3>
                    <p>When enabled, Cyvora checks new notification text made available by Android. It does not read your inbox or message history.</p>
                </article>
                <article class="card">
                    <h3>Call screening is opt-in</h3>
                    <p>If you choose Cyvora for call screening and grant Contacts access, it checks caller metadata. It does not listen to call audio or VoIP calls.</p>
                </article>
            </div>
            <div class="note-card privacy-note">
                Browser and email text is analyzed only when you explicitly paste or share it into Cyvora. Review the
                <a href="{{ route('legal.privacy') }}">Privacy Policy</a> for information about data handling.
            </div>
        </section>

        <section class="section">
            <p class="eyebrow">Questions or feedback?</p>
            <h2>We’re listening.</h2>
            <p class="section-intro">
                Send product feedback, report a bug, ask a privacy question, or make a responsible security report.
                Please do not include passwords, payment details, or other sensitive information in public forms.
            </p>
            <div class="actions">
                <a class="button" href="{{ route('site.feedback') }}">Send feedback</a>
                <a class="button button-secondary" href="{{ route('site.security-report') }}">Report a security issue</a>
                <a class="button button-secondary" href="{{ route('legal.terms') }}">Terms of Service</a>
            </div>
        </section>
    </main>
@endsection
