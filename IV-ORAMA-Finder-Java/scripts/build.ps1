$ErrorActionPreference='Stop'
Push-Location (Join-Path $PSScriptRoot '..')
try {
    New-Item -ItemType Directory -Force build/classes,build/test-classes | Out-Null
    $main=@(Get-ChildItem src/main/java -Recurse -Filter *.java | ForEach-Object {$_.FullName})
    $tests=@(Get-ChildItem src/test/java -Recurse -Filter *.java | ForEach-Object {$_.FullName})
    & javac --release 17 -encoding UTF-8 -d build/classes @main
    if($LASTEXITCODE -ne 0){throw 'Compilation principale échouée'}
    Copy-Item src/main/resources/* build/classes/ -Recurse -Force
    & javac --release 17 -encoding UTF-8 -cp build/classes -d build/test-classes @tests
    if($LASTEXITCODE -ne 0){throw 'Compilation des tests échouée'}
    & java -cp 'build/classes;build/test-classes' fr.ivorama.finder.core.CoreChecks
    if($LASTEXITCODE -ne 0){throw 'Tests core échoués'}
    & java -cp 'build/classes;build/test-classes' fr.ivorama.finder.desktop.DesktopChecks
    if($LASTEXITCODE -ne 0){throw 'Tests desktop échoués'}
    & jar --create --file build/finder-desktop.jar --main-class fr.ivorama.finder.desktop.FinderDesktop -C build/classes .
    if($LASTEXITCODE -ne 0){throw 'Création JAR échouée'}
}finally{Pop-Location}
