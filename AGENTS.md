# MuMoney 開發指引

## 專案結構與實作

- MuMoney 是原生 Android 多帳本 App，使用 Kotlin、Jetpack Compose、Miuix 和本機 SQLite。App 可離線使用，帳目與統計按帳本區分。
- `app/src/main/java/com/mumoney/app/` 是主程式。`ui/MuMoneyApp.kt` 管理導覽與彈層，`ui/screens/` 放各頁面。畫面透過 `ui/AppViewModel.kt` 的 `StateFlow` 讀取畫面狀態，寫入由 ViewModel 透過 `Dispatchers.IO` 呼叫 `data/LedgerRepository.kt`。存檔後沿用現有的重新載入流程更新明細和彙總。
- `data/MoneyDatabase.kt` 負責本機 `mumoney.db` 的結構、索引、外鍵與升級，包含從 v1 到 v2 的模板表遷移。刪除帳本會透過外鍵一併刪除其帳目和模板。刪除模板後，已入帳的紀錄會保留。
- 金額沿用 `MoneyRules.kt` 的 `Long` 整數分格式，日元、韓元的輸入與顯示為零小數位。日期範圍沿用 `TimeRanges` 與本地時區，週視圖固定週一至週日。跨帳本寫入時，在資料層同時檢查帳本與幣種限制。
- `data/RecurrenceRules.kt` 管理週期與日期錨點，到期帳目在啟動或回到 App 時補記。`data/BackupCodec.kt` 負責 `.mumoney` 格式、校驗與選用的加密。復原先顯示摘要，確認後由 `LedgerRepository` 在單一交易中替換資料。

## UI 慣例

- 沿用目前的 Miuix 松石綠強調色、淺深色中性分組卡片與中央「记一笔」入口。主題色、字型與收支語義色集中在 `ui/theme/Theme.kt`。
- 優先沿用 Miuix 的 `Scaffold`、`TopAppBar`／`SmallTopAppBar`、`TabRowWithContour`、`Card`、Preference 元件及 `MiuixIcons`。共用表單、按鈕、對話框和中文日曆在 `ui/components/MiuixControls.kt`，帳本切換和分類徽章在 `CommonUi.kt`。
- 以 Gradle 宣告的 Miuix 版本確認 API。先看專案中同元件的用法，再查該版本的官方範例或原始碼。離線時可從 Gradle 快取找對應的 `miuix-*-api.jar` 或 `miuix-*-runtime.jar`，用 JDK 的 `jar tf` 和 `javap -classpath` 確認類別與簽名，並用 Kotlin 編譯確認呼叫方式。快取內的 transform 目錄名稱會因環境而異。
- UI 改動從實際入口操作，依影響範圍檢查淺色、深色、狀態列和導覽列對比、鍵盤與底部安全區、彈層關閉，以及長名稱是否被遮擋。既有 App 文案使用簡體中文。

## Windows 建置與驗證

- 以 `gradle/wrapper/gradle-wrapper.properties`、`build.gradle.kts`、`app/build.gradle.kts` 為版本依據。目前是 Gradle 9.6.0、AGP 9.5.3、Kotlin Compose 外掛 2.4.20、Miuix 0.9.4、compile/target SDK 37、min SDK 26。
- 本機既有 JDK 21 在 `D:\ProgramFiles\Java\jdk-21`，SDK 通常在 `$env:LOCALAPPDATA\Android\Sdk`，以 `local.properties` 的 `sdk.dir` 為準。其他電腦使用各自的安裝路徑。

```powershell
$env:JAVA_HOME = 'D:\ProgramFiles\Java\jdk-21'
# 開發中快速確認 Kotlin 編譯
.\gradlew.bat :app:compileDebugKotlin --console=plain
# 驗證功能改動與產出測試包
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug --console=plain
```

- APK 在 `app/build/outputs/apk/debug/app-debug.apk`。單元測試結果在 `app/build/test-results/testDebugUnitTest/`，Lint 報告在 `app/build/reports/lint-results-debug.txt` 或同名 HTML。
- 依賴已快取時可加 `--offline`。若受限環境無法寫入 `%USERPROFILE%\.gradle` 的鎖檔，可從 wrapper 快取直接執行同版本的 `bin\gradle.bat`，暫時把 `GRADLE_USER_HOME` 指到可寫目錄，並複製原本的 `caches\modules-2` 依賴快取，略過鎖檔。若 Kotlin daemon 的暫存檔也遇到權限問題，可用 `-Pkotlin.compiler.execution.strategy=in-process`。

## 功能回歸案例

依改動範圍選擇案例，使用測試帳本與備份。

- **帳目與明細。** 切換不同幣種的帳本，檢查明細與彙總各自更新。驗證跨週日期、空週及日曆跳轉，以及從週／日明細新增帳目時是否帶入所選日期。
- **模板與升級。** 改動資料結構時，從舊版 APK 覆蓋升級並確認既有資料保留。週期模板涵蓋當天入帳、跨月補記、月末及閏日錨點，手動模板涵蓋預填後再編輯存檔。
- **備份與復原。** 驗證明文和加密備份往返、舊版無模板欄位的格式、復原後資料與外觀設定，以及錯誤密碼或損毀檔案時現有資料仍完整。

## 模擬器與 adb 調試

先列出裝置及 AVD。優先重用已啟動的測試裝置。舊 session 使用的本機 AVD 是 `Medium_Phone_API_37.0`。需要啟動時可使用 Android Studio 的 Device Manager，或在背景啟動既有 AVD。

```powershell
$sdk = Join-Path $env:LOCALAPPDATA 'Android\Sdk'
$adb = Join-Path $sdk 'platform-tools\adb.exe'
$emu = Join-Path $sdk 'emulator\emulator.exe'
& $adb devices -l
& $emu -list-avds
# 需要新啟動測試模擬器時執行
Start-Process -FilePath $emu -ArgumentList @('-avd', 'Medium_Phone_API_37.0', '-no-window', '-no-audio', '-no-boot-anim') -WindowStyle Hidden
```

裝置出現在 `adb devices -l` 後，選定實際序號，確認狀態是 `device`，再檢查 `sys.boot_completed` 回傳 `1`。等待啟動時設定合理的逾時。覆蓋安裝成功後才啟動 App，確保驗證的是新 APK。

```powershell
$serial = 'emulator-5554' # 換成實際要測試的序號
& $adb -s $serial shell getprop sys.boot_completed
& $adb -s $serial install -r 'app\build\outputs\apk\debug\app-debug.apk'
if ($LASTEXITCODE -ne 0) { throw 'APK 覆蓋安裝失敗' }
& $adb -s $serial shell am start -S -W -n com.mumoney.app/.MainActivity
```

- `install -r` 會保留原有資料，前提是套件 ID 與簽章相符，且版本允許更新。維持既有的 debug 簽章；遇到 `INSTALL_FAILED_UPDATE_INCOMPATIBLE` 先確認兩個 APK 的簽章。驗證遷移、復原或空狀態時，用專用測試裝置與測試資料，保留日常使用裝置上的資料。
- 用 UI XML 取得目前畫面的 `text`、`content-desc` 和 `bounds`，再用 `adb shell input tap` 操作。舊 session 的座標只適用當時的解析度與畫面。文字或語意用 XML 檢查，裁切、重疊和主題對比用實際截圖確認。

```powershell
New-Item -ItemType Directory -Force 'build\debug-evidence' | Out-Null
& $adb -s $serial shell uiautomator dump /sdcard/mumoney-window.xml
& $adb -s $serial pull /sdcard/mumoney-window.xml 'build\debug-evidence\window.xml'
[xml]$window = Get-Content -Raw -Encoding UTF8 'build\debug-evidence\window.xml'
$window.SelectNodes('//node[@text!="" or @content-desc!=""]') |
    ForEach-Object { "$($_.text) | $($_.'content-desc') | $($_.bounds)" }
& $adb -s $serial shell screencap -p /sdcard/mumoney-screen.png
& $adb -s $serial pull /sdcard/mumoney-screen.png 'build\debug-evidence\screen.png'
& $adb -s $serial logcat -d -t 400 AndroidRuntime:E '*:S'
```

- 若模擬器已退出且 adb 看不到，先看啟動輸出及退出碼。`0xC0000135` 是 Windows 的 `STATUS_DLL_NOT_FOUND`，先從模擬器執行環境查起。也可試由 Device Manager 啟動或使用另一台指定的測試裝置。交付時分別說明建置、單元測試、Lint 和裝置實測的結果。
- 臨時截圖、XML、日誌和測試備份放在 `build/` 等忽略的目錄。若要更新 README 的介面預覽，只把合適的最終截圖放到 `docs/screenshots/miuix/`，使用測試資料並更新對應的 README 引用。
