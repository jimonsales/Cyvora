<?php

namespace App\Services;

use Carbon\CarbonImmutable;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Str;

class PublicSubmissionService
{
    /**
     * @param  array<string, mixed>  $validated
     */
    public function storeFeedback(Request $request, array $validated, bool $contactForm = false): string
    {
        $now = CarbonImmutable::now();
        $id = (string) Str::uuid();
        $contactAllowed = $contactForm || ($validated['contactAllowed'] ?? false);

        DB::table('website_feedback_submissions')->insert([
            'id' => $id,
            'category' => $contactForm ? null : ($validated['category'] ?? null),
            'name' => $contactForm ? $validated['name'] : null,
            'contact_email' => $contactAllowed
                ? ($contactForm ? $validated['email'] : ($validated['contactEmail'] ?? null))
                : null,
            'subject' => $contactForm ? $validated['subject'] : null,
            'message' => $validated['message'],
            'contact_allowed' => $contactAllowed,
            'status' => 'received',
            'source_ip_hash' => hash('sha256', (string) $request->ip()),
            'created_at' => $now,
            'updated_at' => $now,
        ]);

        return $id;
    }

    /**
     * @param  array<string, mixed>  $validated
     */
    public function storeSecurityReport(Request $request, array $validated): string
    {
        $now = CarbonImmutable::now();
        $id = (string) Str::uuid();

        DB::table('website_security_reports')->insert([
            'id' => $id,
            'summary' => $validated['summary'],
            'reporter_email' => $validated['reporterEmail'] ?? null,
            'occurred_at' => isset($validated['occurredAt'])
                ? CarbonImmutable::parse($validated['occurredAt'])
                : null,
            'status' => 'received',
            'source_ip_hash' => hash('sha256', (string) $request->ip()),
            'created_at' => $now,
            'updated_at' => $now,
        ]);

        return $id;
    }
}
