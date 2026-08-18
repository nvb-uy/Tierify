package elocindev.tierify.compat;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.tooltip.TooltipComponent;
import vazkii.botania.client.gui.ManaBarTooltipComponent;

import java.util.List;

public class BotaniaCompat {
    private static final boolean loaded = FabricLoader.getInstance().isModLoaded("botania");

    /**
     * Due to how tiered items tooltip are rendered, Botania is unable to retrieve context themselves.
     * <a href="https://github.com/VazkiiMods/Botania/blob/de35b45b42ab49111108b2c32b09db3b8b301348/Fabric/src/main/java/vazkii/botania/fabric/mixin/client/GuiGraphicsFabricMixin.java#L29">Reference</a>
     */
    public static void tryApplyContext(List<TooltipComponent> components, int x, int y, int width) {
        if (!loaded) return;

        for (TooltipComponent component : components) {
            if (component instanceof ManaBarTooltipComponent manaBar) {
                manaBar.setContext(x, y, width);
            }
        }
    }
}
