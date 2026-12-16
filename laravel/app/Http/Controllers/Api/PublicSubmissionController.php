<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use Carbon\CarbonImmutable;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Validator;
use Illuminate\Support\Str;
use Illuminate\Validation\ValidationException;
use PDOException;

class PublicSubmissionController extends Controller
{
    public function health(): JsonResponse
    {
        try {
            DB::select('select 1');
        } catch (PDOException $exception) {
            report($exception);

            return response()->json(['status' => 'unavailable'], 503);
        }

        return response()->json(['status' => 'ok']);
    }

    public function storeFeedback(Request $request): JsonResponse
    {
        $input = $request->json()->all();
        $contactForm = array_key_exists('name', $input) || array_key_exists('email', $input);
        $allowedKeys = $contactForm
            ? ['name', 'email', 'subject', 'message']
            : ['category', 'message', 'contactAllowed', 'contactEmail'];

        $this->rejectUnexpectedKeys($input, $allowedKeys);
        $input = $this->trimStringFields($input, ['name', 'subject', 'message']);

        $rules = $contactForm
            ? [
                'name' => ['required', 'string', 'min:1', 'max:120'],
                'email' => ['required', 'email', 'max:254'],
                'subject' => ['required', 'string', 'min:1', 'max:200'],
                'message' => ['required', 'string', 'min:1', 'max:5000'],
            ]
            : [
                'category' => ['required', 'in:bug,feedback,privacy,accessibility,other'],
                'message' => ['required', 'string', 'min:10', 'max:5000'],
                'contactAllowed' => ['sometimes', 'boolean'],
                'contactEmail' => ['sometimes', 'email', 'max:254'],
            ];
        $validated = Validator::make($input, $rules)->validate();
        $now = CarbonImmutable::now();
        $id = (string) Str::uuid();
        $contactAllowed = $contactForm || ($validated['contactAllowed'] ?? false);

        DB::table('website_feedback_submissions')->insert([
            'id' => $id,
            'category' => $contactForm ? null : $validated['category'],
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

        return response()->json([
            'id' => $id,
            'status' => 'received',
        ], 202, ['Cache-Control' => 'no-store']);
    }

    public function showFeedback(Request $request): JsonResponse
    {
        return $this->showStatus('website_feedback_submissions', $request->query('id'));
    }

    public function storeSecurityReport(Request $request): JsonResponse
    {
        $input = $request->json()->all();
        $this->rejectUnexpectedKeys($input, ['summary', 'reporterEmail', 'occurredAt']);
        $input = $this->trimStringFields($input, ['summary']);

        $validated = Validator::make($input, [
            'summary' => ['required', 'string', 'min:10', 'max:5000'],
            'reporterEmail' => ['sometimes', 'email', 'max:254'],
            'occurredAt' => ['sometimes', 'date'],
        ])->validate();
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

        return response()->json([
            'id' => $id,
            'status' => 'received',
        ], 202, ['Cache-Control' => 'no-store']);
    }

    public function showSecurityReport(Request $request): JsonResponse
    {
        return $this->showStatus('website_security_reports', $request->query('id'));
    }

    /**
     * @param  list<string>  $allowedKeys
     */
    private function rejectUnexpectedKeys(array $input, array $allowedKeys): void
    {
        if (array_diff(array_keys($input), $allowedKeys) !== []) {
            throw ValidationException::withMessages([
                'submission' => 'The submission contains unexpected fields.',
            ]);
        }
    }

    /**
     * @param  list<string>  $fields
     * @return array<string, mixed>
     */
    private function trimStringFields(array $input, array $fields): array
    {
        foreach ($fields as $field) {
            if (is_string($input[$field] ?? null)) {
                $input[$field] = trim($input[$field]);
            }
        }

        return $input;
    }

    private function showStatus(string $table, mixed $id): JsonResponse
    {
        if (! is_string($id) || ! Str::isUuid($id)) {
            return response()->json(['error' => 'Submission ID is required.'], 400);
        }

        $submission = DB::table($table)
            ->where('id', $id)
            ->first(['id', 'status', 'created_at', 'updated_at']);

        if ($submission === null) {
            return response()->json(['error' => 'Submission was not found.'], 404);
        }

        return response()->json([
            'id' => $submission->id,
            'status' => $submission->status,
            'createdAt' => CarbonImmutable::parse($submission->created_at)->toISOString(),
            'updatedAt' => CarbonImmutable::parse($submission->updated_at)->toISOString(),
        ], 200, ['Cache-Control' => 'no-store']);
    }
}
