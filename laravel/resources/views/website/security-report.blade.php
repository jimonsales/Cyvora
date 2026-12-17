@extends('website.layout')

@section('title', 'Security report')
@section('meta-description', 'Submit a responsible security report to Cyvora.')

@section('main')
    <main class="page-shell form-shell">
        <p class="eyebrow">Responsible disclosure</p>
        <h1>Report a security issue</h1>
        <p class="page-lead">
            Describe the issue without accessing, changing, or sharing another person’s data. Do not include exploit payloads that could harm others.
        </p>
        <section class="form-card" aria-label="Security report form">
            @if (session('submissionReference'))
                <div class="form-success" role="status">
                    Your report has been received. Your reference is <strong>{{ session('submissionReference') }}</strong>.
                </div>
            @endif
            @if ($errors->any())
                <div class="form-errors" role="alert">
                    <strong>Please check the form and try again.</strong>
                    <ul>
                        @foreach ($errors->all() as $error)
                            <li>{{ $error }}</li>
                        @endforeach
                    </ul>
                </div>
            @endif
            <p>Provide enough detail for us to understand and investigate the issue. Submission does not authorize testing beyond systems you own or are explicitly authorized to assess.</p>
            <form method="post" action="{{ route('site.security-report.store') }}">
                @csrf
                <div class="field">
                    <label for="summary">Issue summary</label>
                    <textarea id="summary" name="summary" maxlength="5000" minlength="10" required>{{ old('summary') }}</textarea>
                    <small>10 to 5,000 characters. Do not include secrets or other users’ personal data.</small>
                </div>
                <div class="field">
                    <label for="reporterEmail">Email address <span>(optional)</span></label>
                    <input id="reporterEmail" name="reporterEmail" type="email" autocomplete="email" maxlength="254" value="{{ old('reporterEmail') }}">
                </div>
                <div class="field">
                    <label for="occurredAt">When did you notice it? <span>(optional)</span></label>
                    <input id="occurredAt" name="occurredAt" type="datetime-local" value="{{ old('occurredAt') }}">
                </div>
                <button class="button" type="submit">Submit security report</button>
            </form>
        </section>
    </main>
@endsection
