# SleepLock（该睡了）设计文档

> 本文档记录项目的全部设计决策。实现以源码为准，本文档为决策依据与使用说明。

## 1. 项目目标

一款「保证睡眠」的 Android 应用：用户设定睡眠时间点后，如果到点还在玩手机，App 会把手机**息屏并封锁**（而非关机），用户重新解锁后会看到强制拦截页，完成小任务才能继续使用。拦截页的劝退文案默认是「你真的要玩手机嘛！！！该睡觉了宝宝」，可自由修改。

同时具备：闹钟的全部基本功能、睡前媒体接力（关闭前先听故事，到点自动暂停并锁机）、睡眠报告。

## 2. 核心决策表

| 决策项 | 结论 |
| --- | --- |
| 平台 | 仅 Android，minSdk 26（Android 8.0），targetSdk 35，JDK 17，Kotlin 2.0，Compose |
| 关闭语义 | 息屏 + 锁屏封锁，**不关机**；系统原生解锁流程零改动，所有强制动作都在解锁后的拦截页 |
| 锁屏通道 | 主：无障碍服务 `GLOBAL_ACTION_LOCK_SCREEN`；备：Device Admin `lockNow()`；两者都不需要 root |
| 档位 | 1 纯劝退（0 题）/ 2 标准（1 数学 + 3 单词）/ 3 严格（3 数学 + 10 单词 + 2 自定义），可固定或递进 |
| 递进规则 | 连续破戒 2 晚升一档，连续达标 3 晚降一档；破戒（含紧急出口）清零达标计数，达标清零破戒计数 |
| 数学题 | 程序实时随机生成，防「背答案刷穿」；难度随档位：SIMPLE 2..12 四则整除 / MEDIUM 两位数乘 11..19、分数化简、一元一次方程 / HARD 带括号多步、百分比、完全平方 |
| 答案判定 | 容错匹配：识别分数候选、BigDecimal 1e-6 容差，容忍 5、5.0、14/2、2/3 等写法 |
| 紧急出口 | 三款式：大红按钮 / 双击角落 / 滑动解锁；颜色可自定义；每日次数可调（默认 3）；拦截页显示剩余次数（默认开，t3 建议关）；摇一摇方案已否决（误触率高） |
| 词库 | 包内 848 核心词；支持 txt / csv / docx 导入（xlsx 留到 v2，PDF 拒绝并提示转格式）；剪贴板自动整理；导入前预览 10 行；Release 附带 7 套词表 |
| 拦截页布局 | 随机文案（内置 20 条可增删）→ 时间 + 晚睡分钟 → 任务区 → 底部「做任务解锁 / 再玩 5 分钟 / 紧急出口」；支持自定义背景图 |
| 再玩 5 分钟 | 全屏倒计时遮罩页（5 分钟），期间不可取消，结束后自动重新锁屏 |
| 媒体接力 | 内置 7 平台入口（B 站/网易云/QQ 音乐/喜马拉雅/小宇宙/YouTube/Spotify），深链跳转；选好平台+时长（15/30/自定义分钟）后常驻倒计时通知每分钟刷新；到点先尽力派发全局媒体暂停键（`KEYCODE_MEDIA_PAUSE`），再息屏封锁。自家播放器（导入的本地音视频）额外支持「播完本集自动封锁」（Media3 时长识别）；第三方平台只能用定时 |
| 闹钟 | 多条作息计划 + 按星期重复；提前 N 分钟弹倒计时提醒（不响铃不震动）；到点纯息屏（可选轻震动，默认关） |
| 睡眠报告 v1 | 昨日卡片（锁定次数 / 晚睡分钟 / 破戒次数 / 是否达标）+ 连续达标天数；Event 流水预留 v2 详细报表 |
| 存储 | 手写 SQLiteOpenHelper（不引 Room，免 KSP、控体积）；SharedPreferences 存设置 |
| 分发 | 仅 GitHub Release 发 APK（目标 < 15MB）+ 词库包；仓库名 SleepLock，应用名「该睡了」，图标月亮+挂锁 |
| 许可 | MIT |

## 3. 架构

### 3.1 模块

```
app            Android 应用壳：UI（Compose）、数据层、服务、闹钟调度、权限
core:task      纯 Kotlin 任务引擎：数学题生成、单词题、自定义题、会话状态机、词表解析（可单测）
core:enforce   纯 Kotlin 封锁引擎：档位递进、夜会话状态机、紧急出口账本（可单测）
core:media     Media3 播放器底座、平台注册表、接力策略、曲目结束检测（可单测）
```

### 3.2 关键数据流

```
作息计划 → ReminderScheduler(AlarmManager)
   ├─ 提前 remindMinutes：TICK 每分钟一次 → 通知「距离自动关闭还有 N 分钟」
   └─ 到点：CLOSE → BlockadeEngine.onCloseTimeReached()（ARMED→ACTIVE）
               → LockController.lockNow()（无障碍主，DPM 备）
               → 1.6s 后 startActivity(拦截页, ACTION_SHOW_INTERCEPT)
解锁 → MainActivity 拦截页定身
   ├─ 完成任务 → engine.onTasksCompleted() → 记 success → 退出
   ├─ 再玩 5 分钟 → 全屏倒计时 300s → lockNow() → 重新打开拦截页
   └─ 紧急出口 → ledger 记账 → engine 记 breach → 退出
```

### 3.3 封锁会话状态机（core:enforce BlockadeSession）

```
IDLE --arm(closeAt, tier)--> ARMED --时间到 onCloseTimeReached()--> ACTIVE
ACTIVE --completeSuccess()--> BYPASSED(SUCCESS)   // 每晚成功
ACTIVE --bypassWithEmergency()--> BYPASSED(BREACH) // 每晚破戒
```

settled 之后不允许二次结算；`onUnlockAttempt()` 返回「比关闭时间晚的分钟数」（晚睡分钟），未到点恒为 0。

### 3.4 递进算法（core:enforce EscalationPolicy）

```
nextTier(current, breachStreak, successStreak, enabled) =
    enabled 且 breachStreak >= 2  → current.nextUp()
    enabled 且 successStreak >= 3 → current.nextDown()
    否则 current
顶部（t3）不再升，底部（t1）不再降。破戒优先于达标。
```

连续天数由 app 从 `event_record` 推导后回填引擎（`setStreaks`），引擎自身无持久化。

## 4. 数据模型

### 4.1 sleep_plan（作息计划）

| 列 | 说明 |
| --- | --- |
| id | 自增主键 |
| name | 名称，如「工作日」 |
| hour / minute | 关闭时间 |
| repeat_mask | 周重复位掩码：bit0=周一 … bit6=周日；0=每天 |
| remind_minutes | 提前提醒分钟数（0..120） |
| enabled | 是否启用 |
| vibration | 到点是否轻震动（默认关） |
| media_mode | 0 不接力 / 1 定时 / 2 播完本集（默认偏好） |
| media_seconds | 定时接力默认秒数 |

### 4.2 event_record（事件流水）

| 列 | 说明 |
| --- | --- |
| date_key | 本地日期 YYYY-MM-DD |
| type | 事件类型见下 |
| value | 附加数值（如晚睡分钟） |
| created_at | 时间戳 |

事件类型：`lock`（自动锁定，value=晚睡分钟）、`success`（完成任务达标）、`emergency`（紧急出口）、`breach`（破戒，预留）、`handoff_end`（接力到期）。

达标判定：当晚有 `success` 且无 `emergency`/`breach`。

### 4.3 Settings 键（SharedPreferences）

base_tier、escalation_enabled、emergency_style、emergency_color、emergency_limit、emergency_show_remaining、background_image、imported_words、handoff_default_seconds、quotes（独立 sp）。

## 5. 媒体接力

```
PlatformLink: id, name, packageName?, webUrl
  已安装 → getLaunchIntentForPackage（NEW_TASK）
  未安装 → ACTION_VIEW webUrl（网页版兜底）
```

流程：用户先在目标 App 播好内容 → 返回「媒体接力」页点平台+时长（默认 30 分钟）→ `AppServices.scheduleHandoff` → 常驻通知每分钟刷新 → 到点 AlarmReceiver → `MediaGate.expireHandoff()`：先 `KEYCODE_MEDIA_PAUSE` 尽力暂停，再息屏+重开拦截页。

自家播放器（Media3 ExoPlayer）：`LocalPlayerService` 挂 `TrackEndDetector`，当前接力策略为「播完本集」时在曲目结束时触发同样的封锁流程；0 号曲目播完 / 列表切歌 / 位置不连续均按「未播完」处理（`END_EPSILON_MS=1500`）。

## 6. 权限清单

| 权限 | 用途 |
| --- | --- |
| BIND_ACCESSIBILITY_SERVICE | 息屏锁屏主通道（用户必须在系统设置手动开启） |
| 设备管理员（Device Admin） | 备用锁屏通道，可选激活 |
| SCHEDULE_EXACT_ALARM / USE_EXACT_ALARM | 到点/提醒的精确闹钟 |
| POST_NOTIFICATIONS | 提醒、接力倒计时、关闭通知 |
| FOREGROUND_SERVICE + MEDIA_PLAYBACK | 本地播放器前台服务 |
| USE_FULL_SCREEN_INTENT | 到点全屏提醒（预留） |
| RECEIVE_BOOT_COMPLETED | 重启后重建闹钟 |
| VIBRATE / WAKE_LOCK | 到点轻震动（默认关）/ 唤醒 |

## 7. 词库格式

统一 `UTF-8 纯文本`，每行一个词条，三种分隔都可解析（按优先级）：

1. Tab：`apple	苹果`
2. 两个以上空格：`apple  苹果`
3. 中英粘连：`apple苹果`

csv 用逗号/Tab 分隔；docx 自动解包 `word/document.xml` 剥标签后按段落解析。行首 `#` 或非法行自动忽略；重复词条保留内建优先；剪贴板整理上限 500 词。PDF 不支持（提示转格式），xlsx 规划 v2。

## 8. 已知限制与 v2 方向

- 系统的「强制」有上限：本应用不 root、不改系统，破坏力仅到「息屏 + 拦截页」，无法阻止用户卸载/停用（卸载保护属平台权限，未用）。
- 第三方 App 的媒体暂停是尽力派发（Android 限制 + 各家实现差异），自家播放器才有「播完本集」硬保证。
- v2：xlsx 导入、详细睡眠报表（图表）、多配置文件、白名单（学习/工作类 App）、家庭模式、闹钟响铃/震动强化、MediaSession 兼容层。
- 被否方案：摇一摇紧急出口（误触）、强制关机（风险过高）、网络监测（隐私+可靠性差）。

## 9. 构建与发布

- 构建：JDK 17 + Gradle 8.9（wrapper 指向 github 官方 bin 包），`./gradlew assembleRelease`。
- CI：.github/workflows/build.yml 跑 core 单测 + assembleRelease，出 APK artifact；打 tag 时自动发 GitHub Release。
- 发布物：APK（release，minify+shrink，目标 <15MB）+ wordlists/ 7 套词表打包。
- 签名：本地 keystore 或 CI secrets 注入 release 签名（当前 CI 用 debug 签名占位示意）。