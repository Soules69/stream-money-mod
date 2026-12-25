package dev.streammoney;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import org.lwjgl.glfw.GLFW;

public class StreamMoney implements ClientModInitializer {
    static Config config;
    /** The running or just finished auction, or null. */
    static Auction auction;
    static Item auctionItem;
    static long auctionWorth, auctionMin, auctionEndsAt;

    record Alert(String player, String text, long amount) {}
    static final Deque<Alert> alerts = new ArrayDeque<>();

    private static String heldCommand;
    private static boolean sendingConfirmed;

    @Override
    public void onInitializeClient() {
        config = Config.load();
        KeyMapping settingsKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.streammoney.settings", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_O, KeyMapping.Category.MISC));
        KeyMapping auctionKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.streammoney.auction", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J, KeyMapping.Category.MISC));

        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) onMessage(message.getString());
        });

        ClientSendMessageEvents.ALLOW_COMMAND.register(command -> {
            if (sendingConfirmed || !Money.needsConfirm(command, config.confirmAt)) return true;
            heldCommand = command; // popup opens next tick, after chat has closed
            return false;
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (heldCommand != null) {
                client.setScreen(new ConfirmPayScreen(heldCommand));
                heldCommand = null;
            }
            while (settingsKey.consumeClick()) client.setScreen(new SettingsScreen());
            while (auctionKey.consumeClick()) client.setScreen(new AuctionScreen());
            if (auction != null && System.currentTimeMillis() >= auctionEndsAt) finishAuction();
        });

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("streammoney", "overlay"),
                (graphics, delta) -> Hud.render(graphics));
    }

    static void sendConfirmed(String command) {
        Minecraft client = Minecraft.getInstance();
        if (client.getConnection() == null) return;
        sendingConfirmed = true;
        try {
            client.getConnection().sendCommand(command);
        } finally {
            sendingConfirmed = false;
        }
    }

    private static void onMessage(String text) {
        Matcher m;
        try {
            m = Pattern.compile(config.payPattern).matcher(text.trim());
        } catch (PatternSyntaxException e) {
            return;
        }
        if (!m.find() || m.groupCount() < 2) return;
        long amount = Money.parse(m.group(2)).orElse(0);
        if (amount <= 0) return;
        String player = m.group(1);
        if (auction != null) auction.pay(player, amount);
        if (amount >= config.minAlert) alert(player, player + " paid you $" + m.group(2) + "!", amount);
    }

    static void alert(String player, String text, long amount) {
        alerts.add(new Alert(player, text, amount));
    }

    static void playSound() {
        Minecraft.getInstance().getSoundManager()
                .play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_LEVELUP, 1f, config.volume));
    }

    private static void finishAuction() {
        String winner = auction.end();
        auction = null;
        String item = auctionItem.getName(auctionItem.getDefaultInstance()).getString();
        if (winner == null) alert("", "Auction over: fewer than 2 bidders, no winner", 0);
        else alert(winner, winner + " wins the " + item + "!", 1_000_000_000L);
    }
}
