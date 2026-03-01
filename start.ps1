# ReMall Spring Boot Start Script
# Auto build, clean logs, and start the application

param(
    [switch]$SkipBuild = $false,
    [switch]$Debug = $false
)

$ErrorActionPreference = "Stop"

$ScriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$ProjectRoot = $ScriptDir

# If script is in remall_spring folder, use it as project root directly
if ($ProjectRoot -like "*\remall_spring") {
    $SpringProjectPath = $ProjectRoot
} else {
    $SpringProjectPath = Join-Path $ProjectRoot "remall_spring"
}

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "  ReMall Spring Boot Start Script" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""

# Step 1: Find project path
Write-Host "[1/5] Locating project path..." -ForegroundColor Yellow

if (-not (Test-Path $SpringProjectPath)) {
    Write-Host "ERROR: Cannot find Spring Boot project: $SpringProjectPath" -ForegroundColor Red
    exit 1
}

Write-Host "  Project: $SpringProjectPath" -ForegroundColor Gray
Write-Host "  OK - Project found" -ForegroundColor Green

# Step 2: Stop existing process FIRST (before building!)
Write-Host "[2/5] Checking and stopping existing process..." -ForegroundColor Yellow

$FoundAndStopped = $false

# Method 1: Check if port 8080 is occupied (LISTENING or TIME_WAIT)
Write-Host "  Checking port 8080..." -ForegroundColor Gray
$NetstatOutput = netstat -ano 2>$null | Select-String ":8080"
foreach ($Line in $NetstatOutput) {
    if ($Line -match "LISTENING|TIME_WAIT|ESTABLISHED") {
        if ($Line -match "(\d+)\s*$") {
            $ProcessId = [int]$Matches[1]
            # Skip PID 0 (System Idle Process)
            if ($ProcessId -eq 0) { continue }
            $PortProcess = Get-Process -Id $ProcessId -ErrorAction SilentlyContinue
            if ($PortProcess) {
                Write-Host "  Found process on port 8080: PID $ProcessId ($($PortProcess.ProcessName))" -ForegroundColor Yellow
                Stop-Process -Id $ProcessId -Force -ErrorAction SilentlyContinue
                Write-Host "  Stopped PID $ProcessId" -ForegroundColor Green
                $FoundAndStopped = $true
            }
        }
    }
}

# Also check for any Java process that might be using our app
$JavaProcesses = Get-Process -Name "java" -ErrorAction SilentlyContinue | Where-Object { 
    $_.CommandLine -like "*remall*" -or $_.CommandLine -like "*remall-spring*" 
}
if ($JavaProcesses) {
    foreach ($jp in $JavaProcesses) {
        Write-Host "  Found Java process: PID $($jp.Id)" -ForegroundColor Yellow
        Stop-Process -Id $jp.Id -Force -ErrorAction SilentlyContinue
        Write-Host "  Stopped PID $($jp.Id)" -ForegroundColor Green
        $FoundAndStopped = $true
    }
}

if ($FoundAndStopped) {
    Write-Host "  OK - Old processes stopped" -ForegroundColor Green
    Start-Sleep -Seconds 5
} else {
    Write-Host "  No existing process found" -ForegroundColor Gray
}

# Step 3: Build or find JAR
Write-Host "[3/5] Checking JAR file..." -ForegroundColor Yellow

$TargetDir = Join-Path $SpringProjectPath "target"
$JarFile = $null

if (-not $SkipBuild) {
    Write-Host "  Building project..." -ForegroundColor Gray
    
    Push-Location $SpringProjectPath
    try {
        $mvnCmd = Get-Command mvn -ErrorAction SilentlyContinue
        if (-not $mvnCmd) {
            Write-Host "ERROR: Maven not found" -ForegroundColor Red
            exit 1
        }
        
        Write-Host "  Running: mvn clean package -DskipTests" -ForegroundColor Gray
        & mvn clean package -DskipTests 2>&1 | Tee-Object -Variable buildOutput | Out-Null
        
        if ($LASTEXITCODE -ne 0) {
            Write-Host "ERROR: Maven build failed" -ForegroundColor Red
            if ($Debug) {
                Write-Host $buildOutput -ForegroundColor Red
            }
            exit 1
        }
        Write-Host "  OK - Maven build successful" -ForegroundColor Green
    }
    finally {
        Pop-Location
    }
}

# Find JAR file
$JarFiles = Get-ChildItem -Path $TargetDir -Filter "*.jar" -ErrorAction SilentlyContinue | Where-Object { $_.Name -notlike "*-sources.jar" -and $_.Name -notlike "*-javadoc.jar" }
if ($JarFiles) {
    $JarFile = $JarFiles | Sort-Object LastWriteTime -Descending | Select-Object -First 1
    $JarFilePath = $JarFile.FullName
    Write-Host "  JAR: $($JarFile.Name)" -ForegroundColor Gray
    Write-Host "  OK - JAR found" -ForegroundColor Green
} else {
    Write-Host "ERROR: JAR not found. Please run build first." -ForegroundColor Red
    exit 1
}

# Step 4: Clean old logs
Write-Host "[4/5] Cleaning old logs..." -ForegroundColor Yellow

$LogDir = Join-Path $ProjectRoot "logs"
$AppLogFile = Join-Path $LogDir "app.log"
$StartLogFile = Join-Path $LogDir "startup.log"

if (-not (Test-Path $LogDir)) {
    New-Item -ItemType Directory -Path $LogDir -Force | Out-Null
    Write-Host "  Created log directory: $LogDir" -ForegroundColor Gray
}

# Try to remove old log files (may fail if locked, that's ok)
try {
    if (Test-Path $AppLogFile) {
        Remove-Item $AppLogFile -Force -ErrorAction SilentlyContinue
        Write-Host "  Removed old log: app.log" -ForegroundColor Gray
    }
} catch {
    Write-Host "  Could not remove app.log (may be in use)" -ForegroundColor Gray
}

$Timestamp = Get-Date -Format "yyyy-MM-dd HH:mm:ss"
$Header = @"
================================================================================
ReMall Spring Boot Startup Log
Time: $Timestamp
JAR: $($JarFile.Name)
================================================================================

"@
$Header | Out-File -FilePath $StartLogFile -Encoding UTF8

Write-Host "  OK - Logs prepared" -ForegroundColor Green
Write-Host "  Log dir: $LogDir" -ForegroundColor Gray

# Wait for port to be fully released
Start-Sleep -Seconds 5

# Check port again before starting
Write-Host "  Verifying port 8080 is free..." -ForegroundColor Gray
$PortCheck = netstat -ano 2>$null | Select-String ":8080\s+LISTENING"
if ($PortCheck) {
    Write-Host "  WARN: Port 8080 still in use, forcing cleanup..." -ForegroundColor Yellow
    foreach ($Line in $PortCheck) {
        if ($Line -match "LISTENING\s+(\d+)") {
            $ProcessId = [int]$Matches[1]
            Stop-Process -Id $ProcessId -Force -ErrorAction SilentlyContinue
            Write-Host "  Stopped blocking process PID $ProcessId" -ForegroundColor Yellow
        }
    }
    Start-Sleep -Seconds 2
}

# Step 5: Start application
Write-Host "[5/5] Starting application..." -ForegroundColor Yellow

$JavaOpts = @(
    "-Xms512m",
    "-Xmx1024m",
    "-XX:+UseG1GC",
    "-Dfile.encoding=UTF-8",
    "-Dserver.port=8080"
)

$ConfigPath = Join-Path $SpringProjectPath "src\main\resources\application.yml"

$JavaCmd = "java"
if (Get-Command java -ErrorAction SilentlyContinue) {
    Write-Host "  Java found" -ForegroundColor Gray
} else {
    Write-Host "ERROR: Java not found" -ForegroundColor Red
    exit 1
}

$StartArgs = $JavaOpts + @(
    "-jar",
    "`"$JarFilePath`"",
    "--spring.config.location=`"$ConfigPath`""
)

Write-Host "  Command: java $($StartArgs -join ' ')" -ForegroundColor Gray

$Process = Start-Process -FilePath $JavaCmd `
    -ArgumentList $StartArgs `
    -NoNewWindow `
    -PassThru `
    -RedirectStandardOutput $AppLogFile `
    -RedirectStandardError "$LogDir\error.log"

try {
    $Process | ForEach-Object { $_.ProcessName = "remall-spring" }
} catch {}

Write-Host ""
Write-Host "========================================" -ForegroundColor Green
Write-Host "  Application Started!" -ForegroundColor Green
Write-Host "========================================" -ForegroundColor Green
Write-Host ""
Write-Host "  PID: $($Process.Id)" -ForegroundColor Cyan
Write-Host "  Log: $AppLogFile" -ForegroundColor Cyan
Write-Host "  Startup Log: $StartLogFile" -ForegroundColor Cyan
Write-Host ""
Write-Host "  Watch log: Get-Content $AppLogFile -Wait -Tail 50" -ForegroundColor Yellow
Write-Host "  Open log: notepad $StartLogFile" -ForegroundColor Yellow
Write-Host ""

Start-Sleep -Seconds 5

if (-not $Process.HasExited) {
    Write-Host "  OK - Application is running" -ForegroundColor Green
    
    try {
        $HealthCheck = Invoke-WebRequest -Uri "http://localhost:8080/api/home" -TimeoutSec 5 -ErrorAction SilentlyContinue
        if ($HealthCheck.StatusCode -eq 200) {
            Write-Host "  OK - Health check passed" -ForegroundColor Green
        }
    } catch {
        Write-Host "  WARN - Health check failed (may still starting)" -ForegroundColor Yellow
    }
} else {
    Write-Host "ERROR: Application exited with code $($Process.ExitCode)" -ForegroundColor Red
    if (Test-Path "$LogDir\error.log") {
        Write-Host "  Error log:" -ForegroundColor Red
        Get-Content "$LogDir\error.log" | Select-Object -Last 10
    }
    exit 1
}

$PidFile = Join-Path $ProjectRoot ".app.pid"
$Process.Id | Out-File -FilePath $PidFile -Encoding UTF8

Write-Host ""
Write-Host "Use stop.ps1 to stop the application" -ForegroundColor Cyan
