# ReMall Spring Boot Stop Script
# Safely stop the running Spring Boot application

$ErrorActionPreference = "Stop"

$ScriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$ProjectRoot = $ScriptDir

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "  ReMall Spring Boot Stop Script" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""

# Step 1: Find application process
Write-Host "[1/3] Looking for running process..." -ForegroundColor Yellow

$PidFile = Join-Path $ProjectRoot ".app.pid"
$Process = $null

if (Test-Path $PidFile) {
    $SavedPid = Get-Content $PidFile -ErrorAction SilentlyContinue
    if ($SavedPid) {
        $Process = Get-Process -Id $SavedPid -ErrorAction SilentlyContinue
        if ($Process) {
            Write-Host "  Found process via PID file: $($Process.Id)" -ForegroundColor Gray
        }
    }
}

if (-not $Process) {
    Write-Host "  Checking port 8080..." -ForegroundColor Gray
    
    $NetstatOutput = netstat -ano 2>$null | Select-String ":8080"
    if ($NetstatOutput) {
        $Line = $NetstatOutput | Select-Object -First 1
        if ($Line -match "LISTENING\s+(\d+)") {
            $ProcessId = [int]$Matches[1]
            $Process = Get-Process -Id $ProcessId -ErrorAction SilentlyContinue
            if ($Process) {
                Write-Host "  Found process via port: $ProcessId" -ForegroundColor Gray
            }
        }
    }
}

if (-not $Process) {
    $JavaProcesses = Get-Process -Name "java" -ErrorAction SilentlyContinue | Where-Object { 
        $_.CommandLine -like "*remall-spring*" -or $_.CommandLine -like "*remall*" 
    }
    if ($JavaProcesses) {
        $Process = $JavaProcesses | Select-Object -First 1
        Write-Host "  Found process by name: $($Process.Id)" -ForegroundColor Gray
    }
}

# Step 2: Stop the process
if ($Process) {
    Write-Host "[2/3] Stopping process (PID: $($Process.Id))..." -ForegroundColor Yellow
    
    try {
        $Process.CloseMainWindow() | Out-Null
        
        $Waited = 0
        $MaxWait = 10
        while (-not $Process.HasExited -and $Waited -lt $MaxWait) {
            Start-Sleep -Seconds 1
            $Waited++
            Write-Host "  Waiting for exit... ($Waited/$MaxWait)" -ForegroundColor Gray
        }
        
        if (-not $Process.HasExited) {
            Write-Host "  Force stopping..." -ForegroundColor Yellow
            Stop-Process -Id $Process.Id -Force
            Start-Sleep -Seconds 2
        }
        
        if ($Process.HasExited) {
            Write-Host "  OK - Process stopped (exit code: $($Process.ExitCode))" -ForegroundColor Green
        } else {
            Write-Host "ERROR: Cannot stop process" -ForegroundColor Red
            exit 1
        }
    }
    catch {
        Write-Host "ERROR: $_" -ForegroundColor Red
        exit 1
    }
} else {
    Write-Host "  WARN: No running ReMall process found" -ForegroundColor Yellow
}

# Step 3: Cleanup
Write-Host "[3/3] Cleaning up..." -ForegroundColor Yellow

if (Test-Path $PidFile) {
    Remove-Item $PidFile -Force
    Write-Host "  Removed PID file" -ForegroundColor Gray
}

$LogDir = Join-Path $ProjectRoot "logs"
$StopLogFile = Join-Path $LogDir "stop.log"

if (-not (Test-Path $LogDir)) {
    New-Item -ItemType Directory -Path $LogDir -Force | Out-Null
}

$Timestamp = Get-Date -Format "yyyy-MM-dd HH:mm:ss"
"$Timestamp - Application stopped" | Out-File -FilePath $StopLogFile -Append -Encoding UTF8

Write-Host "  OK - Cleanup complete" -ForegroundColor Green

Write-Host ""
Write-Host "========================================" -ForegroundColor Green
Write-Host "  Application Stopped!" -ForegroundColor Green
Write-Host "========================================" -ForegroundColor Green
Write-Host ""

$LogFiles = @(
    "logs/app.log",
    "logs/startup.log",
    "logs/error.log",
    "logs/gc.log"
)

Write-Host "Log files:" -ForegroundColor Cyan
foreach ($log in $LogFiles) {
    $logPath = Join-Path $ProjectRoot $log
    if (Test-Path $logPath) {
        $size = (Get-Item $logPath).Length
        $sizeStr = if ($size -gt 1MB) { "{0:N2} MB" -f ($size / 1MB) } else { "{0:N2} KB" -f ($size / 1KB) }
        Write-Host "  - $log ($sizeStr)" -ForegroundColor Gray
    }
}

Write-Host ""
Write-Host "Use start.ps1 to restart the application" -ForegroundColor Cyan
