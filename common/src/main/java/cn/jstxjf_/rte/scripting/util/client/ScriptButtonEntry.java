package cn.jstxjf_.rte.scripting.util.client;

import me.shedaniel.clothconfig2.gui.entries.TooltipListEntry;
//#if MC>=12000
import net.minecraft.client.gui.GuiGraphics;
//#else
//$$ import com.mojang.blaze3d.vertex.PoseStack;
//#endif
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

public final class ScriptButtonEntry extends TooltipListEntry<String> {
    private final Button button;
    private final List<Button> widgets;
    private final IScreen.ClothConfig2.ButtonProcessor processor;

    ScriptButtonEntry(Component name, Button button, IScreen.ClothConfig2.ButtonProcessor processor,
                      Supplier<Optional<Component[]>> tooltip, boolean requiresRestart) {
        super(name, tooltip == null ? Optional::empty : tooltip, requiresRestart);
        this.button = button;
        this.widgets = List.of(button);
        this.processor = processor;
    }

    @Override
    public List<Button> children() {
        return widgets;
    }

    @Override
    public List<Button> narratables() {
        return widgets;
    }

    @Override
    public boolean isEdited() {
        return false;
    }

    @Override
    public String getValue() {
        return "";
    }

    @Override
    public Optional<String> getDefaultValue() {
        return Optional.empty();
    }

    @Override
    public void save() {
    }

    @Override
    //#if MC>=12000
    public void render(GuiGraphics graphics, int index, int y, int x, int width, int height, int mouseX, int mouseY, boolean hovered, float delta) {
    //#else
    //$$ public void render(PoseStack graphics, int index, int y, int x, int width, int height, int mouseX, int mouseY, boolean hovered, float delta) {
    //#endif
        super.render(graphics, index, y, x, width, height, mouseX, mouseY, hovered, delta);
        if (processor != null) {
            processor.process(this, button, index, y, x, width, height, mouseX, mouseY, hovered, delta);
        }
        button.active = isEditable();
        //#if MC>=12000
        button.setY(y);
        //#else
        //$$ button.y = y;
        //#endif
        button.render(graphics, mouseX, mouseY, delta);
    }
}
