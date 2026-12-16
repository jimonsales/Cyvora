<?php

namespace App\Http\Middleware;

use App\Models\User;
use Carbon\CarbonImmutable;
use Closure;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;
use Symfony\Component\HttpFoundation\Response;

class AuthenticateLocalMobileToken
{
    public function handle(Request $request, Closure $next): Response
    {
        $token = $request->bearerToken();
        if ($token === null || $token === '') {
            return response()->json(['error' => 'Unauthenticated.'], 401);
        }

        $record = DB::table('mobile_access_tokens')
            ->where('token_hash', hash('sha256', $token))
            ->where('expires_at', '>', CarbonImmutable::now())
            ->first(['user_id']);
        $user = $record === null ? null : User::query()->find($record->user_id);

        if (
            $user === null ||
            $user->is_suspended ||
            ($user->banned_until !== null && $user->banned_until->isFuture())
        ) {
            return response()->json(['error' => 'Unauthenticated.'], 401);
        }

        $request->setUserResolver(static fn () => $user);

        return $next($request);
    }
}
