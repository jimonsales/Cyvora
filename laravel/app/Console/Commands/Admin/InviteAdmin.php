<?php

namespace App\Console\Commands\Admin;

use App\Exceptions\SupabaseConfigurationException;
use App\Exceptions\SupabaseRequestException;
use App\Exceptions\SupabaseUnavailableException;
use App\Services\SupabaseAdminClient;
use Illuminate\Console\Attributes\Description;
use Illuminate\Console\Attributes\Signature;
use Illuminate\Console\Command;

#[Signature('admin:invite {email}')]
#[Description('Send a Supabase Auth invitation using the Laravel password setup callback')]
class InviteAdmin extends Command
{
    public function handle(SupabaseAdminClient $client): int
    {
        $email = mb_strtolower(trim((string) $this->argument('email')));

        if (filter_var($email, FILTER_VALIDATE_EMAIL) === false) {
            $this->error('A valid email address is required.');

            return self::INVALID;
        }

        $redirectUrl = url('/admin/password/reset');

        try {
            $client->inviteUserByEmail($email, $redirectUrl);
        } catch (SupabaseRequestException $exception) {
            $this->error("Supabase rejected the invitation (HTTP {$exception->status}).");

            return self::FAILURE;
        } catch (SupabaseConfigurationException|SupabaseUnavailableException) {
            $this->error('Supabase invitations are unavailable or not fully configured.');

            return self::FAILURE;
        }

        $this->info('Supabase accepted the invitation request.');

        return self::SUCCESS;
    }
}
