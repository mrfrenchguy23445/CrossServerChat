package dev.crossserverchat.common.net;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Minimal length-prefixed codec for the {@code crossserverchat:main} plugin
 * message channel. A companion backend plugin can read/write these payloads.
 *
 * <pre>
 * byte  type
 * int   field count
 * (UTF key, UTF value) * field count
 * </pre>
 */
public final class PluginPayloads {

    public static final byte TYPE_CHAT = 1;
    public static final byte TYPE_JOIN = 2;
    public static final byte TYPE_LEAVE = 3;
    public static final byte TYPE_SWITCH = 4;
    public static final byte TYPE_BROADCAST = 5;
    /** A backend server asking the proxy to broadcast a message. */
    public static final byte TYPE_INJECT = 6;

    private PluginPayloads() {
    }

    public record Decoded(byte type, Map<String, String> fields) {
        public String get(String key) {
            return fields.getOrDefault(key, "");
        }
    }

    public static byte[] encode(byte type, Map<String, String> fields) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream(64);
            DataOutputStream out = new DataOutputStream(bytes);
            out.writeByte(type);
            out.writeInt(fields.size());
            for (Map.Entry<String, String> entry : fields.entrySet()) {
                out.writeUTF(entry.getKey());
                out.writeUTF(entry.getValue() == null ? "" : entry.getValue());
            }
            out.flush();
            return bytes.toByteArray();
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    public static Decoded decode(byte[] data) {
        if (data == null || data.length == 0) {
            return null;
        }
        try {
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(data));
            byte type = in.readByte();
            int count = in.readInt();
            Map<String, String> fields = new LinkedHashMap<>();
            for (int i = 0; i < count; i++) {
                fields.put(in.readUTF(), in.readUTF());
            }
            return new Decoded(type, fields);
        } catch (IOException ex) {
            return null;
        }
    }
}
