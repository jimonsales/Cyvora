<?php

namespace Tests\Feature;

use Tests\TestCase;

class PublicLegalPagesTest extends TestCase
{
    public function test_terms_page_displays_the_confirmed_terms_as_published(): void
    {
        $this->get(route('legal.terms'))
            ->assertOk()
            ->assertSee('Terms of Service')
            ->assertDontSee('Draft — not approved for publication.')
            ->assertDontSee('Legal draft')
            ->assertDontSee('provided for review only')
            ->assertSee('Version 1.0 · Effective date: December 17, 2026 · Last updated: December 17, 2026')
            ->assertSee('4. Automated Analysis and Important Limitations')
            ->assertSee('20. Entire Agreement')
            ->assertSee('mailto:cyvora70@gmail.com')
            ->assertDontSee('[Insert legal entity name')
            ->assertSee('index, follow')
            ->assertSee(route('legal.privacy'));
    }

    public function test_privacy_page_is_public_and_published(): void
    {
        $this->get(route('legal.privacy'))
            ->assertOk()
            ->assertSee('Privacy Policy')
            ->assertDontSee('Draft — not approved for publication.')
            ->assertDontSee('Legal draft')
            ->assertDontSee('provided for review only')
            ->assertSee('Version 1.0 · Effective date: December 17, 2026')
            ->assertSee('18. Applicable Laws')
            ->assertSee('mailto:cyvora70@gmail.com')
            ->assertSee('Victoria Crossing, Tago, Surigao del Sur, Philippines')
            ->assertSee(route('site.home'))
            ->assertSee('index, follow')
            ->assertSee(route('legal.terms'));
    }
}
