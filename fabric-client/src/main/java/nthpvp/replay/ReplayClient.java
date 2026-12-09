package nthpvp.replay;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.text.Text;
import net.minecraft.world.World;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;

import java.io.File;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

/** Unattended deterministic Minecraft replay worker. */
public final class ReplayClient implements ClientModInitializer {
    private static JsonArray frames;
    private static int tick;
    private static int ticksPerFrame = 1;
    private static String cameraMode = "spectator";
    private static long lastLog;
    private static final AtomicBoolean hidden = new AtomicBoolean();
    private static Process ffmpeg;
    private static OutputStream ffmpegIn;
    private static ByteBuffer pixels;
    private static int width;
    private static int height;
    private static int outputFrames;
    private static int targetFps;
    private static int repeatCount = 1;
    private static String output;
    private static String encoder;
    private static boolean worldRequested;
    private static int worldWaitTicks;
    private static boolean worldReady;
    private static int warmupTicks;
    private static boolean encoderStarted;
    private static boolean capturePending;
    private static boolean awaitingCapture;
    private static int postRollFrames;
    private static JsonObject currentFrame;
    private static String outcomeLabel = "IN PROGRESS";
    private static String terminationReason = "pending";
    private static int settledTicks;
    private static String connectHost;
    private static int connectPort;
    private static OtherClientPlayerEntity leftEntity;
    private static OtherClientPlayerEntity rightEntity;
    private static KeyBinding openUiKey;
    private static boolean uiPreview;
    private static boolean previewOpened;
    private static int previewTicks;

    @Override
    public void onInitializeClient() {
        uiPreview = Boolean.getBoolean("nthpvp.uiPreview");
        openUiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.nthclient.open_ui", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "category.nthclient"));
        String trace = System.getProperty("nthpvp.trace", "");
        String fps = System.getProperty("nthpvp.fps", "60");
        targetFps = Integer.parseInt(fps);
        cameraMode = System.getProperty("nthpvp.camera", "spectator");
        repeatCount = Math.max(1, Integer.parseInt(System.getProperty("nthpvp.repeat", "1")));
        output = System.getProperty("nthpvp.output", "");
        encoder = System.getProperty("nthpvp.encoder", "libx264");
        connectHost = System.getProperty("nthpvp.connectHost", "127.0.0.1");
        connectPort = Integer.parseInt(System.getProperty("nthpvp.connectPort", "25565"));
        width = Integer.parseInt(System.getProperty("nthpvp.width", "1280"));
        height = Integer.parseInt(System.getProperty("nthpvp.height", "720"));
        ticksPerFrame = Math.max(1, targetFps / 20);
        if (uiPreview) {
            frames = new JsonArray();
            System.out.println("[nthclient-ui] preview mode enabled; no replay trace or server required");
        } else {
            try {
                JsonObject root = JsonParser.parseString(Files.readString(Path.of(trace))).getAsJsonObject();
                frames = root.getAsJsonArray("frames");
                System.out.println("[nthpvp-replay] trace=" + trace + " frames=" + frames.size() + " fps=" + fps);
                System.out.println("[nthpvp-replay] encoder=" + encoder);
            } catch (Exception e) {
                throw new IllegalStateException("Unable to load replay trace: " + trace, e);
            }
        }
        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
        WorldRenderEvents.END.register(context -> {
            if (capturePending && encoderStarted) {
                captureFrame();
                capturePending = false;
                awaitingCapture = false;
            }
        });
        HudRenderCallback.EVENT.register((drawContext, tickDelta) -> drawTelemetry(MinecraftClient.getInstance(), drawContext));
    }

    private void onTick(MinecraftClient client) {
        if (openUiKey != null && openUiKey.wasPressed()) {
            client.setScreen(client.currentScreen instanceof NthHomeScreen ? null : new NthHomeScreen());
            previewOpened = true;
        }
        if (uiPreview) {
            if (!previewOpened) {
                client.setScreen(new NthHomeScreen());
                previewOpened = true;
                previewTicks = 0;
            } else {
                previewTicks++;
                if (previewTicks == 120) {
                    client.setScreen(new NthHomeScreen());
                } else if (previewTicks == 180) {
                    File captureDir = new File(System.getProperty("nthpvp.uiCaptureDir", "Q:\\NTHClient\\artifacts"));
                    captureDir.mkdirs();
                    ScreenshotRecorder.saveScreenshot(captureDir, "nth-ui-framebuffer", client.getFramebuffer(),
                            message -> System.out.println("[nthclient-ui] framebuffer_capture=" + message.getString()));
                }
            }
            return;
        }
        if (!hidden.get() && client.getWindow() != null) {
            GLFW.glfwHideWindow(client.getWindow().getHandle());
            hidden.set(true);
            System.out.println("[nthpvp-replay] GL_VENDOR=" + GL11.glGetString(GL11.GL_VENDOR));
            System.out.println("[nthpvp-replay] GL_RENDERER=" + GL11.glGetString(GL11.GL_RENDERER));
            System.out.println("[nthpvp-replay] GL_VERSION=" + GL11.glGetString(GL11.GL_VERSION));
        }
        if (!worldReady) {
            if (client.world == null) {
                if (++worldWaitTicks > 1200) {
                    throw new IllegalStateException("Native quick-play world did not load within 60 seconds");
                }
                if (worldWaitTicks > 100 && worldWaitTicks % 100 == 0) worldRequested = false;
                if (!worldRequested) {
                    worldRequested = true;
                    System.out.println("[nthpvp-replay] connecting_native_server=" + connectHost + ":" + connectPort);
                    ServerInfo localServer = new ServerInfo("NthPvP Local", connectHost + ":" + connectPort, ServerInfo.ServerType.OTHER);
                    ConnectScreen.connect(null, client, new ServerAddress(connectHost, connectPort), localServer, false, null);
                }
                return;
            }
            buildArena(client);
            worldReady = true;
            warmupTicks = 40;
            client.setScreen(null);
            if (client.player != null) client.setCameraEntity(client.player);
            System.out.println("[nthpvp-replay] world_ready arena=25x25 floor_y=0 combatants=2");
        }
        if (!encoderStarted) {
            client.setScreen(null);
            if (client.player != null) {
                client.setCameraEntity(client.player);
                client.options.setPerspective(Perspective.THIRD_PERSON_BACK);
                client.player.refreshPositionAndAngles(0.0, 4.0, 10.0, 180.0F, 28.0F);
            }
            if (warmupTicks-- > 0) {
                if (++settledTicks == 1 || settledTicks == 20 || settledTicks == 40) {
                    logViewState(client, "settling");
                }
                return;
            }
            startEncoder(targetFps);
            encoderStarted = true;
        }
        if (awaitingCapture) {
            return;
        }
        lockSpectatorCamera(client);
        if (frames == null || tick >= frames.size() * repeatCount) {
            if (postRollFrames <= 0) {
                if ("pending".equals(terminationReason)) {
                    outcomeLabel = "TIMEOUT";
                    terminationReason = "documented trace timeout/max_ticks";
                    postRollFrames = targetFps * 3;
                    System.out.println("[nthpvp-replay] timeout ticks=" + frames.size()
                            + " outcome=" + outcomeLabel + " reason=" + terminationReason);
                } else {
                    finishEncoder();
                    System.out.println("[nthpvp-replay] complete; closing Minecraft outcome="
                            + outcomeLabel + " reason=" + terminationReason);
                    client.scheduleStop();
                    return;
                }
            }
            capturePending = true;
            awaitingCapture = true;
            return;
        }
        applyTraceFrame(frames.get(tick % frames.size()).getAsJsonObject());
        tick++;
        capturePending = true;
        awaitingCapture = true;
        long now = System.currentTimeMillis();
        if (now - lastLog > 1000) {
            System.out.println("[nthpvp-replay] frame=" + tick + "/" + frames.size()
                    + " video_frames=" + outputFrames);
            lastLog = now;
        }
    }

    private static void logViewState(MinecraftClient client, String phase) {
        if (client.world == null) {
            System.out.println("[nthpvp-replay] view=" + phase + " world=null");
            return;
        }
        Entity camera = client.getCameraEntity();
        System.out.println("[nthpvp-replay] view=" + phase
                + " camera=" + (camera == null ? "null" : camera.getX() + "," + camera.getY() + "," + camera.getZ()
                + " yaw=" + camera.getYaw() + " pitch=" + camera.getPitch())
                + " player=" + (client.player == null ? "null" : client.player.getX() + "," + client.player.getY() + "," + client.player.getZ())
                + " left=" + (leftEntity == null ? "null" : leftEntity.getX() + "," + leftEntity.getY() + "," + leftEntity.getZ())
                + " right=" + (rightEntity == null ? "null" : rightEntity.getX() + "," + rightEntity.getY() + "," + rightEntity.getZ()));
    }

    private static void lockSpectatorCamera(MinecraftClient client) {
        if (client.player == null) return;
        double lx = leftEntity == null ? 0.0 : leftEntity.getX();
        double lz = leftEntity == null ? 0.0 : leftEntity.getZ();
        double rx = rightEntity == null ? 0.0 : rightEntity.getX();
        double rz = rightEntity == null ? 0.0 : rightEntity.getZ();
        double midX = (lx + rx) * 0.5;
        double midZ = (lz + rz) * 0.5;
        double camX = "left_side".equals(cameraMode) ? midX - 10.0 : midX;
        double eyeY = 5.0;
        double camY = eyeY - 1.62;
        double camZ = "left_side".equals(cameraMode) ? midZ : midZ + 10.0;
        double targetY = 1.2;
        double dx = midX - camX;
        double dz = midZ - camZ;
        // Minecraft yaw 0 faces +Z and positive yaw turns toward -X.
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float pitch = (float) -Math.toDegrees(Math.atan2(targetY - eyeY, Math.max(1.0, Math.hypot(dx, dz))));
        client.player.refreshPositionAndAngles(camX, camY, camZ, yaw, pitch);
        client.player.setVelocity(Vec3d.ZERO);
        client.player.setInvisible(true);
        client.setCameraEntity(client.player);
        client.options.setPerspective("left_side".equals(cameraMode)
                ? Perspective.FIRST_PERSON : Perspective.THIRD_PERSON_BACK);
    }

    private static void buildArena(MinecraftClient client) {
        ClientWorld world = client.world;
        if (client.player != null) {
            client.player.setPosition(0.0, 4.0, 10.0);
            client.player.setYaw(180.0F);
            client.player.setPitch(18.0F);
        }
        for (int x = -12; x <= 12; x++) {
            for (int z = -12; z <= 12; z++) {
                world.setBlockState(new BlockPos(x, 0, z), Blocks.STONE_BRICKS.getDefaultState());
                if (Math.abs(x) == 12 || Math.abs(z) == 12) {
                    world.setBlockState(new BlockPos(x, 1, z), Blocks.STONE_BRICKS.getDefaultState());
                    world.setBlockState(new BlockPos(x, 2, z), Blocks.STONE_BRICKS.getDefaultState());
                }
                client.worldRenderer.scheduleBlockRender(x, 0, z);
                if (Math.abs(x) == 12 || Math.abs(z) == 12) {
                    client.worldRenderer.scheduleBlockRender(x, 1, z);
                    client.worldRenderer.scheduleBlockRender(x, 2, z);
                }
            }
        }
        leftEntity = createCombatant(client.world, "ReplayLeft", 1001);
        rightEntity = createCombatant(client.world, "ReplayRight", 1002);
        world.addEntity(leftEntity);
        world.addEntity(rightEntity);
    }

    private static OtherClientPlayerEntity createCombatant(ClientWorld world, String name, int id) {
        OtherClientPlayerEntity entity = new OtherClientPlayerEntity(world,
                new GameProfile(UUID.nameUUIDFromBytes(("nthpvp:" + name).getBytes()), name));
        entity.setId(id);
        entity.setStackInHand(Hand.MAIN_HAND, new ItemStack(Items.DIAMOND_SWORD));
        entity.setStackInHand(Hand.OFF_HAND, ItemStack.EMPTY);
        // Match the native audit equipment visually: full diamond armor for both
        // fighters. Combat attributes remain owned by the Rust simulator.
        entity.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
        entity.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
        entity.equipStack(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
        entity.equipStack(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));
        return entity;
    }

    private static void applyTraceFrame(JsonObject frame) {
        if (leftEntity == null || rightEntity == null) return;
        currentFrame = frame;
        JsonArray players = frame.getAsJsonArray("after");
        updateCombatant(leftEntity, players.get(0).getAsJsonArray());
        updateCombatant(rightEntity, players.get(1).getAsJsonArray());
        JsonArray events = frame.getAsJsonArray("events");
        JsonArray actions = frame.getAsJsonArray("actions");
        if (actions != null && actions.size() >= 2) {
            if (actions.get(0).getAsJsonArray().get(4).getAsBoolean()) leftEntity.swingHand(Hand.MAIN_HAND);
            if (actions.get(1).getAsJsonArray().get(4).getAsBoolean()) rightEntity.swingHand(Hand.MAIN_HAND);
        }
        if (events != null && events.size() >= 2) {
            if (events.get(0).getAsJsonObject().get("hit").getAsBoolean()) leftEntity.swingHand(Hand.MAIN_HAND);
            if (events.get(1).getAsJsonObject().get("hit").getAsBoolean()) rightEntity.swingHand(Hand.MAIN_HAND);
        }
        if (frame.get("terminated").getAsBoolean()) {
            float leftHealth = players.get(0).getAsJsonArray().get(8).getAsFloat();
            float rightHealth = players.get(1).getAsJsonArray().get(8).getAsFloat();
            outcomeLabel = leftHealth > 0 && rightHealth <= 0 ? "NEURAL WIN"
                    : rightHealth > 0 && leftHealth <= 0 ? "MEDIUM WIN" : "DRAW";
            terminationReason = (leftHealth <= 0 || rightHealth <= 0) ? "health reached zero" : "terminal draw";
            postRollFrames = targetFps * 3;
            System.out.println("[nthpvp-replay] termination tick=" + frame.get("tick").getAsInt()
                    + " left_health=" + leftHealth + " right_health=" + rightHealth
                    + " outcome=" + outcomeLabel + " reason=" + terminationReason);
        }
    }

    private static void updateCombatant(OtherClientPlayerEntity entity, JsonArray state) {
        double x = state.get(0).getAsDouble();
        double y = state.get(1).getAsDouble() + 1.0;
        double z = state.get(2).getAsDouble();
        float yaw = state.get(6).getAsFloat();
        float pitch = state.get(7).getAsFloat();
        entity.refreshPositionAndAngles(x, y, z, yaw, pitch);
        entity.setVelocity(new Vec3d(state.get(3).getAsDouble(), state.get(4).getAsDouble(), state.get(5).getAsDouble()));
        boolean onGround = state.get(12).getAsFloat() > 0.5F;
        entity.setOnGround(onGround);
        entity.setJumping(!onGround);
        entity.setSprinting(state.get(13).getAsFloat() > 0.5F);
        entity.setHealth(Math.max(0.0F, state.get(8).getAsFloat()));
        entity.setHeadYaw(yaw);
        entity.setBodyYaw(yaw);
        float horizontalSpeed = (float) Math.sqrt(state.get(3).getAsDouble() * state.get(3).getAsDouble()
                + state.get(5).getAsDouble() * state.get(5).getAsDouble());
        float strideDrive = Math.min(1.0F, horizontalSpeed * (entity.isSprinting() ? 10.0F : 8.0F));
        entity.limbAnimator.updateLimbs(strideDrive, 1.5F);
    }

    private static void drawTelemetry(MinecraftClient client, DrawContext drawContext) {
        if (!encoderStarted || currentFrame == null || client.textRenderer == null) return;
        JsonArray players = currentFrame.getAsJsonArray("after");
        JsonArray states = currentFrame.getAsJsonArray("state_after");
        JsonArray actions = currentFrame.getAsJsonArray("actions");
        if (players == null || states == null || actions == null || players.size() < 2 || states.size() < 2) return;
        JsonArray left = players.get(0).getAsJsonArray();
        JsonArray right = players.get(1).getAsJsonArray();
        JsonArray leftState = states.get(0).getAsJsonArray();
        JsonArray rightState = states.get(1).getAsJsonArray();
        int t = currentFrame.get("tick").getAsInt();
        double distance = leftState.get(27).getAsDouble();
        String line1 = String.format("NTHMC PvP | tick %d | sim %.2fs | distance %.2f", t, t / 20.0, distance);
        String line2 = String.format("NEURAL HP %.1f/20 CD %.1f/12.5 action %s", left.get(8).getAsDouble(), leftState.get(32).getAsDouble(), actionText(actions.get(0).getAsJsonArray()));
        String line3 = String.format("MEDIUM HP %.1f/20 CD %.1f/12.5 action %s", right.get(8).getAsDouble(), rightState.get(32).getAsDouble(), actionText(actions.get(1).getAsJsonArray()));
        drawContext.drawText(client.textRenderer, Text.literal(line1), 12, 12, 0xFFFFFF, true);
        drawContext.drawText(client.textRenderer, Text.literal(line2), 12, 28, 0x66CCFF, true);
        drawContext.drawText(client.textRenderer, Text.literal(line3), 12, 44, 0xFF9966, true);
        if (!"IN PROGRESS".equals(outcomeLabel)) {
            drawContext.drawText(client.textRenderer, Text.literal("RESULT: " + outcomeLabel + " | " + terminationReason), 12, 60, 0xFFFF55, true);
        }
    }
    private static String actionText(JsonArray action) {
        if (action == null || action.size() < 7) return "?";
        return String.format("f=%d s=%d j=%s sp=%s atk=%s yaw=%.1f pitch=%.1f",
                action.get(0).getAsInt(), action.get(1).getAsInt(), action.get(2).getAsBoolean(),
                action.get(3).getAsBoolean(), action.get(4).getAsBoolean(), action.get(5).getAsDouble(), action.get(6).getAsDouble());
    }
    private static void startEncoder(int fps) {
        if (output.isBlank()) throw new IllegalStateException("nthpvp.output is required");
        try {
            String ff = System.getProperty("nthpvp.ffmpeg", "ffmpeg");
            List<String> args = new ArrayList<>(List.of(ff, "-y", "-loglevel", "error", "-f", "rawvideo",
                    "-pix_fmt", "rgba", "-s", width + "x" + height, "-r", String.valueOf(fps), "-i", "-",
                    "-vf", "vflip", "-c:v", encoder, "-pix_fmt", "yuv420p", "-movflags", "+faststart", output));
            ffmpeg = new ProcessBuilder(args).redirectError(ProcessBuilder.Redirect.INHERIT).start();
            ffmpegIn = ffmpeg.getOutputStream();
            pixels = ByteBuffer.allocateDirect(width * height * 4);
            System.out.println("[nthpvp-replay] ffmpeg_started output=" + output);
        } catch (Exception e) {
            throw new IllegalStateException("Unable to start FFmpeg", e);
        }
    }

    private static void captureFrame() {
        if (ffmpegIn == null) return;
        try {
            pixels.clear();
            GL11.glReadPixels(0, 0, width, height, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixels);
            int copies = Math.max(1, ticksPerFrame);
            int written = 0;
            for (int i = 0; i < copies; i++) {
                pixels.rewind();
                byte[] frame = new byte[pixels.remaining()];
                pixels.get(frame);
                ffmpegIn.write(frame);
                outputFrames++;
                written++;
            }
            if (postRollFrames > 0 && tick >= frames.size() * repeatCount) {
                postRollFrames = Math.max(0, postRollFrames - written);
            }
        } catch (Exception e) {
            throw new IllegalStateException("Framebuffer capture failed at frame " + outputFrames, e);
        }
    }

    private static void finishEncoder() {
        if (ffmpegIn == null) return;
        try {
            ffmpegIn.close();
            int code = ffmpeg.waitFor();
            System.out.println("[nthpvp-replay] ffmpeg_finished frames=" + outputFrames + " exit=" + code);
            if (code != 0) throw new IllegalStateException("FFmpeg exited with code " + code);
        } catch (Exception e) {
            throw new IllegalStateException("Unable to finish FFmpeg", e);
        } finally {
            ffmpegIn = null;
            ffmpeg = null;
        }
    }
}
