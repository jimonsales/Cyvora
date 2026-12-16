<?php

namespace Tests\Unit;

use App\Services\ScamIntelligence\ScamPatternAnalyzer;
use InvalidArgumentException;
use PHPUnit\Framework\TestCase;

final class ScamPatternAnalyzerTest extends TestCase
{
    public function test_it_detects_multiple_source_backed_scam_signals(): void
    {
        $result = (new ScamPatternAnalyzer)->analyze(
            'message',
            'URGENT: Your account is locked. Send your OTP to claim a refund at https://paypa1.example/verify',
        );

        self::assertSame('high', $result['risk_level']);
        self::assertContains('urgency', $result['categories']);
        self::assertContains('credential-request', $result['categories']);
        self::assertContains('lookalike-paypal', $result['categories']);
        self::assertContains('Requests for passwords or security codes', $result['indicators']);
        self::assertSame('bantai-rules-1', $result['rulesVersion']);
    }

    public function test_it_does_not_flag_a_supported_official_https_domain(): void
    {
        $result = (new ScamPatternAnalyzer)->analyze('url', 'https://www.google.com');

        self::assertSame('low', $result['risk_level']);
        self::assertSame(0, $result['score']);
        self::assertSame([], $result['categories']);
        self::assertSame([], $result['indicators']);
    }

    public function test_it_respects_the_source_rule_for_negated_credential_requests(): void
    {
        $result = (new ScamPatternAnalyzer)->analyze(
            'message',
            'We never ask for your password.',
        );

        self::assertNotContains('credential-request', $result['categories']);
        self::assertNotContains('Requests for passwords or security codes', $result['indicators']);
    }

    public function test_rule_configuration_can_disable_a_finding_or_override_its_weight(): void
    {
        $analyzer = new ScamPatternAnalyzer;
        $input = 'Urgent: reply now.';

        $disabled = $analyzer->analyze('message', $input, [
            'Urgent or coercive language' => ['enabled' => false],
        ]);
        self::assertSame(0, $disabled['score']);
        self::assertSame([], $disabled['categories']);

        $weighted = $analyzer->analyze('message', $input, [
            'Urgent or coercive language' => ['weight' => 4],
        ]);
        self::assertSame(4, $weighted['score']);
        self::assertSame('review', $weighted['risk_level']);
    }

    public function test_invalid_url_is_reported_without_resolving_or_opening_it(): void
    {
        $result = (new ScamPatternAnalyzer)->analyze('url', 'javascript:alert(1)');

        self::assertContains('invalid-url', $result['categories']);
        self::assertSame('low', $result['risk_level']);
    }

    public function test_unknown_types_are_not_silently_treated_as_messages(): void
    {
        $this->expectException(InvalidArgumentException::class);

        (new ScamPatternAnalyzer)->analyze('unknown', 'input');
    }
}
