package de.ellpeck.prettypipes.pipe;

import com.mojang.blaze3d.vertex.PoseStack;
import de.ellpeck.prettypipes.PrettyPipes;
import de.ellpeck.prettypipes.network.NetworkEdge;
import de.ellpeck.prettypipes.network.PipeItem;
import de.ellpeck.prettypipes.network.PipeNetwork;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.common.util.INBTSerializable;
import org.apache.commons.lang3.function.TriFunction;
import org.jgrapht.GraphPath;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

public interface IPipeItem extends INBTSerializable<CompoundTag> {

    Map<ResourceLocation, TriFunction<HolderLookup.Provider, ResourceLocation, CompoundTag, IPipeItem>> TYPES = new HashMap<>(
        // built here rather than read from PipeItem.TYPE, which can still be null when this initializes
        Collections.singletonMap(ResourceLocation.fromNamespaceAndPath(PrettyPipes.ID, "pipe_item"), PipeItem::new));

    ItemStack getContent();

    void setDestination(BlockPos startInventory, BlockPos destInventory, GraphPath<BlockPos, NetworkEdge> path);

    void updateInPipe(PipeBlockEntity currPipe);

    /**
     * Moves this item along the pipe at {@code pos}. Called every tick on client and server. By default, calls
     * {@link #updateInPipe(PipeBlockEntity)} when {@code pos} is a Pretty Pipes pipe. Implementations that don't extend
     * {@link PipeItem} must override this method to move through pipes from other mods.
     */
    default void updateInPipe(Level level, BlockPos pos) {
        var pipe = PipeNetwork.get(level).getPipe(pos);
        if (pipe != null)
            this.updateInPipe(pipe);
    }

    void drop(Level world, ItemStack stack);

    BlockPos getDestPipe();

    BlockPos getCurrentPipe();

    BlockPos getDestInventory();

    int getItemsOnTheWay(BlockPos goalInv);

    @OnlyIn(Dist.CLIENT)
    void render(PipeBlockEntity tile, PoseStack matrixStack, Random random, float partialTicks, int light, int overlay, MultiBufferSource source);

    /**
     * Renders this item in the pipe at {@code pos}. By default, calls
     * {@link #render(PipeBlockEntity, PoseStack, Random, float, int, int, MultiBufferSource)} when the block at
     * {@code pos} is a Pretty Pipes pipe. Implementations that don't extend {@link PipeItem} must override
     * this method to render inside pipes from other mods.
     */
    @OnlyIn(Dist.CLIENT)
    default void render(Level level, BlockPos pos, PoseStack matrixStack, Random random, float partialTicks, int light, int overlay, MultiBufferSource source) {
        var pipe = PipeNetwork.get(level).getPipe(pos);
        if (pipe != null)
            this.render(pipe, matrixStack, random, partialTicks, light, overlay, source);
    }

    static IPipeItem load(HolderLookup.Provider provider, CompoundTag nbt) {
        var type = ResourceLocation.parse(nbt.getString("type"));
        var func = IPipeItem.TYPES.get(type);
        return func != null ? func.apply(provider, type, nbt) : null;
    }

}
