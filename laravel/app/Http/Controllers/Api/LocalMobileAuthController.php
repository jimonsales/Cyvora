<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\User;
use Carbon\CarbonImmutable;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Hash;
use Illuminate\Support\Str;

class LocalMobileAuthController extends Controller
{
    private const DEMO_EMAIL = 'test@example.com';

    public function login(Request $request): JsonResponse
    {
        $validated = $request->validate([
            'email' => ['required', 'email', 'max:254'],
            'password' => ['required', 'string', 'max:256'],
            'rememberSession' => ['sometimes', 'boolean'],
        ]);
        $email = Str::lower(trim($validated['email']));
        $user = $email === self::DEMO_EMAIL
            ? User::query()->where('email', self::DEMO_EMAIL)->first()
            : null;

        if (
            $user === null
            || ! Hash::check($validated['password'], $user->password)
            || $user->is_suspended
            || ($user->banned_until !== null && $user->banned_until->isFuture())
        ) {
            return response()->json(['error' => 'Invalid email or password.'], 401, [
                'Cache-Control' => 'no-store',
            ]);
        }

        $token = bin2hex(random_bytes(32));
        $expiresAt = CarbonImmutable::now()->addSeconds(
            ($validated['rememberSession'] ?? false) ? 60 * 60 * 24 * 30 : 60 * 60 * 12,
        );
        $now = CarbonImmutable::now();

        DB::table('mobile_access_tokens')->insert([
            'user_id' => $user->id,
            'token_hash' => hash('sha256', $token),
            'expires_at' => $expiresAt,
            'created_at' => $now,
            'updated_at' => $now,
        ]);

        $user->forceFill(['last_sign_in_at' => $now])->save();

        return response()->json([
            'requiresMfa' => false,
            'token' => $token,
            'user' => $this->userPayload($user),
        ], 200, ['Cache-Control' => 'no-store']);
    }

    public function currentUser(Request $request): JsonResponse
    {
        $user = $this->authenticatedUser($request);

        if ($user === null) {
            return $this->unauthenticated();
        }

        return response()->json([
            'user' => $this->userPayload($user),
        ], 200, ['Cache-Control' => 'no-store']);
    }

    public function logout(Request $request): JsonResponse
    {
        $token = $request->bearerToken();

        if ($token === null || $token === '') {
            return $this->unauthenticated();
        }

        DB::table('mobile_access_tokens')
            ->where('token_hash', hash('sha256', $token))
            ->delete();

        return response()->json(['ok' => true], 200, ['Cache-Control' => 'no-store']);
    }

    private function authenticatedUser(Request $request): ?User
    {
        $token = $request->bearerToken();

        if ($token === null || $token === '') {
            return null;
        }

        $record = DB::table('mobile_access_tokens')
            ->where('token_hash', hash('sha256', $token))
            ->where('expires_at', '>', CarbonImmutable::now())
            ->first(['user_id']);

        if ($record === null) {
            return null;
        }

        $user = User::query()->find($record->user_id);

        if (
            $user === null
            || $user->is_suspended
            || ($user->banned_until !== null && $user->banned_until->isFuture())
        ) {
            return null;
        }

        return $user;
    }

    /**
     * @return array{id: string, email: string, name: string}
     */
    private function userPayload(User $user): array
    {
        return [
            'id' => (string) $user->getKey(),
            'email' => $user->email,
            'name' => $user->name,
        ];
    }

    private function unauthenticated(): JsonResponse
    {
        return response()->json(['error' => 'Unauthenticated.'], 401, [
            'Cache-Control' => 'no-store',
        ]);
    }
}
