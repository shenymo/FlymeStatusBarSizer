<p align="center">
  <img src="assets/flymebarsizer-icon.png" width="96" alt="FlymeBarSizer 应用图标">
</p>

<h1 align="center">FlymeStatusBarSizer</h1>

<p align="center">
  让 Flyme 的系统界面与交互更合心意。<br>
  一款面向 Flyme 的 LSPosed 系统增强与状态栏定制模块（应用名：<strong>FlymeBarSizer</strong>）。
</p>

<p align="center">
  <a href="https://github.com/shenymo/FlymeStatusBarSizer/releases">下载 APK</a> ·
  <a href="https://github.com/shenymo/FlymeStatusBarSizer/issues">反馈问题</a> ·
  <a href="#交流与支持">交流群与频道</a> ·
  <a href="LICENSE">开源许可</a>
</p>

<p align="center">
  <img src="assets/status-bar-example.png" alt="状态栏效果示例">
</p>

---

## 应用概览

**FlymeBarSizer** 将状态栏定制、系统外观、手势交互、多应用工作台与实用工具整合在统一界面中：

- 首页内置**模块总开关**，点击即可快速重启已启用作用域的对应系统进程。
- 支持**全站功能搜索**、多语言切换、隐藏桌面应用图标与内置检查更新。
- 遵循**收敛注册**原则，未开启的功能默认不注册对应 Hook，降低对系统的侵入与开销。

<table>
  <tr>
    <td align="center"><img src="assets/screenshots/主页.png" width="240" alt="应用主页"></td>
    <td align="center"><img src="assets/screenshots/关于界面.png" width="240" alt="关于与支持"></td>
  </tr>
  <tr>
    <td align="center">应用主页与总开关</td>
    <td align="center">关于与支持</td>
  </tr>
</table>

---

## 核心功能

### 1. 状态栏图标与电池

- **图标外观与隐藏**：自定义状态栏图标、电池数字及通知图标大小；独立隐藏 24 类系统状态图标并释放占位；提供静音、震动、闹钟与蓝牙图标专项定制。
- **电池与矢量图标库**：自定义电池样式、圆角、宽高、电池帽、镂空/对比度或着色数字及摄像头环形电池；内置**矢量图标编辑器**，支持浏览、预览、点赞、一键下载和上传分享**在线电池图标**。
- **移动网络与 Wi-Fi**：自定义单/双卡信号柱、网络类型文字、Wi-Fi 图标样式及图标顺序；支持**在线信号图标包**与自定义 Wi-Fi 矢量图标库。
- **通知图标**：支持替换为应用自身图标，并可下载和管理通知单色图标库。

<table>
  <tr>
    <td align="center"><img src="assets/screenshots/状态栏图标.png" width="240" alt="状态栏图标与电池"></td>
    <td align="center"><img src="assets/screenshots/在线电池图标库.png" width="240" alt="在线电池图标库"></td>
    <td align="center"><img src="assets/screenshots/移动信号在线图标.png" width="240" alt="在线信号图标包"></td>
  </tr>
  <tr>
    <td align="center">状态栏图标与电池</td>
    <td align="center">在线电池图标库</td>
    <td align="center">在线信号图标包</td>
  </tr>
</table>

### 2. 时间与网速

- **实时网速**：自定义网速显示/隐藏阈值与确认次数，避免网速图标频繁闪烁。
- **时间与状态栏文字**：自由组合秒、星期、AM/PM、传统时辰与排序；分别调整时间、日期、网速、锁屏运营商和原生电量数字的字号与字重。
- **时钟点击交互**：点击状态栏时钟弹出信息面板，快速查看日期、农历、内存、电池、最近任务与快捷入口。
- **Wi-Fi 密码查看**：支持在系统连接设置的网络信息页面中直接显示已保存的 Wi-Fi 密码。

<p align="center">
  <img src="assets/screenshots/时间与网速.png" width="260" alt="时间与网速">
</p>

### 3. 系统外观与桌面

- **挖孔与图标配色**：前置摄像头空闲时隐藏软件绘制的黑边；分别设置桌面、最近任务、通知栏、控制中心与锁屏的状态栏图标颜色。
- **控制中心深度定制**：自定义控制中心背景遮罩、磁贴与滑块背景的颜色和透明度，支持**日夜模式独立配置**以及 **Android 12+ Monet 动态取色**。
- **AI 桌面整理**：按「读取桌面 → 选择范围 → 生成分类 → 预览应用」四步自动整理桌面图标与文件夹，支持快捷范围预设、保留首屏、按页勾选与手动调整；同时支持文件夹内按使用频率排序。
- **桌面与卡片外观**：自定义通知与最近任务卡片圆角、通知背景、桌面文件夹背景色、桌面 Aicy 入口，以及在桌面分页指示器上左右滑动切页。

<table>
  <tr>
    <td align="center"><img src="assets/screenshots/系统外观.png" width="240" alt="系统外观"></td>
    <td align="center"><img src="assets/screenshots/ai桌面整理.png" width="240" alt="AI 桌面整理"></td>
  </tr>
  <tr>
    <td align="center">系统外观设置</td>
    <td align="center">AI 桌面整理</td>
  </tr>
</table>

### 4. 手势、多应用工作台与系统交互

- **侧边与底角手势增强**：提供可视化分区编辑器，支持左右侧边和左右底角触发、起点跟随落指、按方向与近/中/远距离精细调节触发范围，可绑定返回、最近任务、任务切换器、快捷工具、应用启动器、结束当前任务、小窗选择面板、识屏、全局 Aicy 纵览等动作。
- **多应用工作台**：打造高效多任务与单手操作空间，支持底部快捷应用栏、侧边小窗/贴边应用位、工作台链接、贴边链接，并可在控制中心添加「多应用工作台」快捷磁贴一键开关。
- **导航与系统交互**：自定义 MBack 长按动作、底部下滑模式、小窗选择面板、导航栏背景与抬高、输入法工具栏按钮编排，以及 iOS 式堆叠最近任务卡片。
- **实用系统增强**：管理图片/视频/文本/PDF/音频的系统分享面板（含 Flyme 图库）与应用「打开方式」、短信验证码自动复制、纯净安装器，以及 CarLink 应用流转扩展。

<table>
  <tr>
    <td align="center"><img src="assets/screenshots/手势与系统交互2.png" width="240" alt="手势与系统交互（上）"></td>
    <td align="center"><img src="assets/screenshots/手势与系统交互.png" width="240" alt="手势与系统交互（下）"></td>
    <td align="center"><img src="assets/screenshots/多应用工作台.png" width="240" alt="多应用工作台实机效果"></td>
  </tr>
  <tr>
    <td align="center">手势与系统交互（上）</td>
    <td align="center">手势与系统交互（下）</td>
    <td align="center">多应用工作台效果</td>
  </tr>
</table>

<table>
  <tr>
    <td align="center"><img src="assets/screenshots/侧边手势增强2.png" width="240" alt="侧边手势分区编辑"></td>
    <td align="center"><img src="assets/screenshots/侧边手势增强1.png" width="240" alt="手势动作选择"></td>
    <td align="center"><img src="assets/screenshots/侧边手势增强3.png" width="240" alt="底角手势编辑"></td>
  </tr>
  <tr>
    <td align="center">侧边手势分区可视化编辑</td>
    <td align="center">手势动作选择面板</td>
    <td align="center">底角手势距离与动作编辑</td>
  </tr>
</table>

### 5. 通知归档与工具调试

- **通知归档**：授权通知监听服务后自动保存历史通知，支持按日期、应用、重要程度与关键词筛选浏览，并可导出记录。
- **工具与调试**：支持微调状态栏各元素及环形电池坐标、模拟 SIM 卡与信号状态用于图标调试、配置备份与恢复、性能日志、OneMind 性能调节控制及手机管家后台优化。

<p align="center">
  <img src="assets/screenshots/通知归档.png" width="260" alt="通知归档">
</p>

> 功能可用性会受具体机型、Flyme 版本及对应系统组件版本影响。

---

## 使用前提

- 运行 **Flyme** 系统的设备（Android 8.0 / API 26 及以上），并已获取 Root 权限。
- 已安装并启用支持 **libxposed API 101** 的 LSPosed 框架。

## 安装与启用

1. 从 [Releases](https://github.com/shenymo/FlymeStatusBarSizer/releases) 下载并安装最新 APK。
2. 在 LSPosed 中启用 **FlymeBarSizer**，按需勾选目标作用域。
3. 首次启用后重启手机，再打开 **FlymeBarSizer** 进行配置。
4. 大多数设置自动保存；部分编辑器需点击「应用」或「保存」，部分功能需重启对应系统组件后生效（可在首页点击总开关卡片快捷重启）。

### 作用域参考

| 作用域包名 | 对应功能 |
| --- | --- |
| `com.android.systemui` | 状态栏、电池/信号/Wi-Fi 图标、控制中心外观、手势增强、多应用工作台等核心功能 |
| `com.meizu.flyme.launcher` | AI 桌面整理、桌面文件夹、分页切换、桌面 Aicy 入口、堆叠最近任务 |
| `com.android.intentresolver` | 系统分享面板管理、打开方式管理 |
| `com.meizu.media.gallery` | Flyme 图库分享面板定制 |
| `com.meizu.connectivitysettings` | 在网络信息中显示 Wi-Fi 密码 |
| `com.meizu.assistant` / `com.flyme.systemuitools` | 全局 Aicy 纵览与小窗相关增强 |
| `com.android.packageinstaller` | 纯净安装器 |
| `com.upuphone.carlink` | CarLink 应用流转扩展 |
| `com.meizu.safe` / `com.meizu.pps` / `com.android.phone` / `android` / `system` | 手机管家后台优化、OneMind 性能控制、通信调试与系统级交互（按需勾选） |

---

## 从源码构建

构建环境需要 **JDK 17** 与 **Android SDK 36**：

```bash
./gradlew :app:assembleRelease
```

APK 默认输出在 `app/build/outputs/apk/release/`。如需构建可与正式版共存的测试包，可附加参数 `-PdevSuffix=.dev`。

---

## 交流与支持

- **GitHub Issues**：[提交 Bug 或功能建议](https://github.com/shenymo/FlymeStatusBarSizer/issues)
- **QQ 群**：`1102138381`
- **QQ 频道**：`FlymeBarSizer`

### 注意事项

本模块依赖 Flyme 系统组件，不同机型与系统版本可能存在兼容性差异。修改系统界面前，请确认你了解如何在 LSPosed 管理器或 Recovery 中停用模块。

## 开源许可

本项目采用 [MIT License](LICENSE) 开源。通知单色图标资源遵循 [Apache License 2.0](licenses/ANIP-LICENSE.txt)，详情见 [第三方资源说明](licenses/ANIP-NOTICE.md)。
