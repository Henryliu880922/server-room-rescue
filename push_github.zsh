#!/usr/bin/env zsh
set -euo pipefail

# 把已經提交的程式推上 GitHub。不會自動提交，也不會強制覆蓋。
PROJECT_DIR="/Users/liubinghong/AndroidStudioProjects/ServerRoomRescue"
cd "$PROJECT_DIR"

fail() {
  echo "\033[1;31m❌ 錯誤：$1\033[0m"
  exit 1
}

BRANCH=$(git branch --show-current)
[[ "$BRANCH" == "main" ]] || fail "目前在 ${BRANCH:-沒有名稱的} 分支，請先切回 main"

echo "=== 1. 比對 GitHub 上的版本 ==="
git fetch origin main
BEHIND=$(git rev-list --count HEAD..origin/main)
AHEAD=$(git rev-list --count origin/main..HEAD)
[[ "$BEHIND" -eq 0 ]] || fail "GitHub 上有 ${BEHIND} 個這台電腦沒有的提交，請先合併再推"

CHANGES=$(git status --short)
if [[ -n "$CHANGES" ]]; then
  echo "\033[1;33m⚠️  這些修改還沒提交，這次不會上傳：\033[0m"
  echo "$CHANGES"
fi
if [[ "$AHEAD" -eq 0 ]]; then
  echo "\033[1;32m✅ GitHub 已經是最新的，沒有要推的提交\033[0m"
  exit 0
fi
echo "要推上去的 ${AHEAD} 個提交："
git --no-pager log --oneline origin/main..HEAD

echo "=== 2. 檢查有沒有不該上傳的檔案 ==="
# 連同提交後又刪掉的檔案一起看，因為歷史紀錄裡還是找得到
SECRETS=$( { git ls-files; git log --name-only --format= origin/main..HEAD } | sort -u \
  | grep -E '(\.(jks|keystore|aab|apk)|(^|/)(keystore|local)\.properties)$' | grep -vx 'app/test.keystore' || true)
[[ -z "$SECRETS" ]] || fail "提交裡有金鑰、密碼或安裝檔，沒有推送：
$SECRETS"
echo "\033[1;32m✅ 沒有金鑰、密碼檔或安裝檔\033[0m"

echo "=== 3. 推上 GitHub ==="
git push origin main
echo "\033[1;32m✅ 已推上 GitHub：$(git log -1 --format='%h %s')\033[0m"
