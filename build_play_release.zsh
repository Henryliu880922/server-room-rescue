#!/usr/bin/env zsh
set -euo pipefail

# 不論成功或失敗，都停在結果畫面等使用者按鍵，避免「終端機」視窗自己關掉。
wait_before_close() {
  local code=$?
  trap - EXIT
  if [[ -t 0 && -t 1 ]]; then
    if [[ $code -eq 0 ]]; then
      echo "\n\033[1;32m✅ 全部完成\033[0m"
    else
      echo "\n\033[1;31m❌ 沒有完成，原因在上面的訊息\033[0m"
    fi
    # 清掉執行期間不小心按到的鍵，才不會馬上結束
    while read -t 0 -k 1 -s; do :; done
    echo "按任意鍵結束"
    read -k 1 -s || true
  fi
  exit $code
}
trap wait_before_close EXIT

PROJECT_DIR="/Users/liubinghong/AndroidStudioProjects/ServerRoomRescue"
BACKUP_DIR="/Users/liubinghong/Desktop/ServerRoomRescue_KeyStore_Backup/Play"
TOOLS_DIR="$HOME/.local/share/android-tools"
BUNDLETOOL_ALL="$TOOLS_DIR/bundletool-all-1.18.3.jar"

# bundletool 1.18.3 內含的 protobuf 仍使用 sun.misc.Unsafe，新版 Java 每次執行都會警告。
# 這個 Java 選項只允許該用法，其他警告與錯誤照常顯示；舊版 Java 不認得這個選項時就不加。
BUNDLETOOL=(java)
if java --sun-misc-unsafe-memory-access=allow -version >/dev/null 2>&1; then
  BUNDLETOOL+=(--sun-misc-unsafe-memory-access=allow)
fi
BUNDLETOOL+=(-jar "$BUNDLETOOL_ALL")
cd "$PROJECT_DIR"

# 版號記在 app/build.gradle.kts
VERSION_NAME=$(python3 -c '
import re
t = open("app/build.gradle.kts", encoding="utf-8").read()
print(re.search(r"\bversionName\s*=\s*\"([^\"]+)\"", t).group(1))
')

VERSION_CODE=$(python3 -c '
import re
t = open("app/build.gradle.kts", encoding="utf-8").read()
print(re.search(r"\bversionCode\s*=\s*(\d+)", t).group(1))
')

MIN_SDK=$(python3 -c '
import re
t = open("app/build.gradle.kts", encoding="utf-8").read()
print(re.search(r"\bminSdk\s*=\s*(\d+)", t).group(1))
')

echo "=== 0. 檢查簽章設定 (keystore.properties) ==="
# 成功時只輸出金鑰的 SHA-256 指紋，步驟 2 用它確認 AAB 是同一把金鑰簽的。密碼不會顯示。
KEY_SHA256=$(python3 - "$PROJECT_DIR" <<'PY'
import os, re, subprocess, sys
from pathlib import Path

proj = Path(sys.argv[1])

def fail(message):
    print(f"\033[1;31m❌ 錯誤：{message}\033[0m", file=sys.stderr)
    sys.exit(1)

config = proj / "keystore.properties"
if not config.exists():
    fail("找不到 keystore.properties，請照 README 的「上架金鑰與 AAB」建立")

props = {}
for line in config.read_text(encoding="utf-8").splitlines():
    if "=" in line and not line.strip().startswith("#"):
        k, v = line.split("=", 1)
        props[k.strip()] = re.sub(r"\\(.)", r"\1", v.strip())

empty = [k for k in ("storeFile", "keyAlias", "storePassword", "keyPassword") if not props.get(k)]
if empty:
    fail(f"keystore.properties 還沒填：{'、'.join(empty)}。請填在 = 後面並存檔，再執行一次")
for k in ("storePassword", "keyPassword"):
    if not props[k].isascii():
        fail(f"{k} 含有中文或全形字元，簽章只接受半形英文、數字和符號")

store = (proj / "app" / Path(props["storeFile"]).expanduser()).resolve()
if not store.is_file():
    fail(f"找不到金鑰檔 {store}，請修改 keystore.properties 的 storeFile")

result = subprocess.run(
    ["keytool", "-J-Duser.language=en", "-list", "-v", "-keystore", str(store),
     "-alias", props["keyAlias"], "-storepass:env", "STORE_PASSWORD"],
    env={**os.environ, "STORE_PASSWORD": props["storePassword"]},
    stdin=subprocess.DEVNULL, capture_output=True, text=True, errors="replace")
output = result.stdout + result.stderr
if result.returncode != 0:
    if "password was incorrect" in output:
        fail("storePassword 不對，打不開金鑰檔")
    if "does not exist" in output:
        fail(f"金鑰檔裡沒有 Alias「{props['keyAlias']}」，請修改 keystore.properties 的 keyAlias")
    fail(f"金鑰檔讀取失敗：{output.strip()}")
print(re.search(r"SHA256:\s*([0-9A-F:]+)", output).group(1))
PY
)
echo "\033[1;32m✅ 簽章設定檢查通過\033[0m"

echo "=== 1. 開始打包 Google Play Release: v${VERSION_NAME} (versionCode=${VERSION_CODE}, minSdk=${MIN_SDK}) ==="
if ! ./gradlew :app:bundleRelease --rerun-tasks; then
  echo "\033[1;31m❌ 錯誤：打包失敗，原因在上面的訊息\033[0m"
  echo "如果停在 signReleaseBundle，請檢查 keystore.properties 的 keyPassword"
  exit 1
fi

# 這款遊戲沒有原生程式庫，不需要內嵌偵錯符號，直接使用 Gradle 簽好的 AAB
FINAL_AAB="app/build/outputs/bundle/release/app-release.aab"

echo "=== 2. 執行 bundletool validate 與正式簽章驗證 ==="
if [[ ! -f "$BUNDLETOOL_ALL" ]]; then
  mkdir -p "$TOOLS_DIR"
  curl -fL "https://github.com/google/bundletool/releases/download/1.18.3/bundletool-all-1.18.3.jar" -o "$BUNDLETOOL_ALL.part"
  mv "$BUNDLETOOL_ALL.part" "$BUNDLETOOL_ALL"
fi
"${BUNDLETOOL[@]}" validate --bundle="$FINAL_AAB" >/dev/null
echo "\033[1;32m✅ bundletool validate 結構與元資料驗證通過\033[0m"

# 沒簽章的檔案 jarsigner -verify 也會回報成功，所以再比對簽章的金鑰指紋
AAB_CERT=$(keytool -J-Duser.language=en -printcert -jarfile "$FINAL_AAB" 2>&1 || true)
if ! jarsigner -verify "$FINAL_AAB" >/dev/null 2>&1 || [[ "$AAB_CERT" != *"$KEY_SHA256"* ]]; then
  echo "\033[1;31m❌ 錯誤：最終 AAB 簽章驗證失敗\033[0m"
  exit 1
fi
echo "\033[1;32m✅ AAB 正式簽章驗證通過\033[0m"

if ! unzip -l "$FINAL_AAB" | grep 'com\.android\.tools\.build\.obfuscation/proguard\.map$' >/dev/null; then
  echo "\033[1;31m❌ 錯誤：AAB 內沒有 R8 對照檔 (proguard.map)\033[0m"
  exit 1
fi
echo "\033[1;32m✅ AAB 內含 R8 對照檔\033[0m"

echo "=== 3. 備份產物至 ${BACKUP_DIR} ==="
mkdir -p "$BACKUP_DIR"
AAB_DST="${BACKUP_DIR}/app-play-release-v${VERSION_NAME}.aab"
cp -f "$FINAL_AAB" "$AAB_DST"

echo "=== 4. 備份完成與檔案資訊 ==="
ls -lh "$AAB_DST"
echo "AAB SHA256: $(shasum -a 256 "$AAB_DST" | awk '{print $1}')"
