# RebarEMC 技术选型定案（阶段 2）

> 所有依赖坐标已于 2026-12-18 逐个验证可解析性。
> 骨架参照 `construction-wand`（Rebar addon），工程规范参照 `JustEnoughGuide` + `mc-plugin-github-automation` skill。

## 1. 依赖坐标（version catalog）

| 别名 | 坐标 | 版本 | 用途 | 可解析性 |
| --- | --- | --- | --- | --- |
| `paper-api` | `io.papermc.paper:paper-api` | `26.3.build.277-stable` | 服务端 API（compileOnly） | ✅ 200（已与运行时测试目标 MC 26.3 对齐） |
| `rebar` | `io.github.pylonmc:rebar` | `0.47.0-26.3` | Rebar addon 框架（compileOnly，服务端自带） | ✅ jitpack pom 200 |
| `netty-transport` | `io.netty:netty-transport` | `4.2.16.Final`（与 Paper 26.3 内置版本一致） | 出站封包拦截（compileOnly，运行时由 Paper 提供） | ✅ 随 Paper 服务端 libraries 提供 |
| `commons-math3` | `org.apache.commons:commons-math3` | `3.6.1` | `BigFraction` 分数算术（implementation + shade relocate） | ✅ Maven Central pom 200；3.6.2 不存在（404） |
| `lombok` | `org.projectlombok:lombok` | `1.18.48` | 注解（compileOnly + annotationProcessor） | ✅ 200 |
| `jspecify` | `org.jspecify:jspecify` | `1.0.1` | `@NullMarked` 等（compileOnly） | ✅ 200 |
| `junit-jupiter` | `org.junit.jupiter:junit-jupiter` | `6.1.3` | 图算法单测（testImplementation） | ✅ 200 |

**不引入**：`fastutil`（Paper 服务端自带 `it.unimi.dsi.fastutil.*`，对标 PE 图的 `Object2IntMap`，直接用即可）；
`pylon`（骨架里有但 RebarEMC 第一版不接 Pylon 生态）；Slimefun 全家桶（不兼容）。

**commons-math3 处理**：`implementation(libs.commons.math3)` + shadow 里 `relocate("org.apache.commons.math3", "<group>.shaded.math3")`，
避免与服务端其他插件的 commons-math3 冲突。

## 2. Java / 构建基线

- Java toolchain `25`，**不设** `compileJava.options.release`（invui 传递依赖要求 JVM 25，设 `release=21` 会触发版本门禁失败）
- Gradle：开发时优先用主人本机安装的发行版（路径属本机环境，不写入仓库）；CI 与可移植构建统一用 wrapper
- shadow `9.6.1`、plugin-yml.bukkit `0.6.0`（生成 plugin.yml）、run-paper `3.1.0`、foojay resolver（CI 自动供给 JDK 25）
- `group = com.balugaq`，`version = 0.1.0-SNAPSHOT`，主类 `com.balugaq.rebaremc.implementation.RebarEMCPlugin`
- `plugin.yml`：由 `plugin-yml.bukkit` 在构建期生成，`depend = [Rebar]`、`apiVersion = 1.21`、`load = STARTUP`；`version` 直接取 `project.version`

## 3. 包结构

```
com.balugaq.rebaremc
├── api/                        对外查询接口（阶段 8 填充）
├── core/
│   ├── stack/
│   │   ├── EmcStack.java       节点接口（NormalizedSimpleStack 对应物）
│   │   ├── ItemStackKey.java   物品节点（Material + 数据组件指纹）
│   │   └── FakeEmcStack.java   候选集合虚拟节点（NSSFake 对应物）
│   ├── arithmetic/             移植自 ProjectE（MIT 头）
│   │   ├── IValueArithmetic.java
│   │   ├── FullBigFractionArithmetic.java
│   │   └── HiddenBigFractionArithmetic.java
│   ├── collector/              移植自 ProjectE（MIT 头）
│   │   ├── IMappingCollector.java
│   │   ├── AbstractMappingCollector.java
│   │   ├── MappingCollector.java        边存储 + Conversion
│   │   ├── SimpleGraphMapper.java       迭代松弛 + 反刷归零
│   │   └── LongToBigFractionCollector.java
│   ├── generator/              移植自 ProjectE（MIT 头）
│   │   ├── IValueGenerator.java
│   │   └── BigFractionToLongGenerator.java
│   ├── mappers/
│   │   ├── IEmcMapper.java
│   │   ├── BaselineEmcMapper.java       内置基线表 → setValueBefore
│   │   ├── CustomEmcMapper.java         config custom-emc → setValueBefore
│   │   └── CraftingMapper.java          Paper Recipe → addConversion
│   ├── diagnostics/             EmcDiagnostics：覆盖率 / 未知基线 / 跳过配方快照
│   ├── display/                 出站封包 EMC 显示
│   │   ├── NmsBridge.java           反射桥接 Paper 26.3 出战包与 CraftItemStack
│   │   ├── PacketDisplayHandler.java Netty ChannelDuplexHandler
│   │   └── PacketDisplayService.java 按玩家注册/反注册与降级
│   ├── gui/                     转化桌 GUI（invui 由 Rebar 运行时提供，不 shade）
│   │   ├── TransmutationGui.java    PagedGui：余额 / 转化按钮 / 已学习物品列表
│   │   └── TransmutationFeedback.java 转化与取出的本地化反馈
│   └── managers/                Config / EmcGraph / Transmutation / Command / Display
├── implementation/
│   └── RebarEMCPlugin.java     extends JavaPlugin implements RebarAddon
├── integration/                 Rebar 物品适配（后续）
└── utils/
    ├── Debug.java
    ├── Materials.java           物品键 / 物品标签解析
    └── Messages.java
```

打包资源：`emc/vanilla-baseline.yml`（ProjectE 官方原子值基线，MIT 声明在文件头）、`config.yml`、`lang/{en,zh_CN}.yml`。

## 4. Manager 划分（对照 construction-wand 的 IManager.setup/shutdown）

| Manager | 职责 | setup 顺序 |
| --- | --- | --- |
| `ConfigManager` | 加载 config.yml（debug、启用的 mapper、原子值覆盖、安全锁策略） | 1 |
| `EmcGraphManager` | 持有 GraphMapper + 最终 emcMap，编排 map() 流水线；提供 `getEmc(ItemStack): long` | 2 |
| `RecipeManager` | 扫描 Paper RecipeManager，喂给 CraftingMapper | 阶段 5 再建类（当前扫描逻辑计划并入 EmcGraphManager 流水线） |
| `CommandManager` | ACF 命令注册（`/rebaremc`、`/remc`、`/remc query [物品ID]`、`/remc transmute`/`burn`/`take`/`balance`、`/remc reload`、`/remc diagnose`） | 3 |
| `DisplayManager` | EMC Lore 显示：监听加入/退出挂出站封包拦截（`PacketDisplayService` + Netty `PacketDisplayHandler`），在物品副本上追加 Lore | 4 |
| `TransmutationManager` | 玩家转化状态（存储 EMC + 已学习物品）与 `data/transmutation.yml` 持久化；燃烧/取出交易逻辑；启动时探测 invui 可见性 | 3（位于 EmcGraph 之后、Command 之前） |

`shutdown()` 里逆序清理；`reload()` = `onDisable() + onEnable()`（照 construction-wand）。

## 5. 版权头模板

### 5.1 自研代码（GPL v3，参照 JustEnoughGuide）

```java
/*
 * Copyright (c) 2026 balugaq
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, version 3.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */
```

### 5.2 移植 PE 代码（MIT，注明来源）

```java
/*
 * Copyright (c) 2020 Sin Tachikawa
 * Ported from ProjectE (https://github.com/sinkillerj/ProjectE), branch mc1.21.1
 * Original file: moze_intel/projecte/emc/<原文件路径>
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
```

**判定规则**：
- 直接移植/改写 PE 算法（GraphMapper、FractionArithmetic、FractionToLong、Conversion 核心逻辑）→ 用 5.2
- 基于 PE 设计但完全自研（ConfigManager、命令、诊断、Rebar 适配）→ 用 5.1
- 每个源文件头只能选一种，不混用。

## 6. 阶段 2 完成判定

- [x] 依赖坐标全部验证可解析
- [x] 包结构定案
- [x] Manager 划分定案
- [x] 版权头模板定案（两套）
- [x] §7 决策按 PE 代码（BigFraction）落实
