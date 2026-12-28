package cn.jstxjf_.rte.scripting.util.client;

import cn.jstxjf_.rte.RTE;
import cn.jstxjf_.rte.scripting.ScriptHolderBase;
import cn.jstxjf_.rte.scripting.engine.ScriptBackend;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
//#if MC>=12000
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Renderable;
//#else
//$$ import com.mojang.blaze3d.systems.RenderSystem;
//$$ import com.mojang.blaze3d.vertex.PoseStack;
//$$ import net.minecraft.client.gui.components.Widget;
//#endif
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

public interface IScreen {

    interface ClothConfig2 {

        static Object createConfigBuilder() {
            try {
                return Class.forName("me.shedaniel.clothconfig2.api.ConfigBuilder").getMethod("create").invoke(null);
            } catch (ClassNotFoundException e) {
                throw new IllegalStateException("This resource pack needs Cloth Config for its settings screen; install Cloth Config to use it");
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Cloth Config could not create a config builder", e);
            }
        }

        @FunctionalInterface
        interface ButtonProcessor {
            void process(Object entry, Button button, int index, int y, int x, int width, int height,
                         int mouseX, int mouseY, boolean hovered, float delta);
        }

        static Object newButtonListEntry(Component name, Button button, ButtonProcessor processor,
                                         Supplier<Optional<Component[]>> tooltipSupplier, boolean requiresRestart) {
            final ClassLoader loader = IScreen.class.getClassLoader();
            try {
                Class.forName("me.shedaniel.clothconfig2.gui.entries.TooltipListEntry", false, loader);
            } catch (ClassNotFoundException | LinkageError e) {
                throw new IllegalStateException("This resource pack needs compatible Cloth Config for its settings screen; install Cloth Config to use it", e);
            }
            try {
                // Keep the optional Cloth subclass out of this class's JVM type
                // resolution path when Cloth is not installed.
                final Class<?> type = Class.forName("cn.jstxjf_.rte.scripting.util.client.ScriptButtonEntry", true, loader);
                final java.lang.reflect.Constructor<?> constructor = type.getDeclaredConstructor(
                    Component.class, Button.class, ButtonProcessor.class, Supplier.class, boolean.class);
                constructor.setAccessible(true);
                return constructor.newInstance(name, button, processor, tooltipSupplier, requiresRestart);
            } catch (ReflectiveOperationException | LinkageError e) {
                throw new IllegalStateException("Cloth Config could not create a button entry", e);
            }
        }

        static Object newButtonCycleListEntry(Component fieldName, int index, List<?> list, Component resetButtonKey, Supplier<?> defaultValue,
                                              Consumer<Object> saveConsumer, Supplier<Optional<Component[]>> tooltipSupplier, boolean requiresRestart) {
            if (list.isEmpty()) {
                throw new IllegalArgumentException("newButtonCycleListEntry needs at least one choice");
            }
            final Integer[] choices = new Integer[list.size()];
            for (int i = 0; i < choices.length; i++) {
                choices[i] = i;
            }
            try {
                final Class<?> entryBuilderClass = Class.forName("me.shedaniel.clothconfig2.api.ConfigEntryBuilder");
                final Object entryBuilder = entryBuilderClass.getMethod("create").invoke(null);
                if (resetButtonKey != null) {
                    entryBuilderClass.getMethod("setResetButtonKey", Component.class).invoke(entryBuilder, resetButtonKey);
                }
                final Object selector = entryBuilderClass.getMethod("startSelector", Component.class, Object[].class, Object.class)
                    .invoke(entryBuilder, fieldName, choices, choices[choiceIndex(index, choices.length)]);
                final Class<?> selectorClass = selector.getClass();
                final Function<Object, Component> names = choice -> Component.literal(String.valueOf(list.get((Integer) choice)));
                selectorClass.getMethod("setNameProvider", Function.class).invoke(selector, names);
                if (defaultValue != null) {
                    final Supplier<Object> defaultChoice = () -> choices[choiceIndex(defaultValue.get(), choices.length)];
                    selectorClass.getMethod("setDefaultValue", Supplier.class).invoke(selector, defaultChoice);
                }
                if (saveConsumer != null) {
                    selectorClass.getMethod("setSaveConsumer", Consumer.class).invoke(selector, saveConsumer);
                }
                if (tooltipSupplier != null) {
                    selectorClass.getMethod("setTooltipSupplier", Supplier.class).invoke(selector, tooltipSupplier);
                }
                selectorClass.getMethod("requireRestart", boolean.class).invoke(selector, requiresRestart);
                return selectorClass.getMethod("build").invoke(selector);
            } catch (ClassNotFoundException e) {
                throw new IllegalStateException("This resource pack needs Cloth Config for its settings screen; install Cloth Config to use it");
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Cloth Config could not create a choice entry", e);
            }
        }

        private static int choiceIndex(Object value, int count) {
            return value instanceof Number number ? Math.max(0, Math.min(count - 1, number.intValue())) : 0;
        }
    }

    static Button newButton(int x, int y, int width, int height, Component text, OnPress onPress) {
        //#if MC>=12000
        return Button.builder(text, button -> onPress.onPress(button)).pos(x, y).size(width, height).build();
        //#else
        //$$ return new Button(x, y, width, height, text, button -> onPress.onPress(button));
        //#endif
    }

    @FunctionalInterface
    interface OnPress {
        void onPress(Button button);
    }

    static int getGuiScaledHeight() {
        return Minecraft.getInstance().getWindow().getGuiScaledHeight();
    }

    static int getGuiScaledWidth() {
        return Minecraft.getInstance().getWindow().getGuiScaledWidth();
    }

    class WithTextrue extends WithTexture {

        public WithTextrue(Component title) {
            super(title);
        }
    }

    class WithTexture extends Screen {

        public GraphicsTexture texture;
        public Object state;

        public InitFunction initFunction = (screen, width, height) -> {
        };
        public KeyPressResponder keyPressResponder = (screen, keyCode, scanCode, modifiers) -> false;
        public InsertTextFunction insertTextFunction = (screen, text, overwrite) -> {
        };
        public RenderFunction renderFunction = (screen, mouseX, mouseY, delta) -> {
        };
        public Consumer<WithTexture> tickFunction = screen -> {
        };
        public BiConsumer<WithTexture, List<Path>> onFilesDropFunction = (screen, paths) -> {
        };
        public Consumer<WithTexture> onCloseFunction = screen -> Minecraft.getInstance().setScreen(null);
        public MouseClickedFunction mouseClickedFunction = (screen, mouseX, mouseY, button) -> false;
        public MouseMovedFunction mouseMovedFunction = (screen, mouseX, mouseY) -> {
        };
        public IsMouseOverFunction isMouseOverFunction = (screen, mouseX, mouseY) -> false;
        public CharTypedFunction charTypedFunction = (screen, character, modifiers) -> false;
        public KeyReleasedFunction keyReleasedFunction = (screen, keyCode, scanCode, modifiers) -> false;
        public MouseScrolledFunction mouseScrolledFunction = (screen, mouseX, mouseY, amount) -> false;
        public MouseDraggedFunction mouseDraggedFunction = (screen, mouseX, mouseY, button, dragX, dragY) -> false;
        public MouseReleasedFunction mouseReleasedFunction = (screen, mouseX, mouseY, button) -> false;
        public boolean isPauseScreen = false;

        public WithTexture(Component title) {
            super(title);
            final ScriptBackend backend = ScriptHolderBase.currentBackend();
            state = backend != null ? backend.newStateObject() : new HashMap<String, Object>();
        }

        public int getWidth() {
            return width;
        }

        public int getHeight() {
            return height;
        }

        //#if MC>=12000
        public <T extends GuiEventListener & Renderable & NarratableEntry> T _addRenderableWidget(T widget) {
        //#else
        //$$ public <T extends GuiEventListener & Widget & NarratableEntry> T _addRenderableWidget(T widget) {
        //#endif
            return super.addRenderableWidget(widget);
        }

        //#if MC>=12000
        public <T extends Renderable> T _addRenderableOnly(T widget) {
        //#else
        //$$ public <T extends Widget> T _addRenderableOnly(T widget) {
        //#endif
            return super.addRenderableOnly(widget);
        }

        public <T extends GuiEventListener & NarratableEntry> T _addWidget(T widget) {
            return super.addWidget(widget);
        }

        public void _removeWidget(GuiEventListener widget) {
            super.removeWidget(widget);
        }

        @Override
        protected void init() {
            super.init();
            final Window window = Minecraft.getInstance().getWindow();
            if (texture != null) {
                texture.close();
            }
            texture = new GraphicsTexture(window.getWidth(), window.getHeight());
            texture.upload();
            try {
                initFunction.init(this, width, height);
            } catch (Exception e) {
                report("initFunction", e);
            }
        }

        @Override
        public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
            boolean handled = false;
            try {
                handled = keyPressResponder.keyPressed(this, keyCode, scanCode, modifiers);
            } catch (Exception e) {
                report("keyPressResponder", e);
            }
            return handled || super.keyPressed(keyCode, scanCode, modifiers);
        }

        @Override
        protected void insertText(String text, boolean overwrite) {
            try {
                insertTextFunction.insertText(this, text, overwrite);
            } catch (Exception e) {
                report("insertTextFunction", e);
            }
        }

        @Override
        public void onFilesDrop(List<Path> paths) {
            try {
                onFilesDropFunction.accept(this, paths);
            } catch (Exception e) {
                report("onFilesDropFunction", e);
            }
        }

        @Override
        //#if MC>=12000
        public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
            super.render(graphics, mouseX, mouseY, delta);
            try {
                if (texture != null) {
                    graphics.blit(texture.identifier, 0, 0, width, height, 0, 0, 1, 1, 1, 1);
                }
            } catch (Exception e) {
                report("blit", e);
            }
        //#else
        //$$ public void render(PoseStack poseStack, int mouseX, int mouseY, float delta) {
            //$$ super.render(poseStack, mouseX, mouseY, delta);
            //$$ try {
                //$$ if (texture != null) {
                    //$$ RenderSystem.setShaderTexture(0, texture.identifier);
                    //$$ RenderSystem.setShaderColor(1, 1, 1, 1);
                    //$$ blit(poseStack, 0, 0, 0F, 0F, width, height, width, height);
                //$$ }
            //$$ } catch (Exception e) {
                //$$ report("blit", e);
            //$$ }
        //#endif
            try {
                renderFunction.render(this, mouseX, mouseY, delta);
            } catch (Exception e) {
                report("renderFunction", e);
            }
        }

        @Override
        public void tick() {
            try {
                tickFunction.accept(this);
            } catch (Exception e) {
                report("tickFunction", e);
            }
        }

        @Override
        public void onClose() {
            try {
                onCloseFunction.accept(this);
            } catch (Exception e) {
                report("onCloseFunction", e);
            }
            if (texture != null) {
                texture.close();
            }
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            boolean handled = false;
            try {
                handled = mouseClickedFunction.mouseClicked(this, mouseX, mouseY, button);
            } catch (Exception e) {
                report("mouseClickedFunction", e);
            }
            return handled || super.mouseClicked(mouseX, mouseY, button);
        }

        @Override
        public boolean isPauseScreen() {
            return isPauseScreen;
        }

        @Override
        public void mouseMoved(double mouseX, double mouseY) {
            try {
                mouseMovedFunction.mouseMoved(this, mouseX, mouseY);
            } catch (Exception e) {
                report("mouseMovedFunction", e);
            }
            super.mouseMoved(mouseX, mouseY);
        }

        @Override
        public boolean isMouseOver(double mouseX, double mouseY) {
            boolean over = false;
            try {
                over = isMouseOverFunction.isMouseOver(this, mouseX, mouseY);
            } catch (Exception e) {
                report("isMouseOverFunction", e);
            }
            return over || super.isMouseOver(mouseX, mouseY);
        }

        @Override
        public boolean charTyped(char character, int modifiers) {
            boolean handled = false;
            try {
                handled = charTypedFunction.charTyped(this, character, modifiers);
            } catch (Exception e) {
                report("charTypedFunction", e);
            }
            return handled || super.charTyped(character, modifiers);
        }

        @Override
        public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
            boolean handled = false;
            try {
                handled = keyReleasedFunction.keyReleased(this, keyCode, scanCode, modifiers);
            } catch (Exception e) {
                report("keyReleasedFunction", e);
            }
            return handled || super.keyReleased(keyCode, scanCode, modifiers);
        }

        @Override
        //#if MC>=12002
        //$$ public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double amount) {
        //#else
        public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        //#endif
            boolean handled = false;
            try {
                handled = mouseScrolledFunction.mouseScrolled(this, mouseX, mouseY, amount);
            } catch (Exception e) {
                report("mouseScrolledFunction", e);
            }
            //#if MC>=12002
            //$$ return handled || super.mouseScrolled(mouseX, mouseY, scrollX, amount);
            //#else
            return handled || super.mouseScrolled(mouseX, mouseY, amount);
            //#endif
        }

        @Override
        public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
            boolean handled = false;
            try {
                handled = mouseDraggedFunction.mouseDragged(this, mouseX, mouseY, button, dragX, dragY);
            } catch (Exception e) {
                report("mouseDraggedFunction", e);
            }
            return handled || super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
        }

        @Override
        public boolean mouseReleased(double mouseX, double mouseY, int button) {
            boolean handled = false;
            try {
                handled = mouseReleasedFunction.mouseReleased(this, mouseX, mouseY, button);
            } catch (Exception e) {
                report("mouseReleasedFunction", e);
            }
            return handled || super.mouseReleased(mouseX, mouseY, button);
        }

        private static void report(String callback, Exception e) {
            RTE.LOGGER.warn("[IScreen] {} failed: {}", callback, e.toString());
        }

        public interface InitFunction {
            void init(WithTexture screen, int width, int height);
        }

        public interface KeyPressResponder {
            boolean keyPressed(WithTexture screen, int keyCode, int scanCode, int modifiers);
        }

        public interface RenderFunction {
            void render(WithTexture screen, int mouseX, int mouseY, float delta);
        }

        public interface InsertTextFunction {
            void insertText(WithTexture screen, String text, boolean overwrite);
        }

        public interface MouseClickedFunction {
            boolean mouseClicked(WithTexture screen, double mouseX, double mouseY, int button);
        }

        public interface MouseMovedFunction {
            void mouseMoved(WithTexture screen, double mouseX, double mouseY);
        }

        public interface MouseReleasedFunction {
            boolean mouseReleased(WithTexture screen, double mouseX, double mouseY, int button);
        }

        public interface MouseDraggedFunction {
            boolean mouseDragged(WithTexture screen, double mouseX, double mouseY, int button, double dragX, double dragY);
        }

        public interface MouseScrolledFunction {
            boolean mouseScrolled(WithTexture screen, double mouseX, double mouseY, double amount);
        }

        public interface KeyReleasedFunction {
            boolean keyReleased(WithTexture screen, int keyCode, int scanCode, int modifiers);
        }

        public interface CharTypedFunction {
            boolean charTyped(WithTexture screen, char character, int modifiers);
        }

        public interface IsMouseOverFunction {
            boolean isMouseOver(WithTexture screen, double mouseX, double mouseY);
        }
    }
}
