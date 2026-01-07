# Force Clean and Rebuild Script
# Run this from PowerShell in your project directory

Write-Host "================================" -ForegroundColor Cyan
Write-Host "STEP 1: Cleaning build folders..." -ForegroundColor Yellow
Write-Host "================================" -ForegroundColor Cyan

# Remove build folders
Remove-Item -Path ".\app\build" -Recurse -Force -ErrorAction SilentlyContinue
Remove-Item -Path ".\build" -Recurse -Force -ErrorAction SilentlyContinue

Write-Host "✓ Build folders cleaned" -ForegroundColor Green

Write-Host "`n================================" -ForegroundColor Cyan
Write-Host "STEP 2: Rebuilding project..." -ForegroundColor Yellow
Write-Host "================================" -ForegroundColor Cyan
Write-Host "Run this command in Android Studio or Terminal:" -ForegroundColor White
Write-Host "./gradlew clean assembleDebug" -ForegroundColor Magenta

Write-Host "`n================================" -ForegroundColor Cyan
Write-Host "STEP 3: Install on phone" -ForegroundColor Yellow
Write-Host "================================" -ForegroundColor Cyan
Write-Host "Click the green Run button in Android Studio" -ForegroundColor White

Write-Host "`nDone! Now rebuild in Android Studio." -ForegroundColor Green
