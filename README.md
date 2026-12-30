# 三环记账 · Three Rings

[中文](#中文) · [English](#english) · [构建与测试 / Build and test](#build-and-test)

**Android 8.0+** · **Java 17** · **v0.5** · **人民币 / CNY**

今天还能花多少？本月还剩多少？离储蓄目标还有多远？把三个环放在桌面上，一眼就能看到答案。

See how much you can spend today, what remains this month, and how close you are to your savings goal, right on your home screen.

| 首页 · Overview | 消费日历 · Calendar | 桌面小组件 · Widget |
| :---: | :---: | :---: |
| <img src="docs/screenshots/home.png" width="240" alt="三环和昨日结转 / Budget rings and carryover"> | <img src="docs/screenshots/calendar.png" width="240" alt="每日净支出 / Daily net spending"> | <img src="docs/screenshots/widget.png" width="240" alt="一行两格小组件 / Two-column widget"> |

*截图来自模拟器，使用虚构账目。界面为简体中文。*<br>
*Screenshots use sample data from an emulator. The app interface is in Simplified Chinese.*

## 中文

### 开始使用

1. 按[构建步骤](#build-and-test)生成 APK，安装后点首页右上角的「设置」，填写每日基础预算、每月预算和储蓄目标。
2. 点「＋ 记一笔」登记消费。点「储蓄存取」单独登记存入或取出。点已有账单可修改、设置累计退款或撤销。
3. 点「设置 → 桌面小组件」。如果桌面没有弹出确认框，长按桌面空白处，进入小组件列表，找到「三环记账」。默认宽两格、高一行，实际占用取决于桌面网格。
4. 点「日历」切换月份，查看每天的净支出。选中某天可以查看明细或补记，退款会抵扣原消费日的支出。

### 三个环怎么算

| 圆环 | 显示内容 | 计算方式 |
| --- | --- | --- |
| 蓝色 | 今日剩余 | 每日基础预算 ＋ 昨日结转 − 今日净支出 |
| 绿色 | 本月剩余 | 月预算 − 本自然月净支出 |
| 金色 | 储蓄进度 | 手动存入减去取出，与储蓄目标比较 |

设置每日预算后，第二天开始结转。已有日预算的老用户从升级到 0.5 当天开始算，之前的消费不追溯。假设每天的基础预算是 100 元，第一天花了 70 元，第二天可用 130 元。如果第二天花了 150 元，第三天就剩 80 元。

结余和超支都会跨月延续。即使有几天没打开应用，补记、修改或退款后也会重新计算。修改基础预算从当天生效，清空日预算会停止结转。储蓄存取与消费分开统计。

### 可选的付款识别

- **分享截图**。把微信支付或支付宝的付款结果、账单详情截图分享给三环记账，核对金额和日期后保存。
- **下拉快捷开关**。在「设置 → 下拉快捷键」添加「识别记账」，回到付款结果页后点开关。Android 11 及以上可自愿开启「三环记账 · 单次截屏」。服务已连接时，每次点击只截一帧。也可使用系统提供的按次屏幕共享。
- **付款通知**。如需此功能，允许应用发送通知，再授予通知使用权。自动记账默认关闭。开启后，符合条件的明确付款可自动记录，并通过通知撤销。多金额、转账或可能重复的记录请人工核对。

若提示「服务已开启，尚未连接」，请回到付款页重试。仍未连接时，在系统无障碍设置里将「三环记账 · 单次截屏」关闭后再打开。受保护页面可能无法截屏，遇到这种情况可手动记账。

### 数据与权限

账本保存在设备本地的 SQLite 数据库中。无需账号，手动记账无需屏幕或通知权限。中文文字识别使用内置的 ML Kit 模型，应用不保存或上传识别用的截图。系统通知使用权范围较广，应用只处理微信和支付宝中符合条件的通知。请避开密码和验证码页面。

**卸载应用或清除应用数据会删除本地账本。** 升级已有安装时，应使用相同应用 ID 和签名密钥构建的 APK。另一台电脑生成的调试签名可能不同。遇到签名冲突，请保留原应用。

## English

### Getting started

1. [Build the APK](#build-and-test), install it, then open **设置** (Settings) to set your daily base budget, monthly budget and savings goal.
2. Tap **＋ 记一笔** to log an expense. Use **储蓄存取** to record a savings deposit or withdrawal. Tap an existing entry to edit it, record a cumulative refund or remove it.
3. Choose **设置 → 桌面小组件** to pin the widget. If the launcher shows no prompt, long-press an empty spot on the home screen and select 三环记账 from the widget list. The default layout spans two columns and one row. Actual sizing depends on the launcher.
4. Open **日历** (Calendar) to browse monthly totals and daily net spending. Tap a date for details or to add a past expense. Refunds reduce spending on the original purchase date.

### How the rings work

| Ring | What it shows | Calculation |
| --- | --- | --- |
| Blue | Available today | Daily base budget + yesterday’s balance − today’s net spending |
| Green | Remaining this month | Monthly budget − net spending in the current calendar month |
| Gold | Savings progress | Deposits minus withdrawals, measured against your goal |

Carryover starts the day after you set a daily budget. For existing users with a daily budget, version 0.5 starts counting on the upgrade date. Earlier transactions are excluded from carryover. With a daily base of ¥100, spending ¥70 on day one gives you ¥130 on day two. Spend ¥150 on day two and you have ¥80 on day three.

Both positive and negative balances carry across months, including days when the app stays closed. Backdated entries, edits and refunds update the balance. A new base budget takes effect on the day you change it. Clearing the daily budget stops carryover. Savings are tracked separately.

### Optional payment recognition

- **Share a screenshot** from a WeChat Pay or Alipay receipt or bill details page. Review the amount and date before saving.
- **Quick Settings tile**. Add **识别记账** from **设置 → 下拉快捷键**, then tap the tile while viewing a receipt. On Android 11 and up, the optional **三环记账 · 单次截屏** accessibility service captures one frame per tap when connected. System screen sharing is also available on a per-use basis.
- **Payment notifications**. To use this feature, allow notifications and grant notification access. Automatic logging is off by default. When enabled, qualifying payments can be recorded automatically and undone from the notification. Review transfers, multiple amounts and possible duplicates carefully.

If you see **服务已开启，尚未连接**, the service is enabled but disconnected. Retry from the receipt page. If it still fails, turn the service off and back on in Android accessibility settings. Use manual entry on screens that block capture.

### Data and permissions

The ledger lives in SQLite on your device. Manual entry needs no account, screen capture or notification access. The bundled ML Kit Chinese text recognition model runs locally. The app does not retain or upload screenshots used for recognition. Android notification access is broad. The app filters incoming notifications for eligible WeChat and Alipay messages. Avoid capturing passwords and verification codes.

**Uninstalling the app or clearing its data deletes the local ledger.** To update an existing installation, use the same application ID and signing key. A debug build from a different computer may have a different key. Keep your original installation if Android reports a signature conflict.

## Build and test

需要 JDK 17 或 21、Android SDK Platform 35 和 Android SDK Build Tools 35。设置 `ANDROID_HOME` 或通过 Android Studio 配置 SDK。首次构建需要联网下载 Gradle 和依赖。

Use JDK 17 or 21, Android SDK Platform 35 and Android SDK Build Tools 35. Set `ANDROID_HOME` or configure the SDK in Android Studio. The first build downloads Gradle and dependencies.

**Windows · PowerShell**

```powershell
.\gradlew.bat assembleDebug
```

**macOS / Linux**

```sh
./gradlew assembleDebug
```

APK · `app/build/outputs/apk/debug/app-debug.apk`<br>
Application ID · `cn.rings.day`

### 识别规则测试 · Receipt parser tests

在仓库根目录运行，只需要 JDK。Run from the repository root with a JDK.

```sh
javac -encoding UTF-8 -d checks/out app/src/main/java/cn/rings/day/Rules.java checks/RulesCheck.java
java -cp checks/out cn.rings.day.RulesCheck
```

### 设备测试 · Instrumentation tests

**仅使用空白测试模拟器。** 测试会写入模拟账目和预算。请勿在个人手机上运行。<br>
**Use a fresh test emulator only.** These tests write sample entries and budgets. Keep them off your personal phone.

```sh
./gradlew assembleDebug assembleDebugAndroidTest
adb -e install -r app/build/outputs/apk/debug/app-debug.apk
adb -e install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb -e shell am instrument -w cn.rings.day.test/cn.rings.day.Checks
```

Windows 用户将 `./gradlew` 换成 `.\gradlew.bat`。On Windows, replace `./gradlew` with `.\gradlew.bat`.
