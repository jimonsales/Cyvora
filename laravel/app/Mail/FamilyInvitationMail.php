<?php

namespace App\Mail;

use Illuminate\Mail\Mailable;
use Illuminate\Mail\Mailables\Content;
use Illuminate\Mail\Mailables\Envelope;
use Illuminate\Support\Carbon;

final class FamilyInvitationMail extends Mailable
{
    public function __construct(
        public readonly string $familyName,
        public readonly string $role,
        public readonly string $token,
        public readonly string $expiresAt,
    ) {}

    public function envelope(): Envelope
    {
        return new Envelope(
            subject: "You're invited to join ".$this->safeFamilyName().' on Cyvora',
        );
    }

    public function content(): Content
    {
        return new Content(
            view: 'admin.emails.family-invitation',
            text: 'admin.emails.family-invitation-text',
            with: [
                'familyName' => $this->safeFamilyName(),
                'roleLabel' => strtolower(str_replace('_', ' ', $this->role)),
                'token' => $this->token,
                'expiresOn' => Carbon::parse($this->expiresAt)->utc()->format('F j, Y \U\T\C'),
            ],
        );
    }

    private function safeFamilyName(): string
    {
        $familyName = preg_replace('/[\x00-\x1F\x7F]+/u', ' ', $this->familyName) ?? '';
        $familyName = preg_replace('/\s+/u', ' ', $familyName) ?? '';

        return mb_substr(trim($familyName), 0, 80);
    }
}
