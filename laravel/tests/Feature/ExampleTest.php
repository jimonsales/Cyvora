<?php

namespace Tests\Feature;

// use Illuminate\Foundation\Testing\RefreshDatabase;
use Tests\TestCase;

class ExampleTest extends TestCase
{
    /**
     * A basic test example.
     */
    public function test_the_root_route_serves_the_public_website(): void
    {
        $response = $this->get('/');

        $response->assertOk()
            ->assertSee('The official Cyvora app website');
    }
}
