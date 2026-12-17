@extends('website.layout')

@section('title', 'Feedback')
@section('meta-description', 'Send Cyvora product feedback or report an issue.')

@section('main')
    <main class="page-shell form-shell">
        <p class="eyebrow">Help us improve</p>
        <h1>Send feedback</h1>
        <p class="page-lead">
            Share a suggestion, report a bug, or ask a privacy or accessibility question.
        </p>
        <section class="form-card" aria-label="Feedback form">
            @if (session('submissionReference'))
                <div class="form-success" role="status">
                    Thanks for your feedback. Your reference is <strong>{{ session('submissionReference') }}</strong>.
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
            <p>Tell us what happened or what you would like to see. Please do not include passwords, payment details, or sensitive personal information.</p>
            <form method="post" action="{{ route('site.feedback.store') }}">
                @csrf
                <div class="field">
                    <label for="category">Type of feedback</label>
                    <select id="category" name="category" required>
                        @foreach (['feedback' => 'Product feedback', 'bug' => 'Report a bug', 'privacy' => 'Privacy question', 'accessibility' => 'Accessibility', 'other' => 'Other'] as $value => $label)
                            <option value="{{ $value }}" @selected(old('category', 'feedback') === $value)>{{ $label }}</option>
                        @endforeach
                    </select>
                </div>
                <div class="field">
                    <label for="message">Message</label>
                    <textarea id="message" name="message" maxlength="5000" minlength="10" required>{{ old('message') }}</textarea>
                    <small>10 to 5,000 characters.</small>
                </div>
                <label class="check-row" for="contactAllowed">
                    <input id="contactAllowed" name="contactAllowed" type="checkbox" value="1" @checked(old('contactAllowed'))>
                    <span>It’s okay to contact me about this feedback.</span>
                </label>
                <div class="field">
                    <label for="contactEmail">Email address <span>(only used if you consent to a reply)</span></label>
                    <input id="contactEmail" name="contactEmail" type="email" autocomplete="email" maxlength="254" value="{{ old('contactEmail') }}">
                </div>
                <button class="button" type="submit">Submit feedback</button>
            </form>
        </section>
    </main>
@endsection
