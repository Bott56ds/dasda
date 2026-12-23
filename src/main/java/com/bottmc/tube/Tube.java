package com.bottmc.tube;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import net.dimaskama.mcef.api.MCEFApi;
import net.dimaskama.mcef.api.MCEFBrowser;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2f;
import java.nio.file.*;

public class Tube implements ClientModInitializer {
    public static int x = 10, y = 40, w = 240, h = 135, volume = 50, scale = 4; // page pixels per screen unit
    public static boolean pinned = true;
    public static MCEFBrowser browser;
    public static String url = "https://www.youtube.com";
    private static int ticks;
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("botttube.txt");

    public static void save() {
        try { Files.writeString(FILE, x + " " + y + " " + w + " " + h + " " + volume + " " + pinned + " " + scale); } catch (Exception ignored) {}
    }

    // creating the browser only once it is ready avoids freezing the game while it downloads
    public static void ensure() {
        if (browser != null) return;
        var future = MCEFApi.getInstanceFuture();
        if (!future.isDone() || future.isCompletedExceptionally()) return;
        browser = future.join().createBrowser(url, false);
        fit();
    }

    public static void fit() {
        if (browser != null) browser.resize(w * scale, h * scale);
    }

    public static void load(String next) {
        url = next;
        if (browser != null) browser.getCefBrowser().loadURL(next);
    }

    public static void stop() {
        if (browser != null) browser.close();
        browser = null;
    }

    public static void draw(GuiGraphicsExtractor g) {
        if (browser == null || browser.getTextureView() == null) return;
        g.guiRenderState.addGuiElement(new BlitRenderState(GuiPipeline.TEXTURED,
                TextureSetup.singleTexture(browser.getTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR)),
                new Matrix3x2f(g.pose()), x, y, x + w, y + h, 0f, 1f, 0f, 1f, 0xFFFFFFFF, g.scissorStack.peek()));
    }

    @Override
    public void onInitializeClient() {
        try {
            String[] p = Files.readString(FILE).trim().split(" ");
            x = Integer.parseInt(p[0]); y = Integer.parseInt(p[1]); w = Integer.parseInt(p[2]); h = Integer.parseInt(p[3]);
            volume = Integer.parseInt(p[4]); pinned = Boolean.parseBoolean(p[5]);
            scale = Integer.parseInt(p[6]);
        } catch (Exception ignored) {}
        KeyMapping key = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.botttube.open", InputConstants.KEY_Y, KeyMapping.Category.MISC));
        ClientTickEvents.END_CLIENT_TICK.register(c -> {
            while (key.consumeClick()) c.gui.setScreen(new TubeScreen());
            if (browser != null && ++ticks % 10 == 0)
                browser.getCefBrowser().executeJavaScript("document.querySelectorAll('video').forEach(v=>{v.volume=" + volume / 100.0 + ";v.muted=" + (volume == 0) + "})", url, 0);
        });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("botttube", "video"), g -> {
            if (pinned && !(net.minecraft.client.Minecraft.getInstance().gui.screen() instanceof TubeScreen)) draw(g);
        });
    }
}
