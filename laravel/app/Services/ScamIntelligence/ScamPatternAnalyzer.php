<?php

namespace App\Services\ScamIntelligence;

/**
 * Deterministic local scam-pattern analysis, ported from the source-backed
 * Supabase scam-pattern rules. This class has no network or persistence effects.
 */
final class ScamPatternAnalyzer
{
    private const BRANDS = [
        'amazon' => ['amazon.com', 'amazon.com.ph'],
        'apple' => ['apple.com', 'icloud.com'],
        'bdo' => ['bdo.com.ph'],
        'bpi' => ['bpi.com.ph'],
        'facebook' => ['facebook.com', 'meta.com'],
        'gcash' => ['gcash.com'],
        'google' => ['google.com', 'gmail.com'],
        'landbank' => ['landbank.com'],
        'lazada' => ['lazada.com.ph', 'lazada.com'],
        'maya' => ['maya.ph'],
        'microsoft' => ['microsoft.com', 'microsoftonline.com', 'live.com', 'outlook.com'],
        'pagibig' => ['pagibigfund.gov.ph'],
        'paypal' => ['paypal.com'],
        'philhealth' => ['philhealth.gov.ph'],
        'shopee' => ['shopee.ph', 'shopee.com'],
        'sss' => ['sss.gov.ph'],
        'unionbank' => ['unionbankph.com'],
    ];

    private const SHORTENER_HOSTS = [
        'bit.ly',
        'cutt.ly',
        'goo.gl',
        'is.gd',
        'ow.ly',
        'rb.gy',
        't.co',
        'tiny.cc',
        'tinyurl.com',
    ];

    /**
     * @param  array<string, array{enabled?: bool, weight?: int|float}>  $ruleConfig
     * @return array{
     *     risk_level: string,
     *     score: int|float,
     *     categories: list<string>,
     *     indicators: list<string>,
     *     summary: string,
     *     guidance: string,
     *     rulesVersion: string
     * }
     */
    public function analyze(string $type, string $input, array $ruleConfig = []): array
    {
        if (! in_array($type, ['message', 'url'], true)) {
            throw new \InvalidArgumentException('Unsupported scam analysis input type.');
        }

        $text = trim($input);
        $lower = strtolower($text);
        $indicators = [];
        $categories = [];
        $score = 0;

        $addFinding = static function (string $label, int $points, string $category) use (
            &$indicators,
            &$categories,
            &$score,
            $ruleConfig,
        ): void {
            $config = $ruleConfig[$label] ?? [];
            if (($config['enabled'] ?? null) === false) {
                return;
            }

            $indicators[$label] = true;
            $categories[$category] = true;
            $score += $config['weight'] ?? $points;
        };

        $addPattern = static function (
            string $label,
            string $pattern,
            int $points,
            string $category,
        ) use ($lower, $addFinding): void {
            if (preg_match($pattern, $lower) === 1) {
                $addFinding($label, $points, $category);
            }
        };

        $addPattern(
            'Urgent or coercive language',
            '~\b(urgent|immediately|act now|within \d+ (?:minutes?|hours?)|final warning|today only|last chance|do not delay|expires soon|within 24 hours|reply now|agaran|agad|ngayon na|kaagad|huling babala|sa loob ng \d+ (?: minuto|minuto|oras)|hanggang ngayon|mawawala na)\b~',
            1,
            'urgency',
        );
        $addPattern(
            'Account recovery or identity theft pressure',
            '~\b(account[^.!?;\n]{0,35}(?:locked|disabled|suspended|limited|na-lock|na-block|nasuspinde|na-suspend)|(?:na-lock|na-block|na-suspend|na-disable)[^.!?;\n]{0,30}account|(?:verify|update|reactivate|confirm)[^.!?;\n]{0,30}account|i-verify[^.!?;\n]{0,25}account|kumpirmahin[^.!?;\n]{0,25}account|i-update[^.!?;\n]{0,25}account|mawawala[^.!?;\n]{0,25}account)\b~',
            2,
            'account-pressure',
        );

        $credentialPattern = '~\b(?:send|share|give|provide|enter|reply with|text|submit|ask for|send mo|ibigay(?: mo)?|ipadala(?: mo)?|ibahagi|ilagay|i-send|isend|hingin)\b[^.!?;\n]{0,50}\b(?:password|passcode|one[- ]time (?:password|code)|verification code|security code|login code|otp|pin)\b~i';
        if (preg_match_all($credentialPattern, $lower, $matches, PREG_OFFSET_CAPTURE) > 0) {
            foreach ($matches[0] as [, $offset]) {
                if (! $this->isNegatedRequest($lower, $offset)) {
                    $addFinding(
                        'Requests for passwords or security codes',
                        4,
                        'credential-request',
                    );
                    break;
                }
            }
        }

        $addPattern(
            'Payment or account-verification trap',
            '~\b(?:pay|send|transfer|wire|cash in|settle|magbayad|bayaran|magpadala|ipadala|i-send|padala|mag-load|loadan)[^.!?;\n]{0,55}\b(?:money|payment|fee|tax|gift card|bitcoin|crypto|gcash|maya|cash app|zelle|venmo|bank|bayad|pera|halaga|load|tubos|delivery|customs|parcel|shipping)\b|\b(?:payment|processing|verification|delivery|customs|shipping|parcel)\s+fee\b|\b(?:bayad|bayaran|singil|tubos)[^.!?;\n]{0,35}\b(?:gcash|maya|load|padala|ngayon|agad|account|parcel|delivery)\b~',
            3,
            'payment-request',
        );
        $addPattern(
            'Requests for secrecy or isolation',
            '~\b(keep this secret|do not tell|tell no one|do not contact|avoid calling|private only|between us|share with nobody|huwag sabihin|wag sabihin|huwag ipaalam|wag ipaalam|lihim lang|sa atin lang|huwag tawagan|wag tawagan)\b~',
            2,
            'secrecy',
        );
        $addPattern(
            'Unexpected prize, reward, or refund',
            '~\b(prize|winner|reward|refund|claim your bonus|cashback|free gift|lottery|inheritance|donation payout|nanalo ka|premyo|libreng regalo|raffle winner|cash prize|i-claim|claim mo|pabuya|gantimpala)\b~',
            1,
            'unexpected-benefit',
        );

        $links = [];
        if ($type === 'url') {
            $url = $this->parseHttpUrl($text);
            if ($url === null) {
                $addFinding(
                    'Suspicious or unusual URL characteristics',
                    1,
                    'invalid-url',
                );
            } else {
                $links[] = $url;
            }
        } else {
            preg_match_all('~https?://[^\s<>"\']+~i', $text, $linkMatches);
            foreach ($linkMatches[0] ?? [] as $candidate) {
                $candidate = preg_replace('~[),.!?;:]+$~', '', $candidate) ?? $candidate;
                $url = $this->parseHttpUrl($candidate);
                if ($url !== null) {
                    $links[] = $url;
                }
            }
        }

        foreach ($links as $link) {
            $this->classifyUrl($link, $addFinding);
        }

        if ($type === 'message' && $links !== []) {
            $claims = $this->claimedBrands($text);
            foreach ($claims as $brand) {
                foreach ($links as $link) {
                    if (! $this->isOfficialDomain($link['host'], $brand)) {
                        $addFinding(
                            'Suspicious sender or domain mismatch',
                            3,
                            'claimed-brand-link-mismatch',
                        );
                        $addFinding(
                            'Impersonation or brand spoofing',
                            1,
                            'brand-link-mismatch',
                        );
                        break 2;
                    }
                }
            }
        }

        if ($type === 'message') {
            preg_match_all(
                '~\b[A-Z0-9._%+-]+@[A-Z0-9.-]+\.[A-Z]{2,}\b~i',
                $text,
                $emailMatches,
            );
            $claims = $this->claimedBrands($text);
            foreach ($emailMatches[0] ?? [] as $email) {
                $parts = explode('@', $email, 2);
                $domain = $this->normalizeHost($parts[1] ?? '');
                foreach ($claims as $brand) {
                    if (! $this->isOfficialDomain($domain, $brand)) {
                        $addFinding(
                            'Suspicious sender or domain mismatch',
                            3,
                            'sender-domain-mismatch',
                        );
                        break 2;
                    }
                }
            }
        }

        $riskLevel = $this->riskLevel($score, count($categories));
        $indicatorList = array_slice(array_keys($indicators), 0, 10);
        $summary = match ($riskLevel) {
            'high' => 'Multiple strong scam indicators were detected in this content.',
            'review' => 'Some contextual warning signs need independent verification.',
            default => 'No strong scam indicators were found in this content.',
        };
        $guidance = match ($riskLevel) {
            'high' => 'Do not reply, click, share codes, or send money until you verify through a contact method you already trust.',
            'review' => 'Check the sender and request through the official app, website, or phone number you already trust. This check does not resolve or open links.',
            default => 'No strong warning signs were detected. This is not proof that the content or link is safe.',
        };

        return [
            'risk_level' => $riskLevel,
            'score' => $score,
            'categories' => array_keys($categories),
            'indicators' => $indicatorList,
            'summary' => $summary,
            'guidance' => $guidance,
            'rulesVersion' => 'bantai-rules-1',
        ];
    }

    private function isNegatedRequest(string $text, int $matchIndex): bool
    {
        $before = substr($text, 0, $matchIndex);
        $boundary = max(
            strrpos($before, '.') === false ? -1 : strrpos($before, '.'),
            strrpos($before, '!') === false ? -1 : strrpos($before, '!'),
            strrpos($before, '?') === false ? -1 : strrpos($before, '?'),
            strrpos($before, ';') === false ? -1 : strrpos($before, ';'),
            strrpos($before, "\n") === false ? -1 : strrpos($before, "\n"),
        );
        $context = substr(
            $text,
            max($boundary + 1, $matchIndex - 45),
            $matchIndex + 20 - max($boundary + 1, $matchIndex - 45),
        );

        return preg_match(
            '~\b(?:never|do not|don\'t|does not|doesn\'t|will not|won\'t|huwag|wag|hindi kailanman)\s+(?:ever\s+)?(?:ask|request|send|share|give|provide|enter|reply|text|submit|hingi|hingin|ipadala|ibigay|ibahagi|ilagay)\b~',
            $context,
        ) === 1;
    }

    /**
     * @return array{host: string, scheme: string, port: int|null, user: string|null, pass: string|null, query: string}
     */
    private function parseHttpUrl(string $value): ?array
    {
        $candidate = str_contains($value, '://') ? $value : 'https://'.$value;
        if (preg_match('~[\x00-\x20\x7f]~', $candidate) === 1) {
            return null;
        }

        try {
            $parts = parse_url($candidate);
        } catch (\ValueError) {
            return null;
        }
        if (! is_array($parts)) {
            return null;
        }

        $scheme = strtolower((string) ($parts['scheme'] ?? ''));
        $host = $this->normalizeHost((string) ($parts['host'] ?? ''));
        $port = $parts['port'] ?? null;
        if (
            ! in_array($scheme, ['http', 'https'], true) ||
            $host === '' ||
            ($port !== null && ($port < 1 || $port > 65535))
        ) {
            return null;
        }

        return [
            'host' => $host,
            'scheme' => $scheme,
            'port' => $port,
            'user' => isset($parts['user']) ? (string) $parts['user'] : null,
            'pass' => isset($parts['pass']) ? (string) $parts['pass'] : null,
            'query' => (string) ($parts['query'] ?? ''),
        ];
    }

    private function normalizeHost(string $host): string
    {
        return strtolower(rtrim($host, '.'));
    }

    /**
     * @param  array{host: string, scheme: string, port: int|null, user: string|null, pass: string|null, query: string}  $url
     * @param  \Closure(string, int, string): void  $addFinding
     */
    private function classifyUrl(array $url, \Closure $addFinding): void
    {
        $host = $url['host'];
        $labels = explode('.', trim($host, '[]'));

        if ($url['scheme'] !== 'https') {
            $addFinding(
                'Suspicious or unusual URL characteristics',
                1,
                'transport',
            );
        }
        if (str_starts_with($host, 'xn--') || str_contains($host, '.xn--')) {
            $addFinding('Unusual URL structure', 2, 'encoded-domain');
        }
        foreach (self::SHORTENER_HOSTS as $shortener) {
            if ($host === $shortener || str_ends_with($host, '.'.$shortener)) {
                $addFinding(
                    'Shortened, hidden, or redirecting link',
                    2,
                    'shortener',
                );
                break;
            }
        }
        if (preg_match('~^\d{1,3}(?:\.\d{1,3}){3}$~', $host) === 1) {
            $addFinding(
                'Suspicious or unusual URL characteristics',
                2,
                'ip-host',
            );
        }
        if ($url['user'] !== null || $url['pass'] !== null) {
            $addFinding(
                'Domain or sender claims need independent verification',
                2,
                'embedded-credentials',
            );
        }
        if ($url['port'] !== null && ! in_array($url['port'], [80, 443], true)) {
            $addFinding('Unusual URL structure', 1, 'unusual-port');
        }
        if (count($labels) > 5) {
            $addFinding('Unusual URL structure', 1, 'deep-subdomain');
        }

        $redirectParameters = [
            'continue', 'dest', 'destination', 'next', 'redirect',
            'redirect_uri', 'return', 'returnto', 'target', 'to', 'url',
        ];
        if ($this->hasExternalRedirectParameter($url['query'], $redirectParameters)) {
            $addFinding(
                'Shortened, hidden, or redirecting link',
                2,
                'redirect-parameter',
            );
        }

        foreach (self::BRANDS as $brand => $_domains) {
            $containsBrand = false;
            foreach ($labels as $label) {
                if (in_array($brand, preg_split('~[-_]~', $label) ?: [], true)) {
                    $containsBrand = true;
                    break;
                }
            }
            if ($containsBrand && ! $this->isOfficialDomain($host, $brand)) {
                $addFinding('Impersonation or brand spoofing', 3, 'brand-'.$brand);
                break;
            }
            if ($this->isOfficialDomain($host, $brand)) {
                continue;
            }

            $hostLabels = [];
            foreach ($labels as $label) {
                foreach (preg_split('~[-_]~', $label) ?: [] as $part) {
                    if (strlen($part) >= 4) {
                        $hostLabels[] = $part;
                    }
                }
            }
            foreach ($hostLabels as $hostLabel) {
                if ($this->editDistanceAtMostOne($hostLabel, $brand)) {
                    $addFinding(
                        'Impersonation or brand spoofing',
                        3,
                        'lookalike-'.$brand,
                    );
                    break 2;
                }
            }
        }
    }

    /**
     * @param  list<string>  $redirectParameters
     */
    private function hasExternalRedirectParameter(string $query, array $redirectParameters): bool
    {
        if ($query === '') {
            return false;
        }

        foreach (explode('&', $query) as $pair) {
            [$rawKey, $rawValue] = array_pad(explode('=', $pair, 2), 2, '');
            $key = strtolower(urldecode($rawKey));
            if (! in_array($key, $redirectParameters, true)) {
                continue;
            }
            $value = urldecode($rawValue);
            if (
                preg_match('~^(?:https?://|//)~i', $value) === 1 ||
                preg_match('~https?%3a%2f%2f~i', $value) === 1
            ) {
                return true;
            }
        }

        return false;
    }

    /**
     * @return list<string>
     */
    private function claimedBrands(string $text): array
    {
        $claims = [];
        foreach (array_keys(self::BRANDS) as $brand) {
            if (preg_match('~\b'.preg_quote($brand, '~').'\b~i', $text) === 1) {
                $claims[] = $brand;
            }
        }

        return $claims;
    }

    private function isOfficialDomain(string $host, string $brand): bool
    {
        foreach (self::BRANDS[$brand] ?? [] as $domain) {
            if ($host === $domain || str_ends_with($host, '.'.$domain)) {
                return true;
            }
        }

        return false;
    }

    private function editDistanceAtMostOne(string $left, string $right): bool
    {
        if (abs(strlen($left) - strlen($right)) > 1 || $left === $right) {
            return false;
        }

        if (strlen($left) === strlen($right)) {
            $mismatches = [];
            for ($index = 0; $index < strlen($left); $index++) {
                if ($left[$index] !== $right[$index]) {
                    $mismatches[] = $index;
                }
            }
            if (
                count($mismatches) === 2 &&
                $mismatches[1] === $mismatches[0] + 1 &&
                $left[$mismatches[0]] === $right[$mismatches[1]] &&
                $left[$mismatches[1]] === $right[$mismatches[0]]
            ) {
                return true;
            }
        }

        $leftIndex = 0;
        $rightIndex = 0;
        $edits = 0;
        while ($leftIndex < strlen($left) && $rightIndex < strlen($right)) {
            if ($left[$leftIndex] === $right[$rightIndex]) {
                $leftIndex++;
                $rightIndex++;

                continue;
            }

            if (++$edits > 1) {
                return false;
            }
            if (strlen($left) > strlen($right)) {
                $leftIndex++;
            } elseif (strlen($right) > strlen($left)) {
                $rightIndex++;
            } else {
                $leftIndex++;
                $rightIndex++;
            }
        }

        return $edits + (int) (
            $leftIndex < strlen($left) || $rightIndex < strlen($right)
        ) <= 1;
    }

    private function riskLevel(int|float $score, int $categoryCount): string
    {
        if ($score >= 6 && $categoryCount >= 2) {
            return 'high';
        }
        if ($score >= 3) {
            return 'review';
        }

        return 'low';
    }
}
