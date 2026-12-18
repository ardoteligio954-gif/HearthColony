# Упаковка без установок: нужен только Windows PowerShell (он уже есть в Windows 10/11).
# Запуск: ПКМ по файлу -> "Выполнить с помощью PowerShell"  (или: powershell -ExecutionPolicy Bypass -File pack.ps1)
$ErrorActionPreference = 'Stop'
$root = $PSScriptRoot
$out  = Join-Path $root 'dist'
if (Test-Path $out) { Remove-Item $out -Recurse -Force }
New-Item -ItemType Directory -Force $out | Out-Null

# 1) Ресурс-пак (отдельный zip: текстуры/модели/lang, можно кидать в resourcepacks)
$rp = Join-Path $out 'rp'
New-Item -ItemType Directory -Force $rp | Out-Null
Copy-Item (Join-Path $root 'src/main/resources/assets') $rp -Recurse
Copy-Item (Join-Path $root 'resourcepack/pack.mcmeta') $rp
Compress-Archive -Path (Join-Path $rp '*') -DestinationPath (Join-Path $out 'HearthColony-resourcepack.zip') -Force
Remove-Item $rp -Recurse -Force

# 2) Проект целиком (для GitHub/Gradle), без мусора
$stage = Join-Path $out 'proj'
New-Item -ItemType Directory -Force $stage | Out-Null
Get-ChildItem $root -Force | Where-Object { $_.Name -notin @('dist','build','.gradle','run','.git') } |
  ForEach-Object { Copy-Item $_.FullName $stage -Recurse -Force }
Compress-Archive -Path (Join-Path $stage '*') -DestinationPath (Join-Path $out 'HearthColony-project.zip') -Force
Remove-Item $stage -Recurse -Force

# 3) Если рядом лежит собранный мод - положим его в dist
$jar = Get-ChildItem (Join-Path $root 'build/libs') -Filter '*.jar' -ErrorAction SilentlyContinue |
       Where-Object { $_.Name -notmatch 'sources' } | Select-Object -First 1
if ($jar) { Copy-Item $jar.FullName $out }

Write-Host "Готово: $out"
Get-ChildItem $out | Format-Table Name, Length
