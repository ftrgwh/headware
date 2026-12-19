# Headware

**简体中文** | [English](README.md)

一款支持 Minecraft 26.x（26.1–26.4.1）的 Fabric 客户端模组，在玩家头顶（顶面以及全部四个侧面）绘制体素装饰，并使用 3D 网页编辑器设计。

代码分为共享的 `common/` 模块，以及两个版本范围模块：`v26.1-26.2/`（26.1、26.1.1、26.1.2、26.2）和 `v26.3-26.4.1/`（26.3、26.4、26.4.1）。

## 版本

`main` 分支包含所有 26.x 稳定版，可直接进入对应范围目录：

| Minecraft | 模块 |
| --- | --- |
| 26.1 – 26.2 | [v26.1-26.2/](v26.1-26.2/) |
| 26.3 – 26.4.1 | [v26.3-26.4.1/](v26.3-26.4.1/) |

26.1、26.1.1、26.1.2、26.2 共用 `v26.1-26.2` 的 jar；26.3、26.4、26.4.1 共用 `v26.3-26.4.1` 的 jar。GitHub 右上角的下拉只能切换分支/标签；上面的链接可直接打开各范围目录。

## 构建

需要 JDK 25。wrapper 使用 Gradle 9.8.2 与 Loom 1.19.7；请将 Gradle 指向 JDK 25 的安装位置 —— IDE 的 Gradle JVM 设置、`JAVA_HOME`，或 `org.gradle.java.home`。

```
./gradlew build
```

生成的 jar 位于 `v26.1-26.2/build/libs/` 和 `v26.3-26.4.1/build/libs/`。

## 运行

```
./gradlew :v26.1-26.2:runClient
./gradlew :v26.3-26.4.1:runClient
```

第一条命令运行 26.2，第二条运行 26.4.1；每个 jar 支持其完整的版本范围。在 IntelliJ IDEA 中打开仓库根目录，两个范围模块会作为独立的 Gradle 模块导入，可直接从 Gradle 面板运行。

## 多人游戏

自定义头饰通过服务器同步：客户端把当前模型发给服务器，服务器再转发给其他客户端，
包括之后才加入的玩家。

- **服务器**也必须安装同一个模组（Fabric 服务端，或单人游戏的内置服务端）。原版服务器
  无法转发，其他玩家仍然按各自的本地模型渲染。
- 渲染按玩家区分：收到服务器同步的模型时优先使用；没有该玩家的数据时回退到本地模型。
- 在编辑器设置里关闭「向其他玩家展示」（或在 `config/headware/config.json` 中设置
  `"share": false`）即可停止发布。
- 模型保存在服务器内存中，玩家断开后移除；重新保存会立即广播。

## 游戏外编辑器

Windows 下双击 [HeadwareEditor.bat](HeadwareEditor.bat)。需要 Python 3，会启动同一个编辑器并自动打开浏览器；Save to game 会置灰，请用 Export JSON 导出，再在游戏内 Import JSON 导入。

编辑器支持 English / 中文切换，其他参数见 [tools/README.md](tools/README.md)。

## 编辑器

在游戏中运行 `/hw`（或 `/hw open`），即可在默认浏览器中打开编辑器。聊天反馈中包含可点击的链接和真实 URL；当 8931 端口已被占用时，该 URL 会有所不同。

游戏运行时，也可以手动打开 http://127.0.0.1:8931/。

- 绘制 / 擦除 / 添加 / 取色
- 分辨率 4 / 8 / 16 / 32 / 64 会重采样当前体素（可撤销）
- 清空全部（Clear all）会在第二次确认点击后移除所有体素（Ctrl+Z 可恢复）
- 可在头顶及前、后、左、右四个侧面绘制像素（底面不可编辑）
- 镜像、切片、网格开关
- 保存到游戏（Save to game）会写入 `config/headware/ears.json` 并立即生效
- 设置保存在 `config/headware/config.json`

## 许可证

GPL-3.0-or-later —— 详见 [LICENSE](LICENSE)。

Copyright (C) 2026 ftr.
