package de.ellpeck.prettypipes.pipe.containers;

import de.ellpeck.prettypipes.PrettyPipes;
import de.ellpeck.prettypipes.Registry;
import de.ellpeck.prettypipes.items.IModule;
import de.ellpeck.prettypipes.packets.PacketButton;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.items.SlotItemHandler;

import java.util.ArrayList;
import java.util.List;

public abstract class AbstractPipeGui<T extends AbstractPipeContainer<?>> extends AbstractContainerScreen<T> {

    protected static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(PrettyPipes.ID, "textures/gui/pipe.png");
    private final List<Tab> tabs = new ArrayList<>();
    private final ItemStack[] lastItems = new ItemStack[this.menu.tile.modules.getSlots()];

    public AbstractPipeGui(T screenContainer, Inventory inv, Component titleIn) {
        super(screenContainer, inv, titleIn, 176, 171 + 32);
    }

    @Override
    protected void init() {
        super.init();
        this.initTabs();
    }

    @Override
    public void containerTick() {
        super.containerTick();

        var changed = false;
        for (var i = 0; i < this.menu.tile.modules.getSlots(); i++) {
            var stack = this.menu.tile.modules.getStackInSlot(i);
            if (stack != this.lastItems[i]) {
                this.lastItems[i] = stack;
                changed = true;
            }
        }
        if (changed)
            this.initTabs();
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int xm, int ym) {
        graphics.text(this.font, this.playerInventoryTitle.getString(), 8, this.imageHeight - 96 + 2, -12566464, false);
        graphics.text(this.font, this.title.getString(), 8, 6 + 32, -12566464, false);
        for (var tab : this.tabs)
            tab.drawForeground(graphics, xm, ym);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractBackground(graphics, mouseX, mouseY, a);
        graphics.blit(RenderPipelines.GUI_TEXTURED, AbstractPipeGui.TEXTURE, this.leftPos, this.topPos + 32, 0, 0, 176, 171, 256, 256);

        for (var tab : this.tabs)
            tab.draw(graphics);

        // draw the slots since we're using a blank ui
        for (var slot : this.menu.slots) {
            if (slot instanceof SlotItemHandler)
                graphics.blit(RenderPipelines.GUI_TEXTURED, AbstractPipeGui.TEXTURE, this.leftPos + slot.x - 1, this.topPos + slot.y - 1, 176, 62, 18, 18, 256, 256);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        for (var tab : this.tabs) {
            if (tab.onClicked(event.x(), event.y(), event.button()))
                return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    private void initTabs() {
        this.tabs.clear();
        this.tabs.add(new Tab(new ItemStack(Registry.pipeBlock), 0, -1));
        for (var i = 0; i < this.menu.tile.modules.getSlots(); i++) {
            var stack = this.menu.tile.modules.getStackInSlot(i);
            if (stack.isEmpty())
                continue;
            var module = (IModule) stack.getItem();
            if (module.hasContainer(stack, this.menu.tile))
                this.tabs.add(new Tab(stack, this.tabs.size(), i));
        }
    }

    private class Tab {

        private final ItemStack moduleStack;
        private final int index;
        private final int x;
        private final int y;

        public Tab(ItemStack moduleStack, int tabIndex, int index) {
            this.moduleStack = moduleStack;
            this.index = index;
            this.x = AbstractPipeGui.this.leftPos + 5 + tabIndex * 28;
            this.y = AbstractPipeGui.this.topPos;
        }

        private void draw(GuiGraphicsExtractor graphics) {
            var y = 2;
            var v = 0;
            var height = 30;
            var itemOffset = 9;
            if (this.index == AbstractPipeGui.this.menu.moduleIndex) {
                y = 0;
                v = 30;
                height = 32;
                itemOffset = 7;
            }
            graphics.blit(RenderPipelines.GUI_TEXTURED, AbstractPipeGui.TEXTURE, this.x, this.y + y, 176, v, 28, height, 256, 256);
            graphics.item(this.moduleStack, this.x + 6, this.y + itemOffset);
        }

        private void drawForeground(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
            if (mouseX < this.x || mouseY < this.y || mouseX >= this.x + 28 || mouseY >= this.y + 32)
                return;
            graphics.setTooltipForNextFrame(AbstractPipeGui.this.font, this.moduleStack.getHoverName(), mouseX, mouseY);
        }

        private boolean onClicked(double mouseX, double mouseY, int button) {
            if (this.index == AbstractPipeGui.this.menu.moduleIndex)
                return false;
            if (button != 0)
                return false;
            if (mouseX < this.x || mouseY < this.y || mouseX >= this.x + 28 || mouseY >= this.y + 32)
                return false;
            ClientPacketDistributor.sendToServer(new PacketButton(AbstractPipeGui.this.menu.tile.getBlockPos(), PacketButton.ButtonResult.PIPE_TAB, List.of(this.index)));
            AbstractPipeGui.this.getMinecraft().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
            return true;
        }
    }
}
