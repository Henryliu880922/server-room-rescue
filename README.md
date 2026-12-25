# 機房救火

一款單手就能玩的安卓小遊戲。你一個人顧機房，設備會陸續過熱、斷線、當機、硬碟故障，用對的手勢把它們救回來，撐到同事來接班。

![遊戲畫面：首頁、說明頁、遊戲中、關於](docs/screens.png)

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

- 原生 Android，以 Java 和 Canvas 寫成，沒有使用第三方套件
- 支援 Android 11 以上，不需要網路，也不要求任何權限
- 音效與圖示由 `tools/make_assets.py` 產生

## 編譯

需要 Android Studio Rabbit 2（2026.2.2）或更新的版本，以及 Android SDK 36。

1. 在 Android Studio 選 File > Open，開啟這個資料夾。
2. 等 Gradle Sync 跑完，接上手機或選模擬器，按 Run。

也可以在終端機執行 `sh gradlew assembleDebug`，成品在 `app/build/outputs/apk/debug/`。

## 程式結構

程式在 `app/src/main/java/com/serverroom/rescue/`。

| 想改的東西 | 檔案 |
| --- | --- |
| 難度的快慢、修理時間、提示預設值、故障文字、分數 | `Game.java` |
| 四種手勢的判定 | `Tools.java` |
| 畫面、顏色、說明文字 | `Renderer.java` |
| 觸控、暫停、最高分、玩家設定 | `GameView.java` |
| 音效 | `Sounds.java`，音檔在 `res/raw/` |
| App 名稱、開發者名稱、「關於」的簡介 | `res/values/values.xml` |
| 版本號 | `app/build.gradle.kts` |

`tools/Sim.java` 會用自動玩家跑上千局，改難度時可以用來比較鬆緊。

## 匯出上架用的 AAB

1. 選 Build > Generate Signed App Bundle or APK，再選 Android App Bundle。
2. 第一次按 Create new 建立這款遊戲專用的金鑰，之後都選同一把。金鑰存在專案資料夾外面，並另外備份。
3. 選 release，按 Create。成品是 `app/release/app-release.aab`。

每次上傳到 Google Play，`versionCode` 都要加 1。上架金鑰和密碼不會進版本庫；`app/test.keystore` 只用來簽測試版。
