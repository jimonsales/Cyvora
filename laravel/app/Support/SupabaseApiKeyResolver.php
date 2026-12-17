<?php

namespace App\Support;

final class SupabaseApiKeyResolver
{
    public static function resolve(?string $keyMap, ?string $legacyKey): ?string
    {
        if ($keyMap === null || trim($keyMap) === '') {
            return self::normalize($legacyKey);
        }

        $decoded = json_decode($keyMap);
        if (! is_object($decoded)) {
            return null;
        }

        $keys = get_object_vars($decoded);
        foreach (['default', 'primary'] as $preferredName) {
            if (isset($keys[$preferredName]) && is_string($keys[$preferredName])) {
                return self::normalize($keys[$preferredName]);
            }
        }

        $values = array_values(array_filter(
            $keys,
            static fn (mixed $value): bool => is_string($value) && trim($value) !== '',
        ));

        return count($values) === 1 ? self::normalize($values[0]) : null;
    }

    private static function normalize(?string $value): ?string
    {
        if ($value === null || trim($value) === '') {
            return null;
        }

        return trim($value);
    }
}
