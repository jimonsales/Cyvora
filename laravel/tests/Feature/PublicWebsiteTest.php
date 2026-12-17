<?php

namespace Tests\Feature;

use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Support\Facades\DB;
use Tests\TestCase;

class PublicWebsiteTest extends TestCase
{
    use RefreshDatabase;

    public function test_root_redirects_to_the_admin_sign_in(): void
    {
        $this->get('/')
            ->assertRedirect('/admin/login');
    }

    public function test_home_page_uses_the_public_website_and_links_the_public_sections(): void
    {
        $this->get('/website')
            ->assertOk()
            ->assertSee('The official Cyvora app website')
            ->assertSee('Quick Scan')
            ->assertSee('Full Scan')
            ->assertSee('location monitoring is not available')
            ->assertSee('does not read your inbox or message history')
            ->assertSee(route('site.feedback'))
            ->assertSee(route('site.security-report'))
            ->assertSee(route('legal.terms'))
            ->assertSee(route('legal.privacy'));
    }

    public function test_feedback_form_saves_contact_details_only_with_consent(): void
    {
        $response = $this->from('/feedback')->post('/feedback', [
            'category' => 'privacy',
            'message' => 'Please explain how long my account information is retained.',
            'contactAllowed' => '1',
            'contactEmail' => 'person@example.test',
        ]);

        $response->assertRedirect('/feedback')
            ->assertSessionHas('submissionReference');

        $this->assertDatabaseHas('website_feedback_submissions', [
            'category' => 'privacy',
            'contact_email' => 'person@example.test',
            'contact_allowed' => 1,
        ]);
    }

    public function test_feedback_form_does_not_store_contact_details_without_consent(): void
    {
        $this->from('/feedback')->post('/feedback', [
            'category' => 'feedback',
            'message' => 'Please add a clearer explanation to the scan result.',
            'contactEmail' => 'person@example.test',
        ])->assertRedirect('/feedback');

        $this->assertDatabaseHas('website_feedback_submissions', [
            'category' => 'feedback',
            'contact_email' => null,
            'contact_allowed' => 0,
        ]);
    }

    public function test_invalid_feedback_is_not_saved(): void
    {
        $this->from('/feedback')->post('/feedback', [
            'category' => 'unknown',
            'message' => 'short',
            'contactAllowed' => '1',
            'contactEmail' => 'not-an-email',
        ])->assertRedirect('/feedback')
            ->assertSessionHasErrors(['category', 'message', 'contactEmail']);

        $this->assertSame(0, DB::table('website_feedback_submissions')->count());
    }

    public function test_security_report_form_saves_report_and_optional_contact(): void
    {
        $response = $this->from('/security-report')->post('/security-report', [
            'summary' => 'The account settings page exposed a private value in the browser.',
            'reporterEmail' => 'researcher@example.test',
            'occurredAt' => '2026-12-17T10:00',
        ]);

        $response->assertRedirect('/security-report')
            ->assertSessionHas('submissionReference');

        $this->assertDatabaseHas('website_security_reports', [
            'summary' => 'The account settings page exposed a private value in the browser.',
            'reporter_email' => 'researcher@example.test',
            'status' => 'received',
        ]);
    }
}
