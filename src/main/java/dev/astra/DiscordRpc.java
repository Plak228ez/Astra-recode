package dev.astra;

import com.google.gson.JsonObject;
import net.fabricmc.loader.api.FabricLoader;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

/** Статус Discord «ASTRA CLIENT» через локальный канал Discord (Windows). */
public class DiscordRpc {
    public static volatile String where = "В главном меню";
    private static final long START = System.currentTimeMillis() / 1000;
    private static RandomAccessFile pipe;
    private static String connectedId = "";

    public static void start() {
        Thread t = new Thread(() -> {
            while (true) {
                try {
                    String id = Config.get.discordAppId == null ? "" : Config.get.discordAppId.trim();
                    if (Modules.on("discord") && !id.isEmpty()) {
                        if (pipe == null || !id.equals(connectedId)) connect(id);
                        send(1, activity(true));
                    } else if (pipe != null) {
                        send(1, activity(false));
                        close();
                    }
                } catch (Exception e) {
                    System.err.println("[ASTRA] Discord: " + e.getMessage());
                    close();
                }
                try { Thread.sleep(15000); } catch (InterruptedException e) { return; }
            }
        }, "astra-discord");
        t.setDaemon(true);
        t.start();
    }

    private static void connect(String id) throws IOException {
        close();
        for (int i = 0; i < 10 && pipe == null; i++) {
            try { pipe = new RandomAccessFile("\\\\.\\pipe\\discord-ipc-" + i, "rw"); } catch (IOException ignored) { }
        }
        if (pipe == null) throw new IOException("Discord не запущен");
        JsonObject hello = new JsonObject();
        hello.addProperty("v", 1);
        hello.addProperty("client_id", id);
        send(0, hello);
        connectedId = id;
    }

    private static JsonObject activity(boolean show) {
        JsonObject args = new JsonObject();
        args.addProperty("pid", ProcessHandle.current().pid());
        if (show) {
            String mc = FabricLoader.getInstance().getModContainer("minecraft").get().getMetadata().getVersion().getFriendlyString();
            StringBuilder st = new StringBuilder();
            if (Modules.b("discord", "nick")) st.append(Features.shownName()).append(" | ");
            st.append(mc).append(" | ");
            String ip = Features.server;
            if (Modules.b("discord", "ip") && !ip.isEmpty() && where.equals("На сервере") && !Features.streamer("server")) st.append(ip);
            else st.append(where);
            JsonObject a = new JsonObject(), time = new JsonObject(), img = new JsonObject();
            a.addProperty("details", "Играет в ASTRA CLIENT");
            a.addProperty("state", st.toString());
            time.addProperty("start", START);
            img.addProperty("large_image", "logo");
            img.addProperty("large_text", "ASTRA CLIENT");
            a.add("timestamps", time);
            a.add("assets", img);
            args.add("activity", a);
        }
        JsonObject msg = new JsonObject();
        msg.addProperty("cmd", "SET_ACTIVITY");
        msg.add("args", args);
        msg.addProperty("nonce", UUID.randomUUID().toString());
        return msg;
    }

    private static void send(int op, JsonObject json) throws IOException {
        byte[] data = json.toString().getBytes(StandardCharsets.UTF_8);
        ByteBuffer out = ByteBuffer.allocate(8 + data.length).order(ByteOrder.LITTLE_ENDIAN);
        out.putInt(op).putInt(data.length).put(data);
        pipe.write(out.array());
        byte[] head = new byte[8];
        pipe.readFully(head);
        ByteBuffer in = ByteBuffer.wrap(head).order(ByteOrder.LITTLE_ENDIAN);
        int code = in.getInt();
        pipe.readFully(new byte[in.getInt()]);
        if (code == 2) throw new IOException("Discord закрыл соединение, проверьте Application ID");
    }

    private static void close() {
        try { if (pipe != null) pipe.close(); } catch (IOException ignored) { }
        pipe = null;
        connectedId = "";
    }
}
