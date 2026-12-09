package sky.patcher;

import java.io.File;

/** command line: java -jar patcher.jar <original.apk> <output.apk> [payload folder] */
public final class Cli {
    public static void main(String[] a) throws Exception {
        if (a.length < 2) { System.err.println("usage: <original No Man's Sky port APK> <output APK> [payload folder]"); System.exit(2); }
        File out = new File(a[1]).getAbsoluteFile();
        ApkPatcher.Payload p = a.length > 2 ? ApkPatcher.dirPayload(new File(a[2])) : ApkPatcher.resourcePayload(Cli.class, "/payload/");
        long t0 = System.currentTimeMillis();
        final int[] last = {-1};
        try {
            ApkPatcher.patch(new File(a[0]), out, p, new ApkPatcher.Log() {
                public void line(String s) { System.out.printf("[%5.1fs] %s%n", (System.currentTimeMillis() - t0) / 1000.0, s); }
                public void progress(String stage, long done, long total) {
                    int pc = total > 0 ? (int) (done * 100 / total) : -1;
                    if (pc / 10 != last[0]) { last[0] = pc / 10; System.out.printf("[%5.1fs] %s %d%%%n", (System.currentTimeMillis() - t0) / 1000.0, stage, pc); }
                }
            });
        } catch (ApkPatcher.PatchException e) {
            System.err.println("Error: " + e.getMessage());
            System.exit(1);
        }
        System.exit(0);
    }
}
