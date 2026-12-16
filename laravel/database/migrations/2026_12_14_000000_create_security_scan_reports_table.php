<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        Schema::create('security_scan_reports', function (Blueprint $table) {
            $table->uuid('id')->primary();
            $table->foreignId('user_id')->constrained('users')->cascadeOnDelete();
            $table->enum('mode', ['Quick scan', 'Full scan']);
            $table->enum('risk_level', ['HIGH', 'REVIEW', 'LOW', 'UNDETERMINED']);
            $table->json('checks');
            $table->timestamp('completed_at');
            $table->timestamp('created_at')->useCurrent();
            $table->index(['user_id', 'completed_at'], 'security_scan_reports_user_completed_idx');
        });
    }

    public function down(): void
    {
        Schema::dropIfExists('security_scan_reports');
    }
};
