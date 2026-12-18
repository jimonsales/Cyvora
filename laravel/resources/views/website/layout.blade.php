<!doctype html>
<html lang="en">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <meta name="robots" content="@yield('robots', 'index, follow')">
    <meta name="description" content="@yield('meta-description', 'The official Cyvora website: learn about the Android app for scam awareness, message analysis, and digital safety.')">
    <title>@yield('title', 'Official App Website') · Cyvora</title>
    <style>
        :root {
            color-scheme: light;
            font-family: Inter, ui-sans-serif, system-ui, -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif;
            color: #17212b;
            background: #f4f7f8;
            font-synthesis: none;
            text-rendering: optimizeLegibility;
        }
        * { box-sizing: border-box; }
        html { scroll-behavior: smooth; }
        body { margin: 0; }
        a { color: #086b67; }
        button, input, select, textarea { font: inherit; }
        :focus-visible { outline: 3px solid rgb(8 107 103 / 35%); outline-offset: 3px; }
        .site-header {
            align-items: center;
            background: #fff;
            border-bottom: 1px solid #dfe7e8;
            display: flex;
            justify-content: space-between;
            padding: 18px max(24px, calc((100% - 1120px) / 2));
        }
        .brand { color: #143b3a; font-size: 19px; font-weight: 800; letter-spacing: .08em; text-decoration: none; }
        .site-nav { display: flex; flex-wrap: wrap; gap: 20px; }
        .site-nav a { color: #315451; font-size: 14px; font-weight: 650; text-decoration: none; }
        .site-nav a:hover { text-decoration: underline; text-underline-offset: 4px; }
        .page-shell { margin: 48px auto; max-width: 1120px; padding: 0 24px; }
        .hero {
            background:
                radial-gradient(ellipse at 86% 16%, rgb(33 147 130 / 19%), transparent 34%),
                linear-gradient(135deg, #fff 0%, #eff8f6 100%);
            border: 1px solid #dceae7;
            border-radius: 24px;
            padding: clamp(32px, 7vw, 76px);
        }
        .hero-grid { align-items: center; display: grid; gap: 42px; grid-template-columns: minmax(0, 1.4fr) minmax(220px, .6fr); }
        .hero-visual {
            background: linear-gradient(155deg, #e0f3ef, #c8e8e2);
            border: 1px solid #c1e1dc;
            border-radius: 24px;
            color: #155750;
            display: grid;
            justify-items: center;
            min-height: 270px;
            padding: 28px;
            text-align: center;
        }
        .hero-visual svg { height: 110px; margin: auto; width: 110px; }
        .hero-visual strong { color: #164a46; display: block; font-size: 15px; margin-top: 16px; }
        .hero-visual p { color: #486964; font-size: 13px; line-height: 1.6; margin: 6px 0 0; }
        .eyebrow { color: #287c73; font-size: 12px; font-weight: 750; letter-spacing: .12em; text-transform: uppercase; }
        h1 { color: #143b3a; font-size: clamp(38px, 7vw, 64px); letter-spacing: -.05em; line-height: 1.04; margin: 14px 0 18px; max-width: 760px; }
        h2 { color: #183f3d; font-size: clamp(25px, 4vw, 34px); letter-spacing: -.03em; margin: 0 0 14px; }
        h3 { color: #183f3d; font-size: 18px; margin: 0 0 8px; }
        .hero-copy { color: #50636a; font-size: clamp(17px, 2.4vw, 20px); line-height: 1.7; margin: 0; max-width: 680px; }
        .page-lead { color: #51616d; font-size: 16px; line-height: 1.7; margin: 0 0 24px; }
        .hero-disclaimer { font-size: 13px; margin: 18px 0 0; }
        .actions { display: flex; flex-wrap: wrap; gap: 12px; margin-top: 28px; }
        .button {
            align-items: center;
            background: #0c7169;
            border: 1px solid #0c7169;
            border-radius: 10px;
            color: #fff;
            display: inline-flex;
            font-size: 14px;
            font-weight: 700;
            justify-content: center;
            min-height: 46px;
            padding: 0 18px;
            text-decoration: none;
        }
        .button:hover { background: #095c56; }
        .button-secondary { background: #fff; color: #145a55; }
        .button-secondary:hover { background: #edf7f5; }
        .section { margin-top: 64px; }
        .section-intro { color: #5b6b72; line-height: 1.7; margin: 0 0 24px; max-width: 720px; }
        .card-grid { display: grid; gap: 18px; grid-template-columns: repeat(3, minmax(0, 1fr)); }
        .feature-grid { display: grid; gap: 18px; grid-template-columns: repeat(2, minmax(0, 1fr)); }
        .feature-card { min-height: 190px; }
        .feature-label { color: #287c73; display: block; font-size: 11px; font-weight: 750; letter-spacing: .1em; margin-bottom: 12px; text-transform: uppercase; }
        .note-card { background: #eaf5f2; border: 1px solid #d2e8e3; border-radius: 14px; color: #355550; line-height: 1.7; padding: 18px 20px; }
        .privacy-note { margin-top: 18px; }
        .step-list { counter-reset: steps; display: grid; gap: 16px; grid-template-columns: repeat(3, minmax(0, 1fr)); }
        .step-card { background: #fff; border: 1px solid #e1e8e9; border-radius: 16px; padding: 22px; }
        .step-card::before {
            align-items: center;
            background: #e4f3ef;
            border-radius: 50%;
            color: #0c7169;
            content: counter(steps);
            counter-increment: steps;
            display: flex;
            font-size: 13px;
            font-weight: 800;
            height: 32px;
            justify-content: center;
            margin-bottom: 18px;
            width: 32px;
        }
        .step-card p, .faq-item p { color: #52636a; line-height: 1.7; margin: 0; }
        .faq-grid { display: grid; gap: 12px; grid-template-columns: repeat(2, minmax(0, 1fr)); }
        .faq-item { background: #fff; border: 1px solid #e1e8e9; border-radius: 12px; padding: 18px; }
        .faq-item h3 { font-size: 16px; }
        .card {
            background: #fff;
            border: 1px solid #e1e8e9;
            border-radius: 16px;
            padding: 24px;
        }
        .card p { color: #52636a; line-height: 1.7; margin: 0; }
        .form-shell { margin: 0 auto; max-width: 760px; }
        .form-card {
            background: #fff;
            border: 1px solid #e1e8e9;
            border-radius: 16px;
            box-shadow: 0 12px 36px rgb(26 56 65 / 6%);
            padding: clamp(22px, 5vw, 42px);
        }
        .form-card > p { color: #51616d; line-height: 1.7; }
        .field { display: grid; gap: 8px; margin-top: 18px; }
        .field label, .check-row { color: #2e454b; font-size: 14px; font-weight: 650; }
        .field input, .field select, .field textarea {
            background: #fff;
            border: 1px solid #ccd8d9;
            border-radius: 9px;
            color: #17212b;
            min-height: 46px;
            padding: 10px 12px;
            width: 100%;
        }
        .field textarea { min-height: 170px; resize: vertical; }
        .field small { color: #617177; font-size: 12px; font-weight: 400; }
        .check-row { align-items: flex-start; display: flex; gap: 10px; line-height: 1.55; margin-top: 18px; }
        .check-row input { accent-color: #0c7169; height: 17px; margin: 2px 0 0; width: 17px; }
        .form-errors, .form-success, .draft-notice {
            border-radius: 10px;
            line-height: 1.6;
            margin: 0 0 20px;
            padding: 14px 16px;
        }
        .form-errors { background: #fff0ef; border: 1px solid #edc0bc; color: #7d2721; }
        .form-success { background: #eaf7f0; border: 1px solid #b5dfc8; color: #205a3a; }
        .draft-notice { background: #fff4d8; border: 1px solid #e8c76f; color: #553d08; }
        .policy-summary { color: #51616d; font-size: 18px; line-height: 1.65; margin: 0 0 24px; }
        .policy-version { color: #607079; font-size: 13px; margin: 0 0 24px; }
        .form-errors ul { margin: 8px 0 0; padding-left: 20px; }
        .form-card .button { cursor: pointer; margin-top: 22px; }
        .legal-content {
            background: #fff;
            border: 1px solid #e1e8e9;
            border-radius: 16px;
            box-shadow: 0 12px 36px rgb(26 56 65 / 6%);
            padding: clamp(22px, 5vw, 42px);
        }
        .legal-shell { max-width: 820px; }
        .legal-footnote { font-size: 13px; margin-top: 24px; }
        .legal-content h2 { font-size: 21px; margin: 30px 0 10px; }
        .legal-content h2:first-child { margin-top: 0; }
        .legal-content p, .legal-content li { color: #3e4d56; font-size: 15px; line-height: 1.75; }
        .legal-content ul { padding-left: 22px; }
        .placeholder { background: #fff1ce; border-radius: 4px; color: #583d00; padding: 1px 4px; }
        .version { color: #607079; font-size: 13px; margin: 0 0 24px; }
        .site-footer {
            border-top: 1px solid #dfe7e8;
            color: #607079;
            font-size: 13px;
            line-height: 1.7;
            margin-top: 64px;
            padding: 24px max(24px, calc((100% - 1120px) / 2)) 32px;
        }
        .footer-links { display: flex; flex-wrap: wrap; gap: 18px; margin-top: 12px; }
        .footer-links a { color: #315451; }
        @media (max-width: 760px) {
            .site-header { align-items: flex-start; flex-direction: column; gap: 14px; padding: 16px 20px; }
            .site-nav { gap: 14px; }
            .page-shell { margin-top: 28px; padding: 0 16px; }
            .card-grid { grid-template-columns: 1fr; }
            .feature-grid, .step-list, .faq-grid { grid-template-columns: 1fr; }
            .hero-grid { grid-template-columns: 1fr; }
            .hero-visual { min-height: 220px; }
            .section { margin-top: 44px; }
            .site-footer { margin-top: 44px; padding: 22px 20px; }
        }
    </style>
</head>
<body>
    <header class="site-header">
        <a class="brand" href="{{ route('site.home') }}">CYVORA</a>
        <nav class="site-nav" aria-label="Main navigation">
            <a href="{{ route('site.home') }}#app-features">App features</a>
            <a href="{{ route('site.home') }}#how-it-helps">How it helps</a>
            <a href="{{ route('site.download.apk') }}">Download APK</a>
            <a href="{{ route('site.feedback') }}">Feedback</a>
            <a href="{{ route('site.security-report') }}">Security</a>
            <a href="{{ route('legal.terms') }}">Terms</a>
            <a href="{{ route('legal.privacy') }}">Privacy</a>
        </nav>
    </header>
    @yield('main')
    <footer class="site-footer">
        <div>Cyvora is designed to help people make more informed decisions online. Automated analysis can be wrong; independently verify important information.</div>
        <nav class="footer-links" aria-label="Footer navigation">
            <a href="{{ route('site.feedback') }}">Send feedback</a>
            <a href="{{ route('site.security-report') }}">Report a security issue</a>
            <a href="{{ route('legal.terms') }}">Terms of Service</a>
            <a href="{{ route('legal.privacy') }}">Privacy Policy</a>
        </nav>
    </footer>
</body>
</html>
