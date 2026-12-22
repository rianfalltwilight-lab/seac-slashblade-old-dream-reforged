# 拔刀剑：旧梦重铸 — 1.20.1 Forge dev.17

版本：`0.3.0-dev.17`，适用于 Minecraft 1.20.1 / Forge / Java 17。

**本次修复崩溃，建议正在使用 dev.16 的服务器更新。**

- **修复切换战斗模式时的服务端崩溃。** 幻影剑插在目标身上或即将消失时按 F8，不会再崩溃；仍在飞行的剑照旧等它结束再切换。（#1）
- **修复手持没有设置剑技的附属刀时的崩溃**，例如与雫拔刀剑同时安装时拿起木偶。这类刀现在使用重锋的默认剑技。（#3）
- 在刀挂台上给这类刀附魔到上限、掉落剑技耀魂球时，同样不会再崩溃。

客户端和服务端都需要更新。只安装 `slashblade-legacy-compat-forge-1.20.1-0.3.0-dev.17.jar`，并移除旧版 JAR，不要与其他游戏版本或加载器的包混用。`sources.jar` 和源码 ZIP 是给开发者的。

1.21.1 dev.11 中的其他改动（召唤剑停在模拟距离外时的切换等待、超级剑技耐久结算、AirTrick 锚点等）尚未移植到 1.20.1，不包含在本版中。

## English

Crash fixes for Minecraft 1.20.1 / Forge:

- Pressing F8 while a phantom sword is stuck in a target or about to expire no longer crashes the server. (#1)
- Holding an addon blade that never sets a slash art no longer crashes the game; the default art is used. (#3)
- Copying the slash art of such a blade to a soul sphere on a blade stand no longer crashes either.

The other changes from 1.21.1 dev.11 have not been ported to 1.20.1 yet.

## 验证

使用 Forge 47.4.10、SlashBlade: Resharped 1.9.65 构建，隔离服契约通过，包含以上三种崩溃场景。契约运行环境为 Java 21。尚未在重锋 1.9.66 及以上版本验证，也没有进行真实客户端、整包、多人或与雫拔刀剑同装的实测。详见 [验证说明](../../VALIDATION.md)。
