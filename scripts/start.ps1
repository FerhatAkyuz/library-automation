<#
  Kütüphane Otomasyonu - tek komutla başlatma (Windows PowerShell).
  Kullanım:  .\scripts\start.ps1
  Yaptığı:   Docker çalışıyor mu bakar, PostgreSQL'i başlatır, hazır olmasını bekler,
             uygulamayı açar.
#>
$ErrorActionPreference = "Stop"
Set-Location (Split-Path -Parent $PSScriptRoot)

if (-not (Test-Path ".env")) {
    Write-Host ".env bulunamadi. Once: copy .env.example .env  (sonra sifreleri duzenle)" -ForegroundColor Red
    exit 1
}

docker info *> $null
if ($LASTEXITCODE -ne 0) {
    Write-Host "Docker calismiyor. Docker Desktop'i ac, tamamen baslayinca tekrar dene." -ForegroundColor Red
    exit 1
}

Write-Host "PostgreSQL baslatiliyor..." -ForegroundColor Cyan
docker compose up -d postgres

Write-Host "Veritabaninin hazir olmasi bekleniyor..." -ForegroundColor Cyan
$ready = $false
for ($i = 0; $i -lt 30; $i++) {
    $status = docker inspect --format "{{.State.Health.Status}}" library-postgres 2>$null
    if ($status -eq "healthy") { $ready = $true; break }
    Start-Sleep -Seconds 2
}
if (-not $ready) {
    Write-Host "Veritabani hazir olmadi. 'docker compose logs --tail 30' ile bak." -ForegroundColor Red
    exit 1
}

Write-Host "Uygulama aciliyor..." -ForegroundColor Green
mvn javafx:run
