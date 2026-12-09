package dev.nth.client.config;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.nth.client.NthClient;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.util.InputUtil;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    public final Path file = FabricLoader.getInstance().getConfigDir().resolve("nthclient.json");
    public JsonObject root = new JsonObject();
    public boolean particles = true;
    public boolean blur = false;
    public float dim = 0.55f;
    public float animSpeed = 1.0f;
    public void load() {
        try { if (Files.exists(file)) root = JsonParser.parseString(Files.readString(file)).getAsJsonObject(); }
        catch (Exception e) { NthClient.LOG.warn("Config load failed, defaults: {}", e.getMessage()); root = new JsonObject(); }
        JsonObject ui = obj(root, "ui");
        particles = bool(ui, "particles", true); blur = bool(ui, "blur", false);
        dim = (float) num(ui, "dim", 0.55); animSpeed = (float) num(ui, "animSpeed", 1.0);
    }
    public void applyUi() {
        JsonObject ui = obj(root, "ui");
        ui.addProperty("particles", particles); ui.addProperty("blur", blur);
        ui.addProperty("dim", dim); ui.addProperty("animSpeed", animSpeed); save();
    }
    public void save() {
        try { Files.createDirectories(file.getParent()); Files.writeString(file, GSON.toJson(root)); }
        catch (IOException e) { NthClient.LOG.warn("Config save failed: {}", e.getMessage()); }
    }
    public JsonObject module(String id) { return obj(obj(root, "modules"), id); }
    public static JsonObject obj(JsonObject p, String k) { if (!p.has(k) || !p.get(k).isJsonObject()) p.add(k, new JsonObject()); return p.getAsJsonObject(k); }
    public static boolean bool(JsonObject o, String k, boolean d) { return o.has(k) ? o.get(k).getAsBoolean() : d; }
    public static double num(JsonObject o, String k, double d) { return o.has(k) ? o.get(k).getAsDouble() : d; }
    public static String str(JsonObject o, String k, String d) { return o.has(k) ? o.get(k).getAsString() : d; }
    public void storeKey(String id, InputUtil.Key key) { module(id).addProperty("key", key.getCode()); save(); }
    public int loadKey(String id, int def) { return (int) num(module(id), "key", def); }
}
