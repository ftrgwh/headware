# 游戏外编辑器

`HeadwareEditor.bat` 会启动一个本地 HTTP 服务，用同一套 web 资源打开编辑器，
并自动打开浏览器。

## 使用

Windows 下双击根目录的 `HeadwareEditor.bat`。需要安装 Python 3。

也可以手动运行：

```powershell
python tools\editor_preview.py --offline
```

默认行为：

- 按 26.4.1 → 26.3 → 26.2 的顺序查找已有的
  `config/headware/ears.json`
- 打开 `http://127.0.0.1:8931/?offline=1&lang=zh`
- `Save to game` 按钮置灰，服务端也拒绝写模型
- 用 `Export JSON` 保存编辑结果，再在游戏内用 `Import JSON` 导入

## 参数

| 参数 | 说明 |
| --- | --- |
| `--port 8931` | 监听端口，被占用时自动换空闲端口 |
| `--model <path>` | 指定要加载的模型文件 |
| `--no-open` | 不自动打开浏览器 |
| `--offline` | 禁用保存到游戏（`.bat` 默认启用） |
| `--lang zh` | 初始界面语言，`zh` 或 `en` |

编辑器右上角也有语言选择器，可在 English / 中文之间切换。
