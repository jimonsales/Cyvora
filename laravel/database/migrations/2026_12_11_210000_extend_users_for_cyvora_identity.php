<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    /**
     * Add fields used by the Laravel-owned identity and admin directory.
     *
     * Supabase user UUIDs are not copied. The existing Laravel users.id remains
     * the canonical unsigned bigint identity; clients and services must resolve
     * identities through Laravel in later integration work.
     */
    public function up(): void
    {
        $columns = [
            'admin_role' => fn (Blueprint $table) => $table->string('admin_role', 32)->nullable(),
            'is_suspended' => fn (Blueprint $table) => $table->boolean('is_suspended')->default(false),
            'banned_until' => fn (Blueprint $table) => $table->timestamp('banned_until')->nullable(),
            'last_sign_in_at' => fn (Blueprint $table) => $table->timestamp('last_sign_in_at')->nullable(),
        ];

        foreach ($columns as $name => $definition) {
            if (! Schema::hasColumn('users', $name)) {
                Schema::table('users', $definition);
            }
        }

        if (! Schema::hasIndex('users', 'users_admin_role_idx')) {
            Schema::table('users', fn (Blueprint $table) => $table->index('admin_role', 'users_admin_role_idx'));
        }
    }

    /**
     * Removing these columns discards Laravel identity/admin metadata.
     */
    public function down(): void
    {
        if (Schema::hasIndex('users', 'users_admin_role_idx')) {
            Schema::table('users', fn (Blueprint $table) => $table->dropIndex('users_admin_role_idx'));
        }

        $columns = ['last_sign_in_at', 'banned_until', 'is_suspended', 'admin_role'];
        foreach ($columns as $column) {
            if (Schema::hasColumn('users', $column)) {
                Schema::table('users', fn (Blueprint $table) => $table->dropColumn($column));
            }
        }
    }
};
