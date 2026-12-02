# 角度 ⇄ 弧度

一个极简的 Android 测量学换算工具：**度分秒 → 弧度**、**弧度 → 度分秒**。

按教材常数 **ρ = 206 265″/rad** 计算（精确值 206 264.806″），适合测量学作业与日常换算。

<p align="center">
  <img src="docs/preview.jpg" alt="角度 ⇄ 弧度 界面参考图" width="360">
</p>

## 功能

- 输入度、分、秒，换算为弧度
- 输入弧度，换算为度分秒
- 同时显示中间过程（总秒数 × / ÷ 206 265）
- 单页静态布局，内容不需要上下滑动
- 右上角可设置保留 0–8 位小数，选择会记住
- 长按结果即可复制

示例：

| 输入 | 输出 |
| --- | --- |
| 60°25′50″ | 1.054711 rad |
| 2 rad | 114°35′30″ |

## 下载

到 [Releases](../../releases) 下载最新 APK，直接安装（最低 Android 7.0）。

## 构建

需要 JDK 17、Android SDK Platform 34、Build-Tools 34：

```bash
export ANDROID_HOME="$HOME/Android/Sdk"
./build.sh
```

脚本使用 `aapt2 → javac → d8 → zipalign → apksigner` 手工打包，不依赖 Gradle。
首次运行会在 `~/.android/debug.keystore` 生成调试签名；正式发布请换成自己的
release keystore（设置 `KEYSTORE` 环境变量并调整签名参数）。

生成文件：`angle-rad-v1.2.apk`。

## 项目结构

```
AndroidManifest.xml
res/drawable/ic_launcher.xml   # 矢量图标
src/com/dsh/angle/MainActivity.java
build.sh                       # 手工构建脚本
```

##  License

[MIT](LICENSE) © 2026 Kier339
