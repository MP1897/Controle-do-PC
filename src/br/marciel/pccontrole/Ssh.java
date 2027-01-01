package br.marciel.pccontrole;
import com.jcraft.jsch.*;
import java.io.*;
import java.util.Properties;

public class Ssh {
    public static String hostLine; // chave do host vista na ultima conexao

    public static String run(String host, String user, String pass, byte[] key, String known, String cmd) throws Exception {
        JSch j = new JSch();
        if (key != null) j.addIdentity("app", key, null, null);
        if (known != null) j.setKnownHosts(new ByteArrayInputStream(known.getBytes("UTF-8")));
        Session s = j.getSession(user, host, 22);
        if (pass != null) s.setPassword(pass);
        Properties c = new Properties();
        c.put("StrictHostKeyChecking", known != null ? "yes" : "no");
        c.put("server_host_key", "ecdsa-sha2-nistp256");
        c.put("PreferredAuthentications", key != null ? "publickey" : "password,keyboard-interactive");
        s.setConfig(c);
        s.connect(8000);
        try {
            HostKey h = s.getHostKey();
            hostLine = host + " " + h.getType() + " " + h.getKey() + "\n";
            ChannelExec ch = (ChannelExec) s.openChannel("exec");
            ch.setCommand("bash -s"); // funciona mesmo se o shell do usuario for fish
            ch.setInputStream(new ByteArrayInputStream(("exec 2>&1\n" + cmd + "\n").getBytes("UTF-8")));
            InputStream in = ch.getInputStream();
            ch.connect(8000);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[1024];
            long end = System.currentTimeMillis() + 25000;
            while (System.currentTimeMillis() < end) {
                while (in.available() > 0) { int n = in.read(buf); if (n < 0) break; out.write(buf, 0, n); }
                if (ch.isClosed() && in.available() == 0) break;
                Thread.sleep(50);
            }
            String o = out.toString("UTF-8").trim();
            if (ch.isClosed() && ch.getExitStatus() > 0) throw new IOException(o.length() > 250 ? o.substring(o.length() - 250) : o);
            return o;
        } finally { s.disconnect(); }
    }
}
