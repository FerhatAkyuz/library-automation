# Kullanim (proje kok klasorunde):
#   .\unify-enums.ps1            -> yalnizca RAPOR (hicbir sey degismez)
#   .\unify-enums.ps1 -Uygula    -> kopyalari siler, importlari domain.enums'a ceker
param([switch]$Uygula)
$ErrorActionPreference = "Stop"
$root  = (Get-Location).Path
$main  = Join-Path $root "src\main\java\com\library\domain"
$names = @("LoanStatus", "MembershipType")
$utf8  = New-Object System.Text.UTF8Encoding($false)

function Get-Constants([string]$path) {
  $t = [System.IO.File]::ReadAllText($path, $utf8)
  $m = [regex]::Match($t, 'enum\s+\w+\s*\{([^;}]*)')
  if (-not $m.Success) { return @() }
  return @([regex]::Matches($m.Groups[1].Value, '(?m)^\s*([A-Z][A-Z0-9_]*)\s*(?:\(|,|$)') | ForEach-Object { $_.Groups[1].Value })
}

# 1) Kopyalarin sabitlerini karsilastir
foreach ($n in $names) {
  $canon = Join-Path $main "enums\$n.java"
  $dup   = Join-Path $main "model\$n.java"
  if (-not (Test-Path $canon)) { throw "$canon yok; kanonik dosya bulunamadi." }
  if (-not (Test-Path $dup))   { Write-Host "$n : model kopyasi yok, atlandi"; continue }
  $c1 = Get-Constants $canon; $c2 = Get-Constants $dup
  Write-Host ("{0}  enums : {1}" -f $n, ($c1 -join ", "))
  Write-Host ("{0}  model : {1}" -f $n, ($c2 -join ", "))
  $missing = @($c2 | Where-Object { $c1 -notcontains $_ })
  if ($missing.Count -gt 0) {
    throw "$n : model kopyasinda enums'ta olmayan sabit(ler) var: $($missing -join ', '). Once enums kopyasina ekleyin, sonra tekrar calistirin."
  }
}

# 2) Etkilenecek dosyalar
$files = Get-ChildItem (Join-Path $root "src") -Recurse -Filter *.java
$plan = @()
foreach ($f in $files) {
  $t = [System.IO.File]::ReadAllText($f.FullName, $utf8)
  $isDup = $names | Where-Object { $f.FullName -like "*\domain\model\$_.java" }
  if ($isDup) { continue }
  $pkg = [regex]::Match($t, '(?m)^package\s+([\w.]+);').Groups[1].Value
  foreach ($n in $names) {
    $uses = [regex]::IsMatch($t, "\b$n\b")
    if (-not $uses) { continue }
    $hasOld  = $t.Contains("import com.library.domain.model.$n;")
    $hasNew  = $t.Contains("import com.library.domain.enums.$n;")
    $wild    = $t.Contains("import com.library.domain.model.*;")
    $samePkg = ($pkg -eq "com.library.domain.model")
    if ($hasOld -or ($wild -and -not $hasNew) -or ($samePkg -and -not $hasNew)) {
      $plan += [pscustomobject]@{ File = $f.FullName.Replace($root + "\", ""); Enum = $n; Neden = $(if ($hasOld) {"eski import"} elseif ($samePkg) {"ayni paket (import yok)"} else {"joker import"}) }
    }
  }
}
$plan | Format-Table -AutoSize
Write-Host ("Etkilenen satir: {0}" -f $plan.Count)
if (-not $Uygula) { Write-Host "RAPOR modu: degisiklik yapilmadi. Uygulamak icin: .\unify-enums.ps1 -Uygula"; return }

# 3) Uygula
foreach ($grp in ($plan | Group-Object File)) {
  $path = Join-Path $root $grp.Name
  $t = [System.IO.File]::ReadAllText($path, $utf8)
  foreach ($e in ($grp.Group | Select-Object -ExpandProperty Enum -Unique)) {
    $t = $t.Replace("import com.library.domain.model.$e;", "import com.library.domain.enums.$e;")
    if (-not $t.Contains("import com.library.domain.enums.$e;")) {
      $t = [regex]::Replace($t, '(?m)^(package\s+[\w.]+;\r?\n)', "`$1`nimport com.library.domain.enums.$e;`n", 1)
    }
  }
  [System.IO.File]::WriteAllText($path, $t, $utf8)
}
foreach ($n in $names) {
  $dup = Join-Path $main "model\$n.java"
  if (Test-Path $dup) { Remove-Item $dup; Write-Host "silindi: $dup" }
}
Write-Host "Tamam. Simdi: mvn clean verify"
