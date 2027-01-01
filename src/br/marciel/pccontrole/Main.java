package br.marciel.pccontrole;
import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.InputType;
import android.widget.*;
import java.io.*;
import java.net.*;
import com.jcraft.jsch.*;
import android.util.Base64;

public class Main extends Activity {
    private EditText host, user, pass; private TextView status; private Selector screen, mode; private android.view.View link; private LinearLayout box;
    public void onCreate(Bundle b) {
        super.onCreate(b);
        SharedPreferences sp = getSharedPreferences("c", 0);
        box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL);
        int m = dp(20); box.setPadding(m, m, m, m);
        status = new TextView(this); status.setTextSize(16); status.setPadding(0, 0, 0, dp(8));
        status.setText("Primeira vez: preencha tudo e toque em Configurar");
        box.addView(status);
        host = field("IP do PC (ex.: 192.168.0.10)", sp.getString("h", ""), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        user = field("Usu\u00E1rio do PC", sp.getString("u", ""), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
        pass = field("Senha (s\u00F3 para configurar)", "", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        Button setup = new Button(this); setup.setText("Configurar"); box.addView(setup);
        setup.setOnClickListener(new android.view.View.OnClickListener() { public void onClick(android.view.View v) { send("setup"); } });
        add("Desligar", 0xFFE5484D, "poweroff");
        add("Suspender", 0xFFF5A524, "suspend");
        add("Reiniciar", 0xFFF76B15, "reboot");
        mode = selector("Desktop", "Gaming", "desktop", "gaming", 0xFF3E8BFF, 0xFF30A46C);
        link = new android.view.View(this) { // haste que liga a tela ao lado Gaming
            protected void onDraw(android.graphics.Canvas c) {
                android.graphics.Paint p = new android.graphics.Paint(1);
                p.setColor(screen.isEnabled() ? 0xFF30A46C : 0xFF3A414C);
                float x = getWidth() * .75f, u = dp(2);
                c.drawRect(x - u, 0, x + u, getHeight(), p);
            }
        };
        box.addView(link, new LinearLayout.LayoutParams(-1, dp(18)));
        screen = selector("HDMI", "DP", "hdmi", "dp", 0xFF8E6CEF, 0xFF12A5B8);
        ((LinearLayout.LayoutParams) screen.getLayoutParams()).topMargin = 0;
        screen.child = true; screenOn(false);
        ScrollView s = new ScrollView(this); s.setBackgroundColor(0xFF0F1216);
        s.setFitsSystemWindows(true); s.addView(box); setContentView(s);
        checkUpdate();
    }
    private void screenOn(boolean on) { screen.setEnabled(on); screen.invalidate(); link.invalidate(); }
    private Selector selector(String left, String right, String a, String b, int ca, int cb) {
        Selector s = new Selector(this, left, right, a, b, ca, cb, new Selector.Listener() { public void choose(String cmd) { send(cmd); } });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(64)); lp.topMargin = dp(14);
        box.addView(s, lp); return s;
    }
    // consulta o ultimo release no GitHub; se for mais novo, mostra um botao que baixa o APK
    private void checkUpdate() {
        new Thread() { public void run() {
            try {
                HttpURLConnection c = (HttpURLConnection) new java.net.URL("https://api.github.com/repos/MP1897/Controle-do-PC/releases/latest").openConnection();
                c.setConnectTimeout(5000); c.setReadTimeout(8000);
                if (c.getResponseCode() != 200) return;
                String json = new java.util.Scanner(c.getInputStream(), "UTF-8").useDelimiter("\\A").next();
                org.json.JSONObject o = new org.json.JSONObject(json);
                final String tag = o.getString("tag_name");
                final String url = o.getJSONArray("assets").getJSONObject(0).getString("browser_download_url");
                String mine = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
                if (!newer(tag.replace("v", ""), mine)) return;
                runOnUiThread(new Runnable() { public void run() {
                    Button b = new Button(Main.this); b.setText("Atualizar para " + tag); box.addView(b, 0);
                    b.setOnClickListener(new android.view.View.OnClickListener() { public void onClick(android.view.View v) {
                        startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)));
                    } });
                } });
            } catch (Exception e) { } // sem internet: ignora
        } }.start();
    }
    static boolean newer(String a, String b) {
        String[] x = a.split("\\."), y = b.split("\\.");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int m = i < x.length ? Integer.parseInt(x[i]) : 0, n = i < y.length ? Integer.parseInt(y[i]) : 0;
            if (m != n) return m > n;
        }
        return false;
    }
    protected void onResume() { super.onResume(); refresh(); }
    private void refresh() {
        final SharedPreferences sp = getSharedPreferences("c", 0);
        final String key = sp.getString("k", null), h = sp.getString("ch", ""), u = sp.getString("u", "");
        if (key == null) return;
        new Thread() { public void run() {
            String out = "";
            try {
                out = Ssh.run(h, u, null, key.getBytes("UTF-8"), sp.getString("n", null),
                    "export XDG_RUNTIME_DIR=/run/user/$(id -u); systemctl --user is-active -q gamescope-session.target && echo gaming || echo desktop; "
                    + "sed -n 's/^OUTPUT_CONNECTOR=//p' ~/.config/environment.d/zz-gamescope-output.conf 2>/dev/null; true");
            } catch (Exception e) { }
            final String o = out;
            runOnUiThread(new Runnable() { public void run() {
                String[] r = o.split("\n");
                mode.set(r[0].equals("gaming") ? 1 : r[0].equals("desktop") ? 0 : -1);
                screenOn(r[0].equals("gaming"));
                String out = r.length > 1 ? r[1] : "";
                screen.set(out.startsWith("DP") ? 1 : out.startsWith("HDMI") ? 0 : -1);
            } });
        } }.start();
    }
    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
    private EditText field(String hint, String value, int type) {
        EditText e = new EditText(this); e.setHint(hint); e.setInputType(type); e.setText(value); box.addView(e); return e;
    }
    private void add(String label, int color, final String cmd) {
        Slide s = new Slide(this, label, color, new Runnable() { public void run() { send(cmd); } });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(64)); lp.topMargin = dp(14);
        box.addView(s, lp);
    }
    private static String script(String cmd) {
        if (cmd.equals("poweroff") || cmd.equals("suspend") || cmd.equals("reboot")) return "systemctl " + cmd;
        if (cmd.equals("desktop") || cmd.equals("gaming"))
            return "export XDG_RUNTIME_DIR=/run/user/$(id -u); systemd-run --user --collect --wait --pipe -q steamos-session-select "
                + (cmd.equals("desktop") ? "plasma" : "gamescope");
        String k = cmd.equals("hdmi") ? "HDMI-A" : "DP";
        return "export XDG_RUNTIME_DIR=/run/user/$(id -u); n=; for p in /sys/class/drm/card*-" + k + "-*; do [ -e $p ] || continue; "
            + "[ -z \"$n\" ] && n=${p#*-}; grep -qx connected $p/status && { n=${p#*-}; break; }; done; "
            + "[ -n \"$n\" ] || { echo 'Porta " + k + " nao encontrada'; exit 1; }; "
            + "mkdir -p ~/.config/environment.d && echo \"OUTPUT_CONNECTOR=$n,*\" > ~/.config/environment.d/zz-gamescope-output.conf && "
            + "systemctl --user set-environment \"OUTPUT_CONNECTOR=$n,*\" && echo \"$n definida. Abrindo o modo gaming...\" || exit 1; "
            + "if systemctl --user is-active -q gamescope-session.target; then "
            + "pkexec /usr/lib/steamos/steam-set-session gamescope-session.desktop && "
            + "systemd-run --user --collect -q bash -c 'steam -shutdown; systemctl --user stop gamescope-session.target'; "
            + "else systemd-run --user --collect --wait --pipe -q steamos-session-select gamescope; fi";
    }
    private String setup(String h, String u, String pw, SharedPreferences sp) throws Exception {
        if (!u.matches("[a-z_][a-z0-9_-]*")) throw new Exception("Usu\u00E1rio inv\u00E1lido");
        if (pw.length() == 0) throw new Exception("Digite a senha");
        KeyPair kp = KeyPair.genKeyPair(new JSch(), KeyPair.ECDSA, 256);
        ByteArrayOutputStream priv = new ByteArrayOutputStream(), pub = new ByteArrayOutputStream();
        kp.writePrivateKey(priv); kp.writePublicKey(pub, "controle-pc");
        String rule = "polkit.addRule(function(a,s){if(s.user==\"" + u + "\"&&/^org\\.freedesktop\\.login1\\.(power-off|suspend|reboot)(-multiple-sessions)?$/.test(a.id))return polkit.Result.YES;});\n";
        String b64 = Base64.encodeToString(rule.getBytes("UTF-8"), Base64.NO_WRAP);
        Ssh.run(h, u, pw, null, null, "umask 077; mkdir -p ~/.ssh && printf '\\n%s\\n' '" + pub.toString().trim() + "' >> ~/.ssh/authorized_keys && "
            + "printf '%s\\n' '" + pw.replace("'", "'\\''") + "' | sudo -k -S -p '' sh -c 'echo " + b64 + " | base64 -d > /etc/polkit-1/rules.d/49-controle-pc.rules; chmod 644 /etc/polkit-1/rules.d/49-controle-pc.rules'");
        sp.edit().putString("k", priv.toString()).putString("n", Ssh.hostLine).putString("ch", h).apply();
        return "Configurado! Agora \u00E9 s\u00F3 deslizar.";
    }
    private void send(final String cmd) {
        final String h = host.getText().toString().trim(), u = user.getText().toString().trim(), pw = pass.getText().toString();
        final SharedPreferences sp = getSharedPreferences("c", 0);
        sp.edit().putString("h", h).putString("u", u).apply();
        status.setText("Conectando\u2026");
        if (!cmd.equals("setup")) screenOn(false); // volta apos consultar o PC
        new Thread() { public void run() {
            String msg; boolean ok = false;
            try {
                if (cmd.equals("setup")) msg = setup(h, u, pw, sp);
                else {
                    String key = sp.getString("k", null);
                    if (key == null || !h.equals(sp.getString("ch", ""))) throw new Exception("Toque em Configurar primeiro");
                    msg = Ssh.run(h, u, null, key.getBytes("UTF-8"), sp.getString("n", null), script(cmd));
                    if (msg.length() == 0) msg = "Comando enviado";
                }
                ok = true;
            } catch (Exception e) { msg = "Erro: " + e.getMessage(); }
            final String out = msg; final boolean clear = ok && cmd.equals("setup"), done = ok;
            runOnUiThread(new Runnable() { public void run() { status.setText(out); Toast.makeText(Main.this, out, Toast.LENGTH_LONG).show(); if (clear) pass.setText("");
                if (done && !cmd.equals("setup")) status.postDelayed(new Runnable() { public void run() { refresh(); } }, 15000);
                else refresh(); } });
        } }.start();
    }
}
