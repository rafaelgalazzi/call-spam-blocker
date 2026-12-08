param(
    [ValidateSet('Release', 'Debug')]
    [string]$Configuration = 'Release'
)

$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
Push-Location $projectRoot
$oldKeyStore = $env:BLOCKER_KEYSTORE
$oldStorePassword = $env:BLOCKER_STORE_PASSWORD
$oldKeyPassword = $env:BLOCKER_KEY_PASSWORD
try {
    if (-not $env:JAVA_HOME -or -not (Test-Path -LiteralPath "$env:JAVA_HOME/bin/java.exe")) {
        throw 'Set JAVA_HOME to a JDK 17 or newer installation supported by Gradle.'
    }
    if ($Configuration -eq 'Release') {
        $signingDirectory = Join-Path $projectRoot '.local/signing'
        $keyPath = Join-Path $signingDirectory 'release.jks'
        $metadataPath = Join-Path $signingDirectory 'credentials.json'
        New-Item -ItemType Directory -Force -Path $signingDirectory | Out-Null
        if ((Test-Path -LiteralPath $keyPath) -xor (Test-Path -LiteralPath $metadataPath)) {
            throw 'Incomplete signing files. Restore the existing key and credentials from your backup; do not replace the key for an installed app.'
        }
        if (-not (Test-Path -LiteralPath $keyPath)) {
            $secretBytes = New-Object byte[] 32
            $random = [System.Security.Cryptography.RandomNumberGenerator]::Create()
            try { $random.GetBytes($secretBytes) } finally { $random.Dispose() }
            $signingPassword = [Convert]::ToBase64String($secretBytes)
            $env:BLOCKER_STORE_PASSWORD = $signingPassword
            $env:BLOCKER_KEY_PASSWORD = $signingPassword
            & "$env:JAVA_HOME/bin/keytool.exe" -genkeypair -noprompt -keystore $keyPath `
                -storepass:env BLOCKER_STORE_PASSWORD -keypass:env BLOCKER_KEY_PASSWORD `
                -alias local-app -keyalg RSA -keysize 3072 -validity 10000 `
                -dname 'CN=Call Spam Blocker Local'
            if ($LASTEXITCODE -ne 0) { throw 'Signing key generation failed.' }
            @{ password = $signingPassword } | ConvertTo-Json | Set-Content -LiteralPath $metadataPath -Encoding UTF8
        }
        $credentials = Get-Content -LiteralPath $metadataPath -Raw | ConvertFrom-Json
        $env:BLOCKER_KEYSTORE = $keyPath
        $env:BLOCKER_STORE_PASSWORD = $credentials.password
        $env:BLOCKER_KEY_PASSWORD = $credentials.password
    }
    & ./gradlew.bat --gradle-user-home .gradle-user-home --no-daemon "assemble$Configuration"
    if ($LASTEXITCODE -ne 0) { throw 'APK build failed.' }
    $variant = $Configuration.ToLowerInvariant()
    $source = Join-Path $projectRoot "app/build/outputs/apk/$variant/app-$variant.apk"
    if (-not (Test-Path -LiteralPath $source)) { throw "Signed APK not found: $source" }
    $artifacts = Join-Path $projectRoot 'artifacts'
    New-Item -ItemType Directory -Force -Path $artifacts | Out-Null
    $destination = Join-Path $artifacts "call-spam-blocker-$variant.apk"
    Copy-Item -LiteralPath $source -Destination $destination -Force
    $hash = (Get-FileHash -LiteralPath $destination -Algorithm SHA256).Hash.ToLowerInvariant()
    "$hash  call-spam-blocker-$variant.apk" | Set-Content -LiteralPath "$destination.sha256" -Encoding ASCII
    Write-Output "APK: $destination"
    Write-Output "SHA256: $hash"
    if ($Configuration -eq 'Release') {
        Write-Output 'Keep a private backup of .local/signing to sign future updates. Never share it with the APK.'
    }
} finally {
    $env:BLOCKER_KEYSTORE = $oldKeyStore
    $env:BLOCKER_STORE_PASSWORD = $oldStorePassword
    $env:BLOCKER_KEY_PASSWORD = $oldKeyPassword
    Pop-Location
}
