<!doctype html>
<html lang="en">
<body style="margin:0;background:#f6f3fb;padding:32px 16px;font-family:Arial,sans-serif;color:#211633">
    <div style="max-width:520px;margin:0 auto;background:#fff;border:1px solid #e8e1f1;border-radius:20px;padding:32px">
        <p style="margin:0 0 8px;color:#6d3bd1;font-size:12px;font-weight:700;letter-spacing:1.4px">CYVORA FAMILY</p>
        <h1 style="margin:0 0 14px;font-size:24px;line-height:1.3">Join {{ $familyName }}</h1>
        <p style="margin:0 0 24px;color:#62576f;line-height:1.6">You've been invited to join this family circle as a {{ $roleLabel }}.</p>
        <p style="margin:0 0 8px;font-size:13px;font-weight:700">Your invitation code</p>
        <div style="padding:16px;background:#f3eefb;border-radius:12px;text-align:center;font-family:monospace;font-size:18px;letter-spacing:1.5px;overflow-wrap:anywhere">{{ $token }}</div>
        <p style="margin:20px 0 8px;color:#40364c;line-height:1.6">Open Cyvora, go to <strong>Family protection</strong>, choose <strong>Accept an invitation</strong>, and enter this code.</p>
        <p style="margin:0;color:#756b80;font-size:13px;line-height:1.6">The code expires {{ $expiresOn }} and only works for the Cyvora account verified with this email address. Ignore this message if you weren't expecting it.</p>
    </div>
</body>
</html>
