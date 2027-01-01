#!/data/data/com.termux/files/usr/bin/bash
set -e

REPO_NAME="${1:-atp-workbook-native}"
GH_USER="lynn224"

echo "=== 1. Login / Cek GitHub CLI ==="
if ! gh auth status >/dev/null 2>&1; then
    echo "Silakan tempel GitHub Personal Access Token (PAT) dengan izin repo & workflow:"
    read -s GH_TOKEN
    echo "$GH_TOKEN" | gh auth login --with-token
fi

echo "=== 2. Init Git & Commit ==="
git init
git branch -M main
git add .
git commit -m "Initial release: Android Kotlin Native v0.4.11" || true

echo "=== 3. Buat Repositori & Push Otomatis ==="
if gh repo view "${GH_USER}/${REPO_NAME}" >/dev/null 2>&1; then
    echo "Repositori ${GH_USER}/${REPO_NAME} sudah ada, melanjutkan push..."
    git remote set-url origin "https://github.com/${GH_USER}/${REPO_NAME}.git" 2>/dev/null || \
        git remote add origin "https://github.com/${GH_USER}/${REPO_NAME}.git"
    git push -u origin main --force
else
    gh repo create "${GH_USER}/${REPO_NAME}" --public --source=. --remote=origin --push
fi

echo "=== 4. Menunggu GitHub Actions Build APK ==="
sleep 5
RUN_ID=$(gh run list --repo "${GH_USER}/${REPO_NAME}" --limit 1 --json databaseId -q '.[0].databaseId' || true)
if [ -n "$RUN_ID" ]; then
    echo "Memantau build Run ID: $RUN_ID..."
    gh run watch "$RUN_ID" --repo "${GH_USER}/${REPO_NAME}"
fi

echo "=== 5. Selesai! ==="
echo "Unduh APK langsung dari:"
echo "https://github.com/${GH_USER}/${REPO_NAME}/releases/latest"
