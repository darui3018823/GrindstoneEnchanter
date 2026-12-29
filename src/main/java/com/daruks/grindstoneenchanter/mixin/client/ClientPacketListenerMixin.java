package com.daruks.grindstoneenchanter.mixin.client;

import com.daruks.grindstoneenchanter.client.ItemLocksBridge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {
	// The screen has just been filled, so the counts on its buttons can take the locks into account.
	@Inject(method = "handleContainerContent", at = @At("TAIL"))
	private void grindstoneEnchanter$sendLocks(ClientboundContainerSetContentPacket packet, CallbackInfo ci) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.player != null && minecraft.gameMode != null
			&& minecraft.player.containerMenu.containerId == packet.containerId()) {
			ItemLocksBridge.send(minecraft.gameMode, minecraft.player.containerMenu);
		}
	}
}
