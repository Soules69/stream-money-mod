package dev.streammoney;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

/** Plays through the mod in a real game and saves screenshots. Time is faked so every shot is repeatable. */
public class ScreenshotTest implements FabricClientGameTest {
    private static volatile long time = 1_000_000;

    private static void shot(ClientGameTestContext context, String name) {
        context.waitTicks(3);
        context.takeScreenshot(name);
    }

    /** Moves the fake clock forward in small steps so animations and sounds behave like in real play. */
    private static void advance(ClientGameTestContext context, long ms) {
        for (long done = 0; done < ms; done += 50) {
            time += 50;
            context.waitTicks(1);
        }
    }

    private static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        Clock.source = () -> time;
        context.getInput().resizeWindow(1920, 1080);
        context.runOnClient(mc -> mc.options.guiScale().set(3));
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getClientWorld().waitForChunksRender();
            world.getServer().runCommand("give @a minecraft:diamond_block 3");
            world.getServer().runCommand("give @a minecraft:crafting_table");
            context.waitTicks(10);

            // the one key really opens the menu
            context.getInput().pressKey(GLFW.GLFW_KEY_RIGHT_SHIFT);
            context.waitTicks(3);
            check(context.computeOnClient(mc -> mc.screen instanceof MenuScreen), "Right Shift did not open the menu");
            context.setScreen(() -> null);

            context.runOnClient(mc -> {
                StreamMoney.onMessage("Steve paid you $2.5M");
                StreamMoney.onMessage("Alex paid you $750K.");
                StreamMoney.onMessage(".Bedrock_Guy paid you $40M");
                check(StreamMoney.stats.count() == 3, "payment messages not recognised");
                Alerts.clear();
            });

            menu(context, MenuScreen.Tab.HOME, "01-home");

            context.setScreen(() -> {
                MenuScreen m = new MenuScreen();
                m.show(MenuScreen.Tab.AUCTION);
                m.fill("", "10m", "1m");
                m.select(Items.DIAMOND_BLOCK);
                return m;
            });
            advance(context, 800);
            shot(context, "02-auction-picker");
            context.getInput().scroll(-40);
            advance(context, 800);
            shot(context, "03-auction-picker-scrolled");

            menu(context, MenuScreen.Tab.ALERTS, "04-alerts-tab");
            menu(context, MenuScreen.Tab.SUPPORTERS, "05-supporters");
            menu(context, MenuScreen.Tab.PACKS, "06-packs");
            menu(context, MenuScreen.Tab.SETTINGS, "07-settings");
            context.setScreen(() -> null);

            alert(context, 250_000, 1300, "08-alert-small");
            alert(context, 5_000_000, 700, "09-alert-big");
            alert(context, 50_000_000, 1900, "10-alert-mega");

            context.runOnClient(mc -> {
                Alerts.clear();
                StreamMoney.startAuction(Items.DIAMOND_BLOCK, 10_000_000, 1_000_000, 60_000, false);
            });
            advance(context, 1500);
            shot(context, "11-auction-waiting");
            context.runOnClient(mc -> StreamMoney.onMessage("Steve paid you $2M"));
            advance(context, 2000);
            context.runOnClient(mc -> StreamMoney.onMessage("Alex paid you $3.5M"));
            advance(context, 500);
            shot(context, "12-auction-new-top-bid");
            advance(context, 8000);
            shot(context, "13-auction-running");
            time = StreamMoney.run.endsAt - 7400;
            advance(context, 200);
            shot(context, "14-auction-last-seconds");
            time = StreamMoney.run.endsAt;
            advance(context, 1700);
            shot(context, "15-auction-sold");
            context.runOnClient(mc -> check(StreamMoney.run == null, "auction did not end"));
            advance(context, 9000);

            // a big /pay typed by the player is held back and asks first
            context.runOnClient(mc -> mc.getConnection().sendCommand("pay Steve 75m"));
            context.waitTicks(3);
            check(context.computeOnClient(mc -> mc.screen instanceof ConfirmPayScreen), "big /pay was not held back");
            advance(context, 1200);
            shot(context, "16-confirm-pay");
            context.setScreen(() -> null);
            context.runOnClient(mc -> mc.options.guiScale().set(4));
            menu(context, MenuScreen.Tab.AUCTION, "17-menu-large-gui-scale");
            context.setScreen(() -> null);
        }
    }

    private static void menu(ClientGameTestContext context, MenuScreen.Tab tab, String name) {
        context.setScreen(() -> {
            MenuScreen m = new MenuScreen();
            m.show(tab);
            return m;
        });
        advance(context, 800);
        shot(context, name);
    }

    private static void alert(ClientGameTestContext context, long amount, long after, String name) {
        context.runOnClient(mc -> {
            Alerts.clear();
            Alerts.add("Steve", amount);
        });
        advance(context, after);
        shot(context, name);
    }
}
