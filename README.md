# 绯金双历 · 暗红鎏金双历日程提醒（Android 原生 APK）

专为 **Samsung Galaxy Z Flip 6（Android 14+ / One UI 6.1.1+）** 精调打造的纯本地离线双历日程提醒应用，同时完美适配 **22:9 修长内屏** 与 **3.4 英寸外屏（FlexWindow）**。

## 核心特性

- **暗红鎏金绘本美学 + 相册换肤**：
  - 默认内置 Compose Canvas 自绘暗红绒面渐变、暖烛/灯笼柔和呼吸散景光斑（Bokeh）、半透明暗色毛玻璃鎏金细描边卡片，以及空状态极简暖黄小鸭彩蛋插画。
  - 原生 Android Photo Picker（零存储权限）自定义相册背景，选中即自动压缩持久化至应用私有目录 `filesDir`；配合暗红渐变遮罩浓度滑块（30%–85%）与 Android 12+ `RenderEffect` 实时高斯模糊，确保文字锐利可读。
- **公历 / 农历双历同显 + 调休覆盖**：
  - 集成 `cn.6tail:lunar:1.7.8`（1900–2100 年），按「法定/传统节日 > 24 节气 > 农历初一月份 > 普通农历日」优先级排布，右上角标注翡翠绿「休」与珊瑚红「班」。
  - 内置 [`app/src/main/assets/holidays_override.json`](app/src/main/assets/holidays_override.json)（已含 2026 & 2027 年国务院放假调休安排），未来年份只需追加 JSON 即可更新。
- **严谨的事件重复与农历边界计算**：
  - 支持 **单次**、**每年公历**、**每年农历**，可按公历或农历选日。
  - 农历三十遇小月（29 天）自动回退至二十九并标注说明；闰月年份默认以正月份重复，若显式创建于闰月则在无该闰月年份自动回落至对应正月份。
- **穿透三星休眠的高可靠推送 + 提醒体检中心**：
  - 默认开启 **提前 7 天 19:00** 提醒（支持多档叠加与任意自定义天数、自定义时刻）。
  - 使用最高唤醒等级 `AlarmManager.setAlarmClock()`，触发后自动续订下年度闹钟；静态注册 `BOOT_COMPLETED`、`LOCKED_BOOT_COMPLETED`、`TIME_SET`、`TIMEZONE_CHANGED`、`MY_PACKAGE_REPLACED`、`SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED` 实现系统级自恢复。
  - 内置三星 One UI **提醒体检中心**（权限实时体检 + 一键跳转 + One UI 保活指南 + **10 秒后真实闹钟推送测试**）。
- **两款暗红鎏金桌面小组件**：
  - **4×2 宽幅日程小组件**（内屏主桌面推荐）与 **2×2 紧凑卡片小组件**（外屏/桌面角落推荐），支持数据变动、每日 `00:00` 跨天及手动点击刷新。

---

## 零本地环境云端一键打包 APK（GitHub Actions）

本仓库已内置完整 Gradle Wrapper 与 [`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml)，**无需本地安装 Android Studio 或 Android SDK**：

1. 在 GitHub 创建一个新仓库（可设为 Private 私有仓库），将本项目根目录代码推送至 GitHub：
   ```bash
   git init
   git add .
   git commit -m "Initial commit: Crimson Gilded Dual Calendar"
   git branch -M main
   git remote add origin https://github.com/<你的用户名>/<你的仓库名>.git
   git push -u origin main
   ```
2. 推送后 GitHub Actions 将自动触发构建（也可在仓库页面点击 **Actions → Build Android APK → Run workflow** 手动一键触发）。
3. 等待约 2–4 分钟构建完成，在本次运行页面的 **Artifacts** 区域下载：
   - `crimson-gilded-calendar-release-apk`（推荐直接安装到 Z Flip 6，已启用代码优化与默认签名）
   - `crimson-gilded-calendar-debug-apk`（调试版本）
4. 将 `.apk` 发送至 Galaxy Z Flip 6 直接安装，首次打开后建议进入右上角盾牌图标 **「提醒体检中心」** 完成 3 项权限授权并进行一次 **10 秒息屏推送测试**。

---

## 更新未来年份法定节假日

编辑 [`app/src/main/assets/holidays_override.json`](app/src/main/assets/holidays_override.json)，在 `overrides` 对象中按 `YYYY-MM-DD` 添加条目：
```json
"2028-01-01": { "name": "元旦", "isWork": false },
"2028-01-02": { "name": "元旦调休", "isWork": true }
```
推送代码后 GitHub Actions 将自动重新构建最新 APK。
