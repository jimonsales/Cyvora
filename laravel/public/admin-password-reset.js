document.addEventListener('DOMContentLoaded', () => {
    const form = document.querySelector('[data-reset-form]');
    if (!form) {
        return;
    }

    const tokenField = form.querySelector('input[name="access_token"]');
    const refreshTokenField = form.querySelector('input[name="refresh_token"]');
    const submitButton = form.querySelector('button[type="submit"]');
    const message = form.querySelector('[data-reset-message]');
    const eyebrow = document.querySelector('[data-reset-eyebrow]');
    const hash = new URLSearchParams(window.location.hash.slice(1));
    const accessToken = hash.get('access_token');
    const refreshToken = hash.get('refresh_token');
    const type = hash.get('type');

    window.history.replaceState(null, document.title, window.location.pathname + window.location.search);

    if (!['invite', 'recovery'].includes(type) || !accessToken) {
        message.textContent = 'This invitation or recovery link is invalid or expired. Request a new link.';
        return;
    }

    tokenField.value = accessToken;
    if (refreshTokenField && refreshToken) {
        refreshTokenField.value = refreshToken;
    }
    submitButton.disabled = false;
    if (eyebrow) {
        eyebrow.textContent = type === 'invite' ? 'ACCOUNT INVITATION' : 'ACCOUNT RECOVERY';
    }
    message.textContent = type === 'invite'
        ? 'Invitation verified. Choose a password to activate your account.'
        : 'Recovery link verified. Choose a new password.';
});
