# 多版本工作流

目标：**一个 Gradle 工程同时维护多个 Minecraft 版本**。共享代码只写一份，每个版本一个子模块，随时构建、随时运行。

## 1. 目录布局

```
D:\code\Headware\Headware\
├── common\                        共享代码与资源
│   ├── src\main\java\               EarConfig / EarState / EarModel / EditorServer
│   └── src\main\resources\          web 编辑器、内置模型、语言
├── v26.3\                         Minecraft 26.3
│   ├── src\client\java\             HeadwareClient / EarRenderLayer / EditorCommand
│   ├── src\main\resources\          fabric.mod.json
│   └── gradle.properties            MC / Loader / Fabric API 版本
├── v26.2\                         Minecraft 26.2（结构同上）
├── scripts\cat_ears.py            模型生成器
├── scripts\idea-init.ps1          IntelliJ 可移植配置
├── build.gradle / settings.gradle
└── docs\VERSIONS.md
```

`common` 是普通 Java 库：只依赖 Gson / SLF4J 编译，运行时由 Minecraft 提供。它的 class 和 `assets` 会被打进每个版本的 jar。

`v26.x` 是 Loom 子项目，只放该版本特有的渲染/命令适配文件和 `fabric.mod.json`。

## 2. 共享边界

| 内容 | 位置 | 说明 |
| --- | --- | --- |
| `EarConfig`、`EarState`、`EarModel`（数据/解析）、`EditorServer` | `common\` | 共享，改一次两边生效 |
| web 编辑器、内置模型、语言 | `common\src\main\resources\assets\` | 共享 |
| `HeadwareClient`、`EarRenderLayer`、`EditorCommand` | `v26.x\` | 各版本一份 |
| `fabric.mod.json` | `v26.x\` | 各版本一份，版本号由 Gradle 展开 |
| `build.gradle`、`gradle.properties` | 根 / `v26.x\` | 构建配置 |

`EarModel` 只保留分辨率、调色板、体素数据；渲染（`RenderTypes`、`SubmitNodeCollector`）放在各版本的 `EarRenderLayer` 里，避免共享代码绑定某个 MC 版本。

## 3. 构建与运行

```powershell
cd D:\code\Headware\Headware
.\gradlew build                 # 构建 common + 两个版本
.\gradlew :v26.3:build          # 只构建 26.3
.\gradlew :v26.3:runClient      # 运行 26.3 客户端
.\gradlew :v26.2:runClient      # 运行 26.2 客户端
```

产物：

- `v26.3\build\libs\headware-26.3-1.0.0.jar`
- `v26.2\build\libs\headware-26.2-1.0.0.jar`

每个模块有自己的 `run\` 目录，存档和配置互不影响，可以同时启动两个客户端。

## 4. IntelliJ IDEA

原则：**一个工程窗口，两个 Gradle 模块**。

1. `File > Open` 选择 `D:\code\Headware\Headware`。
2. 等 Gradle import 完成；Gradle 面板会出现 `v26.2`、`v26.3`。
3. 运行：`v26.3 > Tasks > fabric > runClient` 或 `v26.2 > ...`。
4. 首次打开新目录可运行 `.\scripts\idea-init.ps1`，写入 JDK 25 / Gradle JVM 25 和两个运行配置。
5. 确认 Settings → Build Tools → Gradle → **Gradle JVM = 25**，Project Structure → **SDK = 25**，File Encodings → **UTF-8**。

不需要两个 IDEA 窗口，也不需要同步脚本。

## 5. 新增一个版本

以 26.4 为例：

1. 复制 `v26.3` 为 `v26.4`。
2. 改 `v26.4\gradle.properties` 里的 `minecraft_version`、`loader_version`、`fabric_version`。
3. 在 `settings.gradle` 里加 `include 'v26.4'`。
4. 构建，按报错修改 `v26.4` 的适配文件；`common` 不动。
5. 需要的话在 `docs\VERSIONS.md` 的台账里补一行。

版本号以 Fabric meta 的实际值为准，不要凭记忆填。

## 6. 版本差异

| 位置 | 26.2 | 26.3 |
| --- | --- | --- |
| `EditorCommand` 打开浏览器 | `Util.getPlatform().openUri(uri)` | `Blaze3D.openUri(uri)` |

`HeadwareClient` 目前两版源码一致，但仍放在各自模块，方便后续适配。
`EditorCommand` 必须各版本一份；`EarRenderLayer` 已包含渲染逻辑，也各版本一份。

## 7. 验证清单

- `.\gradlew build` 通过
- 两个 jar 都包含 `com/headware/client/EarConfig.class`、`com/headware/client/EarModel.class`、`assets/headware/web/editor.js`、`fabric.mod.json`
- 两个版本分别 `runClient`，进游戏执行 `/hw` 能打开编辑器
- 26.2 / 26.3 的 `run/config/headware/ears.json` 可以互相拷贝
- 前端改动只改 `common/src/main/resources/assets/headware/web`，两边重新构建即可生效

## 8. 版本台账

| 模块 | MC | Java | Loader / fabric-api | 状态 |
| --- | --- | --- | --- | --- |
| `v26.3\` | 26.3 | 25 | 0.19.5 / 0.161.0+26.3 | 主线 |
| `v26.2\` | 26.2 | 25 | 0.20.1 / 0.161.1+26.2 | 已迁移 |

旧的 `mc/26.2` 分支保留为历史归档，不再作为开发入口。
