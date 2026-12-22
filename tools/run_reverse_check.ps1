$ErrorActionPreference = 'Continue'
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

$src = Join-Path $root 'native'
$rev = Join-Path $root 'build\reverse\native'
if (Test-Path (Join-Path $root 'build\reverse')) { Remove-Item -Recurse -Force (Join-Path $root 'build\reverse') }
New-Item -ItemType Directory -Force -Path (Split-Path $rev) | Out-Null
Copy-Item -Recurse $src $rev

$mesher = Join-Path $rev 'src\mesher.cpp'
$content = Get-Content $mesher -Raw
$broken = $content -replace 'in_bounds\(nx, ny, nz\) && voxels\[index_of\(nx, ny, nz\)\] != 0', 'false'
if ($broken -eq $content) { throw 'reverse patch did not match' }
Set-Content -Path $mesher -Value $broken -Encoding UTF8

cmake -S $rev -B (Join-Path $root 'build\reverse\build') -G 'Visual Studio 18 2026' -A x64 | Out-Host
cmake --build (Join-Path $root 'build\reverse\build') --config Release | Out-Host
$exe = Join-Path $root 'build\reverse\build\Release\voxelhorizon_mesher_bench.exe'
$out = & $exe (Join-Path $root 'build\evidence\p0\bench_data.bin') 5
$out | Out-Host
$m = [regex]::Match($out, 'CPP count=(\d+) checksum=(0x[0-9a-fA-F]+)')
if (-not $m.Success) { throw 'reverse bench produced no parseable result' }
$base = Get-Content (Join-Path $root 'build\evidence\p0\java_mesher_bench.txt') -Raw
$bm = [regex]::Match($base, 'JAVA count=(\d+) checksum=(0x[0-9a-fA-F]+)')
$same = ($m.Groups[1].Value -eq $bm.Groups[1].Value -and $m.Groups[2].Value.ToLower() -eq $bm.Groups[2].Value.ToLower())
$result = if ($same) { 'REVERSE_CHECK=FAIL (broken mesher still matched baseline)' } else { "REVERSE_CHECK=PASS (broken count=$($m.Groups[1].Value) != baseline=$($bm.Groups[1].Value))" }
Set-Content -Path (Join-Path $root 'build\evidence\p0\reverse_check.txt') -Value $result -Encoding UTF8
Write-Host $result
if ($same) { exit 1 }
exit 0
