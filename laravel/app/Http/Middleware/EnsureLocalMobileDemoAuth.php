<?php

namespace App\Http\Middleware;

use Closure;
use Illuminate\Http\Request;
use Symfony\Component\HttpFoundation\Response;

class EnsureLocalMobileDemoAuth
{
    public function handle(Request $request, Closure $next): Response
    {
        $localDebugEnabled = app()->environment('local')
            && config('app.debug') === true
            && config('cyvora.local_mobile_demo_auth') === true;
        $testEnabled = app()->environment('testing')
            && app()->runningUnitTests()
            && config('cyvora.local_mobile_demo_auth') === true;

        abort_unless($localDebugEnabled || $testEnabled, 404);

        return $next($request);
    }
}
