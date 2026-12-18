<?php

use App\Support\SupabaseApiKeyResolver;

return [

    /*
    |--------------------------------------------------------------------------
    | Third Party Services
    |--------------------------------------------------------------------------
    |
    | This file is for storing the credentials for third party services such
    | as Resend, Postmark, AWS, and more. This file provides the de facto
    | location for this type of information, allowing packages to have
    | a conventional file to locate the various service credentials.
    |
    */

    'postmark' => [
        'key' => env('POSTMARK_API_KEY'),
    ],

    'resend' => [
        'key' => env('RESEND_API_KEY'),
    ],

    'ses' => [
        'key' => env('AWS_ACCESS_KEY_ID'),
        'secret' => env('AWS_SECRET_ACCESS_KEY'),
        'region' => env('AWS_DEFAULT_REGION', 'us-east-1'),
    ],

    'slack' => [
        'notifications' => [
            'bot_user_oauth_token' => env('SLACK_BOT_USER_OAUTH_TOKEN'),
            'channel' => env('SLACK_BOT_USER_DEFAULT_CHANNEL'),
        ],
    ],

    'supabase' => [
        'url' => env('SUPABASE_URL'),
        'anon_key' => SupabaseApiKeyResolver::resolve(
            env('SUPABASE_PUBLISHABLE_KEYS'),
            env('SUPABASE_PUBLISHABLE_KEY', env('SUPABASE_ANON_KEY')),
        ),
        'service_role_key' => SupabaseApiKeyResolver::resolve(
            env('SUPABASE_SECRET_KEYS'),
            env('SUPABASE_SECRET_KEY', env('SUPABASE_SERVICE_ROLE_KEY')),
        ),
        'timeout' => (int) env('SUPABASE_TIMEOUT', 15),
        'connect_timeout' => (int) env('SUPABASE_CONNECT_TIMEOUT', 5),
        'admin_password_reset_redirect' => env('SUPER_ADMIN_PASSWORD_RESET_REDIRECT_URL'),
    ],

];
