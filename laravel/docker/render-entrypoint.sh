#!/bin/sh
set -eu

if [ -n "${APP_KEY:-}" ] && [ "${APP_KEY#base64:}" = "$APP_KEY" ]; then
    decoded_key_length=$(printf '%s' "$APP_KEY" | base64 --decode 2>/dev/null | wc -c | tr -d '[:space:]')
    if [ "$decoded_key_length" = "32" ]; then
        export APP_KEY="base64:$APP_KEY"
    fi
fi

php artisan config:cache
php artisan view:cache

chown -R www-data:www-data storage bootstrap/cache

exec apache2-foreground
