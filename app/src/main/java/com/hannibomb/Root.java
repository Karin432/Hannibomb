package com.hannibomb;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

/** Root shell adapter reconstructed from the supplied APK's observed command interface. */
final class Root {
    private Root() {}

    static final class Result {
        final int code;
        final String out;
        Result(int code, String out) { this.code = code; this.out = out == null ? "" : out; }
    }

    static Result exec(String command, long timeoutMs) {
        return exec(command, timeoutMs, 1024 * 1024);
    }

    /** Bounded root execution. The Wi-Fi config reader may use a larger, explicit cap. */
    static Result exec(String command, long timeoutMs, int maxOutputBytes) {
        Process p = null;
        final int limit = Math.max(1024, Math.min(maxOutputBytes, 9 * 1024 * 1024));
        try {
            final Process process = new ProcessBuilder("su", "-c", command).redirectErrorStream(true).start();
            p = process;
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            Thread reader = new Thread(() -> {
                try (var in = pInput(process)) {
                    byte[] buf = new byte[4096];
                    int n;
                    while ((n = in.read(buf)) != -1) {
                        synchronized (bytes) {
                            if (bytes.size() < limit) bytes.write(buf, 0, Math.min(n, limit - bytes.size()));
                        }
                    }
                } catch (Exception ignored) { }
            }, "HanniBomb-root-output");
            reader.start();
            boolean done = process.waitFor(timeoutMs, TimeUnit.MILLISECONDS);
            if (!done) {
                process.destroyForcibly();
                reader.join(1000);
                return new Result(124, text(bytes) + "\nTIMEOUT");
            }
            reader.join(1500);
            return new Result(process.exitValue(), text(bytes));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            if (p != null) p.destroyForcibly();
            return new Result(130, "INTERRUPTED");
        } catch (Exception e) {
            if (p != null) p.destroyForcibly();
            return new Result(127, e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    /**
     * The app UI does not need an arbitrary `su -c` interface. Only permit commands
     * dispatched to HanniBomb's own fixed module entry points, with plain arguments.
     * No shell operators, substitutions, escapes, redirections or newlines are accepted; complete single-quoted values are data only.
     */
    static boolean isAllowedManagerCommand(String command) {
        if (command == null || command.length() > 8192 || command.indexOf('\n') >= 0 || command.indexOf('\r') >= 0) return false;
        String value = command.trim();
        final String suffix = " </dev/null";
        if (!value.endsWith(suffix)) return false;
        value = value.substring(0, value.length() - suffix.length());
        final String main = "sh /data/adb/modules/hannibomb/system/bin/hannibomb";
        final String lite = "sh /data/adb/modules/hannibomb/system/bin/uplite";
        String tail;
        if (value.equals(main)) tail = "";
        else if (value.startsWith(main + " ")) tail = value.substring(main.length());
        else if (value.equals(lite)) tail = "";
        else if (value.startsWith(lite + " ")) tail = value.substring(lite.length());
        else return false;

        // Tokenize only plain words and complete single-quoted arguments. Shell
        // operators, substitutions, escapes, redirections and embedded quotes
        // are rejected; a quoted argument is inert data, never shell syntax.
        int i = 0;
        while (i < tail.length()) {
            if (tail.charAt(i) != ' ') return false;
            while (i < tail.length() && tail.charAt(i) == ' ') i++;
            if (i >= tail.length()) break;
            if (tail.charAt(i) == '\'') {
                i++;
                int end = tail.indexOf('\'', i);
                if (end < 0) return false;
                for (int j = i; j < end; j++) {
                    char c = tail.charAt(j);
                    if (c < 0x20 || c == 0x7f || c == '\\') return false;
                }
                i = end + 1;
                if (i < tail.length() && tail.charAt(i) != ' ') return false;
            } else {
                int begin = i;
                while (i < tail.length() && tail.charAt(i) != ' ') {
                    char c = tail.charAt(i++);
                    boolean safe = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') ||
                            (c >= '0' && c <= '9') || "_./:=,+@%-".indexOf(c) >= 0;
                    if (!safe) return false;
                }
                if (i == begin) return false;
            }
        }
        return true;
    }

    private static java.io.InputStream pInput(Process p) { return p.getInputStream(); }
    private static String text(ByteArrayOutputStream b) {
        synchronized (b) { return b.toString(StandardCharsets.UTF_8); }
    }

    static boolean hasRoot() {
        Result r = exec("id -u", 8000);
        return r.code == 0 && r.out.trim().equals("0");
    }

    static boolean moduleAvailable() {
        Result r = exec("test -x /data/adb/modules/hannibomb/system/bin/hannibomb && test -f /data/adb/modules/hannibomb/webroot/index.html", 8000);
        return r.code == 0;
    }
}
