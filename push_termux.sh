#!/data/data/com.termux/files/usr/bin/bash
set -e

REPO_NAME="${1:-atp-workbook-native}"
GH_USER="lynn224"

echo "=== Push WorkbookGeneratorNative ke GitHub ($GH_USER/$REPO_NAME) ==="
git init
git branch -M main
git add .
git commit -m "Initial release: Android Kotlin Native v0.4.11" || true

if ! git remote | grep -q "^origin$"; then
    git remote add origin "https://github.com/${GH_USER}/${REPO_NAME}.git"
fi

echo "Pastikan repo https://github.com/${GH_USER}/${REPO_NAME} sudah dibuat di GitHub (kosong)."
git push -u origin main --force
echo "=== Selesai! Cek tab Actions / Releases di GitHub untuk download APK. ==="
