<?php

namespace Tests\Feature;

use App\Mail\FamilyInvitationMail;
use Illuminate\Http\Client\Request as ClientRequest;
use Illuminate\Support\Facades\Http;
use Illuminate\Support\Facades\Mail;
use Tests\TestCase;

class AdminFamilyManagementTest extends TestCase
{
    private const ADMIN_ID = '550e8400-e29b-41d4-a716-446655440000';

    private const TARGET_ID = '550e8400-e29b-41d4-a716-446655440010';

    private const OWNER_ID = '550e8400-e29b-41d4-a716-446655440020';

    private const FAMILY_ID = '550e8400-e29b-41d4-a716-446655440030';

    private const INVITATION_ID = '550e8400-e29b-41d4-a716-446655440040';

    protected function setUp(): void
    {
        parent::setUp();

        config([
            'app.key' => 'base64:'.base64_encode(str_repeat('b', 32)),
            'app.url' => 'http://localhost:8000',
            'mail.default' => 'smtp',
            'services.supabase.url' => 'https://cyvora.test',
            'services.supabase.anon_key' => 'anon-test-key',
            'services.supabase.service_role_key' => 'service-role-test-key',
            'services.supabase.timeout' => 2,
            'services.supabase.connect_timeout' => 1,
        ]);
    }

    public function test_admin_cannot_create_or_manage_families(): void
    {
        $this->fakeSupabase('admin');
        $this->signIn();

        $this->post('/admin/families', [
            'name' => 'Reed family',
            'owner_email' => 'owner@example.test',
            'share_reports' => 'true',
        ])->assertForbidden();

        Http::assertNotSent(fn (ClientRequest $request): bool => $request->method() === 'POST'
            && str_ends_with((string) parse_url($request->url(), PHP_URL_PATH), '/rest/v1/families'));
    }

    public function test_super_admin_can_create_family_for_verified_unassigned_account(): void
    {
        $this->fakeSupabase();
        $this->signIn();

        $this->post('/admin/families', [
            'name' => 'Reed family',
            'owner_email' => 'owner@example.test',
            'share_reports' => 'false',
        ])->assertRedirect();

        Http::assertSent(fn (ClientRequest $request): bool => $request->method() === 'POST'
            && parse_url($request->url(), PHP_URL_PATH) === '/rest/v1/families'
            && ($request->data()['name'] ?? null) === 'Reed family'
            && ($request->data()['owner_id'] ?? null) === self::OWNER_ID
            && ($request->data()['share_reports'] ?? null) === false
            && is_string($request->data()['id'] ?? null));
    }

    public function test_super_admin_can_update_family_settings(): void
    {
        $this->fakeSupabase();
        $this->signIn();

        $this->post('/admin/families/'.self::FAMILY_ID.'/update', [
            'name' => 'Updated family',
            'share_reports' => 'false',
        ])->assertSessionHas('status', 'Family details were updated.');

        Http::assertSent(fn (ClientRequest $request): bool => $request->method() === 'PATCH'
            && parse_url($request->url(), PHP_URL_PATH) === '/rest/v1/families'
            && ($request->data()['name'] ?? null) === 'Updated family'
            && ($request->data()['share_reports'] ?? null) === false);
    }

    public function test_family_invitation_stores_a_hash_and_sends_the_code_by_email(): void
    {
        Mail::fake();
        $this->fakeSupabase();
        $this->signIn();

        $this->post('/admin/families/'.self::FAMILY_ID.'/invite', [
            'email' => 'invitee@example.test',
            'role' => 'ADULT_MEMBER',
        ])->assertSessionHas('status', 'The family invitation email was sent.');

        $token = null;
        Mail::assertSent(FamilyInvitationMail::class, function (FamilyInvitationMail $mail) use (&$token): bool {
            $token = $mail->token;

            return $mail->hasTo('invitee@example.test')
                && $mail->familyName === 'Reed family'
                && $mail->role === 'ADULT_MEMBER'
                && preg_match('/^[0-9a-f]{64}$/', $mail->token) === 1;
        });

        Http::assertSent(function (ClientRequest $request) use (&$token): bool {
            return parse_url($request->url(), PHP_URL_PATH) === '/rest/v1/rpc/create_family_invite'
                && ($request->data()['p_family_id'] ?? null) === self::FAMILY_ID
                && ($request->data()['p_invited_email'] ?? null) === 'invitee@example.test'
                && ($request->data()['p_invited_by'] ?? null) === self::OWNER_ID
                && ($request->data()['p_role'] ?? null) === 'ADULT_MEMBER'
                && ($request->data()['p_token_hash'] ?? null) === hash('sha256', (string) $token)
                && ! in_array($token, $request->data(), true);
        });
    }

    public function test_family_deletion_requires_the_exact_name_and_phrase(): void
    {
        $this->fakeSupabase();
        $this->signIn();

        $this->post('/admin/families/'.self::FAMILY_ID.'/delete', [
            'family_name_confirmation' => 'Reed family',
            'confirmation' => 'DELETE',
        ])->assertSessionHasErrors('confirmation');

        Http::assertNotSent(fn (ClientRequest $request): bool => $request->method() === 'DELETE'
            && parse_url($request->url(), PHP_URL_PATH) === '/rest/v1/families');
    }

    public function test_family_deletion_runs_only_after_both_confirmations(): void
    {
        $this->fakeSupabase();
        $this->signIn();

        $this->post('/admin/families/'.self::FAMILY_ID.'/delete', [
            'family_name_confirmation' => 'Reed family',
            'confirmation' => 'DELETE FAMILY',
        ])->assertSessionHas('status', 'The family and its membership and invitation records were deleted.');

        Http::assertSent(fn (ClientRequest $request): bool => $request->method() === 'DELETE'
            && parse_url($request->url(), PHP_URL_PATH) === '/rest/v1/families'
            && ($request->hasHeader('Prefer', 'return=representation')));
    }

    public function test_role_revocation_preserves_other_app_metadata(): void
    {
        $this->fakeSupabase();
        $this->signIn();

        $this->post('/admin/admins/'.self::TARGET_ID.'/revoke-role', [
            'email_confirmation' => 'target@example.test',
            'confirmation' => 'REVOKE ADMIN ROLE',
        ])->assertSessionHas('status', 'The administrator role was revoked.');

        Http::assertSent(function (ClientRequest $request): bool {
            $metadata = $request->data()['app_metadata'] ?? null;

            return $request->method() === 'PUT'
                && parse_url($request->url(), PHP_URL_PATH) === '/auth/v1/admin/users/'.self::TARGET_ID
                && is_object($metadata)
                && ($metadata->tenant ?? null) === 'keep-me'
                && ! property_exists($metadata, 'role');
        });
    }

    public function test_last_super_admin_role_cannot_be_revoked(): void
    {
        $this->fakeSupabase('super_admin', 1, 'super_admin');
        $this->signIn();

        $this->post('/admin/admins/'.self::TARGET_ID.'/revoke-role', [
            'email_confirmation' => 'target@example.test',
            'confirmation' => 'REVOKE ADMIN ROLE',
        ])->assertSessionHasErrors('confirmation');

        Http::assertNotSent(fn (ClientRequest $request): bool => str_contains($request->url(), '/auth/v1/admin/users/'.self::TARGET_ID));
    }

    private function signIn(): void
    {
        $this->post('/admin/login', [
            'email' => 'admin@example.test',
            'password' => 'correct horse battery staple',
        ])->assertRedirect(route('admin.dashboard'));
    }

    private function fakeSupabase(
        string $adminRole = 'super_admin',
        int $superAdminCount = 2,
        string $targetRole = 'admin',
    ): void {
        $admin = [
            'id' => self::ADMIN_ID,
            'email' => 'admin@example.test',
            'email_confirmed_at' => '2026-01-01T00:00:00Z',
            'app_metadata' => ['role' => $adminRole],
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
            'user' => $admin,
        ];
        $family = [
            'id' => self::FAMILY_ID,
            'name' => 'Reed family',
            'owner_id' => self::OWNER_ID,
            'share_reports' => true,
            'created_at' => '2026-01-01T00:00:00Z',
        ];
        $targetMetadata = ['role' => $targetRole, 'tenant' => 'keep-me'];

        Http::fake(function (ClientRequest $request) use ($admin, $session, $family, $targetRole, $targetMetadata, $superAdminCount) {
            $url = $request->url();
            $path = (string) parse_url($url, PHP_URL_PATH);
            parse_str((string) parse_url($url, PHP_URL_QUERY), $query);

            if (str_contains($url, '/auth/v1/token')) {
                return Http::response($session, 200);
            }
            if ($path === '/auth/v1/user') {
                return Http::response($admin, 200);
            }
            if ($path === '/auth/v1/admin/users/'.self::TARGET_ID) {
                if ($request->method() === 'GET') {
                    return Http::response([
                        'id' => self::TARGET_ID,
                        'app_metadata' => $targetMetadata,
                    ], 200);
                }

                return Http::response(['id' => self::TARGET_ID], 200);
            }
            if (str_contains($path, '/auth/v1/factors/')) {
                return Http::response(['id' => 'reauth-challenge'], 200);
            }
            if ($path === '/rest/v1/admin_user_directory') {
                if ($request->method() === 'HEAD') {
                    return Http::response([], 200, ['Content-Range' => '0-0/'.$superAdminCount]);
                }

                $rows = [];
                if (($query['id'] ?? null) === 'eq.'.self::ADMIN_ID) {
                    $rows[] = $this->directoryUser(self::ADMIN_ID, 'admin@example.test', $admin['app_metadata']['role']);
                } elseif (($query['id'] ?? null) === 'eq.'.self::TARGET_ID) {
                    $rows[] = $this->directoryUser(self::TARGET_ID, 'target@example.test', $targetRole);
                } elseif (($query['email'] ?? null) === 'eq.owner@example.test') {
                    $rows[] = $this->directoryUser(self::OWNER_ID, 'owner@example.test', null);
                }

                return Http::response($rows, 200, ['Content-Range' => '0-'.max(0, count($rows) - 1).'/'.count($rows)]);
            }
            if ($path === '/rest/v1/admin_family_membership_directory') {
                $members = ($query['family_id'] ?? null) === 'eq.'.self::FAMILY_ID
                    ? [['user_id' => self::OWNER_ID, 'family_id' => self::FAMILY_ID, 'role' => 'owner', 'joined_at' => '2026-01-01T00:00:00Z']]
                    : [];

                return Http::response($members, 200, ['Content-Range' => '0-'.max(0, count($members) - 1).'/'.count($members)]);
            }
            if ($path === '/rest/v1/families') {
                return match ($request->method()) {
                    'POST' => Http::response([], 201),
                    'PATCH' => Http::response([['id' => self::FAMILY_ID]], 200),
                    'DELETE' => Http::response([['id' => self::FAMILY_ID]], 200),
                    default => Http::response([$family], 200, ['Content-Range' => '0-0/1']),
                };
            }
            if ($path === '/rest/v1/rpc/create_family_invite') {
                return Http::response(json_encode(self::INVITATION_ID, JSON_THROW_ON_ERROR), 200);
            }
            if ($path === '/rest/v1/family_invites') {
                return Http::response([['id' => self::INVITATION_ID]], 200);
            }
            if ($path === '/rest/v1/admin_audit_logs') {
                return Http::response([], 201);
            }
            if ($path === '/rest/v1/admin_family_security_events') {
                return Http::response([], 200, ['Content-Range' => '*/0']);
            }

            return Http::response(['users' => [], 'nextPage' => null], 200, ['Content-Range' => '*/0']);
        });
    }

    /**
     * @return array<string, mixed>
     */
    private function directoryUser(string $id, string $email, ?string $role): array
    {
        return [
            'id' => $id,
            'email' => $email,
            'email_confirmed_at' => '2026-01-01T00:00:00Z',
            'created_at' => '2026-01-01T00:00:00Z',
            'last_sign_in_at' => null,
            'banned_until' => null,
            'admin_role' => $role,
            'is_suspended' => false,
        ];
    }

    private function tokenWithAal(string $aal): string
    {
        $payload = rtrim(strtr(base64_encode(json_encode(['aal' => $aal], JSON_THROW_ON_ERROR)), '+/', '-_'), '=');

        return 'header.'.$payload.'.signature';
    }
}
