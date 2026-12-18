param([string]$Jar = "$PSScriptRoot\..\target\prephire-1.0.0.jar")
$ErrorActionPreference = 'Stop'
$package = (Resolve-Path -LiteralPath $Jar).Path
$testFile = Join-Path $PSScriptRoot 'ResumeScoringChecks.java'
$parent = [System.IO.Path]::GetTempPath()
$work = New-Item -ItemType Directory -Path (Join-Path $parent ('prephire-checks-' + [guid]::NewGuid().ToString('N')))
Push-Location -LiteralPath $work.FullName
try {
    $libraries = jar tf $package | Where-Object { $_ -match '^BOOT-INF/lib/jackson-(core|annotations|databind)-[^/]+\.jar$' }
    if ($LASTEXITCODE -ne 0 -or $libraries.Count -ne 3) { throw 'Cannot find the packaged Jackson libraries.' }
    jar xf $package BOOT-INF/classes $libraries
    if ($LASTEXITCODE -ne 0) { throw 'Cannot read the application classes.' }
    $classpath = "BOOT-INF/classes;BOOT-INF/lib/*;."
    javac -encoding UTF-8 -cp $classpath -d . $testFile
    if ($LASTEXITCODE -ne 0) { throw 'Cannot compile the checks. Use JDK 21.' }
    java -cp $classpath prephire.ResumeScoringChecks
    if ($LASTEXITCODE -ne 0) { throw 'Scoring checks failed.' }
} finally {
    Pop-Location
    $path = (Resolve-Path -LiteralPath $work.FullName).Path
    if ((Split-Path -Parent $path) -eq (Resolve-Path -LiteralPath $parent).Path.TrimEnd('\') -and
        (Split-Path -Leaf $path) -match '^prephire-checks-[0-9a-f]{32}$') {
        Remove-Item -LiteralPath $path -Recurse -Force
    }
}
