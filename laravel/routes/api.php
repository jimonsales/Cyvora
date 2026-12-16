<?php

use App\Http\Controllers\Api\LocalMobileAuthController;
use App\Http\Controllers\Api\MobileAppController;
use App\Http\Controllers\Api\PublicSubmissionController;
use Illuminate\Support\Facades\Route;

Route::prefix('mobile/auth')
    ->name('api.mobile.auth.')
    ->middleware('local.mobile-demo')
    ->group(function (): void {
        Route::post('/login', [LocalMobileAuthController::class, 'login'])
            ->middleware('throttle:mobile-demo-login')
            ->name('login');
        Route::get('/me', [LocalMobileAuthController::class, 'currentUser'])
            ->name('me');
        Route::post('/logout', [LocalMobileAuthController::class, 'logout'])
            ->name('logout');
    });

Route::post('/mobile/app', MobileAppController::class)
    ->middleware(['local.mobile-demo', 'local.mobile-token', 'throttle:mobile-app'])
    ->name('api.mobile.app');

Route::prefix('public')->name('api.public.')->group(function (): void {
    Route::get('/health', [PublicSubmissionController::class, 'health'])
        ->name('health');
    Route::post('/feedback', [PublicSubmissionController::class, 'storeFeedback'])
        ->middleware('throttle:public-feedback')
        ->name('feedback.store');
    Route::get('/feedback', [PublicSubmissionController::class, 'showFeedback'])
        ->name('feedback.show');
    Route::post('/security', [PublicSubmissionController::class, 'storeSecurityReport'])
        ->middleware('throttle:public-security')
        ->name('security.store');
    Route::get('/security', [PublicSubmissionController::class, 'showSecurityReport'])
        ->name('security.show');
});
