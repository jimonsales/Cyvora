<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Support\Facades\DB;

return new class extends Migration
{
    public function up(): void
    {
        if (DB::getDriverName() !== 'pgsql') {
            return;
        }

        DB::statement('GRANT USAGE ON SCHEMA public TO cyvora_web');

        foreach (['website_feedback_submissions', 'website_security_reports'] as $table) {
            DB::statement("ALTER TABLE public.{$table} ENABLE ROW LEVEL SECURITY");
            DB::statement("REVOKE ALL PRIVILEGES ON TABLE public.{$table} FROM PUBLIC, anon, authenticated, service_role");
            DB::statement("GRANT SELECT, INSERT, UPDATE ON TABLE public.{$table} TO cyvora_web");
            DB::statement("CREATE POLICY {$table}_cyvora_web_access ON public.{$table} FOR ALL TO cyvora_web USING (true) WITH CHECK (true)");
        }
    }

    public function down(): void
    {
        // Keep browser-facing Supabase roles denied when reverting this migration.
    }
};
