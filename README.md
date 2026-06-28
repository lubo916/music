# 悦听 · 局域网音乐播放器（安卓）

一个安卓音频播放器：常见播放功能齐全，并且可以**通过局域网在电脑浏览器里把音频上传到手机**。

---

## ❓ 为什么不是直接给你 APK？

把代码编译成安卓安装包（APK）需要用到安卓官方 SDK + Gradle（要从网上下载 1～2GB 工具），
作者的运行环境不能联网，所以无法直接产出 APK。

**解决办法**：这个项目里已经内置了"云端自动打包"流程。你把项目传到 GitHub，
GitHub 的服务器会**自动帮你编译出 APK**，你下载下来用微信发到手机即可安装。
全程不用在自己电脑上装任何开发软件。下面是详细步骤。

---

## 🚀 方式一：用 GitHub 自动打包（推荐，电脑零配置）

1. **注册 / 登录 GitHub**：打开 https://github.com ，注册一个账号（免费）。

2. **新建一个仓库**：点右上角的 **+** → **New repository**。
   - Repository name 随便填，例如 `lan-music`
   - 选 **Public** 或 **Private** 都行
   - 点 **Create repository**

3. **上传项目文件**：在新仓库页面点 **uploading an existing file**（或 Add file → Upload files）。
   - 把本项目**解压后文件夹里的所有内容**（包括 `app`、`gradle`、`.github` 等）整体拖进去
   - 拖拽文件夹时 GitHub 会保留目录结构
   - 拖好后点最下面的 **Commit changes**

   > 注意：一定要保证 `.github/workflows/build.yml` 这个文件也上传上去了，它是自动打包的关键。

4. **等待自动打包**：上传后，点仓库上方的 **Actions** 标签页，会看到一个名为
   "Build APK" 的任务正在运行（黄色圆点）。等它变成**绿色对勾**（约 3～6 分钟）。

5. **下载 APK**，二选一：
   - **方法 A（推荐）**：回到仓库首页，右侧 **Releases** 里点 **latest**，
     下载里面的 `LanMusic.apk`。这个链接**可以直接在手机浏览器里打开下载**。
   - **方法 B**：点开 Actions 里那次绿色的运行记录，最下面 **Artifacts** 处下载
     `LanMusic-APK`（是个 zip，解压后得到 `LanMusic.apk`）。

6. **发到手机安装**：用微信 / QQ 把 `LanMusic.apk` 发到安卓手机，点击安装。
   - 第一次安装会提示"未知来源/允许安装外部应用"，按提示允许即可。

---

## 🛠️ 方式二：用 Android Studio 本地打包（适合电脑已装开发环境）

1. 安装 [Android Studio](https://developer.android.com/studio)
2. 打开本项目文件夹，等待 Gradle 自动同步（首次会下载依赖，需要联网）
3. 顶部菜单 **Build → Build App Bundle(s) / APK(s) → Build APK(s)**
4. 构建完成后，在 `app/build/outputs/apk/debug/` 里找到 `app-debug.apk`

---

## 📱 怎么用这个 App

1. 打开 App，底部切到 **「传输」**，点 **开启传输**。
2. 屏幕上会显示一个网址，例如 `http://192.168.1.8:8080`。
3. 让**电脑（或另一台手机）连上和手机相同的 WiFi**，在浏览器里打开这个网址。
4. 在网页里点击或拖拽，把音频文件上传进来（支持一次选多个，带进度条）。
5. 回到 App 的 **「音乐库」**，就能看到并播放刚上传的歌了。
6. 传完后可以回到「传输」页点 **关闭传输**。

### 已有的播放功能
- 播放 / 暂停、上一首 / 下一首
- 进度条拖动
- 循环播放 / 单曲循环 / 顺序播放
- 随机播放
- 倍速播放（0.75x ~ 2x）
- 定时关闭（15/30/45/60/90 分钟）
- **后台播放 + 通知栏 / 锁屏控制**（切到别的 App 或锁屏也能继续听）
- 拔耳机自动暂停
- 搜索、按名称 / 时间排序、删除歌曲
- 自动读取歌曲标题、艺术家、内嵌封面

---

## ⚠️ 常见问题

- **安装时提示有风险？** 这是自签名的调试版安装包，个人使用没有问题；按提示允许安装即可。
- **电脑打不开那个网址？**
  1. 确认手机和电脑连的是**同一个 WiFi**；
  2. 有些路由器开了"AP 隔离 / 客户端隔离"，会导致设备之间无法互访，需要在路由器设置里关闭；
  3. 手机系统的"省电/后台限制"可能会杀掉服务，保持 App 在前台或给它后台运行权限更稳。
- **上传的歌在哪里？** 在手机的 `Android/data/com.lanmusic.player/files/Music/` 目录下。
- **想换应用名 / 图标？** 改 `app/src/main/res/values/strings.xml` 里的 `app_name`，
  图标在 `app/src/main/res/` 的 `mipmap-anydpi-v26` 与 `drawable/ic_launcher_foreground.xml`。

---

## 技术栈
Kotlin · Jetpack Compose · Media3 (ExoPlayer) · NanoHTTPD · 最低支持 Android 8.0 (API 26)
