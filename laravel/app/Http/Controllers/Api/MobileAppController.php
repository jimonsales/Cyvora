<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\User;
use App\Services\ScamIntelligence\ScamPatternAnalyzer;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Str;

class MobileAppController extends Controller
{
    public function __invoke(Request $request, ScamPatternAnalyzer $analyzer): JsonResponse
    {
        /** @var User $user */
        $user = $request->user();
        $validated = $request->validate([
            'action' => [
                'required',
                'string',
                'in:get_dashboard,update_profile,update_privacy,quick_scan,get_scan_history,'.
                    'save_security_scan,get_security_scan_history,'.
                    'get_scan_result,get_alerts,mark_alert_read,get_family,create_family,'.
                    'remove_family_member,invite_member,revoke_invitation,accept_invitation,'.
                    'grant_privacy_consent',
            ],
        ]);

        return match ($validated['action']) {
            'get_dashboard' => $this->dashboard($user),
            'update_profile' => $this->updateProfile($request, $user),
            'update_privacy' => $this->updatePrivacy($request, $user),
            'quick_scan' => $this->quickScan($request, $user, $analyzer),
            'get_scan_history' => $this->scanHistory($user),
            'save_security_scan' => $this->saveSecurityScan($request, $user),
            'get_security_scan_history' => $this->securityScanHistory($user),
            'get_scan_result' => $this->scanResult($request, $user),
            'get_alerts' => $this->alerts($user),
            'mark_alert_read' => $this->markAlertRead($request, $user),
            'get_family' => $this->family($user),
            'create_family' => $this->createFamily($request, $user),
            'remove_family_member' => $this->removeFamilyMember($request, $user),
            'invite_member' => $this->inviteMember($request, $user),
            'revoke_invitation' => $this->revokeInvitation($request, $user),
            'accept_invitation' => $this->acceptInvitation($request, $user),
            'grant_privacy_consent' => $this->grantPrivacyConsent($request, $user),
        };
    }

    private function dashboard(User $user): JsonResponse
    {
        $profile = $this->ensureProfile($user);
        $settings = $this->ensureSettings($user);
        $scans = DB::table('scans')
            ->where('user_id', $user->getKey())
            ->orderByDesc('created_at')
            ->limit(20)
            ->get([
                'id', 'scan_type', 'status', 'risk_score', 'risk_level',
                'verdict', 'created_at',
            ]);
        $alerts = DB::table('security_alerts')
            ->where('recipient_user_id', $user->getKey())
            ->orderByDesc('created_at')
            ->limit(30)
            ->get([
                'id', 'alert_type', 'safe_summary', 'severity', 'read_at', 'created_at',
            ]);

        return response()->json([
            'profile' => $profile,
            'settings' => $settings,
            'scans' => $scans,
            'alerts' => $alerts,
        ]);
    }

    private function updateProfile(Request $request, User $user): JsonResponse
    {
        $data = $request->validate([
            'firstName' => ['required', 'string', 'max:80'],
            'lastName' => ['required', 'string', 'max:80'],
        ]);
        $firstName = trim($data['firstName']);
        $lastName = trim($data['lastName']);
        if ($firstName === '' || $lastName === '') {
            return response()->json(['error' => 'Enter both first and last names.'], 422);
        }

        DB::transaction(function () use ($user, $firstName, $lastName): void {
            $now = now();
            if (DB::table('profiles')->where('user_id', $user->getKey())->exists()) {
                DB::table('profiles')->where('user_id', $user->getKey())->update([
                    'first_name' => $firstName,
                    'last_name' => $lastName,
                    'updated_at' => $now,
                ]);
            } else {
                DB::table('profiles')->insert([
                    'user_id' => $user->getKey(),
                    'first_name' => $firstName,
                    'last_name' => $lastName,
                    'created_at' => $now,
                    'updated_at' => $now,
                ]);
            }
            $user->forceFill(['name' => trim("$firstName $lastName")])->save();
        });

        return response()->json(['message' => 'Profile updated.']);
    }

    private function updatePrivacy(Request $request, User $user): JsonResponse
    {
        $data = $request->validate([
            'name' => [
                'required',
                'string',
                'in:share_protection_status,share_scan_results,share_security_alerts,'.
                    'family_activity_notifications,push_notifications_enabled',
            ],
            'enabled' => ['required', 'boolean'],
        ]);
        $this->ensureSettings($user);
        $now = now();
        DB::table('user_settings')
            ->where('user_id', $user->getKey())
            ->update([$data['name'] => $data['enabled'], 'updated_at' => $now]);

        return response()->json(['message' => 'Preference updated.']);
    }

    private function quickScan(
        Request $request,
        User $user,
        ScamPatternAnalyzer $analyzer,
    ): JsonResponse {
        $type = $request->input('type');
        $maximumLength = $type === 'url' ? 2048 : 5000;
        $data = $request->validate([
            'type' => ['required', 'string', 'in:message,url'],
            'input' => ['required', 'string', "max:$maximumLength"],
            'useAi' => ['sometimes', 'boolean'],
        ]);
        if (trim($data['input']) === '') {
            return response()->json(['error' => 'Enter content to analyze.'], 422);
        }
        if (($data['useAi'] ?? false) === true) {
            return response()->json([
                'error' => 'AI analysis is not enabled for the local demo.',
            ], 503);
        }

        $analysis = $analyzer->analyze($data['type'], trim($data['input']));
        $recordId = (string) Str::uuid();
        $now = now();
        $riskLevel = $analysis['risk_level'];
        $classification = match ($riskLevel) {
            'low' => 'SAFE',
            'review' => 'SUSPICIOUS',
            default => 'SCAM',
        };
        $dashboardRisk = match ($riskLevel) {
            'low' => 'LOW',
            'review' => 'MODERATE',
            default => 'HIGH',
        };
        $analysisRisk = strtoupper(match ($riskLevel) {
            'review' => 'MEDIUM',
            default => $riskLevel,
        });
        $recommendations = [$analysis['guidance']];

        DB::transaction(function () use (
            $user,
            $data,
            $analysis,
            $recordId,
            $now,
            $riskLevel,
            $classification,
            $dashboardRisk,
            $analysisRisk,
            $recommendations,
        ): void {
            DB::table('scan_records')->insert([
                'id' => $recordId,
                'user_id' => $user->getKey(),
                'scan_type' => $data['type'],
                'risk_level' => $riskLevel,
                'indicators' => json_encode($analysis['indicators'], JSON_THROW_ON_ERROR),
                'created_at' => $now,
            ]);
            DB::table('threat_scan_results')->insert([
                'id' => (string) Str::uuid(),
                'scan_record_id' => $recordId,
                'user_id' => $user->getKey(),
                'classification' => match ($riskLevel) {
                    'low' => 'safe',
                    'review' => 'medium',
                    default => 'high',
                },
                'confidence' => 0,
                'explanation' => $analysis['summary'],
                'evidence' => json_encode($analysis['indicators'], JSON_THROW_ON_ERROR),
                'confidence_reasons' => '[]',
                'analysis_classification' => $classification,
                'analysis_risk_level' => $analysisRisk,
                'analysis_confidence' => null,
                'analysis_summary' => $analysis['summary'],
                'rule_analysis' => json_encode($analysis, JSON_THROW_ON_ERROR),
                'ai_analysis' => '{}',
                'analysis_modules_status' => json_encode([
                    'scam_pattern_recognition' => 'COMPLETED',
                    'ai_analysis' => 'NOT_AVAILABLE',
                ], JSON_THROW_ON_ERROR),
                'recommended_actions' => json_encode($recommendations, JSON_THROW_ON_ERROR),
                'engine_version' => 'laravel-scam-pattern-1',
                'analyzed_at' => $now,
                'checked_at' => $now,
                'created_at' => $now,
            ]);
            DB::table('scans')->insert([
                'id' => $recordId,
                'user_id' => $user->getKey(),
                'scan_type' => $data['type'] === 'url' ? 'URL_SCAN' : 'MESSAGE_SCAN',
                'status' => 'COMPLETED',
                'risk_score' => null,
                'risk_level' => $dashboardRisk,
                'confidence' => null,
                'verdict' => $classification,
                'scoring_version' => null,
                'engine_version' => 'laravel-scam-pattern-1',
                'rules_version' => $analysis['rulesVersion'],
                'module_total' => 2,
                'modules_completed' => 1,
                'modules_failed' => 0,
                'modules_skipped' => 1,
                'modules_unsupported' => 0,
                'started_at' => $now,
                'completed_at' => $now,
                'duration_ms' => 0,
                'created_at' => $now,
                'updated_at' => $now,
            ]);
        });

        return response()->json([
            'scan_id' => $recordId,
            'classification' => $classification,
            'risk_level' => $analysisRisk,
            'confidence' => null,
            'summary' => $analysis['summary'],
            'indicators' => $analysis['indicators'],
            'recommendations' => $recommendations,
            'created_at' => $now->toISOString(),
        ]);
    }

    private function scanHistory(User $user): JsonResponse
    {
        $records = DB::table('scan_records')
            ->where('user_id', $user->getKey())
            ->orderByDesc('created_at')
            ->limit(50)
            ->get(['id', 'scan_type', 'risk_level', 'indicators', 'created_at'])
            ->map(static fn (object $record): array => [
                'id' => $record->id,
                'scan_type' => $record->scan_type,
                'risk_level' => $record->risk_level,
                'indicators' => json_decode($record->indicators, true, 512, JSON_THROW_ON_ERROR),
                'created_at' => $record->created_at,
            ]);

        return response()->json(['scans' => $records]);
    }

    private function saveSecurityScan(Request $request, User $user): JsonResponse
    {
        $data = $request->validate([
            'mode' => ['required', 'string', 'in:Quick scan,Full scan'],
            'riskLevel' => ['required', 'string', 'in:HIGH,REVIEW,LOW,UNDETERMINED'],
            'checks' => ['required', 'array', 'max:512'],
            'checks.*.id' => ['required', 'string', 'max:100'],
            'checks.*.title' => ['required', 'string', 'max:200'],
            'checks.*.status' => [
                'required',
                'string',
                'in:CLEAR,WARNING,HIGH,INFO,UNAVAILABLE,PENDING',
            ],
            'checks.*.details' => ['required', 'string', 'max:2000'],
            'checks.*.recommendation' => ['nullable', 'string', 'max:1000'],
            'completedAt' => ['required', 'date'],
        ]);
        $id = (string) Str::uuid();
        DB::table('security_scan_reports')->insert([
            'id' => $id,
            'user_id' => $user->getKey(),
            'mode' => $data['mode'],
            'risk_level' => $data['riskLevel'],
            'checks' => json_encode($data['checks'], JSON_THROW_ON_ERROR),
            'completed_at' => $data['completedAt'],
            'created_at' => now(),
        ]);

        return response()->json(['id' => $id], 201);
    }

    private function securityScanHistory(User $user): JsonResponse
    {
        $reports = DB::table('security_scan_reports')
            ->where('user_id', $user->getKey())
            ->orderByDesc('completed_at')
            ->limit(50)
            ->get(['id', 'mode', 'risk_level', 'checks', 'completed_at'])
            ->map(static fn (object $report): array => [
                'id' => $report->id,
                'mode' => $report->mode,
                'risk_level' => $report->risk_level,
                'checks' => is_array($report->checks)
                    ? $report->checks
                    : json_decode($report->checks, true, 512, JSON_THROW_ON_ERROR),
                'completed_at' => $report->completed_at,
            ]);

        return response()->json(['reports' => $reports]);
    }

    private function scanResult(Request $request, User $user): JsonResponse
    {
        $data = $request->validate(['scanId' => ['required', 'uuid']]);
        $record = DB::table('scan_records')
            ->where('user_id', $user->getKey())
            ->where('id', $data['scanId'])
            ->first(['id', 'scan_type', 'risk_level', 'indicators', 'created_at']);
        if ($record === null) {
            return response()->json(['error' => 'Scan result was not found.'], 404);
        }

        $result = DB::table('threat_scan_results')
            ->where('user_id', $user->getKey())
            ->where('scan_record_id', $record->id)
            ->first([
                'analysis_classification', 'analysis_risk_level', 'analysis_confidence',
                'analysis_summary', 'recommended_actions', 'analyzed_at',
            ]);

        return response()->json([
            'scan_id' => $record->id,
            'classification' => $result?->analysis_classification ?? strtoupper($record->risk_level),
            'risk_level' => $result?->analysis_risk_level ?? strtoupper($record->risk_level),
            'confidence' => $result?->analysis_confidence,
            'summary' => $result?->analysis_summary ?? 'No detailed explanation is available for this scan.',
            'indicators' => json_decode($record->indicators, true, 512, JSON_THROW_ON_ERROR),
            'recommendations' => $result === null
                ? []
                : json_decode($result->recommended_actions, true, 512, JSON_THROW_ON_ERROR),
            'created_at' => $result?->analyzed_at ?? $record->created_at,
        ]);
    }

    private function alerts(User $user): JsonResponse
    {
        return response()->json([
            'alerts' => DB::table('security_alerts')
                ->where('recipient_user_id', $user->getKey())
                ->orderByDesc('created_at')
                ->limit(100)
                ->get([
                    'id', 'alert_type', 'safe_summary', 'severity', 'read_at', 'created_at',
                ]),
        ]);
    }

    private function markAlertRead(Request $request, User $user): JsonResponse
    {
        $data = $request->validate(['alertId' => ['required', 'uuid']]);
        $updated = DB::table('security_alerts')
            ->where('recipient_user_id', $user->getKey())
            ->where('id', $data['alertId'])
            ->update(['read_at' => now()]);
        if ($updated === 0) {
            return response()->json(['error' => 'Alert was not found.'], 404);
        }

        return response()->json(['message' => 'Alert marked as read.']);
    }

    private function family(User $user): JsonResponse
    {
        $membership = DB::table('family_members')
            ->where('user_id', $user->getKey())
            ->first(['family_id', 'role']);
        if ($membership === null) {
            return response()->json([
                'family' => null,
                'members' => [],
                'invitations' => [],
                'membership' => null,
            ]);
        }

        return response()->json($this->familyPayload($membership));
    }

    private function createFamily(Request $request, User $user): JsonResponse
    {
        $data = $request->validate(['name' => ['required', 'string', 'min:1', 'max:80']]);
        $name = trim($data['name']);
        if ($name === '') {
            return response()->json(['error' => 'Enter a family name.'], 422);
        }
        if (DB::table('family_members')->where('user_id', $user->getKey())->exists()) {
            return response()->json(['error' => 'You already belong to a family group.'], 409);
        }

        $familyId = (string) Str::uuid();
        DB::transaction(function () use ($familyId, $name, $user): void {
            $now = now();
            DB::table('families')->insert([
                'id' => $familyId,
                'name' => $name,
                'owner_id' => $user->getKey(),
                'share_reports' => false,
                'created_at' => $now,
                'updated_at' => $now,
            ]);
            DB::table('family_members')->insert([
                'family_id' => $familyId,
                'user_id' => $user->getKey(),
                'role' => 'owner',
                'joined_at' => $now,
            ]);
        });

        $membership = DB::table('family_members')
            ->where('user_id', $user->getKey())
            ->first(['family_id', 'role']);

        return response()->json($this->familyPayload($membership), 201);
    }

    private function removeFamilyMember(Request $request, User $user): JsonResponse
    {
        $data = $request->validate(['memberUserId' => ['required', 'integer']]);
        $family = DB::table('families')->where('owner_id', $user->getKey())->first(['id']);
        if ($family === null) {
            return response()->json(['error' => 'Only the family owner can remove members.'], 403);
        }
        if ((int) $data['memberUserId'] === (int) $user->getKey()) {
            return response()->json(['error' => 'You cannot remove yourself with this action.'], 400);
        }
        DB::table('family_members')
            ->where('family_id', $family->id)
            ->where('user_id', $data['memberUserId'])
            ->delete();

        return response()->json(['message' => 'Family member removed.']);
    }

    private function inviteMember(Request $request, User $user): JsonResponse
    {
        $data = $request->validate([
            'familyId' => ['required', 'uuid'],
            'email' => ['required', 'email', 'max:254'],
            'role' => ['required', 'in:GUARDIAN,ADULT_MEMBER,CHILD_MEMBER'],
        ]);
        $membership = DB::table('family_members')
            ->where('family_id', $data['familyId'])
            ->where('user_id', $user->getKey())
            ->first(['role']);
        if (
            $membership === null ||
            ! in_array($membership->role, ['owner', 'GUARDIAN'], true) ||
            ($membership->role === 'GUARDIAN' && $data['role'] === 'GUARDIAN')
        ) {
            return response()->json(['error' => 'You cannot invite this family role.'], 403);
        }
        $email = Str::lower(trim($data['email']));
        if (Str::lower($user->email) === $email) {
            return response()->json(['error' => 'You cannot invite your own account.'], 422);
        }
        if (
            DB::table('family_invites')
                ->where('family_id', $data['familyId'])
                ->whereRaw('lower(invited_email) = ?', [$email])
                ->whereNull('accepted_at')
                ->exists()
        ) {
            return response()->json(['error' => 'A pending invitation already exists for this email.'], 409);
        }

        $token = bin2hex(random_bytes(32));
        $now = now();
        DB::table('family_invites')->insert([
            'id' => (string) Str::uuid(),
            'family_id' => $data['familyId'],
            'invited_email' => $email,
            'token_hash' => hash('sha256', $token),
            'invited_by' => $user->getKey(),
            'created_at' => $now,
            'expires_at' => $now->copy()->addDays(7),
            'accepted_at' => null,
            'role' => $data['role'],
        ]);

        return response()->json(['invitationCode' => $token], 201);
    }

    private function revokeInvitation(Request $request, User $user): JsonResponse
    {
        $data = $request->validate([
            'familyId' => ['required', 'uuid'],
            'email' => ['required', 'email', 'max:254'],
        ]);
        $membership = DB::table('family_members')
            ->where('family_id', $data['familyId'])
            ->where('user_id', $user->getKey())
            ->first(['role']);
        if ($membership === null || ! in_array($membership->role, ['owner', 'GUARDIAN'], true)) {
            return response()->json(['error' => 'You cannot revoke this invitation.'], 403);
        }
        $deleted = DB::table('family_invites')
            ->where('family_id', $data['familyId'])
            ->whereRaw('lower(invited_email) = ?', [Str::lower($data['email'])])
            ->whereNull('accepted_at')
            ->delete();
        if ($deleted === 0) {
            return response()->json(['error' => 'Pending invitation was not found.'], 404);
        }

        return response()->json(['message' => 'Invitation revoked.']);
    }

    private function acceptInvitation(Request $request, User $user): JsonResponse
    {
        $data = $request->validate(['token' => ['required', 'regex:/^[a-fA-F0-9]{64}$/']]);
        $result = DB::transaction(function () use ($data, $user): array {
            User::query()->whereKey($user->getKey())->lockForUpdate()->firstOrFail();
            if (DB::table('family_members')->where('user_id', $user->getKey())->exists()) {
                return ['status' => 409, 'error' => 'You already belong to a family group.'];
            }

            $invitation = DB::table('family_invites')
                ->where('token_hash', hash('sha256', $data['token']))
                ->whereNull('accepted_at')
                ->where('expires_at', '>', now())
                ->lockForUpdate()
                ->first(['id', 'family_id', 'invited_email', 'role']);
            if ($invitation === null) {
                return ['status' => 404, 'error' => 'Invitation is invalid or expired.'];
            }
            if (Str::lower($invitation->invited_email) !== Str::lower($user->email)) {
                return ['status' => 403, 'error' => 'This invitation belongs to another email address.'];
            }

            $claimed = DB::table('family_invites')
                ->where('id', $invitation->id)
                ->whereNull('accepted_at')
                ->update(['accepted_at' => now()]);
            if ($claimed !== 1) {
                return ['status' => 404, 'error' => 'Invitation is invalid or expired.'];
            }

            DB::table('family_members')->insert([
                'family_id' => $invitation->family_id,
                'user_id' => $user->getKey(),
                'role' => $invitation->role,
                'joined_at' => now(),
            ]);

            return ['status' => 200];
        });

        if (isset($result['error'])) {
            return response()->json(
                ['error' => $result['error']],
                $result['status'],
            );
        }

        return response()->json(['message' => 'Invitation accepted.']);
    }

    private function grantPrivacyConsent(Request $request, User $user): JsonResponse
    {
        $data = $request->validate([
            'consentKey' => ['required', 'in:terms_of_service,privacy_policy'],
            'consentVersion' => ['required', 'string', 'max:40'],
            'granted' => ['required', 'boolean'],
        ]);
        $granted = (bool) $data['granted'];
        DB::table('privacy_consents')->insert([
            'id' => (string) Str::uuid(),
            'user_id' => $user->getKey(),
            'consent_key' => $data['consentKey'],
            'consent_version' => $data['consentVersion'],
            'granted' => $granted,
            'granted_at' => $granted ? now() : null,
            'withdrawn_at' => $granted ? null : now(),
            'created_at' => now(),
        ]);

        return response()->json(['message' => 'Consent recorded.']);
    }

    private function ensureProfile(User $user): object
    {
        $profile = DB::table('profiles')->where('user_id', $user->getKey())->first();
        if ($profile !== null) {
            return (object) [
                'user_id' => (string) $profile->user_id,
                'first_name' => $profile->first_name,
                'last_name' => $profile->last_name,
            ];
        }

        $parts = preg_split('/\s+/', trim($user->name), 2) ?: [];
        $now = now();
        DB::table('profiles')->insert([
            'user_id' => $user->getKey(),
            'first_name' => $parts[0] ?? '',
            'last_name' => $parts[1] ?? '',
            'created_at' => $now,
            'updated_at' => $now,
        ]);

        $profile = DB::table('profiles')->where('user_id', $user->getKey())->first();

        return (object) [
            'user_id' => (string) $profile->user_id,
            'first_name' => $profile->first_name,
            'last_name' => $profile->last_name,
        ];
    }

    private function ensureSettings(User $user): array
    {
        $settings = DB::table('user_settings')->where('user_id', $user->getKey())->first();
        if ($settings !== null) {
            return $this->settingsPayload($settings);
        }

        $now = now();
        DB::table('user_settings')->insert([
            'user_id' => $user->getKey(),
            'share_protection_status' => false,
            'share_scan_results' => false,
            'share_security_alerts' => false,
            'family_activity_notifications' => false,
            'push_notifications_enabled' => false,
            'scan_history_retention_days' => 90,
            'created_at' => $now,
            'updated_at' => $now,
        ]);

        return $this->settingsPayload(
            DB::table('user_settings')->where('user_id', $user->getKey())->first(),
        );
    }

    private function settingsPayload(object $settings): array
    {
        return [
            'share_protection_status' => (bool) $settings->share_protection_status,
            'share_scan_results' => (bool) $settings->share_scan_results,
            'share_security_alerts' => (bool) $settings->share_security_alerts,
            'family_activity_notifications' => (bool) $settings->family_activity_notifications,
            'push_notifications_enabled' => (bool) $settings->push_notifications_enabled,
        ];
    }

    private function familyPayload(object $membership): array
    {
        $familyRecord = DB::table('families')->where('id', $membership->family_id)->first([
            'id', 'name', 'owner_id', 'share_reports', 'created_at',
        ]);
        $family = $familyRecord === null ? null : [
            'id' => $familyRecord->id,
            'name' => $familyRecord->name,
            'owner_id' => (string) $familyRecord->owner_id,
            'share_reports' => (bool) $familyRecord->share_reports,
            'created_at' => $familyRecord->created_at,
        ];

        return [
            'family' => $family,
            'members' => DB::table('family_members')
                ->where('family_id', $membership->family_id)
                ->orderBy('joined_at')
                ->get(['user_id', 'role', 'joined_at'])
                ->map(static fn (object $member): array => [
                    'user_id' => (string) $member->user_id,
                    'role' => $member->role,
                    'joined_at' => $member->joined_at,
                ]),
            'invitations' => DB::table('family_invites')
                ->where('family_id', $membership->family_id)
                ->whereNull('accepted_at')
                ->where('expires_at', '>', now())
                ->orderByDesc('created_at')
                ->get(['id', 'family_id', 'invited_email', 'created_at', 'expires_at', 'accepted_at']),
            'membership' => ['role' => $membership->role],
        ];
    }
}
