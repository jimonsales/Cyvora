<?php

namespace App\Http\Controllers\Admin;

use App\Admin\AdminIdentity;
use App\Exceptions\SupabaseConfigurationException;
use App\Exceptions\SupabaseRequestException;
use App\Exceptions\SupabaseUnavailableException;
use App\Http\Controllers\Controller;
use App\Services\AdminAuditLogger;
use App\Services\SupabaseAdminRepository;
use Illuminate\Http\RedirectResponse;
use Illuminate\Http\Request;
use Illuminate\Http\Response;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Str;
use Illuminate\View\View;

class DashboardController extends Controller
{
    public function updateFeedbackStatus(
        Request $request,
        string $submissionId,
        AdminAuditLogger $audit,
    ): RedirectResponse {
        abort_unless(Str::isUuid($submissionId), 404);
        $validated = $request->validate([
            'status' => ['required', 'in:received,in_review,resolved'],
        ]);
        $admin = $request->attributes->get('admin');
        if (! $admin instanceof AdminIdentity) {
            abort(403);
        }

        $submission = DB::table('website_feedback_submissions')
            ->where('id', $submissionId)
            ->first(['status']);
        abort_if($submission === null, 404);

        DB::table('website_feedback_submissions')
            ->where('id', $submissionId)
            ->update([
                'status' => $validated['status'],
                'updated_at' => now(),
            ]);

        $audit->record(
            $request,
            $admin,
            'website.feedback.status_change',
            'website_feedback_submission',
            $submissionId,
            'succeeded',
            [
                'previous_status' => $submission->status,
                'new_status' => $validated['status'],
            ],
        );

        return redirect()->route('admin.dashboard')->with('status', 'Feedback review status updated.');
    }

    public function updateSecurityReportStatus(
        Request $request,
        string $submissionId,
        AdminAuditLogger $audit,
    ): RedirectResponse {
        abort_unless(Str::isUuid($submissionId), 404);
        $validated = $request->validate([
            'status' => ['required', 'in:received,in_review,resolved'],
        ]);
        $admin = $request->attributes->get('admin');
        if (! $admin instanceof AdminIdentity) {
            abort(403);
        }

        $report = DB::table('website_security_reports')
            ->where('id', $submissionId)
            ->first(['status']);
        abort_if($report === null, 404);

        DB::table('website_security_reports')
            ->where('id', $submissionId)
            ->update([
                'status' => $validated['status'],
                'updated_at' => now(),
            ]);

        $audit->record(
            $request,
            $admin,
            'website.security_report.status_change',
            'website_security_report',
            $submissionId,
            'succeeded',
            [
                'previous_status' => $report->status,
                'new_status' => $validated['status'],
            ],
        );

        return redirect()->route('admin.dashboard')->with('status', 'Security report review status updated.');
    }

    public function __invoke(
        Request $request,
        SupabaseAdminRepository $repository,
        AdminAuditLogger $audit,
    ): View|Response {
        $filters = $request->validate(['days' => ['nullable', 'integer', 'in:7,30,90']]);
        $days = (int) ($filters['days'] ?? 30);
        $admin = $request->attributes->get('admin');

        try {
            $dashboard = $repository->overview(
                $days,
                $admin instanceof AdminIdentity && $admin->can('audit.view'),
            );
            $canReviewFeedback = $admin instanceof AdminIdentity && $admin->can('feedback.view');
            $feedback = $canReviewFeedback
                ? DB::table('website_feedback_submissions')
                    ->orderByDesc('created_at')
                    ->paginate(10, [
                        'id',
                        'category',
                        'name',
                        'contact_email',
                        'subject',
                        'message',
                        'contact_allowed',
                        'status',
                        'created_at',
                    ])
                    ->withQueryString()
                : null;
            $pendingFeedbackCount = $canReviewFeedback
                ? DB::table('website_feedback_submissions')->where('status', 'received')->count()
                : null;

            $canReviewSecurityReports = $admin instanceof AdminIdentity && $admin->can('security_reports.view');
            $securityReports = $canReviewSecurityReports
                ? DB::table('website_security_reports')
                    ->orderByDesc('created_at')
                    ->paginate(10, [
                        'id',
                        'summary',
                        'reporter_email',
                        'occurred_at',
                        'status',
                        'created_at',
                    ], 'security_reports_page')
                    ->withQueryString()
                : null;
            $pendingSecurityReportCount = $canReviewSecurityReports
                ? DB::table('website_security_reports')->where('status', 'received')->count()
                : null;

            if ($canReviewFeedback) {
                $audit->record(
                    $request,
                    $admin,
                    'website.feedback.view',
                    'website_feedback_submissions',
                    null,
                    'succeeded',
                    ['pending_count' => $pendingFeedbackCount],
                );
            }

            if ($canReviewSecurityReports) {
                $audit->record(
                    $request,
                    $admin,
                    'website.security_report.view',
                    'website_security_reports',
                    null,
                    'succeeded',
                    ['pending_count' => $pendingSecurityReportCount],
                );
            }

            return response()->view('admin.dashboard', [
                'dashboard' => $dashboard,
                'feedback' => $feedback,
                'pendingFeedbackCount' => $pendingFeedbackCount,
                'securityReports' => $securityReports,
                'pendingSecurityReportCount' => $pendingSecurityReportCount,
                'dataError' => null,
            ]);
        } catch (SupabaseConfigurationException|SupabaseRequestException|SupabaseUnavailableException) {
            return response()->view('admin.dashboard', [
                'dashboard' => null,
                'feedback' => null,
                'pendingFeedbackCount' => null,
                'securityReports' => null,
                'pendingSecurityReportCount' => null,
                'dataError' => 'Live dashboard data is unavailable. Verify that the server-side Supabase keys are configured and the Super Admin migrations are applied.',
            ], 503);
        }
    }
}
