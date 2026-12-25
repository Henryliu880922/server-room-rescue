#!/usr/bin/env zsh
set -euo pipefail

PROJECT_DIR="/Users/liubinghong/AndroidStudioProjects/ServerRoomRescue"
cd "$PROJECT_DIR"

echo "=== 執行單元測試 (:app:testReleaseUnitTest) ==="
if ! ./gradlew :app:testReleaseUnitTest --rerun; then
  echo "\033[1;31m❌ 單元測試沒有通過，標示 FAILED 的就是失敗的項目\033[0m"
  exit 1
fi

# 沒有執行到任何測試時 Gradle 也會成功，所以另外數一次
COUNT=$(cat app/build/test-results/testReleaseUnitTest/*.xml | grep -c '<testcase ' || true)
if [[ "$COUNT" -eq 0 ]]; then
  echo "\033[1;31m❌ 錯誤：沒有執行到任何測試\033[0m"
  exit 1
fi
echo "\033[1;32m✅ 單元測試全數通過，共 ${COUNT} 項\033[0m"
