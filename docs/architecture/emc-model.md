# RebarEMC 价值图谱机制设计

> 本文基于 ProjectE 官方源码（GitHub `sinkillerj/ProjectE`，分支 `mc1.21.1`）的 `moze_intel.projecte.emc` 包逐类核对后设计，
> 不是二手描述的转述。文中「PE 源码」链接均指向该分支的真实文件。

## 1. 核心数据流（对照 PE `EMCMappingHandler.map()`）

PE 的一次完整映射是这条流水线：

```
清空缓存 emcMap
  → 构造 HiddenBigFractionArithmetic（内部算术）
  → 构造 SimpleGraphMapper（图推导器）
  → 构造 LongToBigFractionCollector（把 long 输入适配成分数）
  → [可选] DumpToFileCollector 包一层（调试导出）
  → [可选] 读 pregenerated_emc.json（命中则跳过推导）
  → 依次跑所有 IEMCMapper.addMappings()：
        CustomEMCMapper   → setValueBefore（原子值/自定义值）
        CraftingMapper    → addConversion（原版+模组配方）
        TagMapper（最后） → 修正标签类节点
  → finishCollection()
  → BigFractionToLongGenerator.generateValues()（分数截断成 long）
  → filterEMCMap（只留真实 NSSItem）
  → updateEmcValues / fireEmcRemapEvent
```

**RebarEMC 的取舍**：第一版砍掉 `pregenerated_emc.json`（缓存）、`DumpToFileCollector`（调试导出）、`TagMapper`（标签修正），
保留 CustomEMC、Crafting、图推导、截断四段。缓存是纯性能优化，第二版可加。

## 2. 值类型：内部分数、对外 long

PE 真实做法是**内部用 `BigFraction`，对外 `long`**，不是全程 long：

- `HiddenBigFractionArithmetic`：`add`/`mul`/`div` 全用有理数，避免迭代中反复取整导致误差累积；
  `div` 遇到分母 > `Long.MAX_VALUE` 直接归零（`FullBigFractionArithmetic.div`）。
- `free` 的表示：分子 = `ProjectEAPI.FREE_ARITHMETIC_VALUE` 的负分数，`isFree()` 判定；推导结束时 `values.entrySet().removeIf(isFree)` 剔除。
- `BigFractionToLongGenerator`：仅当分数 > 0 且截断后 `>0 && <= Long.MAX_VALUE` 才写入，否则丢弃。

**主人已确认（2026-12-18「按 PE 的代码来」）**：对外 API 是 `long`（与 PE `getStoredEmcValue` 返回 long 一致），
内部直接照搬 PE 的 `BigFraction` 分数算术（§7），对外截断成 long。

## 3. 节点模型：NormalizedSimpleStack → RebarItemKey

PE 的节点是 `NormalizedSimpleStack`，最常用实现 `NSSItem`（物品 + NBT/组件）。
`ItemInfo.fromNSS` 反向把节点还原成可查表物品。

**RebarEMC 对应设计**：
- 节点抽象 `EmcStack`（接口），第一版实现 `ItemStackKey`（Material + DataComponent/NBT 指纹 + 数量归一化）。
- 数量不进节点身份——数量进 `Object2IntMap` 的 value（PE 的 `ingredientsWithAmount`），
  这是 PE `NSSItem.createItem(stack)` 忽略 stack count 的做法（`BaseRecipeTypeMapper.addIngredient` 只 mergeInt 1）。
- Rebar 物品若需要特殊 EMC（带组件），第二版加 `ComponentProcessor` 扩展点（对标 PE `emc/components/processor/*`）。

## 4. 边模型：Conversion（配方 → 转换关系）

PE 的 `MappingCollector.Conversion` 结构（`MappingCollector.java:131`）：
- `output: T` + `outnumber: int`（产物及数量）
- `ingredientsWithAmount: Object2IntMap<T>`（材料→数量，过滤掉 amount=0）
- `arithmeticForConversion`（该转换用什么算术，通常同全局）
- `value: V`（转换自带的固定成本，通常 ZERO）

构造一个转换 = `addConversion(outnumber, output, ingredientsWithAmount, arithmetic)`。
语义：`sum(ingredientValue × amount) / outnumber = outputValue`。

**配方 → 边的映射**（PE `BaseRecipeTypeMapper.handleRecipe`，`CraftingMapper` 调度）：
- 遍历所有 `RecipeType`，每个类型按优先级挑 `IRecipeTypeMapper` 处理；
- 输出为空 / 特殊配方（`crafting remaining`/`container item`）做特殊处理：
  `addIngredient` 里把 `getCraftingRemainingItem` 以 **-1** 计入材料（桶、瓶的回收），这是容易被忽略的细节；
- 多材料候选（tag / 任意之一）用 `NSSFake` 虚拟节点 + fake group 处理——第一版可跳过，遇到就记「跳过」诊断。
- **FallbackRecipeTypeMapper**（`priority = Integer.MIN_VALUE`）：`canHandle()` 恒 true，
  但 `handleRecipe` 只认 `CraftingRecipe | AbstractCookingRecipe | SingleItemRecipe | SmithingTransformRecipe | SmithingTrimRecipe`，
  用于兜底「模组继承原版配方类」的情况。RebarEMC 直接对 Bukkit `Recipe` 接口做 `instanceof` 分支即可。

**RebarEMC 第一版支持的配方类型**（Paper `Recipe` 子类）：
`ShapedRecipe` / `ShapelessRecipe`（合成）、`FurnaceRecipe`（熔炼）、`BlastingRecipe`（高炉）、
`SmokingRecipe`（烟熏）、`SmithingTransformRecipe`（锻造）。`Campfire`/`Stonecutting` 若 API 可得一并纳入。

## 5. 图推导算法（PE `SimpleGraphMapper.generateValues`）

这是整个系统的心脏，逐条复刻：

1. **初始 changedValues** = `fixValueBeforeInherit`（原子值/自定义值）。
2. **内层松弛循环**：对 changedValues 里每个 `(key, value)`，若 `canOverride(key, value)` 且 `updateMapWithMinimum(values, key, value)` 成功
   （新值比已存值小才更新——**取最小值**语义），则遍历 `usedIn.get(key)`：
   - 对每个用到 key 的 Conversion，算 `valueForConversion`（材料成本和）
   - `/ outnumber` 得候选产物值，若 `>0 or free` 且比现有值小 → 放入 `nextChangedValues`。
3. **外层反刷扫描**：遍历 `conversionsFor`，对每个产物取所有 Conversion 的最小值 `minConversionValue`；
   若发现 `产物既有值 resultValueActual > 材料成本 ingredientValue`（`isLessThan(resultValueConversion, resultValueActual)`），
   判定为 **EMC Exploit**（刷值漏洞），把该产物强制归零并重新入队。
   若某产物已无有效转换（所有材料缺值/为零），也归零。
4. **收敛**：`while (changedValues not empty)` 内外双层，直到没有更小值产生。
5. **收尾**：`values.putAll(fixValueAfterInherit)`（最终覆盖）、`removeIf(isFree)`（剔除免费节点）。

`valueForConversionUnsafe`（`:237`）的关键防呆：**任一材料缺值或值为 0 → 整条转换返回 ZERO**（不产生推导），
这正是「孤岛材料阻断传播」的代码实现；全材料 free → 返回 free。

### 环路处理
PE 没有显式 Tarjan/拓扑排序——环路由「取最小值 + 单调递减 + 反刷归零」自然收敛：
环上若有外部原子值注入，值会沿环传播直到不再变小；若无外部锚点，环上节点材料互缺值 → 全 ZERO 被剔除。
第一版照此实现，无需单独写环检测。

## 6. 优先级链与固定值

| 层 | PE API | 语义 | RebarEMC 对应 |
| --- | --- | --- | --- |
| 原子/配置值 | `setValueBefore(item, value)` | 推导前注入，`OVERWRITE_FIXED_VALUES=false` 时不可被推导覆盖 | 内置基线表（`emc/vanilla-baseline.yml`）+ config `custom-emc` 覆盖值 |
| 推导值 | `addConversion(...)` → `generateValues()` | 迭代松弛产生 | 图推导产生 |
| 最终覆盖 | `setValueAfter(item, value)` | 推导结束后强制写入 | config `override`（最终兜底） |
| 强制转换 | `setValueFromConversion` | 覆盖该物品所有其他转换（如配方替换） | 第二版 |

**优先级链**（低→高）：推导值 < 原子基线 < `setValueAfter` 覆盖。
`canOverride()` 逻辑（`SimpleGraphMapper.java:49`）：若 `fixValueBeforeInherit` 已设且 ≠ 推导值，推导不能覆盖它——**原子值在推导中是硬锚点**。

## 7. 取整风险与对策

**风险**：PE 用 `BigFraction` 就是为了应对 `1 铁锭 → 9 铁粒` 这类除法产生的小数，
迭代中若每步取整会累积误差。直接用 `long + 整数除法` 可能出现：
- `sum/count` 截断到底是向下还是四舍五入？PE 最终是 `numerator.divide(denominator)`（**向零截断**）。
- 中间步骤取整可能让本应相等的配方产生 1 点偏差，进而被「取最小值」放大。

**最终决策（已落地，阶段 5）**：照搬 PE 的 `HiddenBigFractionArithmetic`
（`commons-math3` 的 `BigFraction`，shade + relocate 到 `com.balugaq.shaded.math3`）：
- `FullBigFractionArithmetic`：`add`/`mul`/`div` 全用有理数；`div` 时分母超 long → 结果归零；
- `HiddenBigFractionArithmetic`：`div` 结果落在 `[0,1)` 时保留分数（如 1/9），`>=1` 时截掉小数部分；
- `BigFractionToLongGenerator`：对外向零截断成 long，≤0 或超 long 的条目丢弃；
- 单测 `SimpleGraphMapperTest` 覆盖：链式推导、多配方取最小值、孤岛阻断、固定值锚点不可覆盖、分数精度（1/9 × 9 = 1）、容器回收负数成本、环路收敛/无锚点不推导。

PE 对溢出的态度（`FullBigFractionArithmetic.div:84`）：分母超 long → 结果归零；`BigFractionToLongGenerator`：结果 ≤0 或超 long → 丢弃。

## 8. 安全锁（防刷）

PE 的安全不是单点配置，而是三道机制叠加：
1. **无值材料阻断**：`valueForConversionUnsafe` 中材料缺值 → 转换作废（§5）。
2. **产物 > 成本归零**：`isLessThan` 检测 + `changedValues.put(output, ZERO)`（§5 步骤 3）。
3. **创造/无配方物品**：PE 的 `RawMaterialsBlacklistMapper` / `OreBlacklistMapper` 把特定物品排除；
   RebarEMC 第一版对 `ItemStack.EMPTY`、创造专属物品、无任何配方且无基线值的物品 → 记 1 EMC 或不产出。

## 9. RebarEMC 第一版范围界定（明确不做）

- ❌ `pregenerated_emc.json` 缓存（纯性能，第二版）
- ❌ `TagMapper` 标签修正（需要标签 EMC 语义，第二版）
- ❌ `DumpToFileCollector` 调试导出（可选命令输出替代）
- ❌ `components/*` 数据组件处理器全套（NBT/药水等，第二版按需）；仅耐久与附魔按 PE `DamageProcessor` / `EnchantmentProcessor` 已落地
- ❌ `customConversions/*` 数据包 JSON（第二版，先做 config）
- ❌ 对外 API（阶段 8）
- ✅ 内置原子基线（对齐 PE 官方值）+ config 覆盖 + 原版/Rebar 配方映射 + 迭代推导 + 反刷 + 诊断输出
- ✅ 纯原版判定（仅耐久/附魔/展示 Lore 可豁免）+ 耐久/附魔价值修正

### 9.1 纯原版与耐久/附魔折算（落地）

- **准入**：`VanillaItemEmc.isPureVanilla` 枚举物品实际覆盖的数据组件（`Registry.DATA_COMPONENT_TYPE`，含 `custom_data`）；除 `damage`、`enchantments`、`stored_enchantments` 外有任何覆盖（自定义名称、玩家 Lore、PDC、属性修饰、模型数据等）即不是纯原版，`getEmc` 不回落材质基值、返回 0（图里显式组件指纹条目除外，如 Rebar 自定义物品）。
- **展示 Lore 豁免**：仅由 EMC 展示行组成的 Lore（`EmcLore.isOnlyDisplayLore`）视为插件残留，忽略该 `lore` 覆盖。
- **算法**（先在 `getEmc` 取材质基值，再 `calculate`）：耐久按 PE `DamageProcessor`：`remaining = maxDamage - damage`，`0 → 0`、`1 → base/maxDamage`、`>1 → base*remaining/maxDamage`；附魔按 PE `EnchantmentProcessor`：每级 `+5000/weight`（`Enchantment#getWeight()`，附魔书读 `stored_enchantments`）；溢出/`ArithmeticException` → 0。

## 10. 数据体系（阶段 6 落地）

### 10.1 原子基线表（`emc/vanilla-baseline.yml`）

- **来源**：ProjectE `mc1.21.1` 两个数据文件里的 `values.before` 锚点
  （`data/projecte/pe_custom_conversions/defaults.json` 209 条、`metals.json` 6 条）。
  资源文件头保留 ProjectE 的 MIT 版权声明（Copyright (c) 2020 Sin Tachikawa）；加载器 `BaselineEmcMapper` 是自研 GPL 代码。
- **口径**（提取时做的取舍，全部写在资源文件头）：
  - 只取普通物品锚点（213 条 item）；非物品锚点剔除：流体 `minecraft:water` = free、虚拟节点 `@single_emc` = 1；
  - 带数据组件的条目剔除（`goat_horn` 的 8 个 instrument 变体，第一版不支持组件级基线）；
  - ProjectE 用 NeoForge 通用标签（`c:ingots/iron` 等）锚定物品，Paper 没有 `c:` 标签 → 提取时翻译成对应原版物品
    （如 `c:gems/diamond → minecraft:diamond`，19 条标签映射见资源文件头）；无原版物品的 `c:` 标签丢弃（`c:ingots/uranium`、`c:gems/ruby|sapphire|peridot`）。
  - `minecraft:tall_flowers` 在 Paper 26.3 的物品标签里已不存在（运行期实测 `Bukkit.getTag` 返回 null）→ 把它的 1.21.1 成员
    （sunflower、lilac、peony、rose_bush、pitcher_plant）钉成显式物品条目（值 32），不再保留该标签。
  - 结果：**197 条物品锚点 + 8 个原版物品标签**（`small_flowers`、`logs`、`planks`、`wool` 等），全部物品 id 已核对存在于 paper-api 26.3 的 `Material`。
- **运行期**：`BaselineEmcMapper` 用 `YamlConfiguration` 读资源；`tags` 通过 `Bukkit.getTag(Tag.REGISTRY_ITEMS, key, Material.class)` 展开（天然跟随当前 MC 版本的标签内容），先 `tags` 后 `items`，显式条目优先；未知物品/标签不报错，计入诊断。
- **优先级**（同一次 `setValueBefore` 后写覆盖前写）：基线标签 < 基线显式物品 < config `custom-emc`（mapper 运行顺序 Baseline → Crafting → CustomEMC）。

### 10.2 自定义 EMC（`custom-emc`）

```yaml
custom-emc:
  minecraft:iron_ingot: 256     # 物品键（也接受 Bukkit 枚举名 IRON_INGOT）
  "#minecraft:planks": 8        # 物品标签：展开为该标签下全部物品
```

键解析统一走 `utils.Materials`（`Registry.MATERIAL` / `Material.matchMaterial` / `Bukkit.getTag`）；负值或 0、无法解析的键只告警跳过。

### 10.3 诊断（`core.diagnostics.EmcDiagnostics`）

每次 `EmcGraphManager.map()` 结束生成一份不可变快照，供启动日志与命令复用：

| 维度 | 字段 |
| --- | --- |
| 物品覆盖 | `mappedMaterials` / `totalItemMaterials`（`Registry.MATERIAL` 中全部非空气物品）、`emcEntries`（含组件键的总条目）、`unmappedItems`（无 EMC 的纯物品 Material 列表，排序） |
| 基线 | `baselineEnabled`、`baselineItemAnchors`、`baselineTagAnchors`、`baselineExpandedTagEntries`、`baselineUnknownItems`、`baselineUnknownTags` |
| 配方 | `craftingEnabled`、`mappedRecipes`、`skippedRecipes`（处理抛异常）、`unhandledRecipes`（不支持的配方/材料选择）、两份明细 `skippedRecipeDetails` / `unhandledRecipeDetails`（`配方键: 原因`） |
| 其它 | `durationMs` |

输出：启动时 `Debug.info` 打两行摘要（映射结果 + 诊断计数），明细走 `Debug.debug`；命令 `/remc diagnose` 看摘要、`/remc diagnose unmapped` 看无 EMC 物品清单、`/remc diagnose skipped` 看跳过/未支持配方（各最多显示前 50 条，未列出的数量看标题）。

## 11. 玩家功能（阶段 7.1 / 7.2 落地）

### 11.1 EMC 查询命令

`/remc query [物品ID]`：无参数时查询玩家主手物品，带参数按 `utils.Materials.resolve` 解析物品键（`minecraft:diamond` / 枚举名 / `DIAMOND`）。输出物品显示名、单价 EMC、数量（手上实际数量，默认 1）、总值；无 EMC 时输出「无 EMC 值」。控制台不带参数会被提示用法。

### 11.2 EMC Lore 显示（发包替换）

- **不改真实物品**：玩家进出 `PlayerJoinEvent`/`PlayerQuitEvent` 时挂载/移除 Netty 出站处理器（`rebaremc_display`，位于 `packet_handler` 之前）。出站包里的 NMS `ItemStack` 先经 `CraftItemStack.asBukkitCopy` + `clone` 转成 Bukkit 独立副本，剥掉旧 EMC 展示行后按玩家 `locale()` 渲染 `rebaremc.message.emc.value`（数量 >1 追加 `emc.total`）并只追加一组带零宽标记的行，再经 `asNMSCopy` 生成新 NMS 副本通过公开构造器重建包；真背包物品从未被读写。
- **防叠加**：`EmcLore` 识别零宽标记（任意位置）、旧版中英文文本行（含千分位）和 `rebaremc.message.emc.*` 翻译组件；`decorateForDisplay` 每次先剥净再追加，因此即便客户端把展示副本原样回传、或历史残留写进了真实物品，显示结果也稳定为一组行。`InventoryCreativeEvent`（MONITOR）在落库前剥离客户端回传的 EMC 行。
- **Lore 价值**：显示的是 `getEmc` 的结果，因此附魔/耐久修正后的价值与堆叠总量都会实时反映。
- **覆盖的包**（Paper 26.3 / Mojang 映射反射，不编译期依赖 NMS）：`ClientboundContainerSetContentPacket`、`ClientboundContainerSetSlotPacket`、`ClientboundSetCursorItemPacket`、`ClientboundSetPlayerInventoryPacket`、`ClientboundSetEquipmentPacket`（含 `Pair<EquipmentSlot, ItemStack>`）、`ClientboundBundlePacket`（递归子包）、`ClientboundSetEntityDataPacket`（实体元数据里的 `ItemStack` DataValue）。
- **降级**：NMS 反射桥接初始化失败只告警并关闭发包显示（插件其它功能不受影响）；单个包重写异常一律原包直发，玩家不掉线。
- **已知未覆盖（后续要补）**：村民交易报价/配方书展示包；客户端点击包（`ServerboundContainerClickPacket`）的哈希校正（服务端会按需自动回发槽位，不致命但可能有闪烁/重同步）。

### 11.3 转化交互（阶段 7.3 落地）

- **形态**：第一版不做实体方块，用 `/remc transmute` 打开 invui 转化桌界面（invui 由 Rebar 运行时库加载器提供，不额外 shade）。
- **玩家状态**（`TransmutationManager`，落盘 `data/transmutation.yml`）：
  - `emc`：已存储 EMC（long，`transmutation.max-emc` 封顶，≤0 不设上限）；
  - `learned`：已学习物品原型（`ItemStack` 序列化为 Base64 列表，按 `ItemStackKey` 去重；保留组件以支持带 NBT 的物品）。
- **操作**：
  - 转化（燃烧）：`/remc burn` 或界面按钮把主手整组物品转成 EMC；存储空间不足时返回 `STORAGE_FULL` 且**不消耗物品**；成功后学习该物品原型。EMC 乘法做防溢出饱和处理。
  - 取出：界面列表左键 1 个 / 右键 16 个 / Shift+左键一组；`/remc take <物品ID> [数量]`（超过单组上限按单组截断）。依次校验开关、EMC 存在、`require-learned` 学习记录、余额；扣费后放入背包，放不下的掉落在玩家位置。
- **界面**（`core.gui.TransmutationGui`，PagedGui 6×9）：第 0 行显示余额（绿宝石）、转化按钮（熔炉，动态显示主手物品与价值）、说明（书）；第 1–4 行为分页内容区；第 5 行翻页按钮用 Rebar `GuiItems.pageNext/pagePrevious`。`require-learned: true` 时内容为已学习物品，`false` 时列出 emcMap 中全部无组件的纯物品。条目按 EMC 降序、Material 名排序。
- **反馈**：`TransmutationFeedback` 统一做本地化提示（成功走 actionbar，失败走聊天栏）；中英文文案在 `lang/{zh_CN,en}.yml` 的 `message.transmute.*` 与 `message.transmute.gui.*`。
- **降级**：启动时探测 invui/Window/GuiItems 类是否可见，不可见只告警（GUI 不可用，`/remc burn|take|balance` 仍可用）。
- **已知未覆盖**：物理方块形态/合成配方、带组件物品的界面重建展示（已学习列表按原型展示，不走组件渲染）、批量取出跨多组背包的预检查（背包满时直接掉落）、GUI 内直接放入真实物品的拖放交互。

### 11.4 已知待补（主人 2026-12-19 明确先记着、后续再补）

- 配方映射：CI 26.3 实测 `CraftingMapper` 有 633 条未支持/未处理配方；物品覆盖 878/1657（779 个无 EMC 物品）。
- 兼容性：只验证 Paper 26.3 + Rebar 0.47.0-26.3，不做多版本矩阵；内部类反射仅保证 26.3 可用。
