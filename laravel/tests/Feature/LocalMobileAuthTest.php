<?php

namespace Tests\Feature;

use App\Models\User;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Support\Facades\DB;
use Tests\TestCase;

class LocalMobileAuthTest extends TestCase
{
    use RefreshDatabase;

    protected function setUp(): void
    {
        parent::setUp();
        config()->set('cyvora.local_mobile_demo_auth', true);
    }

    public function test_local_demo_account_can_sign_in_and_fetch_its_profile(): void
    {
        User::factory()->create([
            'name' => 'Test User',
            'email' => 'test@example.com',
            'password' => 'password',
        ]);

        $response = $this->postJson('/api/mobile/auth/login', [
            'email' => 'test@example.com',
            'password' => 'password',
            'rememberSession' => true,
        ])->assertOk()
            ->assertJsonPath('requiresMfa', false)
            ->assertJsonPath('user.email', 'test@example.com')
            ->assertJsonPath('user.name', 'Test User');

        $token = $response->json('token');
        $this->assertIsString($token);
        $this->assertSame(64, strlen($token));
        $this->assertDatabaseHas('mobile_access_tokens', [
            'user_id' => User::query()->where('email', 'test@example.com')->value('id'),
            'token_hash' => hash('sha256', $token),
        ]);

        $this->getJson('/api/mobile/auth/me', [
            'Authorization' => 'Bearer '.$token,
        ])->assertOk()
            ->assertJsonPath('user.email', 'test@example.com')
            ->assertJsonPath('user.id', (string) User::query()->where('email', 'test@example.com')->value('id'));
    }

    public function test_demo_login_rejects_bad_credentials_and_other_accounts(): void
    {
        User::factory()->create([
            'email' => 'test@example.com',
            'password' => 'password',
        ]);
        User::factory()->create([
            'email' => 'other@example.test',
            'password' => 'password',
        ]);

        $this->postJson('/api/mobile/auth/login', [
            'email' => 'test@example.com',
            'password' => 'incorrect',
        ])->assertUnauthorized();

        $this->postJson('/api/mobile/auth/login', [
            'email' => 'other@example.test',
            'password' => 'password',
        ])->assertUnauthorized();

        $this->assertSame(0, DB::table('mobile_access_tokens')->count());
    }

    public function test_mobile_token_logout_revokes_the_token(): void
    {
        User::factory()->create([
            'email' => 'test@example.com',
            'password' => 'password',
        ]);
        $token = $this->postJson('/api/mobile/auth/login', [
            'email' => 'test@example.com',
            'password' => 'password',
        ])->assertOk()->json('token');

        $this->postJson('/api/mobile/auth/logout', [], [
            'Authorization' => 'Bearer '.$token,
        ])->assertOk()->assertExactJson(['ok' => true]);

        $this->getJson('/api/mobile/auth/me', [
            'Authorization' => 'Bearer '.$token,
        ])->assertUnauthorized();
        $this->assertSame(0, DB::table('mobile_access_tokens')->count());
    }

    public function test_demo_auth_is_hidden_when_the_local_gate_is_disabled(): void
    {
        config()->set('cyvora.local_mobile_demo_auth', false);

        $this->postJson('/api/mobile/auth/login', [
            'email' => 'test@example.com',
            'password' => 'password',
        ])->assertNotFound();
    }
}
