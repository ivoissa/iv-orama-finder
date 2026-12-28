$ErrorActionPreference = 'Stop'
Push-Location (Join-Path $PSScriptRoot '..')
$build = Join-Path ([System.IO.Path]::GetTempPath()) ([guid]::NewGuid().ToString())
New-Item -ItemType Directory -Path $build | Out-Null
try {
    $files = @(Get-ChildItem 'app/src/main/java/fr/ivorama/finder/core/*.java' | ForEach-Object {$_.FullName})
    $files += (Resolve-Path 'app/src/test/java/fr/ivorama/finder/core/CoreChecks.java').Path
    & javac --release 17 -encoding UTF-8 -d $build @files
    if ($LASTEXITCODE -ne 0) { throw 'Échec compilation Java' }
    & java -cp $build fr.ivorama.finder.core.CoreChecks
    if ($LASTEXITCODE -ne 0) { throw 'Échec des tests' }
} finally {
    Remove-Item -Recurse -Force $build
    Pop-Location
}
