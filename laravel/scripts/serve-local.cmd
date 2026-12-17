@echo off
setlocal

set "PROJECT_ROOT=%~dp0.."
set "PUBLIC_PATH=%PROJECT_ROOT%\public"
set "ROUTER_PATH=%PROJECT_ROOT%\vendor\laravel\framework\src\Illuminate\Foundation\resources\server.php"
set "CA_BUNDLE=%LOCALAPPDATA%\Cyvora\certs\cacert.pem"

if not exist "%CA_BUNDLE%" (
    echo The local CA bundle was not found at "%CA_BUNDLE%". 1>&2
    exit /b 1
)

if not exist "%PUBLIC_PATH%\index.php" (
    echo The Laravel public entrypoint was not found. 1>&2
    exit /b 1
)

if not exist "%ROUTER_PATH%" (
    echo The Laravel development server router was not found. Run composer install first. 1>&2
    exit /b 1
)

pushd "%PUBLIC_PATH%"
php -d "curl.cainfo=%CA_BUNDLE%" -d "openssl.cafile=%CA_BUNDLE%" -S 127.0.0.1:8000 -t "%PUBLIC_PATH%" "%ROUTER_PATH%"
set "EXIT_CODE=%ERRORLEVEL%"
popd
exit /b %EXIT_CODE%
