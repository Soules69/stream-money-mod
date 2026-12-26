package dev.streammoney;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A large turning 3D block, drawn the way a dropped item is. Only call once per frame:
 * the game shares one off-screen buffer for this.
 * Coordinates are real screen coordinates (the current pose is not applied).
 */
final class SpinItem {
    private static ItemEntity cached;

    static void draw(GuiGraphics g, Item item, float cx, float cy, float size) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || size < 4) return;
        if (cached == null || cached.level() != client.level || !cached.getItem().is(item)) {
            cached = new ItemEntity(client.level, 0, 0, 0, item.getDefaultInstance());
        }
        EntityRenderState state = client.getEntityRenderDispatcher().extractEntity(cached, 1f);
        if (!(state instanceof ItemEntityRenderState s)) return;
        s.lightCoords = 0xF000F0;
        s.shadowPieces.clear();
        s.outlineColor = 0;
        s.ageInTicks = Clock.seconds() * 30;
        s.bobOffset = -s.ageInTicks / 10; // cancels the up-and-down bob so it stays centred
        boolean block = s.item.usesBlockLight();
        float scale = size * (block ? 2.6f : 1.5f);
        Quaternionf rotation = new Quaternionf().rotateZ((float) Math.PI).rotateX(-0.45f);
        int half = (int) size;
        g.submitEntityRenderState(s, scale, new Vector3f(0, block ? 0.2f : 0.32f, 0), rotation, null,
                (int) cx - half, (int) cy - half, (int) cx + half, (int) cy + half);
    }
}
