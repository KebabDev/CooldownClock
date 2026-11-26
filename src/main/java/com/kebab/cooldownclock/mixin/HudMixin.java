package com.kebab.cooldownclock.mixin;

import java.util.Locale;
import java.util.Map;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public abstract class HudMixin {
    private static final int NORMAL_COLOR = 0xFFFFFFFF;
    private static final int ALMOST_READY_COLOR = 0xFFFFD166;
    private static final float MAX_LABEL_WIDTH = 18.0F;

    @Inject(method = "extractItemHotbar", at = @At("TAIL"))
    private void cooldownclock$drawRemainingCooldown(GuiGraphicsExtractor graphics,
                                                      DeltaTracker deltaTracker,
                                                      CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }

        ItemCooldowns cooldowns = minecraft.player.getCooldowns();
        ItemCooldownsAccessor cooldownsAccessor = (ItemCooldownsAccessor) cooldowns;
        Map<Identifier, Object> activeCooldowns = cooldownsAccessor.cooldownclock$getCooldowns();
        Inventory inventory = minecraft.player.getInventory();
        Font font = minecraft.font;
        int center = graphics.guiWidth() / 2;
        int top = graphics.guiHeight() - 21;
        float partialTick = deltaTracker.getGameTimeDeltaPartialTick(false);
        int tickCount = cooldownsAccessor.cooldownclock$getTickCount();

        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty() || !cooldowns.isOnCooldown(stack)) {
                continue;
            }

            Identifier cooldownGroup = cooldowns.getCooldownGroup(stack);
            Object cooldown = activeCooldowns.get(cooldownGroup);
            if (cooldown == null) {
                continue;
            }

            int endTime = ((CooldownInstanceAccessor) cooldown).cooldownclock$getEndTime();
            float remainingSeconds = Math.max(0.0F, (endTime - tickCount - partialTick) / 20.0F);
            String labelText = remainingSeconds < 10.0F
                    ? String.format(Locale.ROOT, "%.1fs", remainingSeconds)
                    : String.format(Locale.ROOT, "%.0fs", remainingSeconds);
            Component label = Component.literal(labelText);
            int labelWidth = font.width(label);
            float scaleX = Math.min(1.0F, MAX_LABEL_WIDTH / labelWidth);
            int right = center - 91 + slot * 20 + 19;
            int color = remainingSeconds < 1.0F ? ALMOST_READY_COLOR : NORMAL_COLOR;

            graphics.pose().pushMatrix();
            graphics.pose().translate(right, top);
            graphics.pose().scale(scaleX, 1.0F);
            graphics.text(font, label, -labelWidth, 0, color, true);
            graphics.pose().popMatrix();
        }
    }
}
