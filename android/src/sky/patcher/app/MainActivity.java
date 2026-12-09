package sky.patcher.app;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import android.provider.Settings;
import android.database.Cursor;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.*;

import sky.patcher.ApkPatcher;

import java.io.FileInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.channels.FileChannel;
import java.util.Locale;

/**
 * Pick the No Man's Sky port APK -> patch it -> install Android Sky (streamed straight into Android's installer,
 * so no extra 4 GB file is needed).
 */
public class MainActivity extends Activity {
    static final int PICK = 1;
    static final String INSTALLED = "android.sky.patcher.INSTALLED";

    static final int INK = 0xff4a2030, INK2 = 0xff6e3e4c;
    TextView status, detail;
    ProgressBar bar;
    Button pick, install;
    final Handler ui = new Handler(Looper.getMainLooper());

    // the prepared patch keeps the original APK open while the user chooses what to do
    ParcelFileDescriptor srcFd;
    FileInputStream srcIn;
    ApkPatcher.Prepared prepared;
    volatile boolean busy;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        getWindow().setStatusBarColor(0xfffdc2cc);   // pink, like the top of the background
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        getWindow().setNavigationBarColor(0xffffc9a8);
        FrameLayout root = new FrameLayout(this);

        // peach background with the "Android Sky Patcher" title drawn into it
        ImageView bg = new ImageView(this);
        bg.setImageResource(getResources().getIdentifier("app_bg", "drawable", getPackageName()));
        bg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        root.addView(bg, new FrameLayout.LayoutParams(-1, -1));

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        root.addView(sv, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        int h = getResources().getDisplayMetrics().heightPixels;
        body.setPadding(dp(48), (int) (h * 0.27f), dp(48), dp(16));   // start below the title in the background
        sv.addView(body);

        body.addView(text("Patches the No Man's Sky Android port, version 7.10.4, with bug fixes and save file management.", 17, INK));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(14), 0, 0);
        body.addView(row);
        pick = button("Choose No Man's Sky APK", v -> choose());
        install = button("Patch my APK", v -> install());
        row.addView(column(pick, "Pick your No Man's Sky port APK. It's checked first and never changed."), new LinearLayout.LayoutParams(0, -2, 1f));
        View gap = new View(this);
        row.addView(gap, new LinearLayout.LayoutParams(dp(24), 1));
        row.addView(column(install, "Adds the fixes and installs Android Sky. No extra copy of the game is saved."), new LinearLayout.LayoutParams(0, -2, 1f));
        install.setEnabled(false);

        status = text("Step 1: choose your No Man's Sky port APK.", 17, 0xff8a1f3a);
        status.setTypeface(Typeface.DEFAULT_BOLD);
        status.setPadding(0, dp(16), 0, dp(2));
        body.addView(status);
        detail = text("", 14, INK2);
        body.addView(detail);
        bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(1000);
        bar.setProgressTintList(android.content.res.ColorStateList.valueOf(0xffe870b8));          // title pink
        bar.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(0xfff6c6e2)); // light pink track
        bar.setVisibility(View.INVISIBLE);
        body.addView(bar, new LinearLayout.LayoutParams(-1, dp(18)));

        TextView note = text("Android Sky installs next to the original game as its own app, with its own saves. Use Import/Export Saves "
            + "in Android Sky to bring over your PC saves. After installing you can delete this patcher and the original APK file.\n"
            + "Saves already made in the old app by Wicked are locked inside that app and can't be transferred to Android Sky. "
            + "Only saves from Android Sky or from PC can be transferred.", 13, INK2);
        note.setPadding(0, dp(12), 0, 0);
        body.addView(note);

        // splash: the ship picture for a moment while the app opens
        if (b == null) {
            ImageView splash = new ImageView(this);
            splash.setBackgroundColor(Color.BLACK);
            splash.setImageResource(getResources().getIdentifier("banner", "drawable", getPackageName()));
            splash.setScaleType(ImageView.ScaleType.CENTER_CROP);   // fill the whole screen, centered
            root.addView(splash, new FrameLayout.LayoutParams(-1, -1));
            splash.postDelayed(() -> splash.animate().alpha(0f).setDuration(400).withEndAction(() -> root.removeView(splash)), 1300);
        }

        setContentView(root);
        pick.requestFocus();
        if (b == null) new Thread(this::cleanLeftovers, "cleanup").start();
        handleInstallResult(getIntent());
    }

    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); handleInstallResult(i); }

    @Override protected void onDestroy() { super.onDestroy(); closeSrc(); }

    // ---------------------------------------------------------------- UI helpers

    int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    TextView text(String s, int sp, int color) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(sp); t.setTextColor(color);
        t.setPadding(0, dp(4), 0, dp(4));
        return t;
    }

    LinearLayout column(Button b, String desc) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        b.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        c.addView(b);
        TextView d = text(desc, 14, INK2);
        d.setGravity(Gravity.CENTER_HORIZONTAL);
        c.addView(d);
        return c;
    }

    Button button(String s, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(s); b.setAllCaps(false); b.setTextSize(17);
        // pink buttons with white lettering, the same colors as the title; lighter when selected with the controller, faded when not available yet
        int[][] st = {{-android.R.attr.state_enabled}, {android.R.attr.state_pressed}, {android.R.attr.state_focused}, {}};
        b.setBackgroundTintList(new android.content.res.ColorStateList(st, new int[]{0xfff0bcd8, 0xfff59ad2, 0xfff28fcd, 0xffe870b8}));
        b.setTextColor(new android.content.res.ColorStateList(st, new int[]{0xfffbeef5, 0xffffffff, 0xffffffff, 0xffffffff}));
        b.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(10);
        b.setLayoutParams(lp);
        return b;
    }

    void setStatus(String s, String d) { ui.post(() -> { status.setText(s); detail.setText(d == null ? "" : d); }); }

    void setBusy(boolean on) {
        busy = on;
        ui.post(() -> {
            pick.setEnabled(!on);
            install.setEnabled(!on && prepared != null);
            bar.setVisibility(on ? View.VISIBLE : View.INVISIBLE);
            if (!on && prepared != null) install.requestFocus();
        });
    }

    final ApkPatcher.Log log = new ApkPatcher.Log() {
        long lastUi;
        public void line(String s) { ui.post(() -> detail.setText(s)); }
        public void progress(String stage, long done, long total) {
            long now = System.currentTimeMillis();
            if (now - lastUi < 150 && done < total) return;
            lastUi = now;
            int v = total > 0 ? (int) (done * 1000 / total) : 0;
            String s = String.format(Locale.ROOT, "%s… %.1f of %.1f GB", stage, done / 1e9, total / 1e9);
            ui.post(() -> { bar.setProgress(v); detail.setText(s); });
        }
    };

    void fail(Throwable t) {
        String m = t instanceof ApkPatcher.PatchException ? t.getMessage() : t.getClass().getSimpleName() + ": " + t.getMessage();
        setStatus("Something went wrong.", m);
        setBusy(false);
    }

    // ---------------------------------------------------------------- step 1: choose + check + prepare

    void choose() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        startActivityForResult(i, PICK);
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res != RESULT_OK || data == null || data.getData() == null) return;
        if (req == PICK) prepare(data.getData());
    }

    void closeSrc() {
        try { if (srcIn != null) srcIn.close(); } catch (Exception ignored) {}
        try { if (srcFd != null) srcFd.close(); } catch (Exception ignored) {}
        srcIn = null; srcFd = null; prepared = null;
    }

    String nameOf(Uri u) {
        try (Cursor c = getContentResolver().query(u, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (c != null && c.moveToFirst()) return c.getString(0);
        } catch (Exception ignored) {}
        return u.getLastPathSegment();
    }

    void prepare(Uri u) {
        closeSrc();
        String name = nameOf(u);
        setStatus("Checking " + name + "…", "This reads the whole game once (a few minutes).");
        setBusy(true);
        new Thread(() -> {
            try {
                srcFd = getContentResolver().openFileDescriptor(u, "r");
                srcIn = new FileInputStream(srcFd.getFileDescriptor());
                FileChannel ch = srcIn.getChannel();
                ApkPatcher.Payload payload = n -> getAssets().open("payload/" + n);
                prepared = ApkPatcher.prepare(ch, name, payload, log);
                setStatus("Ready. Step 2: press Patch my APK.", String.format(Locale.ROOT, "Patched APK: %.2f GB", prepared.size() / 1e9));
                setBusy(false);
            } catch (Throwable t) { closeSrc(); fail(t); }
        }, "prepare").start();
    }

    // ---------------------------------------------------------------- step 2a: install straight from the stream

    void install() {
        if (prepared == null || busy) return;
        if (!getPackageManager().canRequestPackageInstalls()) {
            setStatus("Allow this patcher to install apps, then press Patch my APK again.", null);
            startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + getPackageName())));
            return;
        }
        setStatus("Installing Android Sky…", null);
        setBusy(true);
        new Thread(() -> {
            PackageInstaller pi = getPackageManager().getPackageInstaller();
            int id = -1;
            try {
                cleanLeftovers();
                // Android writes the whole new APK before removing the old one, and keeps about 0.5 GB in reserve
                long need = prepared.size() + 600_000_000L;
                android.os.storage.StorageManager sm = getSystemService(android.os.storage.StorageManager.class);
                long have = sm.getAllocatableBytes(android.os.storage.StorageManager.UUID_DEFAULT);
                if (have < need) {
                    setStatus("Not enough free space.", String.format(Locale.ROOT,
                        "Installing needs about %.1f GB free; this device has %.1f GB. Free up %.1f GB and press Patch my APK again.",
                        need / 1e9, have / 1e9, (need - have) / 1e9 + 0.05));
                    setBusy(false);
                    return;
                }
                PackageInstaller.SessionParams sp = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
                sp.setAppPackageName("android.sky");
                sp.setSize(prepared.size());
                id = pi.createSession(sp);
                try (PackageInstaller.Session s = pi.openSession(id)) {
                    try (OutputStream os = s.openWrite("base.apk", 0, prepared.size())) {
                        ApkPatcher.writeStream(prepared, os, log);
                        s.fsync(os);
                    }
                    Intent back = new Intent(this, MainActivity.class).setAction(INSTALLED).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
                    PendingIntent pend = PendingIntent.getActivity(this, id, back, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE);
                    setStatus("Waiting for Android to finish installing…", null);
                    s.commit(pend.getIntentSender());
                }
            } catch (Throwable t) {
                if (id >= 0) try { pi.abandonSession(id); } catch (Exception ignored) {}
                fail(t);
            }
        }, "install").start();
    }

    /** an install that was interrupted (patcher closed mid-way) leaves Android holding up to 4 GB; give that space back */
    void cleanLeftovers() {
        PackageInstaller pi = getPackageManager().getPackageInstaller();
        for (PackageInstaller.SessionInfo si : pi.getMySessions())
            if (!si.isCommitted()) try { pi.abandonSession(si.getSessionId()); } catch (Exception ignored) {}
    }

    void handleInstallResult(Intent i) {
        if (i == null || !INSTALLED.equals(i.getAction())) return;
        int st = i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
        if (st == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            Intent confirm = i.getParcelableExtra(Intent.EXTRA_INTENT);
            if (confirm != null) startActivity(confirm);
            return;
        }
        if (st == PackageInstaller.STATUS_SUCCESS) {
            setStatus("Android Sky is installed!", "You'll find it in your apps with the red icon. You can delete this patcher now.");
        } else {
            String m = i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
            String hint = st == PackageInstaller.STATUS_FAILURE_CONFLICT || st == PackageInstaller.STATUS_FAILURE_INCOMPATIBLE
                ? " An Android Sky signed by someone else may already be installed." : "";
            setStatus("Install didn't finish.", (m == null ? "" : m) + hint);
        }
        setBusy(false);
    }
}
