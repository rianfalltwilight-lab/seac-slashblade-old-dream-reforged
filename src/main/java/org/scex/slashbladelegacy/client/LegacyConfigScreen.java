package org.scex.slashbladelegacy.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import org.scex.slashbladelegacy.LegacyCompat;

/** 在模组列表中提供 NeoForge 自带的配置界面。 */
@Mod(value=LegacyCompat.MOD_ID,dist=Dist.CLIENT)
public final class LegacyConfigScreen {
    public LegacyConfigScreen(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class,ConfigurationScreen::new);
    }
}
