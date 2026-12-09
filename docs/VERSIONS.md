# 多版本工作流

目标：**一个 Gradle 工程维护所有 26.x 稳定版**（26.1、26.1.1、26.1.2、26.2、26.3、26.4）。共享代码只写一份，每个版本一个子模块。

## 1. 目录布局

```
D:\code\Headware\Headware\
├── common\                        共享代码与资源
│   ├── src\main\java\               EarConfig / EarState / EarModel / EditorServer
│   └── src\main\resources\          web 编辑器、内置模型、语言
├── v26.1-26.1.2\                  Minecraft 26.1 / 26.1.1 / 26.1.2
├── v26.2\                         Minecraft 26.2
├── v26.3\                         Minecraft 26.3
├── v26.4\                         Minecraft 26.4
├── scripts\cat_ears.py            模型生成器
├── scripts\idea-init.ps1          IntelliJ 可移植配置
├── build.gradle / settings.gradle
└── docs\VERSIONS.md
```

`common` 是普通 Java 库：只依赖 Gson / SLF4J 编译，运行时由 Minecraft 提供。它的 class 和 `assets` 会被打进每个版本的 jar。

`v26.x` 是 Loom 子项目，只放该版本特有的适配文件和 `fabric.mod.json`。

## 2. 共享边界

| 内容 | 位置 | 说明 |
| --- | --- | --- |
| `EarConfig`、`EarState`、`EarModel`（数据/解析）、`EditorServer` | `common\` | 共享，改一次所有版本生效 |
| web 编辑器、内置模型、语言 | `common\src\main\resources\assets\` | 共享 |
| `HeadwareClient`、`EarRenderLayer`、`EditorCommand` | `v26.x\` | 各版本一份 |
| `fabric.mod.json` | `v26.x\` | 各版本一份，版本号和 MC 范围由 Gradle 展开 |
| `build.gradle`、`gradle.properties` | 根 / `v26.x\` | 构建配置 |

`EarModel` 只保留分辨率、调色板、体素数据；渲染（`RenderTypes`、`SubmitNodeCollector`）放在各版本的 `EarRenderLayer` 里，避免共享代码绑定某个 MC 版本。

## 3. 构建与运行

```powershell
cd D:\code\Headware\Headware
.\gradlew build                      # 构建 common + 所有版本
.\gradlew :v26.1-26.1.2:build        # 只构建 26.1.x（编译目标 26.1.2）
.\gradlew :v26.1-26.1.2:runClient    # 运行 26.1.2
.\gradlew :v26.2:runClient           # 运行 26.2
.\gradlew :v26.3:runClient           # 运行 26.3
.\gradlew :v26.4:runClient           # 运行 26.4
```

产物：

- `v26.1-26.1.2\build\libs\headware-26.1-26.1.2-1.0.0.jar`（支持 26.1 / 26.1.1 / 26.1.2）
- `v26.2\build\libs\headware-26.2-1.0.0.jar`
- `v26.3\build\libs\headware-26.3-1.0.0.jar`
- `v26.4\build\libs\headware-26.4-1.0.0.jar`

每个模块有自己的 `run\` 目录，存档和配置互不影响，可以同时启动多个客户端。

## 4. IntelliJ IDEA

原则：**一个工程窗口，四个 Gradle 模块**。

1. `File > Open` 选择 `D:\code\Headware\Headware`。
2. 等 Gradle import 完成；Gradle 面板会出现 `v26.1-26.1.2`、`v26.2`、`v26.3`、`v26.4`。
3. 运行：`v26.x > Tasks > fabric > runClient`，或使用 `.idea\runConfigurations` 里的四个配置。
4. 首次打开新目录可运行 `.\scripts\idea-init.ps1`，写入 JDK 25 / Gradle JVM 25 和四个运行配置。
5. 确认 Settings → Build Tools → Gradle → **Gradle JVM = 25**，Project Structure → **SDK = 25**，File Encodings → **UTF-8**。

工具链：**Gradle 9.8.2 + Loom 1.19.7 + JDK 25**。Loom 1.19.7 需要 Gradle 9.8.0 以上，wrapper 已升级。

## 5. 新增一个版本

以 26.5 为例：

1. 复制 `v26.4` 为 `v26.5`，删掉复制过来的 `build\` 和 `run\`。
2. 改 `v26.5\gradle.properties` 的 `minecraft_version`、`loader_version`、`fabric_version`、`minecraft_range`、`version_range`。
3. 在 `settings.gradle` 里加 `include 'v26.5'`。
4. 构建，按报错修改 `v26.5` 的适配文件；`common` 不动。
5. 在 `docs\VERSIONS.md` 的台账里补一行。

如果新版本与某个已有版本源码完全兼容，可以合并为一个范围模块，目录和 `version_range` 用 `26.x-26.y`，并让 `minecraft_range` 覆盖两者。

## 6. 版本差异

| 位置 | 26.1.x / 26.2 | 26.3 / 26.4 |
| --- | --- | --- |
| `EditorCommand` 打开浏览器 | `Util.getPlatform().openUri(uri)` | `Blaze3D.openUri(uri)` |

`HeadwareClient` 和 `EarRenderLayer` 目前所有 26.x 源码一致，但仍放在各自模块，方便后续适配。
`EditorCommand` 必须各版本一份。

## 7. 验证清单

- `.\gradlew build` 通过
- 四个 jar 都包含 `com/headware/client/EarConfig.class`、`com/headware/client/EarModel.class`、`assets/headware/web/editor.js`、`fabric.mod.json`
- `fabric.mod.json` 的 `minecraft` 范围正确：
  - 26.1.x 模块：`>=26.1 <26.2`
  - 26.2 / 26.3 / 26.4：对应精确版本
- 各版本分别 `runClient`，进游戏执行 `/hw` 能打开编辑器
- 各版本 `run/config/headware/ears.json` 可以互相拷贝
- 前端改动只改 `common/src/main/resources/assets/headware/web`，重新构建后所有版本生效

## 8. 版本台账

| 模块 | MC | Java | Loader / fabric-api | 状态 |
| --- | --- | --- | --- | --- |
| `v26.1-26.1.2\` | 26.1 / 26.1.1 / 26.1.2 | 25 | 0.20.1 / 0.155.4+26.1.2 | 已编译 |
| `v26.2\` | 26.2 | 25 | 0.20.1 / 0.161.1+26.2 | 已编译 |
| `v26.3\` | 26.3 | 25 | 0.20.1 / 0.169.0+26.3 | 已编译 |
| `v26.4\` | 26.4 | 25 | 0.20.1 / 0.169.2+26.4 | 已编译 |

旧的 `mc/26.2` 分支保留为历史归档，不再作为开发入口。
