<?php

namespace Tests\Feature;

use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Http\Client\Request as ClientRequest;
use Illuminate\Support\Carbon;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Http;
use Tests\TestCase;

class AdminWebsiteFeedbackDashboardTest extends TestCase
{
    use RefreshDatabase;

    private const ADMIN_ID = '550e8400-e29b-41d4-a716-446655440000';

    protected function setUp(): void
    {
        parent::setUp();
        config([
            'app.key' => 'base64:'.base64_encode(str_repeat('b', 32)),
            'services.supabase.url' => 'https://cyvora.test',
            'services.supabase.anon_key' => 'anon-test-key',
            'services.supabase.service_role_key' => 'service-role-test-key',
            'services.supabase.timeout' => 2,
            'services.supabase.connect_timeout' => 1,
        ]);
    }

    public function test_super_admin_can_review_recent_feedback_on_dashboard(): void
    {
        $this->insertFeedback('super-secret@example.test', 'Please help with my account.');
        $this->insertSecurityReport('reporter@example.test', 'A security issue affecting the public report form.');
        $this->insertFeedback(
            'no-reply@example.test',
            'This user did not opt in to a reply.',
            '650e8400-e29b-41d4-a716-446655440001',
            null,
            false,
        );
        $this->fakeAuth('super_admin');
        $this->signIn();

        $this->get(route('admin.dashboard'))
            ->assertOk()
            ->assertSee('Recent website feedback')
            ->assertSee('Please help with my account.')
            ->assertSee('super-secret@example.test')
            ->assertSee('This user did not opt in to a reply.')
            ->assertDontSee('no-reply@example.test')
            ->assertViewHas('pendingFeedbackCount', 2)
            ->assertSee('Recent security reports')
            ->assertSee('A security issue affecting the public report form.')
            ->assertSee('reporter@example.test')
            ->assertViewHas('pendingSecurityReportCount', 1);

        Http::assertSent(fn (ClientRequest $request): bool => str_contains($request->url(), '/rest/v1/admin_audit_logs')
            && ($request->data()['action'] ?? null) === 'website.feedback.view'
            && ($request->data()['target_type'] ?? null) === 'website_feedback_submissions');
        Http::assertSent(fn (ClientRequest $request): bool => str_contains($request->url(), '/rest/v1/admin_audit_logs')
            && ($request->data()['action'] ?? null) === 'website.security_report.view'
            && ($request->data()['target_type'] ?? null) === 'website_security_reports');
    }

    public function test_non_super_admin_dashboard_does_not_expose_feedback_or_security_reports(): void
    {
        $this->insertFeedback('private@example.test', 'A private user message.');
        $this->insertSecurityReport('security-private@example.test', 'A confidential security report.');
        $this->fakeAuth('support_admin');
        $this->signIn();

        $this->get(route('admin.dashboard'))
            ->assertOk()
            ->assertDontSee('Recent website feedback')
            ->assertDontSee('private@example.test')
            ->assertDontSee('A private user message.')
            ->assertViewHas('feedback', null)
            ->assertDontSee('Recent security reports')
            ->assertDontSee('security-private@example.test')
            ->assertDontSee('A confidential security report.')
            ->assertViewHas('securityReports', null);

        Http::assertNotSent(fn (ClientRequest $request): bool => str_contains($request->url(), '/rest/v1/admin_audit_logs')
            && ($request->data()['action'] ?? null) === 'website.feedback.view');
        Http::assertNotSent(fn (ClientRequest $request): bool => str_contains($request->url(), '/rest/v1/admin_audit_logs')
            && ($request->data()['action'] ?? null) === 'website.security_report.view');
    }

    public function test_super_admin_can_review_older_feedback_pages(): void
    {
        for ($number = 1; $number <= 11; $number++) {
            $this->insertFeedback(
                'person'.$number.'@example.test',
                'Feedback item '.$number,
                sprintf('650e8400-e29b-41d4-a716-%012d', $number),
                now()->subMinutes($number),
            );
        }
        $this->fakeAuth('super_admin');
        $this->signIn();

        $this->get(route('admin.dashboard', ['page' => 2]))
            ->assertOk()
            ->assertSee('Feedback item 11')
            ->assertDontSee('Feedback item 1</p>')
            ->assertSee('Page 2 of 2');
    }

    public function test_super_admin_can_update_feedback_review_status(): void
    {
        $this->insertFeedback('super-secret@example.test', 'Please help with my account.');
        $this->insertSecurityReport('reporter@example.test', 'A security issue affecting the public report form.');
        $this->fakeAuth('super_admin');
        $this->signIn();

        $this->post(route('admin.website-feedback.status', '650e8400-e29b-41d4-a716-446655440000'), [
            'status' => 'in_review',
        ])->assertRedirect(route('admin.dashboard'))
            ->assertSessionHas('status', 'Feedback review status updated.');

        $this->assertDatabaseHas('website_feedback_submissions', [
            'id' => '650e8400-e29b-41d4-a716-446655440000',
            'status' => 'in_review',
        ]);
        Http::assertSent(fn (ClientRequest $request): bool => str_contains($request->url(), '/rest/v1/admin_audit_logs')
            && ($request->data()['action'] ?? null) === 'website.feedback.status_change'
            && ($request->data()['target_id'] ?? null) === '650e8400-e29b-41d4-a716-446655440000');

        $this->post(route('admin.website-security-reports.status', '650e8400-e29b-41d4-a716-446655440000'), [
            'status' => 'in_review',
        ])->assertRedirect(route('admin.dashboard'))
            ->assertSessionHas('status', 'Security report review status updated.');

        $this->assertDatabaseHas('website_security_reports', [
            'id' => '650e8400-e29b-41d4-a716-446655440000',
            'status' => 'in_review',
        ]);
        Http::assertSent(fn (ClientRequest $request): bool => str_contains($request->url(), '/rest/v1/admin_audit_logs')
            && ($request->data()['action'] ?? null) === 'website.security_report.status_change'
            && ($request->data()['target_id'] ?? null) === '650e8400-e29b-41d4-a716-446655440000');
    }

    public function test_non_super_admin_cannot_update_feedback_review_status(): void
    {
        $this->insertFeedback('private@example.test', 'A private user message.');
        $this->fakeAuth('support_admin');
        $this->signIn();

        $this->post(route('admin.website-feedback.status', '650e8400-e29b-41d4-a716-446655440000'), [
            'status' => 'resolved',
        ])->assertForbidden();

        $this->assertDatabaseHas('website_feedback_submissions', [
            'id' => '650e8400-e29b-41d4-a716-446655440000',
            'status' => 'received',
        ]);

        $this->insertSecurityReport('private@example.test', 'A confidential security report.');
        $this->post(route('admin.website-security-reports.status', '650e8400-e29b-41d4-a716-446655440000'), [
            'status' => 'resolved',
        ])->assertForbidden();

        $this->assertDatabaseHas('website_security_reports', [
            'id' => '650e8400-e29b-41d4-a716-446655440000',
            'status' => 'received',
        ]);
    }

    private function insertFeedback(
        string $email,
        string $message,
        string $id = '650e8400-e29b-41d4-a716-446655440000',
        ?Carbon $createdAt = null,
        bool $contactAllowed = true,
    ): void {
        DB::table('website_feedback_submissions')->insert([
            'id' => $id,
            'category' => 'feedback',
            'name' => 'Website user',
            'contact_email' => $email,
            'message' => $message,
            'contact_allowed' => $contactAllowed,
            'status' => 'received',
            'source_ip_hash' => str_repeat('a', 64),
            'created_at' => $createdAt ?? now(),
            'updated_at' => $createdAt ?? now(),
        ]);
    }

    private function insertSecurityReport(string $email, string $summary): void
    {
        DB::table('website_security_reports')->insert([
            'id' => '650e8400-e29b-41d4-a716-446655440000',
            'summary' => $summary,
            'reporter_email' => $email,
            'occurred_at' => now()->subHour(),
            'status' => 'received',
            'source_ip_hash' => str_repeat('b', 64),
            'created_at' => now(),
            'updated_at' => now(),
        ]);
    }

    private function signIn(): void
    {
        $this->post('/admin/login', [
            'email' => 'admin@example.test',
            'password' => 'correct horse battery staple',
        ])->assertRedirect(route('admin.dashboard'));
    }

    private function fakeAuth(string $role): void
    {
        $user = [
            'id' => self::ADMIN_ID,
            'email' => 'admin@example.test',
            'email_confirmed_at' => '2026-01-01T00:00:00Z',
            'app_metadata' => ['role' => $role],
            'factors' => [[
                'id' => 'factor-123',
                'factor_type' => 'totp',
                'status' => 'verified',
            ]],
        ];
        $session = [
            'access_token' => $this->tokenWithAal('aal2'),
            'refresh_token' => 'refresh-token',
            'expires_in' => 3600,
            'user' => $user,
        ];

        Http::fake(function (ClientRequest $request) use ($session, $user, $role) {
            if (str_contains($request->url(), '/auth/v1/token')) {
                return Http::response($session, 200);
            }
            if (str_contains($request->url(), '/auth/v1/user')) {
                return Http::response($user, 200);
            }
            if (str_contains($request->url(), '/rest/v1/admin_user_directory')) {
                return Http::response([[
                    'id' => $user['id'],
                    'email' => $user['email'],
                    'admin_role' => $role,
                    'is_suspended' => false,
                ]], 200, ['Content-Range' => '0-0/1']);
            }
            if (str_contains($request->url(), '/rest/v1/')) {
                if ($request->method() === 'POST') {
                    return Http::response([], 201);
                }

                return Http::response([], 200, ['Content-Range' => '0-0/0']);
            }

            return Http::response([], 200);
        });
    }

    private function tokenWithAal(string $aal): string
    {
        $payload = rtrim(strtr(base64_encode(json_encode(['aal' => $aal], JSON_THROW_ON_ERROR)), '+/', '-_'), '=');

        return 'header.'.$payload.'.signature';
    }
}
