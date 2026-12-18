<?php

namespace Tests\Unit;

use App\Support\SupabaseApiKeyResolver;
use PHPUnit\Framework\TestCase;

final class SupabaseApiKeyResolverTest extends TestCase
{
    public function test_it_selects_the_default_key_from_a_supabase_key_map(): void
    {
        self::assertSame(
            'sb_secret_primary',
            SupabaseApiKeyResolver::resolve(
                '{"default":"sb_secret_primary","backup":"sb_secret_backup"}',
                'legacy-secret',
            ),
        );
    }

    public function test_it_accepts_a_single_key_without_a_default_label(): void
    {
        self::assertSame(
            'sb_publishable_only',
            SupabaseApiKeyResolver::resolve('{"client":"sb_publishable_only"}', null),
        );
    }

    public function test_it_accepts_a_plain_key_instead_of_a_json_map(): void
    {
        self::assertSame(
            'sb_publishable_plain',
            SupabaseApiKeyResolver::resolve(' sb_publishable_plain ', null),
        );
        self::assertSame(
            'sb_secret_plain',
            SupabaseApiKeyResolver::resolve('sb_secret_plain', null),
        );
    }

    public function test_it_does_not_guess_between_multiple_unlabeled_keys(): void
    {
        self::assertNull(
            SupabaseApiKeyResolver::resolve(
                '{"first":"sb_secret_first","second":"sb_secret_second"}',
                null,
            ),
        );
    }

    public function test_it_uses_the_legacy_key_only_when_the_new_map_is_not_configured(): void
    {
        self::assertSame('legacy-anon-key', SupabaseApiKeyResolver::resolve(null, ' legacy-anon-key '));
        self::assertSame('legacy-anon-key', SupabaseApiKeyResolver::resolve('  ', 'legacy-anon-key'));
        self::assertSame('legacy-anon-key', SupabaseApiKeyResolver::resolve('{invalid', 'legacy-anon-key'));
    }
}
