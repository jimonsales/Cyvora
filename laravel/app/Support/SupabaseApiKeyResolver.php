<?php

namespace App\Support;

final class SupabaseApiKeyResolver
{
    public static function resolve(?string $keyMap, ?string $legacyKey): ?string
    {
        if ($keyMap === null || trim($keyMap) === '') {
            return self::normalize($legacyKey);
        }

        $keyMap = trim($keyMap);
        $decoded = json_decode($keyMap);
        if (is_object($decoded)) {
            $keys = get_object_vars($decoded);
            foreach (['default', 'primary'] as $preferredName) {
                if (isset($keys[$preferredName]) && is_string($keys[$preferredName])) {
                    $resolved = self::normalize($keys[$preferredName]);
                    if ($resolved !== null) {
                        return $resolved;
                    }
                }
            }

            $values = array_values(array_filter(
                $keys,
                static fn (mixed $value): bool => is_string($value) && trim($value) !== '',
            ));

            if (count($values) === 1) {
                $resolved = self::normalize($values[0]);
                if ($resolved !== null) {
                    return $resolved;
                }
            }
        }

        if (! str_starts_with($keyMap, '{') && ! str_starts_with($keyMap, '[')) {
            return self::normalize($keyMap);
        }

        return self::normalize($legacyKey);
    }

    private static function normalize(?string $value): ?string
    {
        if ($value === null || trim($value) === '') {
            return null;
        }

        return trim($value);
    }
}
