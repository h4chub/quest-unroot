package app.questunroot;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    // Tiramisu goes first so it can't put SukiSU back.
    private static final String[] PKGS = {
            "tir.am.isu", "com.sukisu.nova", "com.sukisu.ultra", "com.resukisu.resukisu"};
    private static final String[] SU = {
            "su", "/system/bin/su", "/system/xbin/su", "/data/adb/ksu/bin/su", "/debug_ramdisk/su"};
    private static final int REQ_DELETE = 7;
    private static final int REQ_SELF = 8;

    private TextView title, body, log;
    private Button primary, secondary;
    private String suPath;
    private Process shell;
    private boolean busy, finished;
    private final ArrayList<String> queue = new ArrayList<>();

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        buildUi();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!busy && !finished) check();
    }

    // ---------- state ----------

    private void check() {
        busy = true;
        show("Checking your headset", "", null, null, null, null);
        new Thread(new Runnable() {
            @Override public void run() {
                final String su = findSu();
                final List<String> found = installed();
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        busy = false;
                        suPath = su;
                        render(found);
                    }
                });
            }
        }).start();
    }

    private void render(final List<String> found) {
        View.OnClickListener recheck = new View.OnClickListener() {
            @Override public void onClick(View v) { check(); }
        };
        if (suPath != null) {
            show("Your headset is rooted",
                    "Found: " + (found.isEmpty() ? "active root, no root apps" : names(found))
                            + ".\n\nThis removes Tiramisu, SukiSU and their leftover files. Your games and saves are not touched.",
                    "Unroot", new View.OnClickListener() {
                        @Override public void onClick(View v) { confirmRoot(); }
                    }, "Check again", recheck);
        } else if (!found.isEmpty() && !has("tir.am.isu")) {
            show("Root is off. Remove what's left",
                    "Found: " + names(found) + ".\n\nNo root needed. Confirm the uninstall, then restart the headset.",
                    "Remove", new View.OnClickListener() {
                        @Override public void onClick(View v) {
                            queue.clear();
                            queue.addAll(found);
                            nextDelete();
                        }
                    }, "Check again", recheck);
        } else if (!found.isEmpty()) {
            final boolean suki = has("com.sukisu.nova");
            show("Root access needed for a full clean",
                    "Found: " + names(found) + ".\n\n"
                            + "1. Open Tiramisu, turn off Root on Boot and every tweak, then press Root.\n"
                            + "2. Open SukiSU Nova and allow Quest Unroot as superuser.\n"
                            + "3. Come back here.\n\n"
                            + "You can also remove just the apps, but leftover files will stay.",
                    suki ? "Open SukiSU Nova" : "Check again",
                    suki ? new View.OnClickListener() {
                        @Override public void onClick(View v) {
                            Intent i = getPackageManager().getLaunchIntentForPackage("com.sukisu.nova");
                            if (i != null) startActivity(i);
                        }
                    } : recheck,
                    "Remove apps only", new View.OnClickListener() {
                        @Override public void onClick(View v) {
                            queue.clear();
                            queue.addAll(found);
                            nextDelete();
                        }
                    });
        } else {
            show("No root apps or root access found",
                    "Tiramisu and SukiSU are not installed and this app can't get root.\n\n"
                            + "If a game still says rooted after a reboot, the headset needs a factory reset.",
                    "Check again", recheck, "Remove this app", new View.OnClickListener() {
                        @Override public void onClick(View v) { requestDelete(getPackageName(), REQ_SELF); }
                    });
        }
    }

    // ---------- with root ----------

    private void confirmRoot() {
        new AlertDialog.Builder(this)
                .setTitle("Unroot this headset?")
                .setMessage("Deletes Tiramisu, SukiSU, all root modules and their files, plus Tiramisu and SukiSU installers in Downloads. This can't be undone.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Unroot", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) { runCleanup(); }
                }).show();
    }

    private void runCleanup() {
        busy = true;
        log.setText("");
        show("Unrooting", "Keep the headset on.", null, null, null, null);
        new Thread(new Runnable() {
            @Override public void run() {
                boolean ended = false;
                boolean failed = false;
                try {
                    shell = new ProcessBuilder(suPath).redirectErrorStream(true).start();
                    OutputStream in = shell.getOutputStream();
                    StringBuilder extra = new StringBuilder("EXTRA='");
                    for (String p : installed()) if (p.matches("[A-Za-z0-9_.]+")) extra.append(p).append(' ');
                    in.write(extra.append("'\n").toString().getBytes("UTF-8"));
                    in.write(asset("cleanup.sh"));
                    in.write('\n');
                    in.flush();
                    BufferedReader r = new BufferedReader(new InputStreamReader(shell.getInputStream(), "UTF-8"));
                    String line;
                    while ((line = r.readLine()) != null) {
                        if (line.startsWith("END|")) { ended = line.equals("END|done"); break; }
                        if (line.startsWith("FAIL|")) { failed = true; append("Failed: " + line.substring(5)); }
                        else if (line.startsWith("OK|")) append(line.substring(3));
                    }
                } catch (IOException e) {
                    append("Error: " + e.getMessage());
                }
                final boolean ok = ended && !failed && installed().isEmpty();
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        busy = false;
                        finished = true;
                        show(ok ? "Files removed. Now reboot" : "Some things didn't delete",
                                ok ? "Root stays in memory until you restart. Don't open your game before that, and don't root again."
                                   : "Check the list below. Reboot, open this app again and see what is left.",
                                "Reboot headset", new View.OnClickListener() {
                                    @Override public void onClick(View v) { reboot(); }
                                }, null, null);
                    }
                });
            }
        }).start();
    }

    private void reboot() {
        body.setText("Rebooting. If nothing happens in 10 seconds, hold the power button and restart.");
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    // Same shell as the cleanup: a new su call would fail by now.
                    OutputStream in = shell.getOutputStream();
                    in.write("svc power reboot || reboot\n".getBytes("UTF-8"));
                    in.flush();
                } catch (Exception ignored) { }
            }
        }).start();
    }

    // ---------- without root ----------

    private void nextDelete() {
        while (!queue.isEmpty()) {
            String p = queue.remove(0);
            if (has(p)) { requestDelete(p, REQ_DELETE); return; }
        }
        busy = false;
        if (installed().isEmpty()) {
            finished = true;
            show("Apps removed. Now reboot",
                    "Hold the power button and restart, then open this app again to check. Leftover files may still be there because this ran without root.",
                    null, null, null, null);
        } else {
            check();
        }
    }

    private void requestDelete(String pkg, int req) {
        busy = true;
        try {
            Intent i = new Intent(Intent.ACTION_UNINSTALL_PACKAGE, Uri.parse("package:" + pkg));
            i.putExtra(Intent.EXTRA_RETURN_RESULT, true);
            startActivityForResult(i, req);
        } catch (RuntimeException e) {
            busy = false;
            queue.clear();
            append("This headset blocked the uninstall window. Remove the apps from Settings instead.");
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_DELETE) nextDelete();
        else busy = false;
    }

    // ---------- helpers ----------

    private String findSu() {
        for (String s : SU) {
            Process p = null;
            try {
                p = new ProcessBuilder(s, "-c", "id -u").redirectErrorStream(true).start();
                p.getOutputStream().close();
                if (!exited(p, 6000)) continue;
                String out = new BufferedReader(new InputStreamReader(p.getInputStream())).readLine();
                if (out != null && out.trim().equals("0")) return s;
            } catch (IOException ignored) {
                // Not there, or this app isn't allowed to use it.
            } catch (InterruptedException e) {
                return null;
            } finally {
                if (p != null) p.destroy();
            }
        }
        return null;
    }

    private static boolean exited(Process p, long ms) throws InterruptedException {
        long end = System.currentTimeMillis() + ms;
        while (System.currentTimeMillis() < end) {
            try {
                p.exitValue();
                return true;
            } catch (IllegalThreadStateException running) {
                Thread.sleep(50);
            }
        }
        return false;
    }

    private boolean has(String pkg) {
        try {
            getPackageManager().getPackageInfo(pkg, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    /** Known packages plus anything whose app name or package says Tiramisu or SukiSU. Tiramisu first. */
    private List<String> installed() {
        ArrayList<String> l = new ArrayList<>();
        for (String p : PKGS) if (has(p)) l.add(p);
        PackageManager pm = getPackageManager();
        for (ApplicationInfo a : pm.getInstalledApplications(0)) {
            if (l.contains(a.packageName) || a.packageName.equals(getPackageName())
                    || (a.flags & ApplicationInfo.FLAG_SYSTEM) != 0) continue;
            String t = (a.packageName + " " + pm.getApplicationLabel(a)).toLowerCase(Locale.ROOT).replace(" ", "");
            if (t.contains("tiramisu")) l.add(0, a.packageName);
            else if (t.contains("sukisu")) l.add(a.packageName);
        }
        return l;
    }

    private String names(List<String> pkgs) {
        PackageManager pm = getPackageManager();
        StringBuilder s = new StringBuilder();
        for (String p : pkgs) {
            String n = p;
            try { n = pm.getApplicationLabel(pm.getApplicationInfo(p, 0)).toString(); }
            catch (PackageManager.NameNotFoundException ignored) { }
            s.append(s.length() > 0 ? ", " : "").append(n);
        }
        return s.toString();
    }

    private byte[] asset(String name) throws IOException {
        InputStream in = getAssets().open(name);
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = in.read(buf)) > 0) o.write(buf, 0, n);
        in.close();
        return o.toByteArray();
    }

    private void append(final String s) {
        runOnUiThread(new Runnable() {
            @Override public void run() { log.append(s + "\n"); }
        });
    }

    // ---------- ui ----------

    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private void buildUi() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(32), dp(48), dp(32), dp(32));

        title = text(28, Color.WHITE);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        body = text(17, 0xFFB0B0B5);
        body.setLineSpacing(0, 1.25f);
        body.setPadding(0, dp(12), 0, dp(28));
        primary = button(true);
        secondary = button(false);
        log = text(15, 0xFF8E8E93);
        log.setLineSpacing(0, 1.3f);
        log.setPadding(0, dp(24), 0, 0);

        col.addView(title);
        col.addView(body);
        col.addView(primary, new LinearLayout.LayoutParams(-1, dp(56)));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, dp(56));
        sp.topMargin = dp(12);
        col.addView(secondary, sp);
        col.addView(log);

        LinearLayout outer = new LinearLayout(this);
        outer.setGravity(Gravity.CENTER_HORIZONTAL);
        int width = Math.min(getResources().getDisplayMetrics().widthPixels, dp(560));
        outer.addView(col, new LinearLayout.LayoutParams(width, ViewGroup.LayoutParams.WRAP_CONTENT));
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Color.BLACK);
        sv.addView(outer);
        setContentView(sv);
    }

    private TextView text(float size, int color) {
        TextView t = new TextView(this);
        t.setTextSize(size);
        t.setTextColor(color);
        return t;
    }

    private Button button(boolean filled) {
        Button b = new Button(this);
        b.setAllCaps(false);
        b.setTextSize(17);
        b.setStateListAnimator(null);
        b.setTextColor(filled ? Color.BLACK : Color.WHITE);
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(16));
        g.setColor(filled ? Color.WHITE : 0xFF1C1C1E);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(filled ? 0x33000000 : 0x33FFFFFF), g, null));
        return b;
    }

    private void show(String t, String bd, String p, View.OnClickListener pc, String s, View.OnClickListener sc) {
        title.setText(t);
        body.setText(bd);
        set(primary, p, pc);
        set(secondary, s, sc);
    }

    private void set(Button b, String t, View.OnClickListener c) {
        b.setVisibility(t == null ? View.GONE : View.VISIBLE);
        b.setText(t);
        b.setOnClickListener(c);
    }
}
