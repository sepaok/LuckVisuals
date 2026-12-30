package pl.sepaok.luckvisuals.net;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import pl.sepaok.luckvisuals.emote.Emotes;
import pl.sepaok.luckvisuals.module.Module;
import pl.sepaok.luckvisuals.module.Modules;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletionStage;

/**
 * Kontakt z innymi graczami z modem (przez relay na Cloudflare). Koniczynka (domyślnie włączona) wysyła tylko UUID;
 * emotki i kosmetyki wychodzą dopiero po włączeniu „Widoczne u innych" (domyślnie wyłączone).
 */
public final class Sync {
    private Sync() {}

    private static final String RELAY = "wss://luck-relay.sepaok.workers.dev/r/";

    /** Stan innego gracza. n = {plecy, głowa, twarz, ręce, stopy, aura, kolor, kolor2}. */
    public static final class Remote {
        public Emotes.State emote;
        public int[] n = new int[8];
        public boolean coins;
        long seen;
    }

    private static final Map<UUID, Remote> remotes = new HashMap<>(); // tylko wątek gry
    private static HttpClient http;
    private static WebSocket socket;
    private static String room = "";
    private static boolean connecting, sending;
    private static int generation;
    private static long retryAt, sentAt;
    private static String lastSent = "";

    public static Remote get(UUID id) { return Modules.SYNC.on() ? remotes.get(id) : null; }

    public static Map<UUID, Remote> all() { return Modules.SYNC.on() ? remotes : Map.of(); }

    public static boolean hasMod(UUID id) { return remotes.containsKey(id); }

    public static void tick(Minecraft mc) {
        long now = System.currentTimeMillis();
        String want = "";
        if ((Modules.SYNC.on() || Modules.BADGE.on()) && mc.player != null && mc.getCurrentServer() != null) want = hash(mc.getCurrentServer().ip.trim().toLowerCase(Locale.ROOT));
        if (!want.equals(room)) { close(); room = want; retryAt = 0; }
        if (room.isEmpty()) return;
        remotes.values().removeIf(r -> now - r.seen > 70_000);
        if (socket == null) {
            if (!connecting && now >= retryAt) connect(mc);
            return;
        }
        if (socket.isOutputClosed()) { close(); retryAt = now + 15_000; return; }
        send(mc, now);
    }

    private static void close() {
        generation++;
        if (socket != null) socket.abort();
        socket = null;
        connecting = sending = false;
        lastSent = "";
        remotes.clear();
    }

    private static void connect(Minecraft mc) {
        connecting = true;
        int gen = generation;
        if (http == null) http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
        http.newWebSocketBuilder().buildAsync(URI.create(RELAY + room), new Listener(mc, gen))
                .whenComplete((ws, error) -> mc.execute(() -> {
                    if (gen != generation) { if (ws != null) ws.abort(); return; }
                    connecting = false;
                    if (ws != null) socket = ws;
                    else retryAt = System.currentTimeMillis() + 30_000;
                }));
    }

    private static void send(Minecraft mc, long now) {
        Module neon = Modules.NEON;
        JsonObject o = new JsonObject();
        o.addProperty("u", mc.player.getUUID().toString());
        boolean share = Modules.SYNC.on();
        Emotes.State e = share ? Emotes.own() : null;
        o.addProperty("e", e == null ? -1 : e.id());
        o.addProperty("w", e == null ? 0 : e.yaw());
        o.addProperty("x", e == null ? 0 : e.x());
        o.addProperty("y", e == null ? 0 : e.y());
        o.addProperty("z", e == null ? 0 : e.z());
        JsonArray n = new JsonArray();
        // kolor rogów jedzie w wolnych bitach pól „plecy" i „twarz", żeby nie zmieniać serwera
        int horn = neon.m("horn_color").index;
        for (String id : new String[]{"back", "head", "face", "arms", "feet", "aura"}) {
            int extra = id.equals("back") ? (horn % 8) * 8 : id.equals("face") ? (horn / 8) * 4 : 0;
            n.add(share && neon.on() ? neon.m(id).index + extra : 0);
        }
        n.add(share ? neon.m("color").index : 0);
        n.add(!share ? 0 : neon.b("one_color").value ? neon.m("color").index : neon.m("color2").index);
        o.add("n", n);
        o.addProperty("c", share && Modules.COIN_AURA.on() ? 1 : 0);
        String state = o + "|" + (e == null ? 0 : e.start());
        long since = now - sentAt;
        if (sending || since < 300 || (state.equals(lastSent) && since < 25_000)) return;
        o.addProperty("a", e == null ? 0 : now - e.start());
        sending = true;
        sentAt = now;
        lastSent = state;
        int gen = generation;
        socket.sendText(o.toString(), true).whenComplete((ws, error) -> mc.execute(() -> { if (gen == generation) sending = false; }));
    }

    private static void receive(Minecraft mc, String text) {
        try {
            JsonObject o = JsonParser.parseString(text).getAsJsonObject();
            UUID id = UUID.fromString(o.get("u").getAsString());
            if (mc.player != null && id.equals(mc.player.getUUID())) return;
            if (o.has("gone")) { remotes.remove(id); return; }
            if (!remotes.containsKey(id) && remotes.size() >= 100) return;
            Remote r = remotes.computeIfAbsent(id, k -> new Remote());
            r.seen = System.currentTimeMillis();
            JsonArray n = o.getAsJsonArray("n");
            for (int i = 0; i < 8; i++) r.n[i] = Math.max(0, Math.min(63, n.get(i).getAsInt()));
            r.coins = o.get("c").getAsInt() == 1;
            int e = o.get("e").getAsInt();
            if (e < 0 || e >= Emotes.NAMES.length) { r.emote = null; return; }
            r.emote = new Emotes.State(e, System.currentTimeMillis() - o.get("a").getAsLong(),
                    o.get("x").getAsDouble(), o.get("y").getAsDouble(), o.get("z").getAsDouble(), o.get("w").getAsFloat());
        } catch (Exception ignored) {} // zła wiadomość: pomijamy
    }

    private static String hash(String s) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(("luck:" + s).getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) { return ""; }
    }

    private static final class Listener implements WebSocket.Listener {
        private final Minecraft mc;
        private final int gen;
        private final StringBuilder buffer = new StringBuilder();

        Listener(Minecraft mc, int gen) { this.mc = mc; this.gen = gen; }

        @Override
        public CompletionStage<?> onText(WebSocket ws, CharSequence data, boolean last) {
            if (buffer.length() < 2000) buffer.append(data);
            if (last) {
                String text = buffer.toString();
                buffer.setLength(0);
                mc.execute(() -> { if (gen == generation) receive(mc, text); });
            }
            ws.request(1);
            return null;
        }

        private void lost() {
            mc.execute(() -> { if (gen == generation) { close(); retryAt = System.currentTimeMillis() + 15_000; } });
        }

        @Override public CompletionStage<?> onClose(WebSocket ws, int code, String reason) { lost(); return null; }
        @Override public void onError(WebSocket ws, Throwable error) { lost(); }
    }
}
