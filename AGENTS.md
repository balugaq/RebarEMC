# AGENTS.md — RebarEMC 操作宪章

> 本文件是 AI 编程助手与本仓库开发者的**操作契约**。所有改动（代码、构建、文档、CI）均须遵守本文约定；
> 当本文与代码冲突时，按末尾《文档更新契约》处理。

## TL;DR（太长了不看）

1. 本仓库是 **Minecraft Paper + Rebar 附属插件**（Java 25 / Gradle Kotlin DSL），所有改动必须通过 `gradle clean build` 验收后才能提交；仅注释/Javadoc 改动可不重编译，但要静态核对。
2. 玩家可见文案一律走 Rebar 语言文件（`lang/*.yml` + `Messages`），日志一律走 `Debug` 工具类；**禁止** `System.out.println`、**禁止**修改玩家真实物品来做显示、**禁止** `git push -f`。
3. 本地直接在 `master` 分支开发，提交信息遵循 Conventional Commits（`feat:`/`fix:`/`docs:`/`refactor:`/`chore:`）；`PLAN.md` 与任何本机绝对路径**永不提交**。

---

## 1. 项目身份与边界

| 维度 | 事实 |
| --- | --- |
| 定位 | Paper 服务器插件，**Rebar addon**，在 Paper + Rebar 生态中重实现 ProjectE 的 EMC 价值图谱（配方图推导 + 原子物品基线值） |
| 入口类 | `com.balugaq.rebaremc.implementation.RebarEMCPlugin`（`extends JavaPlugin implements RebarAddon`） |
| 版本目标 | Java 25 工具链、编译基线 paper-api 26.3、Rebar 0.47.0-26.3、运行时测试目标 MC 26.3、`api-version: 1.21` |
| 仓库策略 | 直接在 `master` 开发；主人已授权每完成一部分代码可直接 commit + push |
| AI 职责范围 | 编写/修改功能代码、Bug 修复、构建/CI 维护、文档维护；每完成一个阶段或卡住时 QQ 通知主人并说明「我可以做什么」 |

### 1.1 代码包地图（改代码前先定位）

| 包 / 类 | 职责 |
| --- | --- |
| `com.balugaq.rebaremc.implementation.RebarEMCPlugin` | 主类：`onEnable()` 初始化各 Manager（先 `registerWithRebar()`）、`reload()` = `onDisable()+onEnable()`、`onDisable()` 逆序 `shutdown()`、`getDefaultLanguage()` 返回 `zh_CN` |
| `com.balugaq.rebaremc.core.managers.IManager` | Manager 生命周期契约：`setup()` / `shutdown()` |
| `core.managers.EmcGraphManager` | 持有 EMC 图并提供 `getEmc(ItemStack): long` / `hasEmc` / `getEmcMap` / `getDiagnostics`；`map()` 跑完整流水线：`SimpleGraphMapper(HiddenBigFractionArithmetic)` + `LongToBigFractionCollector` + `BigFractionToLongGenerator`，依次跑启用的 mapper（Baseline → Crafting → CustomEMC），结果只保留 `ItemStackKey` 且值 >0，并生成诊断快照 `EmcDiagnostics`；`getEmc` 只对纯原版物品回退材质基值并按 `VanillaItemEmc` 修正耐久/附魔，其它带组件物品只认显式组件指纹条目 |
| `core.managers.ConfigManager` | 加载 `config.yml` 到字段（`debug`、`enableDisplay`、`enableBaselineMapper`、`enableCraftingMapper`、`enableCustomEmcMapper`、`enableTransmutation`、`transmutationMaxEmc`、`transmutationRequireLearned`、`customEmc`）；`loadConfig()` 独立读配置，`reload()` = `reloadConfig()+loadConfig()` |
| `core.managers.CommandManager` | ACF `PaperCommandManager` 注册/反注册（`shutdown()` 调 `unregisterCommands()` 防 reload 残留重复命令） |
| `core.managers.DisplayManager` | EMC 显示：监听玩家加入/退出，经 `PacketDisplayService` 为每个连接挂出站封包处理器；`decorate` 返回带 Lore 副本，`decorateForDisplay` 供封包路径使用（先剥旧展示行、在独立副本上追加唯一一组行，无 EMC 且无残留返回 null）；监听 `InventoryCreativeEvent` 剥掉创造模式回传副本的 EMC 行 |
| `core.managers.TransmutationManager` | 玩家转化状态（每人已存储 EMC + 已学习物品原型），数据落盘 `data/transmutation.yml`；`burnHeld(Player)` 把主手整组转为 EMC 并学习，`take(Player, ItemStack, int)` 扣 EMC 取物；上限 `transmutation.max-emc`、`require-learned` 控制取出是否需先学习；启动时探测 invui 类可见性（不可见只告警，CLI 功能不受影响） |
| `core.gui.TransmutationGui` | invui 分页转化桌界面：余额、转化手持物品按钮、说明按钮、已学习物品列表（左键 1 / 右键 16 / Shift+左键一组）；invui 由 Rebar 运行时库加载器提供，**不 shade、不打进 jar** |
| `core.gui.TransmutationFeedback` | 转化/取出的本地化反馈（actionbar 成功提示、聊天栏失败提示），GUI 与命令共用 |
| `core.display.NmsBridge` | 反射桥接 Paper 26.3（Mojang 映射运行时）内部类：定位玩家 Channel；重写出战包（ContainerSetContent/Slot、SetCursorItem、SetPlayerInventory、SetEquipment、Bundle、SetEntityData）里的物品为带 Lore 的新 NMS 副本 |
| `core.display.PacketDisplayHandler` | Netty `ChannelDuplexHandler`，注册在 `packet_handler` 之前的 `rebaremc_display` 位置；任何异常只降级为原包直发 |
| `core.display.PacketDisplayService` | 按玩家 UUID 维护封包处理器注册/反注册；NMS 反射初始化失败时整体降级（`isAvailable() == false`） |
| `core.display.EmcLore` | 展示 Lore 识别与剥离：`isEmcLoreLine`（零宽标记行内任一位置 / 中英文旧格式 / `rebaremc.message.emc.*` 翻译组件）、`baseLines`、`isOnlyDisplayLines`、`strip` |
| `core.commands.RebarEMCCommands` | ACF 注解命令：`/rebaremc`（别名 `/remc`）、`/remc query [物品ID]`、`/remc transmute`（打开转化桌 GUI）、`/remc burn`（转化主手物品）、`/remc take <物品ID> [数量]`、`/remc balance`、`/remc reload`（权限 `rebaremc.reload`）、`/remc diagnose [unmapped\|skipped]`（权限 `rebaremc.diagnose`） |
| `content.RebarEMCContent` | 内容注册入口（一次性）：触发 `RebarEMCItems` 静态注册并调用 `RebarEMCPages.initialise()`；`/remc reload` 不重复注册 |
| `content.RebarEMCKeys` | 内容命名空间键：`rebaremc:*` 物品/方块键与指南页键 |
| `content.RebarEMCItems` | 仿 Pylon 的 `PylonItems`：`ItemStackBuilder.rebar(...)` 构造模板 → 静态块 `RebarItem.register(...).withBlock(...).withGuidePage(...)` 注册暗物质、红物质、炼金煤、莫比乌斯燃料、永恒燃料、暗物质块、红物质块、贤者之石、转换桌、便携式转换桌 |
| `content.RebarEMCPages` | 仿 Pylon 的 `PylonPages`：`SimpleStaticGuidePage` 分组（`projecte` 根分组 → `projecte_materials` / `projecte_devices`），挂到 `RebarGuide.getRootPage()` |
| `content.blocks.TransmutationTableBlock` | 转换桌方块（RebarBlock + InteractRebarBlockHandler）：右键打开 `TransmutationGui`，取消原版方块/物品交互；潜行手持方块时放行以便叠放 |
| `content.items.PortableTransmutationTable` | 便携式转换桌（RebarItem + InteractRebarItemHandler）：手持右键直接打开 `TransmutationGui`，不消耗物品 |
| `resources/recipes/minecraft/*.yml` | ProjectE 内容配方（Rebar 配置化配方系统自动加载，YAML 键带 `rebaremc:` 前缀）：`crafting_shaped.yml`（工具/方块/转换桌） / `crafting_shapeless.yml`（燃料链、燃料降级转换、块拆解）；**不要**手写 `Bukkit.addRecipe` |
| `utils.Debug` | 日志封装：`info` / `warning` / `severe`（含 `severe(Throwable)`）/ `debug`（用 `info` 实现且受 `debug` 开关控制）；logger 自带插件名前缀，不再手写 prefix |
| `utils.Messages` | 多语言入口：翻译 key 常量（前缀 `rebaremc.message.`）、`translatable(...)`（RebarArgument + Component.translatable）、`render(locale, ...)`（`GlobalTranslator.render` 立即渲染） |
| `utils.Materials` | 物品键与物品标签解析：`resolve(String)` 支持 `minecraft:id` / Bukkit 枚举名，`resolveItemTag(String)` 通过 `Bukkit.getTag(Tag.REGISTRY_ITEMS, ...)` 展开物品标签（接受 `#` 前缀） |

| `core.stack.EmcStack` / `ItemStackKey` / `FakeEmcStack` | EMC 图节点：`ItemStackKey`=Material+数据组件指纹（无组件按 Material 缓存，数量归一为 1）；`FakeEmcStack`=配方多选一候选集合的虚拟节点 |
| `core.stack.VanillaItemEmc` | 纯原版判定与耐久/附魔修正：组件覆盖只允许 `DAMAGE` / `ENCHANTMENTS` / `STORED_ENCHANTMENTS`（仅 EMC 展示行构成的 Lore 忽略；组件表取自 `Registry.DATA_COMPONENT_TYPE` 含 `custom_data`），其它任何组件覆盖（名称、Lore、PDC、属性、模型等）都无 EMC；`calculate` 对齐 PE `DamageProcessor`（先按剩余耐久缩放）→ `EnchantmentProcessor`（+ `5000/权重*等级`），溢出按无 EMC |
| `core.arithmetic.*` | 移植自 ProjectE（MIT 头）：`IValueArithmetic`、`FullBigFractionArithmetic`、`HiddenBigFractionArithmetic`（[0,1) 保留分数，>=1 截断） |
| `core.collector.*` | 移植自 ProjectE（MIT 头）：`IMappingCollector`、`AbstractMappingCollector`、`MappingCollector`（Conversion 边存储）、`SimpleGraphMapper`（迭代松弛+取最小值+反刷归零）、`LongToBigFractionCollector` |
| `core.generator.BigFractionToLongGenerator` | 移植自 ProjectE（MIT 头）：对内 BigFraction → 对外 long（向零截断，丢弃 ≤0/溢出） |
| `core.mappers.IEmcMapper` | 映射器接口：`getName()` / `addMappings(IMappingCollector<EmcStack, Long>)` |
| `core.mappers.BaselineEmcMapper` | 读取打包资源 `emc/vanilla-baseline.yml`（数据提取自 ProjectE 官方锚点，MIT 声明在资源头部）→ `setValueBefore`；先展开 `tags` 再应用 `items`（显式条目优先），未知物品/标签记入诊断 |
| `core.mappers.CustomEmcMapper` | config `custom-emc` → `setValueBefore`（最后运行，可覆盖基线）；键支持物品键与 `#物品标签`，解析走 `utils.Materials` |
| `core.mappers.CraftingMapper` | 扫描 `Bukkit.recipeIterator()`（跳过 `RecipeType.isDummyRecipe` 的 Rebar 占位配方）：合成(Shaped/Shapeless)/Cooking(熔炼/高炉/烟熏/营火)/切石/锻造(SmithingTransform) → `addConversion`；多选一候选建 `FakeEmcStack` 取最小；容器回收的 `getCraftingRemainingItem()` 以 -1 计入成本；记录跳过/未支持配方明细 |
| `core.diagnostics.EmcDiagnostics` | 单次映射的诊断快照：物品覆盖率与无 EMC 物品清单、基线锚点统计与未知项、配方 mapped/skipped/unhandled 计数与明细、耗时 |

> 规划中但尚未建类：`api`、`integration` —— 设计见 `docs/architecture/emc-model.md` 与 `docs/architecture/tech-stack.md`。

---

## 2. 技术栈与项目结构（事实核对）

- **构建**：Gradle Kotlin DSL（`build.gradle.kts`）+ version catalog（`gradle/libs.versions.toml`）+ Shadow 插件；产物 `build/libs/RebarEMC-<version>.jar`（fat jar）。
  - 依赖：`paper-api`（compileOnly）、`rebar`（compileOnly）、`netty-transport`（compileOnly，出站封包拦截；运行时由 Paper 提供）、`commons-math3`（implementation，`BigFraction` 分数算术）、`acf-paper`（implementation，ACF 命令框架）、`lombok`、`jspecify`、`junit-jupiter`。转化桌 GUI 使用 Rebar 运行时携带的 invui（编译期经 rebar 传递依赖可见，运行期由 Rebar 库加载器提供，不单独声明/不 shade）。
  - relocation：`org.apache.commons.math3` → `com.balugaq.shaded.math3`；`co.aikar.commands` → `com.balugaq.rebaremc.libraries.acf.commands`；`co.aikar.locales` → `com.balugaq.rebaremc.libraries.acf.locales`。
  - 仓库：`mavenCentral()`、`repo.papermc.io`、`repo.xenondevs.xyz/releases`（rebar 的传递依赖 invui 只在此仓库）、`jitpack.io`（rebar）、`repo.aikar.co`（ACF）。
- **Java 版本**：`java { toolchain { languageVersion = JavaLanguageVersion.of(25) } }`，**不设** `options.release`（invui 2.5.1 要求 JVM 25，设 `release=21` 会触发版本门禁失败）；编译额外加 `-parameters`（ACF Syntax 需要）。`settings.gradle.kts` 启用 foojay resolver 供 CI 自动供给 JDK 25。
- **plugin.yml**：由 `plugin-yml.bukkit` 在构建期生成（不手写），`name`/`main` 取自 `gradle.properties`，`apiVersion = "1.21"`，`depend = [Rebar]`，`load = STARTUP`；`version` 直接取 `project.version`。
- **配置**：`src/main/resources/config.yml` → `ConfigManager`；加配置项须同步在 `ConfigManager.loadConfig()` 读进字段。`/remc reload` 调主类 `reload()`。
- **语言文件**：`src/main/resources/lang/en.yml` 与 `lang/zh_CN.yml`（顶层 `addon:` + `item:` + `guide.page:` + `message:` 子树），由 Rebar 的 Translator 自动扫描注册，addon namespace 为 `rebaremc`；默认语言 `zh_CN`（`RebarEMCPlugin.getDefaultLanguage()`）。Rebar 物品名/描述取 `rebaremc.item.<key>.name` / `.lore`，指南页标题取 `rebaremc.guide.page.<key>`。代码中通过 `Messages.translatable(...)` / `Messages.render(locale, ...)` 取文本。
- **日志**：`Debug.info/warning/severe` → `plugin.getLogger()`；`Debug.debug(msg)` 复用 `info` 且仅 `config.debug: true` 时输出。
- **启动顺序**（`RebarEMCPlugin.onEnable()`，新增初始化逻辑按依赖顺序插入，不要打乱）：
  `instance = this` → `registerWithRebar()` → `Debug.init(this)` → `RebarEMCContent.register()` → `ConfigManager.setup()` → `EmcGraphManager.setup()` → `TransmutationManager.setup()` → `CommandManager.setup()` → `DisplayManager.setup()`。
- **CI**：
  - `.github/workflows/build.yml`：push/PR 到 `master` 触发，Temurin JDK 25，`chmod +x gradlew`，`./gradlew test` + `./gradlew clean build`，上传测试报告与 `RebarEMC` jar 产物；提交信息以 `[ci skip]` 开头可跳过。
  - `.github/workflows/release.yml`：`gradle.properties` / `build.gradle.kts` 变更或手动触发，从 `gradle.properties` 读 `version=`，无对应 `v<version>` tag 时构建并创建 GitHub Release。
  - `.github/workflows/test-compatibility.yml`：默认矩阵仅 `26.3`（`DEFAULT_VERSIONS` 与 `workflow_dispatch` 默认值都需同步），预装 JDK 21 与 25（列表最后一项 25 为默认），下载 Rebar 0.47.0-26.3 到 `server/plugins/`，启动 Paper 并检查插件 `Enabling`/`Disabling`。
  - `.github/dependabot.yml`：gradle 生态，`monthly`。
  - `.github/CODEOWNERS`：`* @balugaq`。
  - `gradlew` 的 git mode 必须保持 `100755`（Windows 提交会丢执行位，CI 会 `Permission denied` / exit 126）。
- **JitPack**：`jitpack.yml` 指定 JDK 25（`sdk install java 25-tem` + `openjdk25`）。

---

## 3. 决策树：当遇到 A 时，执行 B

### 3.1 新增/修改配置项

- **当新增配置键时**：在 `src/main/resources/config.yml` 加默认值（带注释说明用途），在 `ConfigManager` 加字段与 getter，并在 `loadConfig()` 用 `config.getXxx(path, default)` 读取；业务代码不要散落 `getConfig()` 魔法字符串。

### 3.2 文案与多语言

- **当新增玩家可见消息时**：在 `lang/en.yml` 与 `lang/zh_CN.yml` 的 `message:` 下**同时**加 key（业务 key 常量放 `Messages.KEY_*`，前缀 `rebaremc.message.`）；代码里用 `Messages.translatable(key, "arg", value, ...)`；需要写入 ItemStack Lore 等要固定 Component 的场景用 `Messages.render(locale, key, ...)`。
- **当文案需要颜色/格式时**：语言文件里用 MiniMessage 标签（如 `<green>`、`<yellow>`），不要在代码里拼 `§` 色码。
- **当玩家可能不是 Player 时**：Java 的 `CommandSender` 分区后按 `instanceof Player` 取 `player.locale()`，否则传 `null` 用默认语言渲染。

### 3.3 异常与日志

- **当需要常规日志时**：用 `Debug.info` / `Debug.warning`，**禁止** `System.out.println()`、`printStackTrace()`。
- **当捕获到异常需要记录时**：用 `Debug.severe(e)`（当前实现打印堆栈数组），禁止吞掉异常。
- **当需要调试输出时**：用 `Debug.debug(msg)`（受 `config.debug` 开关控制），不要把 debug 日志写成 `info`。
- **不要手写 `[RebarEMC]` 前缀**：logger 自带插件名前缀。

### 3.4 命令

- **当新增命令/子命令时**：写在 `core.commands.RebarEMCCommands`（ACF 注解：`@CommandAlias`、`@Subcommand`、`@CommandPermission`、`@Description`），由 `CommandManager.setup()` 通过 `PaperCommandManager.registerCommand(...)` 注册；不要在 `plugin.yml` 手写 commands（plugin.yml 由构建生成）。
- **当新增命令参数时**：ACF 依赖编译参数 `-parameters`（已开启），保持不要移除。

### 3.5 显示（EMC Lore / 悬停）

- **当需要改物品显示时**：只通过 `DisplayManager.decorate(source, viewer)` 生成 `clone()` 副本并在副本上用 DataComponent（`DataComponentTypes.LORE` + `ItemLore.lore(...)`）追加内容；**绝不修改玩家背包/容器里的真实物品**。
- **当需要接入发包层时**：阶段 7 通过出战包拦截替换副本（参考 Rebar 的 Netty handler 思路），`DisplayManager` 与具体发包实现保持解耦。
- **当追加 EMC Lore 时**：必须经 `EmcLore.strip` / `EmcLore.baseLore` 剥净已有 EMC 行再在独立副本上追加（保证幂等），行尾保留零宽标记 `EmcLore.MARKER`；`decorateForDisplay` 每次都以剥净后的物品为基准重算 EMC 并只追加一组行，避免创造模式回传/历史残留越叠越多；同时监听 `InventoryCreativeEvent` 把客户端回传副本里的 EMC 行剥掉。

### 3.6 EMC 图算法与 ProjectE 移植

- **当实现/移植 ProjectE 算法时**：以 ProjectE 仓库 `mc1.21.1` 分支源码为准（设计细节见 `docs/architecture/emc-model.md`）：内部 `BigFraction` 分数推导（`commons-math3`），对外截断为 `long`；多配方取最小值；配方缺值/为负、或产物价值 > 材料成本时按反刷规则归零；原子值为不可被推导覆盖的硬锚点。
- **当写移植文件版权头时**：直接移植/改写 PE 算法（GraphMapper、FractionArithmetic、FractionToLong、Conversion 核心逻辑）→ 用 MIT 头（`Copyright (c) 2020 Sin Tachikawa` + `Ported from ProjectE (https://github.com/sinkillerj/ProjectE), branch mc1.21.1` + `Original file: ...`）；基于 PE 设计但完全自研（Manager、命令、诊断、Rebar 适配）→ 用 GPL v3 头（`Copyright (c) 2026 balugaq`）。**每个源文件只能选一种头，不混用。**模板见 `docs/architecture/tech-stack.md` §5。
- **当查询 EMC 时**：目前只能走 `EmcGraphManager.getEmc(ItemStack)`；实现图算法后保持该签名，未映射返回 `0`。
- **当判断物品能否有 EMC 时**：只有纯原版物品（组件覆盖仅限 `DAMAGE` / `ENCHANTMENTS` / `STORED_ENCHANTMENTS`，外加可忽略的 EMC 展示 Lore）才允许回退材质的原版基值；自定义名称、玩家 Lore、PDC、自定义模型数据、属性修饰等任何其它组件覆盖一律无 EMC（`VanillaItemEmc.isPureVanilla`）。耐久与附魔价值按 PE 口径（`DamageProcessor` 先缩放、`EnchantmentProcessor` 再累加 `5000/weight*level`）折算，不要绕过 `VanillaItemEmc` 直接返回材质基值。
- **当新增 Rebar 配置化配方时**：EMC 推导必须只认 Rebar 的真实配方——`CraftingMapper` 跳过 dummy 占位配方（`RecipeType.isDummyRecipe`，其材料仅用 Rebar 物品的 base 材质），否则 `rebaremc:*` 物品会按原版材质被错算；真实配方 `ExactChoice` 里带组件的代表物品按组件指纹键匹配。Rebar 物品在 EMC 图中的非原版节点可在 debug 日志 `Component-keyed EMC entries` 里核对。

### 3.7 依赖与构建

- **当新增/升级依赖时**：写入 `gradle/libs.versions.toml`，`build.gradle.kts` 只用 `libs.xxx` 引用；先验证坐标可解析；服务端已提供的（paper-api、rebar）用 `compileOnly`，需要打进 jar 的用 `implementation` 并在 `shadowJar` 里 `relocate`。
- **当遇到依赖解析失败时**：先确认仓库是否缺失（历史坑：invui 只在 `repo.xenondevs.xyz/releases`；ACF 只在 `repo.aikar.co`）。
- **当构建失败时**：先读报错定位；**禁止**用 `-x test`/`--offline` 绕过。
- **当需要测试时**：JUnit 5（Jupiter）放 `src/test/java`，纯 Java 图算法必须可脱离 Bukkit 运行时测试。

### 3.8 提交与推送

- **当完成一部分代码时**：先构建/静态验收通过，再 `git add` 相关文件，Conventional Commits 提交并 push（主人已授权）。
- **提交前自检**：确认没有把 `PLAN.md`、`.workbuddy/`、`.codegraph/`、`.trellis/`、`.codebuddy/`、`build/`、`.gradle/` 或本机绝对路径带进提交。

---

## 4. 红线（绝对禁止操作）

> 违反以下任一条都属于严重事故。AI 执行任务时若发现可能触碰红线，必须停下并向主人说明。

1. **禁止提交 `PLAN.md`**：主人明确要求 PLAN.md 永不提交 GitHub（已在 `.gitignore`）。
2. **禁止提交本机绝对路径**：项目内引用一律用相对路径；项目外的本地路径（如本机 Gradle 安装路径）不得写进仓库文件。
3. **禁止提交未构建验证的代码**：非注释改动提交前必须通过 `gradle clean build`；仅注释/Javadoc 改动可不重编译但需静态核对并注明。
4. **禁止混用版权头**：移植 ProjectE 代码必须用 MIT 头并注明来源；自研代码用 GPL v3 头；不得混用。
5. **禁止用 `System.out.println()` / `printStackTrace()`**：日志只能走 `Debug`。
6. **禁止修改真实物品做显示**：显示只能作用于 `clone()` 副本。
7. **禁止硬编码玩家可见文案**：玩家可见字符串必须来自 `lang/*.yml` + `Messages`。
8. **禁止改写 git 历史**：禁止 `git push -f`、`rebase` 改写、`git reset --hard` 强推。
9. **禁止破坏 `gradlew` 执行位**：`git ls-files -s gradlew` 必须保持 `100755`。

---

## 5. 质量规范

- **代码风格**：4 空格缩进、UTF-8、LF（`.editorconfig` / `.gitattributes`），单类导入、静态导入单独分组；`@NullMarked` 标注包/类，可空参数用 jspecify `@Nullable`。
- **Lombok**：已配置 `compileOnly` + `annotationProcessor`；`@Getter`/`@Setter` 等可按需使用，但 Manager 的显式 getter 保持可用（当前主类字段用 `@Getter` 显式注解在字段上）。
- **注释**：只写「为什么」（非显然意图、踩过的坑/硬约束、调用方契约/副作用），不复述代码已说明的行为。
- **测试**：纯逻辑（图算法、算术）用 JUnit 5；涉及 Bukkit 运行时的代码靠兼容性 workflow 实跑验证。
- **可编译性**：每个完成的改动都必须是能编译、能运行的完整状态，不留未使用 import/死代码。
- **文档同步**：改动与 `docs/architecture/*.md` 描述不符时，同步修正或说明。

---

## 6. 常用 Gradle 命令速查表

> 本地可用已安装的 Gradle，CI 使用 wrapper（`./gradlew`）；受限环境可加 `--no-daemon`。

| 场景 | 命令 |
| --- | --- |
| 标准验收构建（必须通过） | `gradle clean build` |
| 快速增量编译 | `gradle compileJava` |
| 运行单元测试 | `gradle test` |
| 打 fat jar（含 relocate） | `gradle shadowJar`（`build` 已依赖它） |
| 启动本地测试服务端（Paper 26.3；默认项目内 `run/`，可用 `-Pserver.run.dir=<目录>` 或用户级 `~/.gradle/gradle.properties` 的 `server.run.dir` 指定外部服务端，目标 `plugins` 已有 Rebar 时跳过自动下载，仓库内不写本地绝对路径） | `gradle runServer` |
| 查看依赖树 | `gradle dependencies` |
| 清理产物 | `gradle clean` |
| 产物位置 | `build/libs/RebarEMC-<version>.jar` |

---

## 7. Git 工作流

- **分支**：`master` 直接开发，不建长命分支。
- **提交信息**：Conventional Commits，格式 `type(scope): 描述`，中英文均可：
  - `feat:` 新功能
  - `fix:` Bug 修复
  - `docs:` 文档（含本文件）
  - `refactor:` 重构（行为不变）
  - `chore:` 构建/依赖/杂务
- **提交前自检清单**：
  1. `gradle clean build` 通过（仅注释改动除外并注明）；
  2. 未触碰第 4 节红线；
  3. 玩家可见文案已入两份语言文件；
  4. 只提交相关文件（不提交 `PLAN.md`、`build/`、`.gradle/`、`.workbuddy/`、`.codegraph/`、`.trellis/`、`.codebuddy/`、IDE 临时文件）；
  5. 提交信息 UTF-8 无乱码（Windows PowerShell 下避免用 here-string 直接传给 git 导致编码问题，可先写文件或确认远端显示正常）。

---

## 8. 核心类 API 速查

### 8.1 `RebarEMCPlugin`（`com.balugaq.rebaremc.implementation`）

| 方法 / 字段 | 说明 |
| --- | --- |
| `getInstance()` | 静态单例 |
| `getConfigManager()` / `getEmcGraphManager()` / `getTransmutationManager()` / `getCommandManager()` / `getDisplayManager()` | 各 Manager 访问入口（按启动顺序非空） |
| `reload()` | `onDisable()` + `onEnable()`，重建全部 Manager |
| `getDefaultLanguage()` | 返回 `zh_CN` |
| `getJavaPlugin()` / `getMaterial()` | `RebarAddon` 接口实现（`Material.EMERALD`） |

### 8.2 Manager 生命周期

`IManager`：`setup()` 在 `onEnable()` 中按 Config → EmcGraph → Transmutation → Command → Display 顺序调用；`shutdown()` 在 `onDisable()` 中逆序调用。新增 Manager 须同时实现两者并接入主类顺序。

### 8.3 `ConfigManager`

| 方法 | 说明 |
| --- | --- |
| `setup()` | `saveDefaultConfig()` + `loadConfig()` |
| `reload()` | `plugin.reloadConfig()` + `loadConfig()`；不触发其它管理器重算 |
| `loadConfig()` | 把 `FileConfiguration` 读进字段：`debug`、`display.enabled`、`mappers.*`、`transmutation.enabled`、`transmutation.max-emc`（≤0 不设上限）、`transmutation.require-learned`、`custom-emc` |

### 8.4 `DisplayManager`

| 方法 | 说明 |
| --- | --- |
| `setup()` / `shutdown()` | 创建/销毁 `PacketDisplayService`，注册/反注册 `PlayerJoinEvent`/`PlayerQuitEvent`/`InventoryCreativeEvent` 监听；玩家加入时挂 handler 并 `updateInventory()` 补发一次包 |
| `isEnabled()` | 读 `ConfigManager.isEnableDisplay()` |
| `decorate(ItemStack source, @Nullable Player viewer)` | 剥掉旧展示行后在独立副本上追加 EMC Lore（无 EMC 显示「无 EMC 值」）；原物品不受影响 |
| `decorateForDisplay(ItemStack view, @Nullable Player viewer)` | 封包路径用：先 `EmcLore.strip` 再 `clone` 成独立副本，以剥净后的物品重算 EMC 并只追加一组行；无 EMC 且无残留返回 null，有残留则返回剥离后的副本 |
| `onCreativeSlot(InventoryCreativeEvent)` | 落库前经 `EmcLore.strip(event.getCursor())` 剥离回传副本里的 EMC 行，避免创造模式把展示 Lore 写回真实物品 |
| `EmcLore`（`core.display`） | 展示行识别：`MARKER` 零宽标记任意位置、`EMC/总 EMC/Total EMC: <n>`（含千分位）、`rebaremc.message.emc.*` 翻译组件；`baseLore` / `baseLines` / `isOnlyDisplayLore` / `isOnlyDisplayLines` / `strip` |

### 8.5 `Messages`（`com.balugaq.rebaremc.utils`）

| 方法 | 说明 |
| --- | --- |
| `translatable(String key, Object... args)` | 构造 `Component.translatable` + `RebarArgument`（args 为 `key, value` 成对出现，支持 ComponentLike/String/Integer/Long/Double/Float/Boolean） |
| `render(@Nullable Locale locale, String key, Object... args)` | 按指定 locale 立即渲染；`locale == null` 返回未渲染的 translatable |

已有 key 常量：`KEY_RELOADED`、`KEY_NO_PERMISSION`、`KEY_RELOAD_FAILED`、`KEY_EMC_HEADER`、`KEY_EMC_VALUE`、`KEY_EMC_NONE`、`KEY_DIAGNOSE_*`、`KEY_QUERY_*`、`KEY_TRANSMUTE_*`、`KEY_GUI_*`。

### 8.6 `Debug`（`com.balugaq.rebaremc.utils`）

| 方法 | 说明 |
| --- | --- |
| `init(RebarEMCPlugin)` | 主类在 `onEnable()` 最先调用 |
| `info(String/Object)` / `warning(String/Object)` / `severe(String)` | 转发到 `plugin.getLogger()` |
| `severe(Throwable)` | 打印堆栈 |
| `debug(String)` | 仅在 `ConfigManager.isDebug()` 为 true 时以 `[DEBUG]` 前缀经 `info` 输出 |

### 8.7 命令（`com.balugaq.rebaremc.core.commands.RebarEMCCommands`）

| 命令 | 权限 | 行为 |
| --- | --- | --- |
| `/rebaremc` / `/remc` | — | 帮助 |
| `/remc query [物品ID]` | — | 无参数时为玩家查询主手物品；带参数按 `Materials.resolve` 查该物品；输出物品名、单价、数量、总值或「无 EMC 值」 |
| `/remc transmute` | — | 玩家打开转化桌 GUI（invui 分页界面：余额、转化手持物品、已学习物品列表） |
| `/remc burn` | — | 把主手整组物品转为 EMC 并学习（存储空间不足时不消耗物品） |
| `/remc take <物品ID> [数量]` | — | 从已存储 EMC 中取出物品，默认 1 个；数量超过单组上限按单组截断；`require-learned: true` 时未学习物品拒绝 |
| `/remc balance` | — | 查看已存储 EMC 与已学习物品数 |
| `/remc reload` | `rebaremc.reload` | `plugin.reload()`，成功/失败均给玩家本地化消息 |
| `/remc diagnose [unmapped\|skipped]` | `rebaremc.diagnose` | 诊断汇总或前 50 条明细 |

### 8.8 `TransmutationManager`（`com.balugaq.rebaremc.core.managers`）

| 方法 | 说明 |
| --- | --- |
| `setup()` / `shutdown()` | 加载 `data/transmutation.yml` 并启动 30 秒定时脏写保存；关闭时取消任务并同步保存 |
| `isEnabled()` / `maxEmc()` / `isRequireLearned()` | 读 `ConfigManager` 的 `transmutation.*` |
| `getStoredEmc(UUID)` / `getLearnedCount(UUID)` / `getLearnedItems(UUID)` | 查询玩家余额与已学习物品原型副本 |
| `burnHeld(Player)` → `BurnResult` | 主手整组转为 EMC（存储空间不足返回 `STORAGE_FULL` 且不消耗物品）并学习该物品 |
| `take(Player, ItemStack prototype, int requested)` → `TakeResult` | 校验开关/EMC/是否已学习/余额后扣费给物品，背包放不下掉落在玩家位置 |

> 注意：`TransmutationGui` 直接 import `xyz.xenondevs.invui.*`，该依赖由 Rebar 运行时库加载器提供（Pylon 同款用法），`build.gradle.kts` 不声明也不 shade invui；若运行时不可见，`TransmutationManager.setup()` 会告警且仅 GUI 不可用。

---

## 9. AI 对主人的回答规范

- **先一句话回答**：开头说清「做了什么/结论是什么」。
- **再简短补充**：只补充代码/文件里看不出来的信息——取舍、风险、待确认事项。
- **逐条回应**：主人以编号列表提的需求必须逐条对应回应，不合并成笼统答复。
- **不重复代码可说明的内容**：不复述方法签名、完整代码片段、文档表格。
- **保持简短**：除非主人要求，回答控制在几句话到十几行内。

---

## 10. 文档更新契约

1. **冲突即提示**：当 AI 发现本文与代码不一致时（Java 版本、构建命令、配置项、语言文件路径、Manager 顺序等），**必须**在回复中主动指出冲突，并说明应以代码为准还是更新本文。
2. **惯例沉淀**：本次任务产生新约定（新配置规范、新移植模式、新测试规范）时，提议补进本文对应章节，经主人确认后修改。
3. **保持精简**：每条规则都能被「是否遵守」直接检查，不堆砌无行动含义的描述。
4. **变更记录**：修改本文后，提交信息用 `docs(agents): ...` 并一句话概括变更点。
