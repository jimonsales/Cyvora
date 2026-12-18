<?php

namespace Tests\Feature;

use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Support\Facades\DB;
use Tests\TestCase;

class PublicSubmissionApiTest extends TestCase
{
    use RefreshDatabase;

    public function test_health_endpoint_checks_the_configured_database(): void
    {
        $this->getJson('/api/public/health')
            ->assertOk()
            ->assertJson([
                'status' => 'ok',
                'database' => 'ok',
                'supabase' => [
                    'url' => true,
                    'publishable_key' => true,
                    'service_role_key' => true,
                ],
            ]);
    }

    public function test_feedback_can_be_submitted_and_status_is_private(): void
    {
        $response = $this->postJson('/api/public/feedback', [
            'category' => 'bug',
            'message' => 'The scan history page does not load.',
            'contactAllowed' => true,
            'contactEmail' => 'reporter@example.test',
        ])->assertStatus(202)
            ->assertJsonPath('status', 'received');

        $id = $response->json('id');
        $this->assertDatabaseHas('website_feedback_submissions', [
            'id' => $id,
            'contact_email' => 'reporter@example.test',
            'contact_allowed' => 1,
        ]);

        $this->getJson('/api/public/feedback?id='.$id)
            ->assertOk()
            ->assertJsonStructure(['id', 'status', 'createdAt', 'updatedAt'])
            ->assertJsonMissingPath('contact_email')
            ->assertJsonMissingPath('message');
    }

    public function test_feedback_contact_data_is_not_stored_without_contact_consent(): void
    {
        $response = $this->postJson('/api/public/feedback', [
            'category' => 'feedback',
            'message' => 'A useful feature suggestion for the next release.',
            'contactAllowed' => false,
            'contactEmail' => 'reporter@example.test',
        ])->assertStatus(202);

        $this->assertDatabaseHas('website_feedback_submissions', [
            'id' => $response->json('id'),
            'contact_email' => null,
            'contact_allowed' => 0,
        ]);
    }

    public function test_contact_form_submissions_are_validated_and_persisted(): void
    {
        $response = $this->postJson('/api/public/feedback', [
            'name' => 'Test Reporter',
            'email' => 'reporter@example.test',
            'subject' => 'Contact request',
            'message' => 'Please respond when the issue is reviewed.',
        ])->assertStatus(202);

        $this->assertDatabaseHas('website_feedback_submissions', [
            'id' => $response->json('id'),
            'name' => 'Test Reporter',
            'contact_email' => 'reporter@example.test',
            'contact_allowed' => 1,
        ]);
    }

    public function test_invalid_or_unknown_feedback_fields_are_rejected(): void
    {
        $this->postJson('/api/public/feedback', [
            'category' => 'bug',
            'message' => 'Too short',
        ])->assertUnprocessable();

        $this->postJson('/api/public/feedback', [
            'category' => 'bug',
            'message' => 'A sufficiently long message.',
            'admin' => true,
        ])->assertUnprocessable();
    }

    public function test_security_reports_can_be_submitted_and_status_is_private(): void
    {
        $response = $this->postJson('/api/public/security', [
            'summary' => 'A report describing an issue with account access.',
            'reporterEmail' => 'researcher@example.test',
            'occurredAt' => '2026-12-11T08:30:00Z',
        ])->assertStatus(202);

        $id = $response->json('id');
        $this->assertDatabaseHas('website_security_reports', [
            'id' => $id,
            'reporter_email' => 'researcher@example.test',
        ]);

        $this->getJson('/api/public/security?id='.$id)
            ->assertOk()
            ->assertJsonMissingPath('reporter_email')
            ->assertJsonMissingPath('summary');
    }

    public function test_invalid_security_reports_and_missing_status_ids_are_rejected(): void
    {
        $this->postJson('/api/public/security', [
            'summary' => 'short',
            'unexpected' => 'field',
        ])->assertUnprocessable();

        $this->getJson('/api/public/feedback')->assertBadRequest();
        $this->getJson('/api/public/security')->assertBadRequest();
    }

    public function test_only_ip_hashes_are_persisted_for_submissions(): void
    {
        $response = $this->postJson('/api/public/feedback', [
            'category' => 'privacy',
            'message' => 'Please explain the account data retention policy.',
        ])->assertStatus(202);

        $submission = DB::table('website_feedback_submissions')
            ->where('id', $response->json('id'))
            ->first();

        $this->assertNotNull($submission);
        $this->assertSame(64, strlen($submission->source_ip_hash));
        $this->assertNotSame('127.0.0.1', $submission->source_ip_hash);
    }
}
