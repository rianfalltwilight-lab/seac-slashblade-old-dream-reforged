# 当前验证：1.21.1 dev.13 / 1.20.1 Forge dev.18

2026-12-22 完成重锋新版适配、附带后果修复与易用性改进，并通过隔离服和真实客户端单人验证。

| 发行版 | 实测环境 | 结果 |
| --- | --- | --- |
| 1.21.1 NeoForge 0.3.0-dev.13（易用性改进） | NeoForge 21.1.248 / Java 21 / 重锋 2.2.3 与 2.2.1 | 2026-12-22 新增易用性契约 153 项：服务器默认模式与旧存档的选择记录、首次提示、管理命令与权限、等待原因与补发间隔、换维度和重生后保留等待、重锋幻影剑插住后立即可切换、缺少力量附魔时保留宝珠、中英文本齐全、版本提醒；撤掉对应修复后有 16 项失败。两个重锋版本的 integration-20261021 与 legacy17 都通过。真实客户端（重锋 2.2.3，中文界面）确认进服提示、空中按 F8 的等待原因、落地后自动切换、模组列表与配置界面；完整单人探针 42 张截图、0 项失败。未做多人与整包验收 |
| 1.20.1 Forge 0.3.0-dev.18（同步易用性改进） | Forge 47.4.10 / Java 21 / 重锋 1.9.65 与 1.9.68 | 2026-12-22 同一组易用性契约 93 项（无配置界面文本）与其余共 8 套契约在两个重锋版本上都通过。两个版本的真实客户端都确认进服提示、等待原因、自动切换和模组列表；完整单人探针各 42 张截图、0 项失败。1.9.65 的完整探针前两次因测试窗口失去焦点而中断（模组不响应失焦时的按键），之后由探针在按键前恢复窗口激活状态，最终通过的一轮恢复了 1 次。未做多人与整包验收 |
| 1.21.1 NeoForge 0.3.0-dev.13（重锋 2.2.3 适配） | NeoForge 21.1.248 / Java 21 / 重锋 2.2.3 | 2026-12-22 构建通过；integration-20261021 与 legacy17 通过，新增上游接口契约（17、19 参数旧构造函数、范围攻击旧版伤害、旧模式左键）；同一份主代码在重锋 2.2.1 上两套契约也通过。真实客户端单人探针通过：两种模式六连击、双视角、F8 往返切换、换维度与重生，42 张截图、0 项失败，未装 Player Animator、光影或其他附属；未做多人与整包验收 |
| 1.21.1 NeoForge 0.3.0-dev.13（附带后果修复） | NeoForge 21.1.248 / Java 21 / 重锋 2.2.3 与 2.2.1 | 2026-12-22 新增附带后果契约：精防恢复药水、弹开三叉戟与潜影贝弹丸、收刀嘲讽排除傀儡、带插住的剑切换模式、幻影刃特效伤害；修复前均失败，修复后两个重锋版本的 integration-20261021 与 legacy17 都通过。装有 SJAP 2.0.0 的隔离服中，真实斩击事件的幻影刃伤害一致。本轮未重跑真实客户端 |
| 1.20.1 Forge 0.3.0-dev.18（同步修复与新版重锋兼容） | Forge 47.4.10 / Java 21 / 重锋 1.9.65 与 1.9.68 | 2026-12-22 移植 dev.11 的五项生命周期修复与上一行的修复。模组按 1.9.65 编译，分别在两个重锋版本上运行：integration-20261021（含真实 tick 区块生命周期 16 项与上游接口契约）、死亡与附魔、反馈、超剑技、弹射物互操作、双持、下线与无法破坏、向后兼容共 8 套契约都通过。真实客户端单人探针在两个版本上都通过：各 42 张截图、0 项失败（1.9.68 首次运行因窗口失焦而忽略 F8，重跑通过）。已发布的 dev.17 在 1.9.68 上无法启动客户端。未测 1.9.66、1.9.67、NeoForge 构建、整包与多人 |
| 1.21.1 NeoForge 0.3.0-dev.12 | NeoForge 21.1.248 / Java 21 / 重锋 2.2.1 | 构建通过；隔离服契约 integration-20261021（含切换检查中到期的剑 3 种场景）与 legacy17 通过；未做真实客户端与多人验收，未验证重锋 2.2.2、2.2.3 |
| 1.20.1 Forge 0.3.0-dev.17 | Forge 47.4.10 / Java 21 / 重锋 1.9.65 | 构建通过；隔离服 integration-20261021 契约（含到期的剑与未设置剑技的刀）通过；未做真实客户端、整包与多人验收，未验证重锋 1.9.66 及以上 |
| 1.21.1 NeoForge 0.3.0-dev.11（生命周期大修） | NeoForge 21.1.248 / Java 21 / 重锋 2.2.1 | 2026-11-22 新增真实 tick 区块生命周期契约 18 项（仅加载不 tick、卸载后重载、飞出 tick 范围、跨维度、tick 冻结 × 本模组/重锋/附属命名空间实体）；integration-20261021 与 legacy17 通过；未做真实客户端与多人验收 |
| 1.21.1 NeoForge 0.3.0-dev.11（重锋 2.2.1 适配） | NeoForge 21.1.248 / Java 21 / 重锋 2.2.1 | 2026-11-22 构建、三个探针 JAR、隔离服契约 integration-20261021 与 legacy17 通过；未做真实客户端验收 |
| 1.21.1 NeoForge 0.3.0-dev.10 | NeoForge 21.1.248 / Java 21 / 重锋 2.0.8 | 构建及隔离服契约通过 |
| 1.20.1 Forge 0.3.0-dev.16 | Forge 47.4.10 / Java 17 / 重锋 1.9.65 | 构建及隔离服契约通过 |

以下两段说明 dev.10 与 Forge dev.16 的历史验收：两版均使用打包后的主 JAR 通过新增整合 19 项、AirTrick 19 项、双模式 64 项、r87 核心 102 项，以及 Performance 正确性和回归检查；世界正常保存、服务正常退出。测试环境是实际验收组合，不等同于运行依赖的最低版本。

公开构建与上述验收包逐项比对运行类和游戏资源。公开发行整理了许可证及署名文件，因此整个 JAR 的 SHA-256 与内部验收包不同；非许可运行内容保持一致。发布附件的 release-manifest.json 记录两种哈希，SHA256SUMS.txt 用于核对下载文件。

未新增真实客户端操作、视角/光影、完整整包、高延迟多人或旧重锋 1.1.22/1.1.23 的运行验收，不据此声称 FPS/TPS 提升。本次 GitHub 同步未部署生产。

更新公告：[1.21.1 dev.13](docs/releases/0.3.0-dev.13.md) · [1.20.1 Forge dev.18](docs/releases/mc1.20.1-forge-0.3.0-dev.18.md)。以下保留历史记录，其版本和验证范围不自动适用于当前版本。

---
当前 dev.4 验证见 [更新说明](docs/releases/0.3.0-dev.4.md)。以下为历史记录。

当前 0.3.0-dev.3 验证见 [更新说明](docs/releases/0.3.0-dev.3.md)。以下是历史记录。

当前 0.3.0-dev.2 验证见 [更新说明](docs/releases/0.3.0-dev.2.md)。以下是历史记录。

当前 0.3.0-dev.1 验证见 [更新说明](docs/releases/0.3.0-dev.1.md)。以下是历史记录。

当前 0.2.0-dev.7 验证边界见 [更新说明](docs/releases/0.2.0-dev.7.md)。以下为历史记录。

当前 0.2.0-dev.5 的版本范围与验证见 [更新说明](docs/releases/0.2.0-dev.5.md)，以下为历史记录。

当前 0.2.0-dev.3 的更新与验证见 [Release 说明](docs/releases/0.2.0-dev.3.md)。以下保留历史验收范围。

# Validation: 0.2.0-dev.1

Frozen primary-project source archive SHA-256: 4de6237ca0afd43f3ef89f87661065b0cc1f5cc5fc1f2856bb023b69ebcff6b8. Every archived file checked against the frozen inventory. Public source: 137 files / 118 Java. Public metadata and license packaging differ from the internal JAR; Java implementation is unchanged.

Internal evidence applies to the frozen main + NR + SI combination: 26 blades, 13 SA / 15 SE entrypoints, new-world/config integration using 251 JARs, targeted GUI rendering/Gaia and reconnect/dimension component preservation. New-world integration is not production configuration/world acceptance. Load evidence is controlled FakePlayer traffic, not actual multiplayer networking. Details and limits are in the release notes.

Public CI tests the main mod with the locked Resharpened dependency and r87 contracts; optional external-addon tests skip when absent. The old 1.12/VMD assertions do not establish r87 acceptance. No GUI rerun of the public renamed JAR is claimed.

Production old-world upgrade/rollback, original-config full client pack, real dedicated multiplayer/high latency, full Gaia ritual, all shaders/addons and long-term performance remain unverified. No production deployment.
Public Git-export clean build and three development probe compilation tasks passed. Minimal r87 contracts success=true with 102 core checks plus separately reported groups, normal dimension saves and exit 0. Final packaging restores original OBJ newlines; all four r87 effect assets match the frozen input byte-for-byte. Runtime SHA-256: 9672686341614536dc2b09da694e3981fc4d000c22c909c9ab53afa2d20506c8. Sources SHA-256: 9cefab5c43799a5d9d15664457a0021d14f60579c003d48ab3ca9284b0963e47. CI reruns contracts on the final commit.
