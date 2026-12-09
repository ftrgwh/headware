# 多版本工作流

目标：**一个 Gradle 工程维护所有 26.x 稳定版**，并按兼容范围合并成尽量少的模块：

- `v26.1-26.2`：26.1 / 26.1.1 / 26.1.2 / 26.2
- `v26.3-26.4`：26.3 / 26.4

## 1. 目录布局

```
D:\code\Headware\Headware\
├── common\                        共享代码与资源
│   ├── src\main\java\               EarConfig / EarState / EarModel / EditorServer
│   └── src\main\resources\          web 编辑器、内置模型、语言
├── v26.1-26.2\                    Minecraft 26.1 – 26.2
│   ├── src\client\java\             HeadwareClient / EarRenderLayer / EditorCommand
│   ├── src\main\resources\          fabric.mod.json
│   └── gradle.properties            编译目标 + 支持范围
├── v26.3-26.4\                    Minecraft 26.3 – 26.4（结构同上）
├── tools\editor_preview.py        游戏外编辑器服务器
├── HeadwareEditor.bat             一键打开游戏外编辑器
├── build.gradle / settings.gradle
└── docs\VERSIONS.md
```

`common` 是普通 Java 库：只依赖 Gson / SLF4J 编译，运行时由 Minecraft 提供。它的 class 和 `assets` 会被打进两个范围的 jar。

## 2. 共享边界

| 内容 | 位置 | 说明 |
| --- | --- | --- |
| `EarConfig`、`EarState`、`EarModel`（数据/解析）、`EditorServer` | `common\` | 共享，改一次两个范围都生效 |
| web 编辑器、内置模型、语言 | `common\src\main\resources\assets\` | 共享 |
| `HeadwareClient`、`EarRenderLayer`、`EditorCommand` | `v26.x-26.y\` | 每个范围一份 |
| `fabric.mod.json` | `v26.x-26.y\` | 每个范围一份，MC 范围由 Gradle 展开 |
| `build.gradle`、`gradle.properties` | 根 / `v26.x-26.y\` | 构建配置 |

`EarModel` 只保留分辨率、调色板、体素数据；渲染（`RenderTypes`、`SubmitNodeCollector`）放在各范围的 `EarRenderLayer` 里。

## 3. 构建与运行

```powershell
cd D:\code\Headware\Headware
.\gradlew build

.\gradlew :v26.1-26.2:runClient    # 运行 26.2
.\gradlew :v26.3-26.4:runClient    # 运行 26.4
```

产物：

- `v26.1-26.2\build\libs\headware-26.1-26.2-1.0.0.jar`（支持 26.1 – 26.2）
- `v26.3-26.4\build\libs\headware-26.3-26.4-1.0.0.jar`（支持 26.3 – 26.4）

每个范围模块有自己的 `run\` 目录，存档和配置互不影响。
26.2 的旧 run 数据在 `v26.1-26.2\run`；26.3 的旧 run 数据保留在 `v26.3-26.4\run-26.3`。

## 4. IntelliJ IDEA

原则：**一个工程窗口，两个范围模块**。

1. `File > Open` 选择 `D:\code\Headware\Headware`。
2. 等 Gradle import 完成；Gradle 面板会出现 `v26.1-26.2`、`v26.3-26.4`。
3. 运行：`v26.1-26.2 > Tasks > fabric > runClient` 或 `v26.3-26.4 > ...`。
4. 确认 Settings → Build Tools → Gradle → **Gradle JVM = 25**，Project Structure → **SDK = 25**，File Encodings → **UTF-8**。

工具链：**Gradle 9.8.2 + Loom 1.19.7 + JDK 25**。Loom 1.19.7 需要 Gradle 9.8.0 以上，wrapper 已升级。

## 5. 新增一个版本

以 26.5 为例：

1. 复制 `v26.3-26.4` 为 `v26.5`，删掉复制过来的 `build\` 和 `run*\`。
2. 改 `v26.5\gradle.properties` 的 `minecraft_version`、`loader_version`、`fabric_version`、`minecraft_range`、`version_range`。
3. 在 `settings.gradle` 里加 `include 'v26.5'`。
4. 构建，按报错修改适配文件；`common` 不动。
5. 在台账里补一行。

如果新版本与已有范围源码完全兼容，优先把范围扩大，而不是新增模块；模块名和 `version_range` 用 `26.x-26.y`，`minecraft_range` 覆盖整个范围。

## 6. 版本差异

| 位置 | 26.1.x / 26.2 | 26.3 / 26.4 |
| --- | --- | --- |
| `EditorCommand` 打开浏览器 | `Util.getPlatform().openUri(uri)` | `Blaze3D.openUri(uri)` |

`HeadwareClient` 和 `EarRenderLayer` 在 26.x 范围内源码一致。
`EditorCommand` 按范围各一份。

## 7. 验证清单

- `.\gradlew build` 通过
- 两个 jar 都包含 `com/headware/client/EarConfig.class`、`com/headware/client/EarModel.class`、`assets/headware/web/editor.js`、`fabric.mod.json`
- `fabric.mod.json` 的 `minecraft` 范围：
  - `v26.1-26.2`：`>=26.1 <26.3`
  - `v26.3-26.4`：`>=26.3 <26.5`
- 两个范围分别 `runClient`，进游戏执行 `/hw` 能打开编辑器
- 各版本 `run/config/headware/ears.json` 可以互相拷贝
- 前端改动只改 `common/src/main/resources/assets/headware/web`，重新构建后两个范围都生效

## 8. 版本台账

| 模块 | MC | Java | Loader / fabric-api | 状态 |
| --- | --- | --- | --- | --- |
| `v26.1-26.2\` | 26.1 / 26.1.1 / 26.1.2 / 26.2 | 25 | 0.20.1 / 0.161.1+26.2 | 已编译 |
| `v26.3-26.4\` | 26.3 / 26.4 | 25 | 0.20.1 / 0.169.2+26.4 | 已编译 |

编译目标分别是 26.2 和 26.4，因此 `runClient` 默认运行这两个目标版本；jar 的支持范围覆盖整个范围。
旧的 `mc/26.2` 分支保留为历史归档，不再作为开发入口。

## 9. 游戏外编辑器

双击根目录 `HeadwareEditor.bat`（需要 Python 3）。离线模式下不会写游戏文件，`Save to game` 置灰；编辑结果用 `Export JSON` 导出，再在游戏内用 `Import JSON` 导入。
