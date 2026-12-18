<?php

namespace App\Http\Controllers;

use App\Services\PublicSubmissionService;
use Illuminate\Http\RedirectResponse;
use Illuminate\Http\Request;
use Symfony\Component\HttpFoundation\BinaryFileResponse;
use Illuminate\View\View;

class PublicWebsiteController extends Controller
{
    public function home(): View
    {
        return view('website.home');
    }

    public function downloadApk(): BinaryFileResponse
    {
        $apk = public_path('downloads/cyvora-1.0.26.apk');
        abort_unless(is_file($apk), 404, 'Cyvora APK is unavailable.');

        return response()->download(
            $apk,
            'Cyvora-1.0.26.apk',
            [
                'Content-Type' => 'application/vnd.android.package-archive',
                'Cache-Control' => 'no-store, public',
            ],
        );
    }

    public function feedback(): View
    {
        return view('website.feedback');
    }

    public function submitFeedback(Request $request, PublicSubmissionService $submissions): RedirectResponse
    {
        $request->merge([
            'message' => is_string($request->input('message')) ? trim($request->input('message')) : $request->input('message'),
            'contactEmail' => is_string($request->input('contactEmail'))
                ? trim($request->input('contactEmail'))
                : $request->input('contactEmail'),
        ]);
        $validated = $request->validate([
            'category' => ['required', 'in:bug,feedback,privacy,accessibility,other'],
            'message' => ['required', 'string', 'min:10', 'max:5000'],
            'contactAllowed' => ['nullable', 'boolean'],
            'contactEmail' => ['nullable', 'required_if:contactAllowed,1', 'email', 'max:254'],
        ]);

        $id = $submissions->storeFeedback($request, $validated);

        return redirect()->route('site.feedback')->with('submissionReference', $id);
    }

    public function securityReport(): View
    {
        return view('website.security-report');
    }

    public function submitSecurityReport(Request $request, PublicSubmissionService $submissions): RedirectResponse
    {
        $request->merge([
            'summary' => is_string($request->input('summary')) ? trim($request->input('summary')) : $request->input('summary'),
            'reporterEmail' => is_string($request->input('reporterEmail'))
                ? trim($request->input('reporterEmail'))
                : $request->input('reporterEmail'),
        ]);
        $validated = $request->validate([
            'summary' => ['required', 'string', 'min:10', 'max:5000'],
            'reporterEmail' => ['nullable', 'email', 'max:254'],
            'occurredAt' => ['nullable', 'date'],
        ]);

        $id = $submissions->storeSecurityReport($request, $validated);

        return redirect()->route('site.security-report')->with('submissionReference', $id);
    }
}
