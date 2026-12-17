<?php

namespace Tests\Feature;

use Illuminate\Console\Command;
use Illuminate\Http\Client\Request as ClientRequest;
use Illuminate\Support\Facades\Http;
use Tests\TestCase;

class AdminInviteCommandTest extends TestCase
{
    protected function setUp(): void
    {
        parent::setUp();
        config([
            'app.url' => 'http://localhost:8000',
            'services.supabase.url' => 'https://cyvora.test',
            'services.supabase.anon_key' => 'anon-test-key',
            'services.supabase.service_role_key' => 'sb_secret_test-key',
            'services.supabase.timeout' => 2,
            'services.supabase.connect_timeout' => 1,
        ]);
    }

    public function test_invitation_uses_the_laravel_password_setup_callback(): void
    {
        Http::fake([
            'https://cyvora.test/auth/v1/invite*' => Http::response(['id' => 'test-user-id']),
        ]);

        $this->artisan('admin:invite', ['email' => ' Admin@Example.com '])
            ->expectsOutput('Supabase accepted the invitation request.')
            ->assertExitCode(Command::SUCCESS);

        Http::assertSent(function (ClientRequest $request): bool {
            parse_str((string) parse_url($request->url(), PHP_URL_QUERY), $query);

            return $request->method() === 'POST'
                && parse_url($request->url(), PHP_URL_PATH) === '/auth/v1/invite'
                && ($query['redirect_to'] ?? null) === 'http://localhost:8000/admin/password/reset'
                && ($request->data()['email'] ?? null) === 'admin@example.com'
                && $request->hasHeader('apikey', 'sb_secret_test-key')
                && ! $request->hasHeader('Authorization');
        });
    }

    public function test_invitation_command_rejects_an_invalid_email_without_sending(): void
    {
        Http::fake();

        $this->artisan('admin:invite', ['email' => 'not-an-email'])
            ->expectsOutput('A valid email address is required.')
            ->assertExitCode(Command::INVALID);

        Http::assertNothingSent();
    }
}
