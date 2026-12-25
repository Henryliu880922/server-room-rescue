# 機房救火

一款單手就能玩的安卓小遊戲。你一個人顧機房，設備會陸續過熱、斷線、當機、硬碟故障，用對的手勢把它們救回來，撐到同事來接班。

![遊戲畫面：標題、選單、說明頁、遊戲中、關於](docs/screens.png)

## 玩法

設備亮起警報時，看它出了什麼狀況，再到下方的工具上做對應的手勢：

| 狀況 | 工具 | 手勢 |
| --- | --- | --- |
| 設備過熱 | 散熱 | 在風扇上快速來回滑 |
| 網路斷線 | 接線 | 把線拖到亮燈的孔 |
| 系統當機 | 重開 | 長按，綠燈亮時放開 |
| 硬碟故障 | 換碟 | 把硬碟拉出來再推回去 |

- 遊戲會先選好最急的設備，也可以自己點選別台。
- 用錯工具會扣那台的修理時間；手勢沒做好不會扣，重做就好。
- 連續修好會提高得分倍數，三台沒救到就結束。

## 難度與設定

有新手、簡單、普通、困難四個難度。每個難度都能分別設定：

- **提示：**標出該用的工具，或只看文字判斷
- **總時間：**60 到 300 秒，預設 120 秒
- **修理時間：**標準、長（1.5 倍）、更長（2 倍）

遊戲會記住每個難度的設定，不同時間設定的最高分分開記錄。

## 技術

- 原生 Android，以 Java 和 Canvas 寫成，App 沒有使用第三方套件
- 遊戲規則和手勢判定有單元測試，在 `app/src/test/`
- 支援 Android 11 以上，不需要網路，也不要求任何權限
- 音效與圖示由 `tools/make_assets.py` 產生

## 編譯

需要 Android Studio Rabbit 2（2026.2.2）或更新的版本，以及 Android SDK 36。

1. 在 Android Studio 選 File > Open，開啟這個資料夾。
2. 等 Gradle Sync 跑完，在 Build Variants 視窗把 `:app` 設成 `release`。
3. 接上手機，按 Run。

release 版要先設定金鑰（見「上架金鑰與 AAB」）。沒有金鑰的人可以改用 `debug`，它用附在專案裡的測試金鑰簽章。

## 程式結構

程式在 `app/src/main/java/com/serverroom/rescue/`。

| 想改的東西 | 檔案 |
| --- | --- |
| 難度的快慢、修理時間、提示預設值、故障文字、分數 | `Game.java` |
| 四種手勢的判定 | `Tools.java` |
| 畫面、顏色、說明文字 | `Renderer.java` |
| 觸控、暫停、最高分、玩家設定 | `GameView.java` |
| 音效 | `Sounds.java`，音檔在 `res/raw/` |
| App 名稱、開發者名稱、「關於」的簡介、隱私權政策網址 | `res/values/values.xml` |
| 版本號 | `app/build.gradle.kts` |

`tools/Sim.java` 會用自動玩家跑上千局，改難度時可以用來比較鬆緊。

## 固定的終端機視窗

在 Mac 上，匯出 AAB、單元測試、GitHub 上傳各用一個固定的「終端機」視窗：

| 指令 | 作用 |
| --- | --- |
| `./open_terminals.zsh` | 開好三個視窗，已經開著的不會重開 |
| `./open_terminals.zsh aab` | 在「匯出 AAB」視窗執行 `build_play_release.zsh` |
| `./open_terminals.zsh test` | 在「單元測試」視窗執行 `run_unit_tests.zsh` |
| `./open_terminals.zsh github` | 在「GitHub 上傳」視窗執行 `push_github.zsh` |

也可以直接在視窗裡輸入各自的腳本。`push_github.zsh` 只推已經提交的程式，推之前會檢查有沒有金鑰或密碼檔。

## 上架金鑰與 AAB

在終端機執行：

```zsh
./build_play_release.zsh
```

它會檢查簽章設定、打包、驗證 AAB，再備份到桌面的 `ServerRoomRescue_KeyStore_Backup/Play/app-play-release-v版本號.aab`。同一個版本號重跑會覆蓋舊的備份。資料夾位置寫在腳本開頭。

金鑰的位置和密碼寫在專案根目錄的 `keystore.properties`，直接按 Run 執行 release 版也是讀這個檔案：

```properties
storeFile=~/AndroidStudioProjects/ServerRoomRescue/serverroomrescue.jks
keyAlias=serverroomrescue
storePassword=
keyPassword=
```

- 還沒有金鑰時，在 Android Studio 選 Build > Generate Signed App Bundle or APK，按 Create new 建立。密碼只能用半形英文、數字和符號。
- `keystore.properties` 和金鑰檔都不會進版本庫，請自己另外備份金鑰檔和密碼。
- 每次上傳到 Google Play，`versionCode` 都要加 1。
