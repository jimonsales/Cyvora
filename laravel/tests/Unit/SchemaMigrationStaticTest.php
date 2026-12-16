<?php

namespace Tests\Unit;

use PHPUnit\Framework\TestCase;

final class SchemaMigrationStaticTest extends TestCase
{
    private function migration(): string
    {
        return file_get_contents(
            dirname(__DIR__, 2).'/database/migrations/2026_12_11_210100_create_cyvora_replatform_schema.php'
        );
    }

    private function userExtension(): string
    {
        return file_get_contents(
            dirname(__DIR__, 2).'/database/migrations/2026_12_11_210000_extend_users_for_cyvora_identity.php'
        );
    }

    public function test_selected_flow_tables_are_created_once_and_have_rollback_entries(): void
    {
        $tables = [
            'profiles', 'user_settings', 'user_security_settings',
            'user_devices', 'families', 'family_members', 'family_invites', 'family_consents',
            'scan_records', 'scam_reports', 'threat_scan_results',
            'scans', 'scan_modules', 'scan_recommendations', 'scan_jobs', 'scan_job_attempts',
            'security_alerts', 'notification_devices', 'incidents', 'privacy_consents',
            'data_export_requests', 'data_deletion_requests', 'analysis_audit_logs',
            'analysis_module_results', 'local_threat_indicators', 'community_threat_reports',
            'example_submissions', 'example_verifications', 'dataset_versions',
            'trusted_training_examples', 'intelligence_audit_logs', 'scam_patterns',
            'admin_audit_logs', 'admin_account_deletion_requests', 'ai_global_daily_usage',
            'ai_user_daily_usage', 'ai_provider_daily_usage', 'ai_provider_runtime_state',
            'ai_request_deduplication', 'ai_provider_attempt_leases',
            'notification_scan_idempotency',
        ];
        $migration = $this->migration();

        foreach ($tables as $table) {
            self::assertSame(
                1,
                substr_count($migration, "Schema::create('{$table}'"),
                "Expected one additive creation for {$table}."
            );
            self::assertStringContainsString("'{$table}'", $migration);
        }

        self::assertStringContainsString('Schema::dropIfExists($table)', $migration);
    }

    public function test_identity_foreign_keys_use_laravel_users_and_uuid_domain_keys_remain(): void
    {
        $migration = $this->migration();

        self::assertStringContainsString("foreignId('user_id')->primary()->constrained('users')", $migration);
        self::assertStringContainsString("foreignUuid('family_id')->constrained('families')", $migration);
        self::assertStringContainsString("uuid('id')->primary()", $migration);
    }

    public function test_sensitive_invariants_have_database_indexes_and_tokens_are_only_hashed(): void
    {
        $migration = $this->migration();

        self::assertStringContainsString('pending_invitee_email', $migration);
        self::assertStringContainsString('family_invites_pending_email_uq', $migration);
        self::assertStringContainsString('data_export_pending_user_uq', $migration);
        self::assertStringContainsString('data_deletion_pending_user_uq', $migration);
        self::assertStringContainsString('admin_delete_open_target_uq', $migration);
        self::assertStringContainsString("string('token_hash', 255)", $migration);
        self::assertStringNotContainsString("string('token',", $migration);
    }

    public function test_migration_keeps_file_bytes_out_of_mysql_and_is_environment_independent(): void
    {
        $migration = $this->migration();

        self::assertStringNotContainsString('->binary(', $migration);
        self::assertStringNotContainsString('->blob(', $migration);
        self::assertStringNotContainsString('DB::', $migration);
        self::assertStringNotContainsString('env(', $migration);
    }

    public function test_user_extension_is_guarded_and_does_not_read_environment_or_connect(): void
    {
        $migration = $this->userExtension();

        foreach (['admin_role', 'is_suspended', 'banned_until', 'last_sign_in_at'] as $column) {
            self::assertStringContainsString("'{$column}'", $migration);
        }

        self::assertStringContainsString('Schema::hasColumn', $migration);
        self::assertStringContainsString('Schema::hasIndex', $migration);
        self::assertStringNotContainsString('DB::', $migration);
        self::assertStringNotContainsString('env(', $migration);
    }
}
