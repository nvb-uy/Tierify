package draylar.tiered.api;

import java.util.*;

import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;

public class BorderTemplate {

    private final int index;
    private final String texture;
    private final Identifier identifier;
    private final int startGradient;
    private final int endGradient;
    private final int backgroundGradient;
    private final Set<String> decider;
    private final Set<ItemStack> stacks = Collections.newSetFromMap(new WeakHashMap<>());

    public BorderTemplate(int index, String texture, int startGradient, int endGradient, int backgroundGradient, List<String> decider) {
        this.index = index;
        this.texture = texture;
        this.identifier = new Identifier("tiered", "textures/gui/" + this.texture + ".png");
        this.startGradient = startGradient;
        this.endGradient = endGradient;
        this.backgroundGradient = backgroundGradient;
        this.decider = Set.copyOf(decider);
    }

    public int getIndex() {
        return this.index;
    }

    public String getTexture() {
        return this.texture;
    }

    public Identifier getIdentifier() {
        return this.identifier;
    }

    public int getStartGradient() {
        return this.startGradient;
    }

    public int getEndGradient() {
        return this.endGradient;
    }

    public int getBackgroundGradient() {
        return this.backgroundGradient;
    }

    public List<String> getDecider() {
        return new ArrayList<>(this.decider);
    }

    public boolean containsDecider(String string) {
        return this.decider.contains(string);
    }

    public void addStack(ItemStack itemStack) {
        this.stacks.add(itemStack);
    }

    public boolean containsStack(ItemStack itemStack) {
        return this.stacks.contains(itemStack);
    }

}
