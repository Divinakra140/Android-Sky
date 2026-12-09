package sky.patcher;

import com.android.apksig.ApkSignerEngine;
import com.android.apksig.DefaultApkSignerEngine;
import com.android.apksig.util.DataSource;
import com.android.apksig.util.DataSources;
import com.android.apksig.util.RunnablesExecutor;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.*;
import java.util.zip.CRC32;

/**
 * Turns the No Man's Sky Android port APK into Android Sky.
 *
 * Fast path: the game's 4 GB of entries are never rewritten. The output keeps them byte-for-byte, the few changed files
 * are appended after them, and a new index and signature are written at the end. If the output already exists from an
 * earlier run on the same original APK, only that tail is redone.
 */
public final class ApkPatcher {

    public interface Log {
        void line(String s);
        /** total < 0 means unknown */
        void progress(String stage, long done, long total);
    }

    public interface Payload {
        InputStream open(String name) throws IOException;
    }

    public static final class PatchException extends Exception {
        public PatchException(String m) { super(m); }
    }

    static final String MARK = "android-sky-patcher 1 base=";
    static final int MIN_SDK = 29;

    // ---------------------------------------------------------------- zip structures

    static final class Entry {
        String name;
        int method, flags, time, date;
        long crc, csize, usize, localOff;
        byte[] cdRecord;      // original central directory record (unchanged entries are copied as-is)
        byte[] newData;       // set when this entry is replaced or added
    }

    static final class Zip {
        List<Entry> entries = new ArrayList<>();
        long cdStart, cdSize, baseEnd;   // baseEnd = where the entries' data ends (start of signing block or index)
        byte[] eocdComment = new byte[0];
    }

    static Zip readZip(FileChannel ch) throws IOException, PatchException {
        long len = ch.size();
        int tail = (int) Math.min(len, 65557);
        ByteBuffer t = read(ch, len - tail, tail);
        int eo = -1;
        for (int i = tail - 22; i >= 0; i--) if (t.getInt(i) == 0x06054b50) { eo = i; break; }
        if (eo < 0) throw new PatchException("This file isn't an APK (no zip index found).");
        Zip z = new Zip();
        int n = t.getShort(eo + 10) & 0xffff;
        z.cdSize = t.getInt(eo + 12) & 0xffffffffL;
        z.cdStart = t.getInt(eo + 16) & 0xffffffffL;
        int cl = t.getShort(eo + 20) & 0xffff;
        z.eocdComment = new byte[Math.min(cl, tail - eo - 22)];
        t.position(eo + 22); t.get(z.eocdComment);
        if (n == 0xffff || z.cdStart == 0xffffffffL || z.cdSize == 0xffffffffL)
            throw new PatchException("This APK uses the zip64 format, which this patcher doesn't handle.");
        ByteBuffer cd = read(ch, z.cdStart, (int) z.cdSize);
        int p = 0;
        for (int i = 0; i < n; i++) {
            if (cd.getInt(p) != 0x02014b50) throw new PatchException("The APK's file index is damaged.");
            Entry e = new Entry();
            e.flags = cd.getShort(p + 8) & 0xffff;
            e.method = cd.getShort(p + 10) & 0xffff;
            e.time = cd.getShort(p + 12) & 0xffff;
            e.date = cd.getShort(p + 14) & 0xffff;
            e.crc = cd.getInt(p + 16) & 0xffffffffL;
            e.csize = cd.getInt(p + 20) & 0xffffffffL;
            e.usize = cd.getInt(p + 24) & 0xffffffffL;
            int nl = cd.getShort(p + 28) & 0xffff, xl = cd.getShort(p + 30) & 0xffff, kl = cd.getShort(p + 32) & 0xffff;
            e.localOff = cd.getInt(p + 42) & 0xffffffffL;
            byte[] nm = new byte[nl];
            cd.position(p + 46); cd.get(nm);
            e.name = new String(nm, StandardCharsets.UTF_8);
            int rl = 46 + nl + xl + kl;
            e.cdRecord = new byte[rl];
            cd.position(p); cd.get(e.cdRecord);
            p += rl;
            z.entries.add(e);
        }
        // the entries' data ends where the APK signing block (if any) begins
        z.baseEnd = z.cdStart;
        if (z.cdStart >= 32) {
            ByteBuffer f = read(ch, z.cdStart - 24, 24);
            if (f.getLong(8) == 0x20676953204b5041L && f.getLong(16) == 0x3234206b636f6c42L) {  // "APK Sig Block 42"
                long sz = f.getLong(0);
                z.baseEnd = z.cdStart - sz - 8;
            }
        }
        return z;
    }

    static ByteBuffer read(FileChannel ch, long off, int len) throws IOException {
        ByteBuffer b = ByteBuffer.allocate(len).order(ByteOrder.LITTLE_ENDIAN);
        while (b.hasRemaining()) { if (ch.read(b, off + b.position()) < 0) throw new EOFException(); }
        b.flip();
        return b;
    }

    static byte[] entryData(FileChannel ch, Entry e) throws IOException, PatchException {
        if (e.method != 0) throw new PatchException(e.name + " is compressed; this isn't the expected APK.");
        ByteBuffer h = read(ch, e.localOff, 30);
        if (h.getInt(0) != 0x04034b50) throw new PatchException("The APK is damaged near " + e.name + ".");
        long d = e.localOff + 30 + (h.getShort(26) & 0xffff) + (h.getShort(28) & 0xffff);
        return read(ch, d, (int) e.usize).array();
    }

    // ---------------------------------------------------------------- patch

    /** A patched APK, ready to be written: the original's entry data (read from src as needed) + everything new after it. */
    public static final class Prepared {
        FileChannel src;
        long base;            // bytes of the original kept as-is
        byte[] tail;          // changed/added entries, padding, signing block, index, end record
        String mark;
        public long size() { return base + tail.length; }
    }

    /** Convenience: patch to a file (reuses an earlier output from the same original, so repeat runs are quick). */
    public static void patch(File vanilla, File out, Payload payload, Log log) throws Exception {
        try (RandomAccessFile vr = new RandomAccessFile(vanilla, "r"); FileChannel vc = vr.getChannel()) {
            Prepared p = prepare(vc, vanilla.getName(), payload, log);
            writeFile(p, out, log);
            log.line("Done: " + out.getAbsolutePath());
        }
    }

    public static Prepared prepare(FileChannel vc, String name, Payload payload, Log log) throws Exception {
        List<String[]> recipe = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(payload.open("patch.txt"), StandardCharsets.UTF_8))) {
            for (String l; (l = r.readLine()) != null; ) {
                l = l.trim();
                if (!l.isEmpty() && !l.startsWith("#")) recipe.add(l.split(" "));
            }
        }
        log.line("Reading " + name);
        Zip z = readZip(vc);
        Map<String, Entry> byName = new LinkedHashMap<>();
        for (Entry e : z.entries) byName.put(e.name, e);

        // 1. make sure this is the APK the patch was made for
        Map<String, byte[]> data = new HashMap<>();
        for (String[] c : recipe) if (c[0].equals("VERIFY")) {
            Entry e = byName.get(c[1]);
            if (e == null) throw new PatchException("This isn't the No Man's Sky port APK (" + c[1] + " is missing).");
            byte[] b = entryData(vc, e);
            if (!sha(b).equals(c[2])) {
                if (byName.containsKey("lib/arm64-v8a/libvkprb0.so"))
                    throw new PatchException("This APK is already patched. Pick the original No Man's Sky port APK.");
                throw new PatchException("This isn't the No Man's Sky v7.10.4 port APK this patcher was made for (" + c[1] + " differs).");
            }
            data.put(c[1], b);
        }
        log.line("Original APK recognized");

        // 2. build the changed files in memory
        List<String> added = new ArrayList<>();
        boolean dropSig = false;
        for (String[] c : recipe) {
            switch (c[0]) {
                case "VERIFY": break;
                case "BYTES": {
                    byte[] b = data.get(c[1]); int off = Integer.parseInt(c[2], 16);
                    byte[] was = hex(c[3]), now = hex(c[4]);
                    for (int i = 0; i < was.length; i++)
                        if (b[off + i] != was[i]) throw new PatchException("Unexpected bytes in " + c[1] + " at " + c[2] + ".");
                    System.arraycopy(now, 0, b, off, now.length);
                    break;
                }
                case "APPEND": {
                    byte[] b = data.get(c[1]), t = readAll(payload.open(c[2]));
                    byte[] nb = Arrays.copyOf(b, b.length + t.length);
                    System.arraycopy(t, 0, nb, b.length, t.length);
                    data.put(c[1], nb);
                    break;
                }
                case "CODE":
                    log.line("Updating game code");
                    data.put(c[1], Dex.patch(data.get(c[1])));
                    break;
                case "EXPECT": {
                    String h = sha(data.get(c[1]));
                    if (!h.equals(c[2])) throw new PatchException("Patching " + c[1] + " gave an unexpected result (" + h.substring(0, 12) + ").");
                    break;
                }
                case "REPLACE":
                    if (!byName.containsKey(c[1])) throw new PatchException(c[1] + " is missing from the APK.");
                    data.put(c[1], readAll(payload.open(c[2])));
                    break;
                case "ADD":
                    data.put(c[1], readAll(payload.open(c[2])));
                    if (!byName.containsKey(c[1])) added.add(c[1]);
                    break;
                case "DROPSIG": dropSig = true; break;
                default: throw new PatchException("Unknown patch step " + c[0]);
            }
        }
        log.line("Changes prepared");

        // 3. layout: the original's entry data, then changed entries + signature + new index
        List<Entry> outEntries = new ArrayList<>();
        List<Entry> fresh = new ArrayList<>();
        for (Entry e : z.entries) {
            if (dropSig && e.name.startsWith("META-INF/")) continue;
            byte[] nd = data.get(e.name);
            if (nd != null && !Arrays.equals(nd, entryDataOrNull(vc, e))) {
                Entry ne = newEntry(e.name, nd); outEntries.add(ne); fresh.add(ne);
            } else outEntries.add(e);
        }
        for (String a : added) { Entry ne = newEntry(a, data.get(a)); outEntries.add(ne); fresh.add(ne); }

        Prepared p = new Prepared();
        p.src = vc;
        p.base = z.baseEnd;
        p.mark = MARK + p.base + " src=" + sha(readCd(vc, z)).substring(0, 16);
        ByteArrayOutputStream tail = new ByteArrayOutputStream();
        for (Entry e : fresh) writeLocal(tail, p.base, e);
        byte[] entries = tail.toByteArray();
        long cdOff = p.base + entries.length;
        ByteArrayOutputStream cd = new ByteArrayOutputStream();
        for (Entry e : outEntries) cd.write(e.cdRecord != null ? e.cdRecord : cdRecord(e));
        byte[] cdb = cd.toByteArray();
        byte[] comment = p.mark.getBytes(StandardCharsets.US_ASCII);

        log.line("Signing (reads the whole game once)");
        DataSource before = new com.android.apksig.internal.util.ChainedDataSource(
            DataSources.asDataSource(vc, 0, p.base), DataSources.asDataSource(ByteBuffer.wrap(entries)));
        Counting cnt = new Counting(before, log);
        byte[][] sig = sign(cnt, cdb, eocd(outEntries.size(), cdb.length, cdOff, comment), payload);
        log.line(String.format(Locale.ROOT, "Signed (%.1f GB read)", cnt.fed.get() / 1e9));
        long cdFinal = cdOff + sig[0].length + sig[1].length;
        tail.write(sig[0]);
        tail.write(sig[1]);
        tail.write(cdb);
        ByteBuffer end = eocd(outEntries.size(), cdb.length, cdFinal, comment);
        tail.write(end.array(), 0, end.limit());
        p.tail = tail.toByteArray();
        return p;
    }

    /** Write to a file. An earlier output from the same original is reused: only its tail is rewritten. */
    public static void writeFile(Prepared p, File out, Log log) throws IOException {
        try (RandomAccessFile or = new RandomAccessFile(out, "rw"); FileChannel oc = or.getChannel()) {
            if (reusable(oc, p.src, p.base, p.mark)) {
                log.line("Reusing the earlier patched copy (only the changed files are rewritten)");
            } else {
                log.line("Copying the game data");
                oc.truncate(0);
                copy(p.src, oc, p.base, log);
            }
            oc.truncate(p.base);
            oc.position(p.base);
            writeFully(oc, ByteBuffer.wrap(p.tail));
            oc.truncate(oc.position());
            oc.force(true);
        }
    }

    /** Stream the whole APK (e.g. straight into Android's installer, no file needed). */
    public static void writeStream(Prepared p, OutputStream os, Log log) throws IOException {
        ByteBuffer b = ByteBuffer.allocate(1 << 20);
        long total = p.size(), done = 0;
        while (done < p.base) {
            b.clear();
            if (p.base - done < b.capacity()) b.limit((int) (p.base - done));
            int n = p.src.read(b, done);
            if (n <= 0) throw new EOFException("original APK ended early");
            os.write(b.array(), 0, n);
            done += n;
            log.progress("Writing", done, total);
        }
        os.write(p.tail);
        log.progress("Writing", total, total);
        os.flush();
    }

    static byte[] entryDataOrNull(FileChannel ch, Entry e) {
        try { return entryData(ch, e); } catch (Exception x) { return null; }
    }

    static byte[] readCd(FileChannel ch, Zip z) throws IOException { return read(ch, z.cdStart, (int) z.cdSize).array(); }

    /** an earlier output from the same original keeps the original's bytes up to base: spot-check them instead of copying 4 GB again */
    static boolean reusable(FileChannel oc, FileChannel vc, long base, String mark) throws IOException {
        long len = oc.size();
        if (len < base + 22) return false;
        int tail = (int) Math.min(len, 65557);
        ByteBuffer t = read(oc, len - tail, tail);
        String s = new String(t.array(), StandardCharsets.ISO_8859_1);
        if (!s.endsWith(mark)) return false;
        int chunk = 65536;
        for (int i = 0; i <= 32; i++) {
            long off = Math.max(0, Math.min(base - chunk, (base / 32) * i));
            if (!read(oc, off, chunk).equals(read(vc, off, chunk))) return false;
        }
        return true;
    }

    static void copy(FileChannel in, FileChannel out, long len, Log log) throws IOException {
        long done = 0, step = 64L << 20;
        while (done < len) {
            long n = in.transferTo(done, Math.min(step, len - done), out.position(done));
            if (n <= 0) throw new IOException("copy stalled");
            done += n;
            log.progress("Copying game data", done, len);
        }
    }

    static Entry newEntry(String name, byte[] d) {
        Entry e = new Entry();
        e.name = name; e.newData = d; e.method = 0; e.flags = 0x0800; e.time = 0; e.date = 0x21;  // 1980-01-01, so output doesn't depend on the clock
        CRC32 c = new CRC32(); c.update(d); e.crc = c.getValue();
        e.csize = e.usize = d.length;
        return e;
    }

    static void writeLocal(ByteArrayOutputStream o, long start, Entry e) throws IOException {
        byte[] nm = e.name.getBytes(StandardCharsets.UTF_8);
        long pos = start + o.size();
        int align = e.name.endsWith(".so") ? 16384 : 4;
        long dataNoPad = pos + 30 + nm.length + 6;                // 6 = alignment extra field header (same as zipalign)
        int pad = (int) ((align - dataNoPad % align) % align);
        ByteBuffer h = ByteBuffer.allocate(30 + nm.length + 6 + pad).order(ByteOrder.LITTLE_ENDIAN);
        h.putInt(0x04034b50).putShort((short) 10).putShort((short) e.flags).putShort((short) 0)
         .putShort((short) e.time).putShort((short) e.date).putInt((int) e.crc).putInt((int) e.csize).putInt((int) e.usize)
         .putShort((short) nm.length).putShort((short) (6 + pad)).put(nm)
         .putShort((short) 0xd935).putShort((short) (2 + pad)).putShort((short) align);
        e.localOff = pos;
        o.write(h.array());
        o.write(e.newData);
    }

    static byte[] cdRecord(Entry e) {
        byte[] nm = e.name.getBytes(StandardCharsets.UTF_8);
        ByteBuffer b = ByteBuffer.allocate(46 + nm.length).order(ByteOrder.LITTLE_ENDIAN);
        b.putInt(0x02014b50).putShort((short) 10).putShort((short) 10).putShort((short) e.flags).putShort((short) 0)
         .putShort((short) e.time).putShort((short) e.date).putInt((int) e.crc).putInt((int) e.csize).putInt((int) e.usize)
         .putShort((short) nm.length).putShort((short) 0).putShort((short) 0).putShort((short) 0).putShort((short) 0)
         .putInt(0).putInt((int) e.localOff).put(nm);
        return b.array();
    }

    static ByteBuffer eocd(int n, long cdSize, long cdOff, byte[] comment) {
        ByteBuffer b = ByteBuffer.allocate(22 + comment.length).order(ByteOrder.LITTLE_ENDIAN);
        b.putInt(0x06054b50).putShort((short) 0).putShort((short) 0).putShort((short) n).putShort((short) n)
         .putInt((int) cdSize).putInt((int) cdOff).putShort((short) comment.length).put(comment);
        b.flip();
        return b;
    }

    static void writeFully(FileChannel ch, ByteBuffer b) throws IOException { while (b.hasRemaining()) ch.write(b); }

    // ---------------------------------------------------------------- signing (one fixed key for every patcher, so updates install over each other)

    static byte[][] sign(DataSource before, byte[] cd, ByteBuffer eocd, Payload payload) throws Exception {
        PrivateKey key = KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(readAll(payload.open("sign.key"))));
        X509Certificate cert = (X509Certificate) CertificateFactory.getInstance("X.509").generateCertificate(payload.open("sign.crt"));
        DefaultApkSignerEngine.SignerConfig sc =
            new DefaultApkSignerEngine.SignerConfig.Builder("CERT", key, Collections.singletonList(cert)).build();
        DefaultApkSignerEngine eng = new DefaultApkSignerEngine.Builder(Collections.singletonList(sc), MIN_SDK)
            .setV1SigningEnabled(false).setV2SigningEnabled(true).setV3SigningEnabled(true)
            .setCreatedBy("Android Sky patcher").build();
        try {
            eng.setExecutor(RunnablesExecutor.MULTI_THREADED);
            ApkSignerEngine.OutputApkSigningBlockRequest2 req =
                eng.outputZipSections2(before, DataSources.asDataSource(ByteBuffer.wrap(cd)), DataSources.asDataSource(eocd.duplicate()));
            byte[] block = req.getApkSigningBlock();
            byte[] pad = new byte[req.getPaddingSizeBeforeApkSigningBlock()];
            req.done();
            eng.outputDone();
            return new byte[][]{pad, block};
        } finally { eng.close(); }
    }

    /** reports signing progress: the signer reads the APK through this */
    static final class Counting implements DataSource {
        final DataSource d; final Log log; final java.util.concurrent.atomic.AtomicLong fed; final long total;
        Counting(DataSource d, Log log) { this(d, log, new java.util.concurrent.atomic.AtomicLong(), d.size()); }
        Counting(DataSource d, Log log, java.util.concurrent.atomic.AtomicLong fed, long total) { this.d = d; this.log = log; this.fed = fed; this.total = total; }
        void add(long n) { long f = fed.addAndGet(n); log.progress("Signing", Math.min(f, total), total); }
        public long size() { return d.size(); }
        public void feed(long off, long size, com.android.apksig.util.DataSink sink) throws IOException { d.feed(off, size, sink); add(size); }
        public ByteBuffer getByteBuffer(long off, int size) throws IOException { ByteBuffer b = d.getByteBuffer(off, size); add(size); return b; }
        public void copyTo(long off, int size, ByteBuffer dest) throws IOException { d.copyTo(off, size, dest); add(size); }
        public DataSource slice(long off, long size) { return new Counting(d.slice(off, size), log, fed, total); }
    }

    // ---------------------------------------------------------------- helpers

    static String sha(byte[] b) throws Exception {
        byte[] d = MessageDigest.getInstance("SHA-256").digest(b);
        StringBuilder s = new StringBuilder();
        for (byte x : d) s.append(String.format("%02x", x & 0xff));
        return s.toString();
    }

    static byte[] hex(String h) {
        byte[] b = new byte[h.length() / 2];
        for (int i = 0; i < b.length; i++) b[i] = (byte) Integer.parseInt(h.substring(2 * i, 2 * i + 2), 16);
        return b;
    }

    static byte[] readAll(InputStream in) throws IOException {
        try (InputStream i = in) {
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            byte[] b = new byte[65536];
            for (int n; (n = i.read(b)) > 0; ) o.write(b, 0, n);
            return o.toByteArray();
        }
    }

    static byte[] readFile(File f) throws IOException { return readAll(new FileInputStream(f)); }

    /** payload stored next to the program (desktop) or inside it (classpath) */
    public static Payload dirPayload(final File dir) {
        return name -> new FileInputStream(new File(dir, name));
    }

    public static Payload resourcePayload(final Class<?> c, final String prefix) {
        return name -> {
            InputStream in = c.getResourceAsStream(prefix + name);
            if (in == null) throw new FileNotFoundException("patch data missing: " + name);
            return in;
        };
    }
}
