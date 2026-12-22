# 拔刀剑：旧梦重铸 / SlashBlade Reborn

SlashBlade: Resharped 的非官方双端附属。恢复旧版拔刀剑的连段、幻影剑、剑阵、基础 SA、评分、锻造、断刀与修复玩法，并保留现代服务器的伤害保护接口。

此前以 **SEAC拔刀剑附属 旧梦重铸 / SEAC SlashBlade Old Dream Reforged** 名称发布；仓库地址和 modId `slashblade_legacy_compat` 沿用原有标识。

![Old Dream Reforged cover](src/main/resources/cover.png)

## 下载

| 游戏版本 | 加载器 | 当前开发版 | 下载与更新公告 |
| --- | --- | --- | --- |
| Minecraft 1.21.1 | NeoForge | 0.3.0-dev.12 | [dev.12](https://github.com/rianfalltwilight-lab/seac-slashblade-old-dream-reforged/releases/tag/v0.3.0-dev.12) |
| Minecraft 1.20.1 | Forge | 0.3.0-dev.17 | [dev.17](https://github.com/rianfalltwilight-lab/seac-slashblade-old-dream-reforged/releases/tag/mc1.20.1-forge-v0.3.0-dev.17) |

下载对应页面的主 JAR，放入客户端和服务端的 `mods` 文件夹，并移除旧版同名模组。不要把两个游戏版本一起安装。`sources.jar` 和源码 ZIP 供开发使用，测试探针不作为玩家下载包发布。

本次修复 F8 切换战斗模式时的服务端崩溃，以及 1.20.1 手持未设置剑技的附属刀时的崩溃。完整公告：[1.21.1 dev.12](docs/releases/0.3.0-dev.12.md) · [1.20.1 Forge dev.17](docs/releases/mc1.20.1-forge-0.3.0-dev.17.md)。验证环境及边界见 [VALIDATION.md](VALIDATION.md)。

## 怎么玩

每位玩家有自己的战斗模式：**旧版模式**使用 1.7.10 的连段、幻影剑、剑技和评级，**重锋模式**使用前置模组原本的玩法。默认是旧版模式，选择会随存档保存。

| 操作 | 默认按键 |
| --- | --- |
| 切换旧版 / 重锋模式 | F8 |
| 锁定目标（旧版模式） | 左 Shift，可单独改绑 |
| 召唤幻影剑（重锋按键） | 鼠标中键 |
| 特殊移动（重锋按键） | V |

以上按键都在“选项 → 控制 → 按键绑定 → 拔刀剑”中修改。

- **切换模式**：按 F8 后，会等手上的动作结束再切换，快捷栏上方会写明在等什么，例如落地、收刀，或飞行中的幻影剑。等待时再按一次可以取消。
- **切换 SB 模式**（旧版模式）：把带有**力量**附魔的刀放上刀挂台，手持没有附魔、也没有附带剑技或特效的耀魂宝珠左键刀挂台，在“幻影剑”和“幻影飞刀”之间切换，消耗一个宝珠。
- **补充耀魂**（旧版模式）：手持普通耀魂材料左键刀挂台，每次消耗一个。破碎的耀魂 +100，耀魂碎片 +200，耀魂铁锭和耀魂宝珠 +400，耀魂结晶和耀偏方三八面魂 +500。宝珠优先用于切换 SB，潜行左键则总是补充耀魂。

## 服务器与整合包

设置保存在 `slashblade_legacy_compat-server.toml`，由服务器决定并同步给玩家，每一项都有中英文说明。

| 游戏版本 | 位置 |
| --- | --- |
| 1.21.1 NeoForge | `config/`；要给某个存档单独设置，把文件放进该存档的 `serverconfig/`。单人游戏也可以进入世界后，在模组列表中打开本模组的配置界面 |
| 1.20.1 Forge | 存档的 `serverconfig/`；整合包可以把文件放进 `defaultconfigs/`，新存档会自动使用 |

- `defaultCombatMode`：从未自己切换过模式的玩家使用哪种模式。`LEGACY` 为旧版（默认），`MODERN` 为重锋。玩家登录时生效，不改变已经选过的玩家。
- `restoreLegacyCombat`：旧版系统总开关。关闭后不能切换模式。
- `restoreLegacyTaunt`、`tauntIgnoredEntities`：收刀嘲讽的开关，以及永远不会被激怒的实体（默认铁傀儡和雪傀儡）。

管理员（权限等级 2）可以查看或指定玩家的模式，同样会等玩家当前动作结束：

```text
/slashblade_legacy mode get <玩家>
/slashblade_legacy mode set <玩家> legacy|modern
```

`defaultCombatMode`、管理命令、等待原因提示和配置界面将随下一个版本提供，上表中的 dev.12 与 dev.17 还没有这些功能。

## 源码与构建

- 仓库根目录：Minecraft 1.21.1 / NeoForge，使用 Java 21。运行 `./gradlew --no-daemon build`；开发契约可运行 `./gradlew --no-daemon runContracts`。
- [ports/1.20.1](ports/1.20.1)：Minecraft 1.20.1 移植，Forge 构建方法见该目录 README。

构建依赖按哈希锁定；运行依赖范围以模组元数据为准，不把测试过的加载器补丁版本当作唯一支持版本。SlashBlade: Resharped 为必需前置。客户端和服务器应使用相同的附属版本。

## 许可证与来源

项目级许可名称为 **MIT-and-Third-Party-Licenses**，完整范围见 [LICENSE.md](LICENSE.md)。独立原创贡献采用 [MIT](LICENSE)，旧版衍生内容保留 [r87 原文](LICENSE-LEGACY17-README.txt) 与 [1.12 原文](LICENSE-LEGACY-README.txt)。参见 [第三方来源](THIRD-PARTY-NOTICES.md)、[NOTICE](NOTICE) 和 [AI 披露](AI-GENERATED.md)。

[CurseForge / Modrinth 项目地址](docs/platform-links.md) · [English](README_en.md)