package nildo.alicefix;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

/** Little-endian Unreal Engine 3 archive reader / writer (ints, floats, FStrings). */
public final class UBuf {
    // ----------------------------------------------------------- reader
    public static final class In {
        private final ByteBuffer b;
        public In(byte[] d) { b = ByteBuffer.wrap(d).order(ByteOrder.LITTLE_ENDIAN); }
        public int pos() { return b.position(); }
        public int remaining() { return b.remaining(); }
        public int i() { return b.getInt(); }
        public float f() { return b.getFloat(); }
        public int[] ints(int n) { int[] r = new int[n]; for (int k = 0; k < n; k++) r[k] = b.getInt(); return r; }
        public byte[] bytes(int n) { byte[] r = new byte[n]; b.get(r); return r; }
        public String s() {
            int n = b.getInt();
            if (n == 0) return "";
            if (n < 0) {
                byte[] r = bytes(-n * 2);
                return new String(r, 0, r.length - 2, StandardCharsets.UTF_16LE);
            }
            if (n > 4096) throw new IllegalStateException("bad string length " + n + " @" + (b.position() - 4));
            byte[] r = bytes(n);
            return new String(r, 0, n - 1, StandardCharsets.ISO_8859_1);
        }
    }

    // ----------------------------------------------------------- writer
    public static final class Out {
        private final ByteArrayOutputStream o = new ByteArrayOutputStream();
        public Out i(int v) { o.write(v); o.write(v >> 8); o.write(v >> 16); o.write(v >> 24); return this; }
        public Out f(float v) { return i(Float.floatToRawIntBits(v)); }
        public Out ints(int[] v) { for (int x : v) i(x); return this; }
        public Out bytes(byte[] v) { o.write(v, 0, v.length); return this; }
        public Out s(String s) {
            if (s.isEmpty()) return i(0);
            boolean ascii = s.chars().allMatch(c -> c < 256);
            if (ascii) {
                byte[] r = s.getBytes(StandardCharsets.ISO_8859_1);
                i(r.length + 1); bytes(r); o.write(0);
            } else {
                byte[] r = s.getBytes(StandardCharsets.UTF_16LE);
                i(-(s.length() + 1)); bytes(r); o.write(0); o.write(0);
            }
            return this;
        }
        public byte[] toArray() { return o.toByteArray(); }
    }
}
