@extends('website.layout')

@section('title', 'Please try again later')

@section('main')
    <main class="page-shell form-shell">
        <section class="form-card">
            <p class="eyebrow">Submission limit reached</p>
            <h1>Please try again later.</h1>
            <p class="page-lead">{{ $message }}</p>
            <a class="button button-secondary" href="{{ url()->previous() }}">Go back</a>
        </section>
    </main>
@endsection
