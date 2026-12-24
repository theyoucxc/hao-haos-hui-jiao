# 🌙 SleepLock · 该睡了

![platform](https://img.shields.io/badge/platform-Android%208.0%2B-3DDC84) ![license](https://img.shields.io/badge/license-MIT-F5C044)

<div align="center">
  <a href="README.md">简体中文</a> · <a href="README.en.md">English</a>
</div>

> When your bedtime arrives, the phone goes to sleep too — no negotiation.
>
> **“Do you really want to play with your phone??? Time to sleep, baby ❤”**

An open-source Android app that enforces bedtime. It is more than an alarm clock: at the time you set, the screen locks automatically; even if you unlock again, you have to solve a few math problems and recite a few vocabulary words before you can keep using the phone.

---

## 1. What problem does it solve

**Problem: you set a bedtime, yet still end up scrolling late into the night.**

- A normal alarm can only ring and remind: once you turn it off you keep playing — it has zero enforcement power;
- Wellness apps offer reminders, stats and gamified encouragement — all relying on willpower, and willpower is exactly what fails when you are up late;
- Lacking discipline is not purely a moral failing — it is a tooling problem.

**The SleepLock approach: make “sleep” physically enforced.**

- At bedtime the screen turns off and locks automatically (no root; done through the system Accessibility Service);
- Re-unlocking shows an intercept page with your own customizable quote, and you **must complete a set of tasks** (mental math + vocabulary) before reaching the home screen;
- Want to browse at 2 a.m.? Solve some math and recite some words first;
- For genuine emergencies there is an “emergency exit” you configure yourself (with a daily limit) — but every use is recorded, and the next morning your sleep report shows exactly how many times you broke the rule.

It does not power off the device, lock your data, or require root. The goal is not punishment — it is to make “just a few more minutes” annoying enough that you would rather go to sleep.

---

## 2. Main features

**① Sleep plans (alarm clock)**

- Multiple plans, each selectable by weekday (any combination of Mon–Sun, or every day);
- At the set time: screen off + lock automatically; optional light vibration at the deadline (off by default);
- Optional advance notification 1–120 minutes before (notification only — no ringing, no disturbance).

**② The lock-screen intercept page**

- A random quote at the top: 20 built-in, the first one being “Do you really want to play with your phone??? Time to sleep, baby ❤” — add or remove quotes in Settings;
- Shows the current time and “late by X minutes”;
- The task area:
  - Math problems: **generated in real time**, no question bank to memorize, three difficulties;
  - Vocabulary quiz: 848 built-in core words, extensible via import (7 word lists shipped with Releases, primary school → graduate entrance exam);
- Three exits:
  - **Complete tasks to unlock**: available once all tasks are done;
  - **5 more minutes**: 300-second fullscreen countdown; when it ends the phone re-locks automatically and returns to the intercept page;
  - **Emergency exit**: Big red button / Double-tap corner / Slide — three styles, customizable color, daily limit (default 3), optional remaining-count display.

**③ Task tiers & escalation**

- Tier 1: 0 tasks — a pure nag screen (unlock button is immediately available);
- Tier 2: 1 math problem + 3 words;
- Tier 3: 3 math problems + 10 words (the custom question-bank engine is ready; the UI entry is planned for a later release);
- Fixed tier, or adaptive mode: 2 broken nights in a row → tier up; 3 compliant nights in a row → tier down;
- Wrong-answer cooldown: 30 s on the 1st mistake, escalating 60 s → 120 s… capped at 300 s.

**④ Word bank management**

- Import txt / csv / docx word lists with a 10-row preview before importing;
- Format: `word + Tab + meaning` (also accepts comma or 2+ spaces), see [wordlists/README.md](wordlists/README.md).

**⑤ Media relay (stories & podcasts before sleep)**

- One-tap deep links to Bilibili / NetEase Cloud Music / QQ Music / Ximalaya / Xiaoyuzhou / YouTube / Spotify;
- Pick 15 / 30 / custom minutes; a persistent countdown notification refreshes every minute;
- At the deadline: global media pause + screen lock, automatically;
- A built-in lightweight player (Media3) for local audio/video supports “**lock after this episode finishes**”.

**⑥ Sleep report**

- Today / yesterday cards: lock count, minutes late, breaches, compliant or not;
- Consecutive compliant days counter.

**⑦ Privacy & footprint**

- No network permission at all; data stays in a local SQLite database;
- Pure screen-off locking: no power-off, no root, never touches your data;
- APK target size: under 15 MB.

---

## 3. Installation

**Option A: install the APK directly (recommended)**

1. Open [GitHub Releases](https://github.com/theyoucxc/hao-haos-hui-jiao/releases);
2. Download the latest `SleepLock-vX.Y.Z.apk` (requires Android 8.0 / API 26 or newer);
3. On first launch, enable as prompted:
   - **Accessibility Service** (required): System settings → Accessibility → Installed apps → 该睡了 → enable (this is how the phone locks at bedtime);
   - **Notification permission**: for advance reminders and the media-relay countdown;
   - (Optional) **Device Admin**: acts as a fallback lock if the Accessibility lock fails.

**Option B: build from source**

- Requires JDK 17 and the Android SDK;
- Command line: `./gradlew :app:assembleRelease` — output at `app/build/outputs/apk/release/`;
- Or open the project root in Android Studio and run;
- Every push to GitHub runs unit tests and produces the APK (see [.github/workflows/build.yml](.github/workflows/build.yml)).

---

## 4. Usage

**Step 1: add your first sleep plan**

1. Open the app → tap “+ Add plan” on the home screen;
2. Set the bedtime (screen locks at this time), active weekdays, advance reminder minutes, optional vibration at the deadline, and media preference;
3. Save. Each plan has an on/off switch on the home screen.

**Step 2: after the deadline, unlock your phone**

- You will see the intercept page: a quote + current time + “late by X minutes”;
- Complete the tasks → tap “Complete tasks to unlock · Sleep”;
- Want a little more time → tap “5 more minutes”; when the countdown ends the phone locks automatically;
- Genuinely in a hurry → use the emergency exit at the bottom (limited uses, and every use is recorded).

**Step 3: queue something to listen to (media relay)**

1. Home → “Media relay”;
2. Pick a platform (Bilibili / NetEase Cloud Music, etc.) or a local audio/video file;
3. Pick 15 / 30 / custom minutes, or “lock after this episode”;
4. Start playing; the notification shows the remaining time, and at the deadline the media pauses and the screen locks automatically.

**Step 4: import your own word list (optional)**

Home → “Word bank” → choose a txt / csv / docx file → preview the first 10 rows → confirm import; vocabulary quizzes then draw from the merged built-in + imported bank.

**Step 5: check the sleep report**

Home → “Sleep report”: yesterday’s lock count, minutes late, breaches, compliance, and consecutive compliant days.

**Other settings** (Home → “Settings”)

- Tier 1 / 2 / 3 and the “adaptive” toggle;
- Emergency exit: style, color, daily limit, show remaining count or not;
- Intercept-page quote library (add/remove) and custom background image;
- Accessibility / Device Admin status and quick jumps.

---

## 5. Input / Output examples

**Example 1: sleep plan**

| Input (plan settings) | Output (behavior at the deadline) |
| --- | --- |
| Time 23:00, weekdays Mon–Fri, remind 10 min ahead | At 22:50 a notification: “距离自动关闭手机还有 10 分钟” (10 minutes until the phone locks); at 23:00 the screen turns off and locks automatically |

**Example 2: math tasks on the intercept page (generated in real time, different every time)**

| Question | Your answer | Verdict |
| --- | --- | --- |
| 7 × 9 = ? | `63` | Correct — next task (4/5 remaining) |
| 7 × 9 = ? | `64` | Wrong — 30 s cooldown, then retry (then 60 s → 120 s… cap 300 s) |
| 48 ÷ 8 = ? | `6` / `6.0` / `12÷2` | All accepted (decimals, fractions and expressions supported) |
| Simplify 12/9 | `4/3` | Correct (simplified form required) |
| Solve 3x + 5 = 20 for x | `5` | Correct |
| x² = 81, x > 0, find x | `9` | Correct |
| 68 × 17 = ? (medium) | `1156` | Correct |
| What is 20% of 150? (hard) | `30` | Correct |

**Example 3: vocabulary tasks (848 built-in + imported words)**

| Question | Answer | Verdict |
| --- | --- | --- |
| “苹果” means? → type the English word | `apple` | Correct (case and extra spaces ignored) |
| “苹果” means? → type the English word | `orange` | Wrong — 30 s cooldown |
| “图书馆” means? → type the English word | `library` | Correct |

**Example 4: word-list import**

| Input (file content) | Output (app behavior) |
| --- | --- |
| txt: `abandon` + Tab + `v. 放弃；抛弃` (one word per line) | Preview of first 10 rows → on confirm, `N words imported`; immediately joins the quiz pool |
| csv: `hello, int. 你好` (comma-separated) | Same as above |
| Word and meaning separated by 2+ spaces | Same as above (auto-detected) |

**Example 5: media relay**

| Input | Output |
| --- | --- |
| Bedtime playlist on NetEase Cloud Music → pick “30 minutes” | Persistent countdown notification (29:59 → 29:58 …, refreshed every minute); at 30 min the media pauses and the screen locks automatically |
| Local audiobook → pick “lock after this episode” | The screen locks automatically when the current episode finishes |

---

## Permissions

| Permission | Purpose |
| --- | --- |
| Accessibility Service | System lock at bedtime (GLOBAL_ACTION_LOCK_SCREEN) |
| Notifications | Advance reminders, media-relay countdown |
| Exact alarms (SCHEDULE_EXACT_ALARM) | On-time locking |
| Boot completed (RECEIVE_BOOT_COMPLETED) | Rebuild sleep plans after a reboot |
| Full-screen intent (USE_FULL_SCREEN_INTENT) | Fullscreen “5 more minutes” countdown |
| Foreground media service | Background playback of local audio/video |
| Device Admin (optional) | Fallback lock if the Accessibility lock fails |
| Photo library | Custom intercept-page background |

The app **uses no network permission** and uploads nothing.

---

## Build from source

```bash
git clone https://github.com/theyoucxc/hao-haos-hui-jiao.git
cd SleepLock
./gradlew :app:assembleRelease   # requires JDK 17 and the Android SDK
# APK output: app/build/outputs/apk/release/
```

Modules: `app` (UI & scheduling), `core:task` (quiz & word-bank engine), `core:enforce` (lockdown & tier state machine), `core:media` (media relay & player core).

Architecture and full design decisions: [docs/DESIGN.md](docs/DESIGN.md); word-list format and the Releases word lists: [wordlists/README.md](wordlists/README.md).

---

## License

[MIT](LICENSE) © 2026 TheYouCXC