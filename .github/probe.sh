MC=$(find ~/.gradle/caches .gradle -name 'minecraft-*.jar' -path '*1.21.11*' 2>/dev/null | grep -i mappings | grep -v -e sources -e backup)
echo "$MC"
FB=$(find ~/.gradle/caches .gradle -name '*.jar' -path '*fabric-client-gametest*' 2>/dev/null | grep -v sources | head -3)
CP=$(echo $MC $FB | tr ' ' ':')
P=net.minecraft
for c in client.gui.GuiGraphics client.gui.Font client.gui.screens.Screen client.gui.components.EditBox client.gui.components.PlayerFaceRenderer client.input.MouseButtonEvent client.input.KeyEvent client.input.CharacterEvent client.KeyMapping 'client.KeyMapping$Category' client.renderer.entity.state.ItemEntityRenderState client.renderer.entity.state.ItemClusterRenderState client.renderer.entity.state.EntityRenderState client.renderer.entity.EntityRenderDispatcher world.entity.item.ItemEntity server.packs.repository.PackRepository server.packs.repository.Pack client.gui.screens.packs.PackSelectionScreen client.multiplayer.PlayerInfo client.resources.sounds.SimpleSoundInstance; do
  javap -public -cp "$CP" "$P.$c"
done
javap -public -cp "$CP" $P.client.Minecraft | grep -E 'getResourcePackRepository|getResourcePackDirectory|getEntityRenderDispatcher|setScreen|getDeltaTracker|getUser\(|getGameProfile|getWindow'
javap -public -cp "$CP" $P.client.Options | grep -E 'updateResourcePacks|hideGui|guiScale'
javap -public -cp "$CP" $P.sounds.SoundEvents | grep -E 'FIREWORK|TOAST|NOTE_BLOCK_(BELL|CHIME|PLING|HAT|BIT)|EXPERIENCE_ORB|UI_BUTTON|TOTEM|PLAYER_LEVELUP|ANVIL_LAND|AMETHYST_BLOCK_CHIME'
javap -public -cp "$CP" net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions net.fabricmc.fabric.api.client.gametest.v1.TestInput
