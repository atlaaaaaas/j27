package dev.j27.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.j27.J27Mod;
import dev.j27.config.SpeedAnchors.Anchor;
import dev.j27.config.SpeedAnchors.Direction;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class J27Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private J27Config() {}

    public static final class AnchorSet {
        public double crouch = Anchor.CROUCH.defaultValue;
        public double walk = Anchor.WALK.defaultValue;
        public double sprint = Anchor.SPRINT.defaultValue;
        public double max = Anchor.MAX.defaultValue;
    }

    public static final class Data {
        public boolean enabled = true;
        public boolean showBar = true;
        public boolean showTexts = false;
        public boolean showChart = false;
        public double speedOffsetX = J27Mod.DEFAULT_SPEED_OFFSET_X;
        public double speedOffsetY = J27Mod.DEFAULT_SPEED_OFFSET_Y;
        public String chartPosition = ChartPosition.DEFAULT.name();
        public double chartPaddingX = 0;
        public double chartPaddingY = 0;
        public boolean smoothBar = true;
        public int textOpacity = 255;
        public boolean totalVelocity = false;
        public boolean objectiveVelocity = false;
        public boolean relativeToSpeed = true;
        public AnchorSet forwardAnchors = new AnchorSet();
        public AnchorSet backwardAnchors = new AnchorSet();
        public int hideTicksAfterXp = 25;
        public int openKey = J27Mod.openKey;
        public boolean requireRightShift = true;
    }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("j27.json");
    }

    public static Data load() {
        try {
            Path p = path();
            if (Files.exists(p)) {
                Data d = GSON.fromJson(new String(Files.readAllBytes(p), StandardCharsets.UTF_8), Data.class);
                if (d != null) return d;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return new Data();
    }

    public static void apply(Data cfg) {
        J27Mod.enabled = cfg.enabled;
        J27Mod.showBar = cfg.showBar;
        J27Mod.showTexts = cfg.showTexts;
        J27Mod.setShowChart(cfg.showChart);
        J27Mod.speedOffsetX = cfg.speedOffsetX;
        J27Mod.speedOffsetY = cfg.speedOffsetY;
        J27Mod.chartPosition = ChartPosition.byName(cfg.chartPosition);
        J27Mod.chartPaddingX = cfg.chartPaddingX;
        J27Mod.chartPaddingY = cfg.chartPaddingY;
        J27Mod.smoothBar = cfg.smoothBar;
        J27Mod.textOpacity = cfg.textOpacity;
        J27Mod.totalVelocity = cfg.totalVelocity;
        J27Mod.objectiveVelocity = cfg.objectiveVelocity;
        J27Mod.relativeToSpeed = cfg.relativeToSpeed;
        readAnchors(J27Mod.anchors, Direction.FORWARD, cfg.forwardAnchors);
        readAnchors(J27Mod.anchors, Direction.BACKWARD, cfg.backwardAnchors);
        J27Mod.hideTicksAfterXp = cfg.hideTicksAfterXp;
        J27Mod.openKey = cfg.openKey;
        J27Mod.requireRightShift = cfg.requireRightShift;
    }

    private static void readAnchors(SpeedAnchors target, Direction d, AnchorSet values) {
        AnchorSet s = values == null ? new AnchorSet() : values;
        target.set(d, Anchor.CROUCH, s.crouch);
        target.set(d, Anchor.WALK, s.walk);
        target.set(d, Anchor.SPRINT, s.sprint);
        target.set(d, Anchor.MAX, s.max);
    }

    private static AnchorSet writeAnchors(SpeedAnchors source, Direction d) {
        AnchorSet v = new AnchorSet();
        v.crouch = source.get(d, Anchor.CROUCH);
        v.walk = source.get(d, Anchor.WALK);
        v.sprint = source.get(d, Anchor.SPRINT);
        v.max = source.get(d, Anchor.MAX);
        return v;
    }

    public static Data snapshot() {
        Data d = new Data();
        d.enabled = J27Mod.enabled;
        d.showBar = J27Mod.showBar;
        d.showTexts = J27Mod.showTexts;
        d.showChart = J27Mod.showChart;
        d.speedOffsetX = J27Mod.speedOffsetX;
        d.speedOffsetY = J27Mod.speedOffsetY;
        d.chartPosition = J27Mod.chartPosition.name();
        d.chartPaddingX = J27Mod.chartPaddingX;
        d.chartPaddingY = J27Mod.chartPaddingY;
        d.smoothBar = J27Mod.smoothBar;
        d.textOpacity = J27Mod.textOpacity;
        d.totalVelocity = J27Mod.totalVelocity;
        d.objectiveVelocity = J27Mod.objectiveVelocity;
        d.relativeToSpeed = J27Mod.relativeToSpeed;
        d.forwardAnchors = writeAnchors(J27Mod.anchors, Direction.FORWARD);
        d.backwardAnchors = writeAnchors(J27Mod.anchors, Direction.BACKWARD);
        d.hideTicksAfterXp = J27Mod.hideTicksAfterXp;
        d.openKey = J27Mod.openKey;
        d.requireRightShift = J27Mod.requireRightShift;
        return d;
    }

    public static void saveCurrent() {
        try {
            Files.write(path(), GSON.toJson(snapshot()).getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
