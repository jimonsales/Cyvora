<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        Schema::create('website_feedback_submissions', function (Blueprint $table): void {
            $table->uuid('id')->primary();
            $table->string('category', 32)->nullable();
            $table->string('name', 120)->nullable();
            $table->string('contact_email', 254)->nullable();
            $table->string('subject', 200)->nullable();
            $table->text('message');
            $table->boolean('contact_allowed')->default(false);
            $table->enum('status', ['received', 'in_review', 'resolved'])->default('received');
            $table->char('source_ip_hash', 64);
            $table->timestamps();
            $table->index(['status', 'created_at'], 'website_feedback_status_created_idx');
        });

        Schema::create('website_security_reports', function (Blueprint $table): void {
            $table->uuid('id')->primary();
            $table->text('summary');
            $table->string('reporter_email', 254)->nullable();
            $table->timestamp('occurred_at')->nullable();
            $table->enum('status', ['received', 'in_review', 'resolved'])->default('received');
            $table->char('source_ip_hash', 64);
            $table->timestamps();
            $table->index(['status', 'created_at'], 'website_security_status_created_idx');
        });
    }

    public function down(): void
    {
        Schema::dropIfExists('website_security_reports');
        Schema::dropIfExists('website_feedback_submissions');
    }
};
