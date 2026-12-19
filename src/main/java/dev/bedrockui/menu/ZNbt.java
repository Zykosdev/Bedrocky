package dev.bedrockui.menu;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A small, lossless reader and writer for Minecraft's gzip NBT files (level.dat, data/minecraft/game_rules.dat,
 * players/data/*.dat), for changing a world's settings while it is closed. Every tag keeps its exact type, so a file
 * read and written back is the same file. Before a file is written, a copy is kept next to it (*.orevista-respaldo),
 * and the new file replaces the old one only once it is completely written.
 */
final class ZNbt {
    private ZNbt() {}

    /** One tag: its NBT type id and value (Map for compounds, Tag list for lists, arrays for array tags). */
    static final class Tag {
        byte type; Object value; byte listType;
        Tag(byte type, Object value) { this.type = type; this.value = value; }
        @SuppressWarnings("unchecked") Map<String, Tag> map() { return (Map<String, Tag>) value; }
        @SuppressWarnings("unchecked") List<Tag> list() { return (List<Tag>) value; }
    }

    static Tag read(Path p) throws IOException {
        try (DataInputStream in = new DataInputStream(new java.io.BufferedInputStream(new java.util.zip.GZIPInputStream(Files.newInputStream(p))))) {
            byte t = in.readByte();
            if (t != 10) throw new IOException("not a compound");
            in.readUTF();
            return tag(in, t);
        }
    }

    private static Tag tag(DataInputStream in, byte t) throws IOException {
        switch (t) {
            case 1: return new Tag(t, in.readByte());
            case 2: return new Tag(t, in.readShort());
            case 3: return new Tag(t, in.readInt());
            case 4: return new Tag(t, in.readLong());
            case 5: return new Tag(t, in.readFloat());
            case 6: return new Tag(t, in.readDouble());
            case 7: { byte[] b = new byte[in.readInt()]; in.readFully(b); return new Tag(t, b); }
            case 8: return new Tag(t, in.readUTF());
            case 9: {
                byte et = in.readByte(); int n = in.readInt();
                List<Tag> l = new ArrayList<>(); for (int i = 0; i < n; i++) l.add(tag(in, et));
                Tag r = new Tag(t, l); r.listType = et; return r;
            }
            case 10: {
                Map<String, Tag> m = new LinkedHashMap<>();
                while (true) { byte ct = in.readByte(); if (ct == 0) break; String k = in.readUTF(); m.put(k, tag(in, ct)); }
                return new Tag(t, m);
            }
            case 11: { int[] a = new int[in.readInt()]; for (int i = 0; i < a.length; i++) a[i] = in.readInt(); return new Tag(t, a); }
            case 12: { long[] a = new long[in.readInt()]; for (int i = 0; i < a.length; i++) a[i] = in.readLong(); return new Tag(t, a); }
            default: throw new IOException("bad nbt tag " + t);
        }
    }

    private static void write(DataOutputStream out, Tag t) throws IOException {
        switch (t.type) {
            case 1 -> out.writeByte((Byte) t.value);
            case 2 -> out.writeShort((Short) t.value);
            case 3 -> out.writeInt((Integer) t.value);
            case 4 -> out.writeLong((Long) t.value);
            case 5 -> out.writeFloat((Float) t.value);
            case 6 -> out.writeDouble((Double) t.value);
            case 7 -> { byte[] b = (byte[]) t.value; out.writeInt(b.length); out.write(b); }
            case 8 -> out.writeUTF((String) t.value);
            case 9 -> {
                List<Tag> l = t.list();
                out.writeByte(l.isEmpty() ? t.listType : l.get(0).type);
                out.writeInt(l.size());
                for (Tag e : l) write(out, e);
            }
            case 10 -> {
                for (Map.Entry<String, Tag> e : t.map().entrySet()) { out.writeByte(e.getValue().type); out.writeUTF(e.getKey()); write(out, e.getValue()); }
                out.writeByte(0);
            }
            case 11 -> { int[] a = (int[]) t.value; out.writeInt(a.length); for (int v : a) out.writeInt(v); }
            case 12 -> { long[] a = (long[]) t.value; out.writeInt(a.length); for (long v : a) out.writeLong(v); }
            default -> throw new IOException("bad nbt tag " + t.type);
        }
    }

    /** Writes the file safely: a copy of the old one first, then the new one written beside it and moved into place. */
    static void save(Path p, Tag root) throws IOException {
        if (Files.isRegularFile(p)) Files.copy(p, p.resolveSibling(p.getFileName() + ".orevista-respaldo"), StandardCopyOption.REPLACE_EXISTING);
        Path tmp = p.resolveSibling(p.getFileName() + ".orevista-nuevo");
        try (DataOutputStream out = new DataOutputStream(new java.io.BufferedOutputStream(new java.util.zip.GZIPOutputStream(Files.newOutputStream(tmp))))) {
            out.writeByte(10); out.writeUTF(""); write(out, root);
        }
        try { Files.move(tmp, p, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
        catch (IOException e) { Files.move(tmp, p, StandardCopyOption.REPLACE_EXISTING); }
    }

    /** The compound at a path of keys ("Data", "difficulty_settings"), or null. */
    static Tag at(Tag t, String... keys) {
        for (String k : keys) { if (t == null || t.type != 10) return null; t = t.map().get(k); }
        return t;
    }
}
