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
| `/remc query [物品ID]` | — | 不填物品ID时查询主手物品；填 `minecraft:diamond` 等物品键时查询指定物品的 EMC、数量与总值 |
| `/remc transmute` | — | 打开转化桌界面：转化手持物品、查看已存储 EMC、分页取出已学习物品 |
| `/remc burn` | — | 把主手整组物品转化为 EMC 并学习 |
| `/remc take <物品ID> [数量]` | — | 花费已存储 EMC 取出物品（默认 1 个） |
| `/remc balance` | — | 查看已存储 EMC 与已学习物品数 |
| `/remc reload` | `rebaremc.reload` | 重载配置与 EMC 数据 |
| `/remc diagnose` | `rebaremc.diagnose` | 查看本次映射诊断汇总（物品覆盖率、基线锚点、配方统计） |
| `/remc diagnose unmapped` | `rebaremc.diagnose` | 列出没有 EMC 值的物品（最多显示前 50 条） |
| `/remc diagnose skipped` | `rebaremc.diagnose` | 列出被跳过/未支持的配方及原因（最多显示前 50 条） |

## 配置

`config.yml`：

```yaml
# 输出调试日志
debug: false

display:
  # 是否在物品 Lore / 悬停提示显示 EMC
  enabled: true

transmutation:
  # 是否启用玩家转化桌（/remc transmute，存储 EMC 并取出物品）
  enabled: true
  # 每位玩家可存储的 EMC 上限；<=0 表示不设上限
  max-emc: 1000000000
  # true: 必须先将物品转化为 EMC 学习后才能取出；false: 所有有 EMC 的物品都可直接取出
  require-learned: true

mappers:
  # 是否加载内置原子值基线表（ProjectE 官方锚点，见 jar 内 emc/vanilla-baseline.yml）
  baseline: true
  # 是否扫描原版/Rebar 配方推导 EMC
  crafting: true
  # 是否加载自定义 EMC 值（在基线表之后注入，可覆盖基线）
  custom-emc: true

# 自定义 EMC 值（推导前注入的原子锚点）：物品键或 #物品标签 -> 正整数 EMC
custom-emc: {}
```

修改后可用 `/remc reload` 重载。

### 原子值基线

内置基线表写在随插件打包的 `emc/vanilla-baseline.yml`（数据提取自 ProjectE `mc1.21.1` 的 `pe_custom_conversions` 默认锚点，文件头附 MIT 版权声明）：物品标签在运行期通过 Bukkit 物品标签展开，随后应用显式物品条目；`custom-emc` 在基线之后注入，可逐项 / 按标签覆盖。启动日志会输出覆盖概览，详细清单用 `/remc diagnose` 查看。

### EMC 显示

开启 `display.enabled` 后，玩家看到的物品 Lore 末尾会多一行 `<yellow>EMC: <white>数值`（按玩家语言渲染）。显示通过拦截出站封包、替换包内物品副本来实现，**不改动服务端真实物品**；同时会监听背包/容器/装备等常用物品包。底层依赖 Paper 26.3 内部类（Mojang 映射运行时），初始化失败时自动降级为不显示，不影响其它功能。

### 转化桌

`/remc transmute` 打开类似 ProjectE 转化桌的界面（invui 由 Rebar 运行时提供）：上方显示已存储 EMC 与「转化手持物品」按钮，下方分页列出已学习物品。点击转化按钮会把主手整组物品换成 EMC 并学习该物品；在列表里左键取出 1 个、右键取出 16 个、Shift+左键取出一组，费用从存储的 EMC 中扣除。空手/错误操作与失败原因都会在聊天栏给出提示。

玩家数据保存在插件目录的 `transmutation.yml`（每 30 秒及关服时保存）。`transmutation.require-learned: false` 时无需先学习，所有有 EMC 的物品都会出现在列表里。不想开 GUI 时也可以直接用 `/remc burn`、`/remc take`、`/remc balance`。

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

- 已完成：工程骨架、配置/日志/多语言/ACF 命令、GitHub 自动化、EMC 图推导内核（BigFraction 分数推导 + 迭代松弛 + 反刷归零 + 原版配方映射 + config 自定义 EMC 覆盖，附图算法单测）、数据体系（ProjectE 官方基线表提取 + 基线/自定义 Mapper + 覆盖率与跳过配方诊断）、玩家功能 7.1/7.2（`/remc query` 查询命令 + 出站封包替换实现的 EMC Lore 显示）、阶段 7.3 转化交互（转化桌 GUI + 每玩家 EMC 存储/学习/取出 + 持久化）。
- 下一步：对外 API（阶段 8，后置）、测试与交付（阶段 9）；待补已知项见 `PLAN.md`（633 条未支持配方、779 个无 EMC 物品、兼容性只验证 26.3）。
- 设计文档：`docs/architecture/emc-model.md`、`docs/architecture/tech-stack.md`。

## 反馈

遇到问题请提交 [Issue](https://github.com/balugaq/RebarEMC/issues)。

## 许可证

本项目以 GPL v3 许可发布，见 `LICENSE.txt`。移植自 ProjectE（MIT）的源码文件会在文件头保留 ProjectE 的 MIT 版权声明并注明来源；`src/main/resources/emc/vanilla-baseline.yml` 的数值提取自 ProjectE，其文件头同样附有 ProjectE 的 MIT 版权声明。
