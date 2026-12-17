<?php

namespace App\Providers;

use Illuminate\Cache\RateLimiting\Limit;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\RateLimiter;
use Illuminate\Support\ServiceProvider;
use Illuminate\Support\Str;

class AppServiceProvider extends ServiceProvider
{
    /**
     * Register any application services.
     */
    public function register(): void
    {
        //
    }

    /**
     * Bootstrap any application services.
     */
    public function boot(): void
    {
        RateLimiter::for('admin-access', function (Request $request): Limit {
            return Limit::perMinute(30)->by($request->ip());
        });

        RateLimiter::for('admin-login', function (Request $request): Limit {
            $email = Str::lower((string) $request->input('email'));

            return Limit::perMinute(5)->by($email.'|'.$request->ip());
        });

        RateLimiter::for('admin-mfa', function (Request $request): Limit {
            return Limit::perMinute(5)->by($request->ip());
        });

        RateLimiter::for('admin-password-reset', function (Request $request): Limit {
            $email = Str::lower((string) $request->input('email'));

            return Limit::perMinute(3)->by($email.'|'.$request->ip());
        });

        RateLimiter::for('mobile-demo-login', function (Request $request): Limit {
            $email = Str::lower((string) $request->input('email'));

            return Limit::perMinute(5)->by($email.'|'.$request->ip());
        });

        RateLimiter::for('mobile-app', function (Request $request): Limit {
            $userId = $request->user()?->getAuthIdentifier();

            return Limit::perMinute(60)->by(
                $userId === null
                    ? 'ip:'.hash('sha256', (string) $request->ip())
                    : 'user:'.$userId,
            );
        });

        RateLimiter::for('public-feedback', function (Request $request): Limit {
            return Limit::perHour(5)
                ->by(hash('sha256', (string) $request->ip()))
                ->response(function (Request $request, array $headers): JsonResponse {
                    return response()->json(
                        ['error' => 'Too many feedback submissions. Try again later.'],
                        429,
                        $headers + [
                            'Cache-Control' => 'no-store',
                            'X-Content-Type-Options' => 'nosniff',
                        ],
                    );
                });
        });

        RateLimiter::for('public-security', function (Request $request): Limit {
            return Limit::perHour(3)
                ->by(hash('sha256', (string) $request->ip()))
                ->response(function (Request $request, array $headers): JsonResponse {
                    return response()->json(
                        ['error' => 'Too many security submissions. Try again later.'],
                        429,
                        $headers + [
                            'Cache-Control' => 'no-store',
                            'X-Content-Type-Options' => 'nosniff',
                        ],
                    );
                });
        });

        RateLimiter::for('website-feedback', function (Request $request): Limit {
            return Limit::perHour(5)
                ->by(hash('sha256', (string) $request->ip()))
                ->response(function (Request $request, array $headers) {
                    return response()->view('website.rate-limited', [
                        'message' => 'Too many feedback submissions. Please try again later.',
                    ], 429, $headers + ['Cache-Control' => 'no-store']);
                });
        });

        RateLimiter::for('website-security', function (Request $request): Limit {
            return Limit::perHour(3)
                ->by(hash('sha256', (string) $request->ip()))
                ->response(function (Request $request, array $headers) {
                    return response()->view('website.rate-limited', [
                        'message' => 'Too many security reports. Please try again later.',
                    ], 429, $headers + ['Cache-Control' => 'no-store']);
                });
        });
    }
}
