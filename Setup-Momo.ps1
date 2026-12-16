# Run once in Windows PowerShell. Never commit your signing key.
$ErrorActionPreference = 'Stop'
$repo = 'Zaiknight/QuizAssignmentTrackerBot'
$dir = Join-Path $HOME '.momo'
$key = Join-Path $dir 'release.jks'

if (!(Get-Command gh -ErrorAction SilentlyContinue)) { throw 'Install GitHub CLI first.' }
$tool = Get-Command keytool.exe -ErrorAction SilentlyContinue
if (!$tool) {
    $tool = Get-ChildItem "$env:ProgramFiles\Java\jdk-*\bin\keytool.exe" |
        Sort-Object LastWriteTime -Descending | Select-Object -First 1
    if (!$tool) { throw 'Install a JDK first.' }
    $keytool = $tool.FullName
} else { $keytool = $tool.Source }

gh auth status --hostname github.com
if ($LASTEXITCODE) {
    gh auth login --hostname github.com --web --git-protocol https --skip-ssh-key
    if ($LASTEXITCODE) { throw 'GitHub login failed.' }
}
$canAdmin = gh api "repos/$repo" --jq '.permissions.admin'
if ($LASTEXITCODE -or $canAdmin -ne 'true') { throw "Sign into an admin account for $repo." }
$names = gh secret list --repo $repo --json name --jq '.[].name'
if ($LASTEXITCODE) { throw 'Cannot check existing secrets.' }
if ($names -contains 'MOMO_KEYSTORE' -or $names -contains 'MOMO_PASSWORD') {
    throw 'Signing secrets already exist. Do not replace the release key.'
}
if (Test-Path -LiteralPath $key) { throw "A signing key already exists at $key. Keep it safe and reuse it." }
New-Item -ItemType Directory -Force -Path $dir | Out-Null
$secure = Read-Host 'Choose a unique keystore password (16+ characters). Save it in your password manager' -AsSecureString
if ($secure.Length -lt 16) { throw 'Password too short.' }
try {
    $env:MOMO_PASSWORD = [Net.NetworkCredential]::new('', $secure).Password
    if ($env:MOMO_PASSWORD -notmatch '^[!-~]+$') { throw 'Use printable ASCII characters without spaces.' }
    & $keytool -genkeypair -keystore $key -storetype JKS -alias momo -keyalg RSA -keysize 3072 -validity 12000 -dname 'CN=Momo' -storepass:env MOMO_PASSWORD -keypass:env MOMO_PASSWORD
    if ($LASTEXITCODE) { throw 'Key generation failed.' }
    Write-Host "Back up $key and keep the password separately."
    [Convert]::ToBase64String([IO.File]::ReadAllBytes($key)) | gh secret set MOMO_KEYSTORE --repo $repo
    if ($LASTEXITCODE) { throw 'Keystore upload failed. Keep the original key.' }
    $env:MOMO_PASSWORD | gh secret set MOMO_PASSWORD --repo $repo
    if ($LASTEXITCODE) { throw 'Only the password upload failed. Add MOMO_PASSWORD in Actions secrets.' }
} finally {
    Remove-Item Env:MOMO_PASSWORD -ErrorAction SilentlyContinue
    $secure.Dispose()
}
gh workflow run android.yml --repo $repo --ref main
if ($LASTEXITCODE) { throw 'Secrets saved. Start Android build manually from Actions on main.' }
Write-Host "First build requested. Check https://github.com/$repo/actions"
