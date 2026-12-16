<?php

namespace Tests\Feature;

use App\Models\User;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Str;
use Tests\TestCase;

class MobileAppApiTest extends TestCase
{
    use RefreshDatabase;

    protected function setUp(): void
    {
        parent::setUp();
        config()->set('cyvora.local_mobile_demo_auth', true);
    }

    public function test_dashboard_profile_and_preferences_use_the_authenticated_local_account(): void
    {
        $user = User::factory()->create([
            'name' => 'Taylor Reed',
            'email' => 'taylor@example.test',
        ]);
        $token = $this->tokenFor($user);

        $this->postJson('/api/mobile/app', ['action' => 'get_dashboard'], $this->auth($token))
            ->assertOk()
            ->assertJsonPath('profile.user_id', (string) $user->id)
            ->assertJsonPath('profile.first_name', 'Taylor')
            ->assertJsonPath('profile.last_name', 'Reed')
            ->assertJsonPath('settings.share_scan_results', false)
            ->assertJsonPath('scans', [])
            ->assertJsonPath('alerts', []);

        $this->postJson('/api/mobile/app', [
            'action' => 'update_profile',
            'firstName' => 'Alex',
            'lastName' => 'Morgan',
        ], $this->auth($token))->assertOk();

        $this->postJson('/api/mobile/app', [
            'action' => 'update_privacy',
            'name' => 'share_scan_results',
            'enabled' => true,
        ], $this->auth($token))->assertOk();
        $this->postJson('/api/mobile/app', [
            'action' => 'update_privacy',
            'name' => 'push_notifications_enabled',
            'enabled' => true,
        ], $this->auth($token))->assertOk();

        $this->postJson('/api/mobile/app', ['action' => 'get_dashboard'], $this->auth($token))
            ->assertOk()
            ->assertJsonPath('profile.first_name', 'Alex')
            ->assertJsonPath('profile.last_name', 'Morgan')
            ->assertJsonPath('settings.share_scan_results', true)
            ->assertJsonPath('settings.push_notifications_enabled', true);
        $this->assertSame('Alex Morgan', $user->fresh()->name);
    }

    public function test_quick_scan_persists_private_results_for_dashboard_history_and_report(): void
    {
        $user = User::factory()->create();
        $token = $this->tokenFor($user);
        $input = 'URGENT: your account is locked. Send your password now.';

        $scan = $this->postJson('/api/mobile/app', [
            'action' => 'quick_scan',
            'type' => 'message',
            'input' => $input,
            'useAi' => false,
        ], $this->auth($token))->assertOk()
            ->assertJsonPath('classification', 'SCAM')
            ->assertJsonPath('risk_level', 'HIGH')
            ->assertJsonPath('confidence', null);

        $scanId = $scan->json('scan_id');
        $this->assertDatabaseHas('scan_records', [
            'id' => $scanId,
            'user_id' => $user->id,
            'risk_level' => 'high',
        ]);
        $this->assertDatabaseHas('scans', [
            'id' => $scanId,
            'user_id' => $user->id,
            'status' => 'COMPLETED',
            'risk_level' => 'HIGH',
            'target_reference' => null,
        ]);

        $this->postJson('/api/mobile/app', ['action' => 'get_scan_history'], $this->auth($token))
            ->assertOk()
            ->assertJsonPath('scans.0.id', $scanId)
            ->assertJsonPath('scans.0.risk_level', 'high');
        $this->postJson('/api/mobile/app', [
            'action' => 'get_scan_result',
            'scanId' => $scanId,
        ], $this->auth($token))->assertOk()
            ->assertJsonPath('scan_id', $scanId)
            ->assertJsonPath('classification', 'SCAM')
            ->assertJsonPath('recommendations.0', 'Do not reply, click, share codes, or send money until you verify through a contact method you already trust.');
        $this->postJson('/api/mobile/app', ['action' => 'get_dashboard'], $this->auth($token))
            ->assertOk()
            ->assertJsonPath('scans.0.id', $scanId)
            ->assertJsonPath('scans.0.risk_score', null);

        $this->assertStringNotContainsString($input, json_encode(DB::table('scan_records')->where('id', $scanId)->first()));
    }

    public function test_quick_scan_rejects_empty_content_after_trimming(): void
    {
        $user = User::factory()->create();
        $token = $this->tokenFor($user);

        $this->postJson('/api/mobile/app', [
            'action' => 'quick_scan',
            'type' => 'message',
            'input' => '   ',
        ], $this->auth($token))
            ->assertUnprocessable()
            ->assertJsonValidationErrors('input');

        $this->assertDatabaseCount('scan_records', 0);
    }

    public function test_security_scan_reports_are_saved_and_private_to_the_signed_in_account(): void
    {
        $user = User::factory()->create();
        $otherUser = User::factory()->create();
        $token = $this->tokenFor($user);
        $otherToken = $this->tokenFor($otherUser);
        $report = [
            'mode' => 'Full scan',
            'riskLevel' => 'REVIEW',
            'checks' => [[
                'id' => 'scan-history',
                'title' => 'Recent scan history',
                'status' => 'WARNING',
                'details' => '1 recent scan was classified as high risk.',
                'recommendation' => 'Review the saved scan reports.',
            ]],
            'completedAt' => '2026-12-14T01:00:00Z',
        ];

        $saved = $this->postJson('/api/mobile/app', [
            'action' => 'save_security_scan',
            ...$report,
        ], $this->auth($token))->assertCreated()
            ->assertJsonStructure(['id']);
        $reportId = $saved->json('id');

        $this->assertDatabaseHas('security_scan_reports', [
            'id' => $reportId,
            'user_id' => $user->id,
            'mode' => 'Full scan',
            'risk_level' => 'REVIEW',
        ]);
        $this->postJson('/api/mobile/app', ['action' => 'get_security_scan_history'], $this->auth($token))
            ->assertOk()
            ->assertJsonPath('reports.0.id', $reportId)
            ->assertJsonPath('reports.0.checks.0.title', 'Recent scan history');
        $this->postJson('/api/mobile/app', ['action' => 'get_security_scan_history'], $this->auth($otherToken))
            ->assertOk()
            ->assertJsonCount(0, 'reports');
    }

    public function test_full_scan_report_accepts_the_maximum_local_finding_count(): void
    {
        $user = User::factory()->create();
        $token = $this->tokenFor($user);
        $check = [
            'id' => 'local-finding',
            'title' => 'Local finding',
            'status' => 'INFO',
            'details' => 'No additional detail.',
        ];

        $this->postJson('/api/mobile/app', [
            'action' => 'save_security_scan',
            'mode' => 'Full scan',
            'riskLevel' => 'LOW',
            'checks' => array_fill(0, 508, $check),
            'completedAt' => '2026-12-14T01:00:00Z',
        ], $this->auth($token))->assertCreated();

        $this->postJson('/api/mobile/app', [
            'action' => 'save_security_scan',
            'mode' => 'Full scan',
            'riskLevel' => 'LOW',
            'checks' => array_fill(0, 513, $check),
            'completedAt' => '2026-12-14T01:00:00Z',
        ], $this->auth($token))->assertUnprocessable()
            ->assertJsonValidationErrors('checks');
    }

    public function test_mobile_app_requests_are_rate_limited_per_account(): void
    {
        $user = User::factory()->create();
        $token = $this->tokenFor($user);
        $headers = $this->auth($token);

        for ($request = 0; $request < 60; $request++) {
            $this->postJson('/api/mobile/app', ['action' => 'get_alerts'], $headers)
                ->assertOk();
        }

        $this->postJson('/api/mobile/app', ['action' => 'get_alerts'], $headers)
            ->assertTooManyRequests();
    }

    public function test_family_invitation_is_hashed_and_only_the_invited_account_can_accept_it(): void
    {
        $owner = User::factory()->create(['email' => 'owner@example.test']);
        $invited = User::factory()->create(['email' => 'invited@example.test']);
        $other = User::factory()->create(['email' => 'other@example.test']);
        $ownerToken = $this->tokenFor($owner);
        $invitedToken = $this->tokenFor($invited);
        $otherToken = $this->tokenFor($other);

        $familyResponse = $this->postJson('/api/mobile/app', [
            'action' => 'create_family',
            'name' => 'Reed family',
        ], $this->auth($ownerToken))->assertCreated()
            ->assertJsonPath('family.name', 'Reed family')
            ->assertJsonPath('family.owner_id', (string) $owner->id)
            ->assertJsonPath('membership.role', 'owner')
            ->assertJsonPath('members.0.user_id', (string) $owner->id)
            ->assertJsonPath('members.0.role', 'owner');
        $family = $familyResponse->json('family');

        $invitation = $this->postJson('/api/mobile/app', [
            'action' => 'invite_member',
            'familyId' => $family['id'],
            'email' => $invited->email,
            'role' => 'ADULT_MEMBER',
        ], $this->auth($ownerToken))->assertCreated();
        $code = $invitation->json('invitationCode');

        $this->assertSame(64, strlen($code));
        $this->assertDatabaseHas('family_invites', [
            'family_id' => $family['id'],
            'token_hash' => hash('sha256', $code),
        ]);
        $this->assertDatabaseMissing('family_invites', ['token_hash' => $code]);

        $this->postJson('/api/mobile/app', [
            'action' => 'accept_invitation',
            'token' => $code,
        ], $this->auth($otherToken))->assertForbidden();
        $this->postJson('/api/mobile/app', [
            'action' => 'accept_invitation',
            'token' => $code,
        ], $this->auth($invitedToken))->assertOk();
        $this->postJson('/api/mobile/app', [
            'action' => 'accept_invitation',
            'token' => $code,
        ], $this->auth($invitedToken))->assertConflict();

        $this->postJson('/api/mobile/app', ['action' => 'get_family'], $this->auth($invitedToken))
            ->assertOk()
            ->assertJsonPath('family.id', $family['id'])
            ->assertJsonPath('membership.role', 'ADULT_MEMBER')
            ->assertJsonFragment(['user_id' => (string) $invited->id, 'role' => 'ADULT_MEMBER']);
    }

    public function test_app_actions_reject_missing_and_expired_local_tokens(): void
    {
        $this->postJson('/api/mobile/app', ['action' => 'get_dashboard'])->assertUnauthorized();

        $user = User::factory()->create();
        $token = $this->tokenFor($user, now()->subMinute());
        $this->postJson('/api/mobile/app', ['action' => 'get_dashboard'], $this->auth($token))
            ->assertUnauthorized();
    }

    public function test_alerts_are_private_to_the_recipient_and_can_be_marked_read(): void
    {
        $recipient = User::factory()->create();
        $otherUser = User::factory()->create();
        $recipientToken = $this->tokenFor($recipient);
        $otherToken = $this->tokenFor($otherUser);
        $recipientAlertId = (string) Str::uuid();
        $otherAlertId = (string) Str::uuid();

        foreach ([[$recipientAlertId, $recipient], [$otherAlertId, $otherUser]] as [$id, $user]) {
            DB::table('security_alerts')->insert([
                'id' => $id,
                'recipient_user_id' => $user->id,
                'alert_type' => 'CONTENT_REVIEW',
                'safe_summary' => 'A submitted item needs review.',
                'severity' => 'MEDIUM',
                'read_at' => null,
                'delivery_status' => 'PENDING',
                'retry_count' => 0,
                'created_at' => now(),
            ]);
        }

        $this->postJson('/api/mobile/app', ['action' => 'get_alerts'], $this->auth($recipientToken))
            ->assertOk()
            ->assertJsonCount(1, 'alerts')
            ->assertJsonPath('alerts.0.id', $recipientAlertId);

        $this->postJson('/api/mobile/app', [
            'action' => 'mark_alert_read',
            'alertId' => $recipientAlertId,
        ], $this->auth($recipientToken))->assertOk();
        $this->postJson('/api/mobile/app', [
            'action' => 'mark_alert_read',
            'alertId' => $recipientAlertId,
        ], $this->auth($otherToken))->assertNotFound();

        $this->assertNotNull(DB::table('security_alerts')->where('id', $recipientAlertId)->value('read_at'));
        $this->assertNull(DB::table('security_alerts')->where('id', $otherAlertId)->value('read_at'));
    }

    private function tokenFor(User $user, $expiresAt = null): string
    {
        $token = bin2hex(random_bytes(32));
        DB::table('mobile_access_tokens')->insert([
            'user_id' => $user->id,
            'token_hash' => hash('sha256', $token),
            'expires_at' => $expiresAt ?? now()->addHour(),
            'created_at' => now(),
            'updated_at' => now(),
        ]);

        return $token;
    }

    private function auth(string $token): array
    {
        return ['Authorization' => 'Bearer '.$token];
    }
}
