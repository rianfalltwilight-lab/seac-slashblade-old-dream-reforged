# 拔刀剑：旧梦重铸 — 1.20.1 Forge dev.18

版本：`0.3.0-dev.18`，适用于 Minecraft 1.20.1 / Forge / Java 17。

**使用重锋 1.9.66 或更高版本的玩家必须更新。** dev.17 与重锋 1.9.68 一起安装时，客户端在启动阶段就会崩溃。

兼容与修复：

- **支持重锋 1.9.68**；重锋的最低版本要求不变，仍为 1.1.22。
- 修复日系附属“幻刃风暴”特效（例如无神「无刃」）的幻影刃伤害固定为 1 的问题，现在按旧版公式计算，受评级和精炼影响。（#2）
- 收刀嘲讽不再激怒铁傀儡和雪傀儡，可用新配置 `tauntIgnoredEntities` 修改名单。（#2）
- 精准防御不再清掉生命提升的额外血量，也不会重新补满伤害吸收。
- 弹开的三叉戟和箭保持原有的拾取规则；弹开的潜影贝导弹会直接销毁，不再重新追踪玩家。
- 补上 1.21.1 dev.11 的五项修复：召唤剑停在模拟距离外时 F8 一直等待、超级剑技的耐久结算、区块重载后剑技重复触发、瞬步选到停止更新的锚点，以及失效的蓄剑状态。

模式切换与设置：

- 按 F8 后，快捷栏上方会写明在等什么；换维度或重生后继续等待；已经插住的剑不再拖延切换。
- 新增 `defaultCombatMode`，设置从未选过模式的玩家使用哪种模式。管理员可用 `/slashblade_legacy mode get|set` 查看或指定。每名玩家首次进服会看到一次按键提示。
- 刀没有力量附魔时，普通左键刀挂台不再消耗耀魂宝珠；潜行左键仍可补充耀魂。
- 配置说明改为中英双语。

客户端和服务端都需要更新。只安装 `slashblade-legacy-compat-forge-1.20.1-0.3.0-dev.18.jar`，并移除旧版 JAR，不要与其他游戏版本或加载器的包混用。原有设置和已选的模式会保留。`sources.jar` 和源码 ZIP 是给开发者的。

## English

**Required if you use SlashBlade: Resharped 1.9.66 or later.** With Resharped 1.9.68, dev.17 crashes the client at startup.

- Supports Resharped 1.9.68. The minimum version is still 1.1.22.
- Phantom blades from the Burst Drive effect of the SJAP addon no longer always deal 1 damage. (#2)
- The sheathing taunt no longer provokes iron or snow golems; see `tauntIgnoredEntities`. (#2)
- Just Guard no longer removes Health Boost hearts or refills Absorption. Deflected tridents and arrows keep their pickup rules, and deflected shulker bullets are destroyed.
- Includes the five fixes from 1.21.1 dev.11: stalled swords blocking F8, super art durability, special attacks replaying after a chunk reload, inactive Air Trick anchors and stale held volleys.
- An F8 switch says what it is waiting for, survives dimension changes and respawns, and no longer waits for swords that are already stuck.
- New `defaultCombatMode` option and `/slashblade_legacy mode get|set` command. Each player sees the F8 key once.
- Left-clicking a blade stand with a plain Blade Soul Sphere no longer uses it up when the blade lacks Power. Sneak and left-click to feed it.

Update both client and server and remove the old JAR. Existing settings and chosen modes are kept.

## 验证

使用 Forge 47.4.10、SlashBlade: Resharped 1.9.65 构建，在重锋 1.9.65 和 1.9.68 上，隔离服契约与真实客户端单人检查都通过，运行环境为 Java 21。没有测试重锋 1.9.66、1.9.67、整包和多人。详见 [验证说明](../../VALIDATION.md)。
