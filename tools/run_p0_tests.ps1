param(
    [switch]$SkipBuild,
    [int]$Iterations = 50
)

$ErrorActionPreference = 'Continue'
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

$lwjgl = 'D:\mc\.minecraft\libraries\org\lwjgl'
$glfwLib = Join-Path $root 'tools\gl_probe\lib'
$glfwJar = Join-Path $glfwLib 'lwjgl-glfw-3.4.3.jar'
$glfwNatives = Join-Path $glfwLib 'lwjgl-glfw-3.4.3-natives-windows.jar'
$lwjglJar = Join-Path $lwjgl 'lwjgl\3.4.3\lwjgl-3.4.3.jar'
$lwjglNatives = Join-Path $lwjgl 'lwjgl\3.4.3\lwjgl-3.4.3-natives-windows.jar'
$glJar = Join-Path $lwjgl 'lwjgl-opengl\3.4.3\lwjgl-opengl-3.4.3.jar'
$glNatives = Join-Path $lwjgl 'lwjgl-opengl\3.4.3\lwjgl-opengl-3.4.3-natives-windows.jar'

foreach ($p in @($glfwJar, $glfwNatives, $lwjglJar, $lwjglNatives, $glJar, $glNatives)) {
    if (-not (Test-Path $p)) { throw "missing LWJGL dependency: $p" }
}

$evidence = Join-Path $root 'build\evidence\p0'
New-Item -ItemType Directory -Force -Path $evidence | Out-Null

if (-not $SkipBuild) {
    Write-Host '[1/4] build native (CMake + MSVC)'
    cmake -S native -B build\native -G 'Visual Studio 18 2026' -A x64 | Out-Host
    if ($LASTEXITCODE -ne 0) { throw "cmake configure failed ($LASTEXITCODE)" }
    cmake --build build\native --config Release | Out-Host
    if ($LASTEXITCODE -ne 0) { throw "cmake build failed ($LASTEXITCODE)" }

    Write-Host '[2/4] compile GL probe + Java benchmark'
    New-Item -ItemType Directory -Force -Path build\gl_probe, build\bench\java | Out-Null
    javac -cp "$glfwJar;$glfwNatives;$lwjglJar;$lwjglNatives;$glJar;$glNatives" -d build\gl_probe tools\gl_probe\GlProbe.java | Out-Host
    if ($LASTEXITCODE -ne 0) { throw "javac GlProbe failed ($LASTEXITCODE)" }
    javac -d build\bench\java bench\java\JavaMesherBench.java | Out-Host
    if ($LASTEXITCODE -ne 0) { throw "javac JavaMesherBench failed ($LASTEXITCODE)" }
}

Write-Host '[3/4] run GL 4.6 probe'
$cp = "$glfwJar;$glfwNatives;$lwjglJar;$lwjglNatives;$glJar;$glNatives"
java --enable-native-access=ALL-UNNAMED -cp "build\gl_probe;$cp" GlProbe 2>$null | Tee-Object -FilePath (Join-Path $evidence 'gl_probe.txt') | Out-Host
if ($LASTEXITCODE -ne 0) { throw "GL probe exit $LASTEXITCODE" }
$gl = Get-Content (Join-Path $evidence 'gl_probe.txt') -Raw
foreach ($needle in @('GL_VERSION=4.6.0', 'REQUIRED_EXTS_OK=true', 'COMPUTE_SHADER_COMPILED=true', 'COMPUTE_PROGRAM_LINKED=true', 'COMPUTE_DISPATCH_VERIFIED=true', 'GL_PROBE_OK=true', 'EXT_NV_mesh_shader=false')) {
    if ($gl -notmatch [regex]::Escape($needle)) { throw "GL probe missing: $needle" }
}

Write-Host '[4/4] run mesher benchmarks and compare'
java -cp build\bench\java JavaMesherBench --generate (Join-Path $evidence 'bench_data.bin') | Out-Host
if ($LASTEXITCODE -ne 0) { throw "generate data failed ($LASTEXITCODE)" }
$javaOut = java -cp build\bench\java JavaMesherBench (Join-Path $evidence 'bench_data.bin') $Iterations
$javaOut | Tee-Object -FilePath (Join-Path $evidence 'java_mesher_bench.txt') | Out-Host
$cppOut = & .\build\native\Release\voxelhorizon_mesher_bench.exe (Join-Path $evidence 'bench_data.bin') $Iterations
$cppOut | Tee-Object -FilePath (Join-Path $evidence 'cpp_mesher_bench.txt') | Out-Host
if ($LASTEXITCODE -ne 0) { throw "cpp bench exit $LASTEXITCODE" }

$j = [regex]::Match($javaOut, 'JAVA count=(\d+) checksum=(0x[0-9a-fA-F]+) total_ms=([0-9.]+) us_per_iter=([0-9.]+)')
$c = [regex]::Match($cppOut, 'CPP count=(\d+) checksum=(0x[0-9a-fA-F]+) total_ms=([0-9.]+) us_per_iter=([0-9.]+)')
if (-not $j.Success -or -not $c.Success) { throw 'could not parse benchmark output' }
if ($j.Groups[1].Value -ne $c.Groups[1].Value) { throw "count mismatch Java=$($j.Groups[1].Value) C++=$($c.Groups[1].Value)" }
if ($j.Groups[2].Value.ToLower() -ne $c.Groups[2].Value.ToLower()) { throw "checksum mismatch Java=$($j.Groups[2].Value) C++=$($c.Groups[2].Value)" }
$speedup = [double]$j.Groups[4].Value / [double]$c.Groups[4].Value
$summary = @(
    'P0 PASS',
    "$($gl -split "`n" | Where-Object {$_ -like 'GL_VERSION=*'} | Select-Object -First 1)",
    "count=$($j.Groups[1].Value) checksum=$($j.Groups[2].Value)",
    "java_us_per_iter=$($j.Groups[4].Value) cpp_us_per_iter=$($c.Groups[4].Value) speedup=$('{0:F2}' -f $speedup)x"
) -join "`n"
Set-Content -Path (Join-Path $evidence 'summary.txt') -Value $summary -Encoding UTF8
Write-Host $summary
exit 0
