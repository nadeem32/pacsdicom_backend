@echo off
SETLOCAL

REM ==============================
REM BACKEND PROJECT
REM ==============================
echo --------------------------------
echo Pushing BACKEND project...
echo --------------------------------

cd /d "D:\patient managment\PatientManagment_Real_Project\backend"

IF NOT EXIST ".git" (
    echo Initializing git for backend...
    git init
)

git branch -M main
git remote remove origin 2>nul
git remote add origin https://github.com/nadeem32/pacsdicom_backend.git

git add .
git commit -m "Initial backend commit"
git push -u origin main

echo.
echo =================================
echo ✅ backend projects pushed successfully
echo =================================
pause
