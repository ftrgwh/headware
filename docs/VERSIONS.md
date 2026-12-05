# 多版本工作流

目标：**每个 Minecraft 版本都是一个独立目录，随时能打开、随时能改、随时能跑**，同时编辑器前端只维护一份。

## 1. 目录布局

```
D:\code\Customizable-ears\
├── Headware\                    主仓库（main 分支，当前 = Minecraft 26.3）
│   └── scripts\
│       ├── new-version.ps1      新建一个版本
│       ├── sync-shared.ps1      把共享文件同步进"当前目录"
│       └── sync-all.ps1         把共享文件同步进"所有版本目录"
└── versions\
    ├── 1.21.8\                  git worktree + 分支 mc/1.21.8，独立 .gradle / run\
    └── 1.20.1\                  git worktree + 分支 mc/1.20.1
```

每个 worktree 是一份完整工程：独立的 `.gradle` 缓存、独立的 `run/`（存档、日志、`config/headware/ears.json` 互不干扰）、独立的 IntelliJ 工程。**可以同时启动两个版本的客户端**。

## 2. 三个脚本

| 脚本 | 在哪运行 | 作用 |
| --- | --- | --- |
| `new-version.ps1 <mc>` | `Headware\` | 建分支 `mc/<mc>` + worktree 到 `versions\<mc>`，改写 `gradle.properties`、`build.gradle`（Loom / Java）、`gradle-wrapper.properties` 的 Gradle 版本，然后提交 |
| `sync-shared.ps1` | 任意版本目录 | 从 main 拉取共享文件（编辑器 web、内置模型、语言、`EarConfig`/`EarState`/`EditorServer`、`scripts/`）+ 提交 |
| `sync-all.ps1` | `Headware\` | 对 `versions\*` 里每个 worktree 依次执行上面的同步 |

共享清单里**故意排除**了 `EarModel.java`、`EarRenderLayer.java`、`HeadwareClient.java`、`EditorCommand.java`——这 4 个文件是版本适配层，必须各版本自己改。

## 3. 新增一个版本

先查版本号（不要凭记忆填）：

```bash
# 可用的 Minecraft 版本
curl -s https://meta.fabricmc.net/v2/versions/game | jq -r '.[].version'

# 该版本对应的 loader 版本
curl -s https://meta.fabricmc.net/v2/versions/loader/1.21.8 | jq -r '.[0].loader.version'

# 该版本对应的 fabric-api
curl -s "https://api.modrinth.com/v2/project/fabric-api/version?game_versions=%5B%221.21.8%22%5D" | jq -r '.[0].version_number'
```

Loom 与 Gradle 版本最省事的取法：在 <https://fabricmc.net/develop/template/> 用目标版本生成一个空项目，抄它的 `build.gradle` 里 Loom 版本和 wrapper 的 Gradle 版本。

```powershell
cd D:\code\Customizable-ears\Headware
.\scripts\new-version.ps1 1.21.8 -Java 21 -Loom 1.10 -Gradle 8.12
```

| 参数 | 说明 |
| --- | --- |
| `<mc>` | 必填，目标 MC 版本，同时决定目录名和分支名 |
| `-Java` | 目标 Java 版本：1.20.5+ → 21，1.17–1.20.4 → 17，1.16.5 → 8 |
| `-Loom` | Loom 插件版本，留空则沿用当前值 |
| `-Gradle` | wrapper 的 Gradle 版本，留空则沿用当前值 |
| `-Loader` / `-FabricApi` | 留空则沿用当前的，建议按上面命令查到的值填 |
| `-NoCommit` | 只建目录不提交，方便先看 diff |

然后在该目录里编译并按报错修正适配层（见 §16 场景：移植要点）。

## 4. 日常：三种改动，三条链路

| 改什么 | 在哪改 | 怎么同步 |
| --- | --- | --- |
| 编辑器 UI / 交互 / 内置模型 / 语言（绝大多数改动） | `Headware\src\main\resources\assets\headware\**` | 提交后 `.\scripts\sync-all.ps1` |
| 某版本的渲染适配（`EarRenderLayer`、`EarModel`、`EditorCommand`） | 只进 `versions\<mc>\` 改并提交 | 不需要同步，物理隔离 |
| 共享逻辑（`EditorServer`、`EarConfig`） | 在 `Headware\` 改并提交 | `.\scripts\sync-all.ps1` |

同步前建议先看一眼：

```powershell
.\scripts\sync-all.ps1 -DryRun     # 只打印会改哪些文件
```

版本目录里若存在**未提交**的共享文件改动，`sync-all` 会跳过该版本（避免覆盖你正在写的东西），确认要覆盖时加 `-Force`。

## 5. 验证清单（每个版本一次）

```powershell
cd D:\code\Customizable-ears\versions\1.21.8
.\gradlew build          # 产物 build/libs/headware-1.0.0.jar
.\gradlew runClient      # 进游戏执行 /ear
```

- `/ear` 能打开浏览器、编辑器能画、`Save to game` 后头顶立刻更新
- 存档 `run/config/headware/ears.json` 与其它版本**格式互通**（可互相拷贝）
- 第三人称 / 其他玩家视角：`selfOnly`、`distance` 生效
- 前端改动：`python ..\..\previewer\editor_preview.py` 可直接预览

## 6. 注意事项

1. **版本参数文件永不互相同步**。`gradle.properties`、`build.gradle`、`gradle-wrapper.properties` 是每个分支自己的，合并 main 时也别一起 merge，否则会把版本改回去。
2. **共享清单里包含 `scripts/`**，所以脚本改一处会自动推到所有版本（脚本运行中覆盖自身没问题，PowerShell 启动时就已加载完）。
3. 每个 worktree 有独立 `.gradle` + `run`，磁盘占用按版本累加（单个约 300 MB～1 GB，含 MC 依赖缓存）。
4. `.gitignore` 已排除 `build/`、`run/`、`.gradle/`、`.idea/`，worktree 不会互相污染。
5. 删除某版本：`git -C Headware worktree remove --force versions\1.21.8` 然后 `git -C Headware branch -D mc/1.21.8`。
6. IntelliJ 里每个 worktree 单独 Open 一次；不要在同一个窗口里同时打开两个 worktree（Gradle 同步会打架）。

## 7. 版本台账

| 目录 | 分支 | MC | Java | Loader / fabric-api | 状态 |
| --- | --- | --- | --- | --- | --- |
| `Headware\` | `main` | 26.3 | 25 | 0.19.5 / 0.161.0+26.3 | 当前主线 |
| `versions\26.2\` | `mc/26.2` | 26.2 | 25 | 0.20.1 / 0.161.1+26.2 | 已编译通过（2026-12-05） |

添加新版本后请在这里补一行，方便下次知道哪个版本改过什么。

## 8. 已知版本差异

只记录**跨版本行为不同**的地方；没列出的部分说明两个版本 API 一致。

| 位置 | 26.2 | 26.3+ | 处理 |
| --- | --- | --- | --- |
| 打开系统浏览器 `EditorCommand.open()` | `net.minecraft.util.Util.getPlatform().openUri(uri)` | `com.mojang.blaze3d.Blaze3D.openUri(uri)` | 各版本各写一行，不要同步该文件 |
| 渲染层注册 / 渲染管线 / 模型类 | 与 26.3 一致 | 一致 | 无需改动 |

26.2 的移植实际只需要改上面这一行：`EarModel`、`EarRenderLayer`、`HeadwareClient`、`EditorServer`、
`EarConfig`、`EarState` **全部原样编译通过**，`editor.js` 等前端资源零改动。
