# RebarEMC

在 Paper + Rebar 生态中重新实现 ProjectE 的 EMC 价值图谱系统：以少数「原子物品」的基线价值为锚点，扫描合成配方并迭代推导其余物品的 EMC。

> 本项目不是 ProjectE 的桥接：ProjectE 是 Forge/Fabric 模组，无法在 Paper 上运行，因此这里基于 Paper Recipe API 与 Rebar 抽象重新实现了那套图推导机制。

## 前置条件

| 项 | 版本 |
| --- | --- |
| 服务端 | Paper 26.3 |
| 依赖插件 | Rebar 0.47.0-26.3（`plugin.yml` 中 `depend: [Rebar]`） |
| Java | 25 |

## 安装

1. 在服务端 `plugins/` 中安装 [Rebar](https://github.com/pylonmc/rebar) 0.47.0-26.3。
2. 把构建产物 `build/libs/RebarEMC-0.1.0-SNAPSHOT.jar` 放入 `plugins/`。
3. 启动服务端。

## 命令

| 命令 | 权限 | 说明 |
| --- | --- | --- |
| `/rebaremc`（别名 `/remc`） | — | 显示命令帮助 |
| `/remc reload` | `rebaremc.reload` | 重载配置与 EMC 数据 |

## 配置

`config.yml`：

```yaml
# 输出调试日志
debug: false

display:
  # 是否在物品 Lore / 悬停提示显示 EMC
  enabled: true

mappers:
  # 是否扫描原版/Rebar 配方推导 EMC
  crafting: true
  # 是否加载自定义 EMC 值（基线表 + config 覆盖）
  custom-emc: true
```

修改后可用 `/remc reload` 重载。

## 多语言

翻译文件位于 `src/main/resources/lang/`（`en.yml`、`zh_CN.yml`），由 Rebar 的 Translator 自动扫描并注册，插件按玩家语言渲染文本；默认语言为简体中文。

## 构建

```bash
./gradlew clean build
```

产物在 `build/libs/` 下（shadowJar，已将 Apache Commons Math 与 ACF 命令框架 relocate 进 jar）。

> 首次在本地运行 `./gradlew` 需要能够下载 Gradle 发行版；受限环境可使用已安装的本地 Gradle 执行 `clean build`。

## 兼容性

`test-compatibility.yml` 默认只在 **Paper 26.3** + **Rebar 0.47.0-26.3** 环境下验证插件加载（手动触发 workflow 时可覆盖版本列表）。

## 开发进度

- 已完成：工程骨架、配置/日志/多语言/ACF 命令/显示骨架、GitHub 自动化、EMC 图推导内核（BigFraction 分数推导 + 迭代松弛 + 反刷归零 + 原版配方映射 + config 自定义 EMC 覆盖，附图算法单测）。
- 进行中：原子基线表与诊断（阶段 6）、玩家功能（阶段 7）。
- 设计文档：`docs/architecture/emc-model.md`、`docs/architecture/tech-stack.md`。

## 反馈

遇到问题请提交 [Issue](https://github.com/balugaq/RebarEMC/issues)。

## 许可证

本项目以 GPL v3 许可发布，见 `LICENSE.txt`。移植自 ProjectE（MIT）的源码文件会在文件头保留 ProjectE 的 MIT 版权声明并注明来源。
