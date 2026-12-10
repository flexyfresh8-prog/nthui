package dev.nth.client.cosmetics;
import dev.nth.client.NthClient;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;

/** Local cape library: import / validate / store / manage / select. Textures stay on disk under
 *  config/nthclient/capes and the selection persists. Rendering is applied client-side only. */
public final class CapeManager {
    private static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("nthclient").resolve("capes");
    private static Identifier activeTexture;
    private static String activeName;
    private static boolean loaded;

    public static Path dir() { try { Files.createDirectories(DIR); } catch (IOException ignored) {} return DIR; }

    /** Standard Minecraft cape layout is 64x32; integer-scaled HD variants are accepted. */
    public static String validate(byte[] png) {
        try (NativeImage img = NativeImage.read(new ByteArrayInputStream(png))) {
            int w = img.getWidth(), h = img.getHeight();
            boolean ok = (w == 64 && h == 32) || (w >= 64 && w % 64 == 0 && h * 2 == w);
            return ok ? null : "Invalid cape layout " + w + "x" + h + " (expected 64x32 or an integer-scaled 2:1 layout)";
        } catch (Exception e) { return "Not a readable PNG: " + e.getMessage(); }
    }
    public static String importCape(Path src, String name) {
        try {
            byte[] data = Files.readAllBytes(src);
            String err = validate(data); if (err != null) return err;
            String safe = name.replaceAll("[^A-Za-z0-9_\- ]", "").trim(); if (safe.isEmpty()) safe = "cape";
            Files.write(dir().resolve(safe + ".png"), data);
            return null;
        } catch (IOException e) { return "Import failed: " + e.getMessage(); }
    }
    public static List<String> list() {
        List<String> out = new ArrayList<>();
        try (var s = Files.list(dir())) { s.filter(p -> p.toString().endsWith(".png")).forEach(p -> {
            String n = p.getFileName().toString(); out.add(n.substring(0, n.length() - 4)); });
        } catch (IOException ignored) {}
        java.util.Collections.sort(out); return out;
    }
    public static boolean rename(String old, String nw) {
        try { String safe = nw.replaceAll("[^A-Za-z0-9_\- ]", "").trim(); if (safe.isEmpty()) return false;
            Files.move(dir().resolve(old + ".png"), dir().resolve(safe + ".png"));
            if (old.equals(activeName)) select(safe); return true;
        } catch (IOException e) { return false; }
    }
    public static boolean duplicate(String name) {
        try { Files.copy(dir().resolve(name + ".png"), dir().resolve(name + "_copy.png")); return true; }
        catch (IOException e) { return false; }
    }
    public static boolean delete(String name) {
        try { Files.deleteIfExists(dir().resolve(name + ".png")); if (name.equals(activeName)) reset(); return true; }
        catch (IOException e) { return false; }
    }
    public static void select(String name) { activeName = name; activeTexture = null; persist(); }
    public static void reset() { activeName = null; activeTexture = null; persist(); }
    public static String activeName() { load(); return activeName; }
    private static void persist() { NthClient.get().config().root.addProperty("cape", activeName == null ? "" : activeName); NthClient.get().config().save(); }
    private static void load() { if (loaded) return; loaded = true;
        String n = NthClient.get().config().root.has("cape") ? NthClient.get().config().root.get("cape").getAsString() : "";
        activeName = n.isEmpty() ? null : n; }
    public static Identifier activeTexture() {
        load(); if (activeName == null) return null;
        if (activeTexture == null) {
            try (NativeImage img = NativeImage.read(Files.newInputStream(dir().resolve(activeName + ".png")))) {
                activeTexture = MinecraftClient.getInstance().getTextureManager()
                    .registerDynamicTexture("nth_cape_" + activeName, new NativeImageBackedTexture(img));
            } catch (Exception e) { activeName = null; }
        }
        return activeTexture;
    }
    private CapeManager() {}
}
