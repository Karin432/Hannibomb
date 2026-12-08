package com.hannibomb;

import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.net.wifi.WifiNetworkSuggestion;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Xml;

import org.json.JSONArray;
import org.json.JSONObject;
import org.xmlpull.v1.XmlPullParser;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.StringReader;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

/** Root-backed Wi-Fi inventory with passphrase-encrypted export and user-approved restore. */
final class WifiBackup {
    private static final int ITERATIONS = 210_000;
    private static final int MIN_ITERATIONS = 100_000;
    private static final int MAX_ITERATIONS = 500_000;
    private static final int MAX_FILE_BYTES = 8 * 1024 * 1024;
    private static final int MAX_NETWORKS = 1000;
    private static final byte[] MAGIC = new byte[]{'H','B','W','I','F','I','0','1'};
    private WifiBackup() {}

    static final class RestoreData {
        final ArrayList<WifiNetworkSuggestion> suggestions;
        final int skipped;
        final int total;
        RestoreData(ArrayList<WifiNetworkSuggestion> suggestions, int skipped, int total) {
            this.suggestions = suggestions; this.skipped = skipped; this.total = total;
        }
    }

    /** Public listing intentionally contains no password material. */
    static JSONObject readSavedNetworks() { return readSavedNetworks(false); }

    /** Secrets are returned only for an explicit reveal action or encrypted export path. */
    static JSONObject readSavedNetworksWithSecrets() { return readSavedNetworks(true); }

    /** Return only one selected password record to WebView, never the entire credential list. */
    static JSONObject readSavedNetworkSecret(int index, String expectedSsid) {
        JSONObject result = new JSONObject();
        try {
            if (index < 0 || index >= MAX_NETWORKS || expectedSsid == null || expectedSsid.isEmpty() || expectedSsid.getBytes(StandardCharsets.UTF_8).length > 32)
                throw new IllegalArgumentException("Identitas jaringan tidak valid.");
            JSONObject all = readSavedNetworksWithSecrets();
            if (!all.optBoolean("ok")) throw new IllegalStateException(all.optString("error", "Wi-Fi tidak dapat dibaca."));
            JSONArray networks = all.optJSONArray("networks");
            if (networks == null || index >= networks.length()) throw new IllegalArgumentException("Jaringan tidak ditemukan.");
            JSONObject selected = networks.getJSONObject(index);
            if (!expectedSsid.equals(selected.optString("ssid", "")))
                throw new IllegalStateException("Daftar Wi-Fi berubah. Muat ulang sebelum melihat password.");
            result.put("ok", true).put("network", selected);
        } catch (Exception e) {
            try { result.put("ok", false).put("error", safeMessage(e)); } catch (Exception ignored) { }
        }
        return result;
    }

    private static JSONObject readSavedNetworks(boolean includeSecrets) {
        JSONObject result = new JSONObject();
        try {
            Root.Result root = readWifiConfig();
            if (root.code != 0 || root.out.trim().isEmpty()) {
                result.put("ok", false).put("error", "Konfigurasi Wi-Fi tidak dapat dibaca. Pastikan izin root diberikan; beberapa ROM menyimpan konfigurasi di lokasi berbeda.");
                return result;
            }
            JSONArray networks;
            String body = root.out;
            int marker = body.indexOf("__HB_WIFI_CONFIG__\n");
            if (marker >= 0) body = body.substring(marker + "__HB_WIFI_CONFIG__\n".length());
            if (body.trim().startsWith("<")) networks = parseXmlNetworks(body, includeSecrets);
            else networks = parseSupplicantNetworks(body, includeSecrets);
            result.put("ok", true).put("networks", networks).put("count", networks.length());
        } catch (Exception e) {
            try { result.put("ok", false).put("error", "Gagal membaca profil Wi-Fi: " + safeMessage(e)); }
            catch (Exception ignored) { }
        }
        return result;
    }

    private static Root.Result readWifiConfig() {
        String command = "for f in " +
            "/data/misc/apexdata/com.android.wifi/WifiConfigStore.xml " +
            "/data/misc/wifi/WifiConfigStore.xml " +
            "/data/vendor/wifi/wpa/wpa_supplicant.conf " +
            "/data/misc/wifi/wpa_supplicant.conf; do " +
            "if [ -r \"$f\" ]; then n=$(wc -c < \"$f\" 2>/dev/null); " +
            "[ \"${n:-0}\" -le " + MAX_FILE_BYTES + " ] || exit 3; " +
            "printf '__HB_WIFI_CONFIG__\\n'; cat \"$f\"; exit $?; fi; done; exit 2";
        return Root.exec(command, 20_000L, MAX_FILE_BYTES + 4096);
    }

    private static JSONArray parseXmlNetworks(String xml, boolean includeSecrets) throws Exception {
        XmlPullParser p = Xml.newPullParser();
        p.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false);
        try { p.setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL, false); } catch (Exception ignored) { }
        p.setInput(new StringReader(xml));
        JSONArray out = new JSONArray();
        Map<String,String> current = null;
        int networkDepth = -1;
        int event;
        while ((event = p.next()) != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && "Network".equals(p.getName())) {
                current = new LinkedHashMap<>(); networkDepth = p.getDepth();
            } else if (event == XmlPullParser.START_TAG && current != null &&
                    ("string".equals(p.getName()) || "null".equals(p.getName()))) {
                String name = p.getAttributeValue(null, "name");
                if (name != null && (name.equals("SSID") || name.equals("PreSharedKey") || name.equals("ConfigKey") || name.equals("AllowedKeyMgmt"))) {
                    String value = "null".equals(p.getName()) ? "" : p.nextText();
                    current.put(name, clean(value));
                }
            } else if (event == XmlPullParser.END_TAG && "Network".equals(p.getName()) && current != null && p.getDepth() == networkDepth) {
                addNetwork(out, current.get("SSID"), current.get("PreSharedKey"),
                        current.getOrDefault("ConfigKey", "") + " " + current.getOrDefault("AllowedKeyMgmt", ""), includeSecrets);
                current = null; networkDepth = -1;
                if (out.length() >= MAX_NETWORKS) break;
            }
        }
        return out;
    }

    private static JSONArray parseSupplicantNetworks(String text, boolean includeSecrets) {
        JSONArray out = new JSONArray();
        Matcher blocks = Pattern.compile("(?s)network\\s*=\\s*\\{(.*?)\\}").matcher(text);
        while (blocks.find() && out.length() < MAX_NETWORKS) {
            String block = blocks.group(1);
            String ssid = supplicantValue(block, "ssid");
            String psk = supplicantValue(block, "psk");
            String keyMgmt = supplicantValue(block, "key_mgmt");
            addNetwork(out, ssid, psk, keyMgmt, includeSecrets);
        }
        return out;
    }

    private static String supplicantValue(String block, String name) {
        Matcher m = Pattern.compile("(?m)^\\s*" + Pattern.quote(name) + "\\s*=\\s*(.*?)\\s*$").matcher(block);
        if (!m.find()) return "";
        String value = m.group(1).trim();
        if (value.length() >= 2 && value.charAt(0) == '"' && value.charAt(value.length()-1) == '"')
            return value.substring(1, value.length()-1).replace("\\\"", "\"").replace("\\\\", "\\");
        return value;
    }

    private static void addNetwork(JSONArray out, String rawSsid, String rawPassword, String keyInfo, boolean includeSecrets) {
        String ssid = clean(rawSsid);
        String password = clean(rawPassword);
        if (ssid.isEmpty() || "<unknown ssid>".equalsIgnoreCase(ssid) || out.length() >= MAX_NETWORKS) return;
        String k = keyInfo == null ? "" : keyInfo.toUpperCase(Locale.ROOT);
        String security;
        if (k.contains("EAP") || k.contains("IEEE8021X")) security = "ENTERPRISE";
        else if (k.contains("OWE") || k.contains("WAPI") || k.contains("DPP") || k.contains("SUITE_B")) security = "UNSUPPORTED";
        else if (k.contains("SAE")) security = "WPA3";
        else if (k.contains("WEP")) security = "WEP";
        else if (k.contains("WPA") || (!password.isEmpty() && !"*".equals(password))) security = "WPA2";
        else if (k.isEmpty() || k.contains("NONE")) security = "OPEN";
        else security = "UNSUPPORTED";
        if ("*".equals(password) || "null".equalsIgnoreCase(password)) password = "";
        JSONObject item = new JSONObject();
        try {
            item.put("ssid", ssid).put("security", security).put("hasPassword", !password.isEmpty());
            if (includeSecrets) item.put("password", password);
            out.put(item);
        } catch (Exception ignored) { }
    }

    private static String clean(String value) {
        if (value == null) return "";
        String v = value.trim();
        if (v.length() >= 2 && v.charAt(0) == '"' && v.charAt(v.length()-1) == '"')
            v = v.substring(1, v.length()-1).replace("\\\"", "\"").replace("\\\\", "\\");
        return v;
    }

    static JSONObject createEncryptedBackup(Context context, String passphrase) {
        JSONObject result = new JSONObject();
        Uri uri = null;
        byte[] keyBytes = null;
        try {
            validatePassphrase(passphrase);
            JSONObject list = readSavedNetworksWithSecrets();
            if (!list.optBoolean("ok")) throw new IllegalStateException(list.optString("error", "Daftar Wi-Fi tidak tersedia."));
            JSONArray networks = list.optJSONArray("networks");
            if (networks == null || networks.length() == 0) throw new IllegalStateException("Tidak ada jaringan tersimpan yang dapat dicadangkan.");
            JSONObject payload = new JSONObject();
            payload.put("format", "HanniBomb Wi-Fi backup").put("formatVersion", 1)
                    .put("createdAt", new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US).format(new Date()))
                    .put("networks", networks);
            byte[] salt = new byte[16], iv = new byte[12];
            SecureRandom random = new SecureRandom(); random.nextBytes(salt); random.nextBytes(iv);
            keyBytes = deriveKey(passphrase, salt, ITERATIONS);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(keyBytes, "AES"), new GCMParameterSpec(128, iv));
            cipher.updateAAD(MAGIC);
            byte[] payloadBytes = payload.toString().getBytes(StandardCharsets.UTF_8);
            byte[] encrypted;
            try { encrypted = cipher.doFinal(payloadBytes); }
            finally { java.util.Arrays.fill(payloadBytes, (byte) 0); }
            ByteBuffer file = ByteBuffer.allocate(MAGIC.length + 4 + salt.length + iv.length + encrypted.length);
            file.put(MAGIC).putInt(ITERATIONS).put(salt).put(iv).put(encrypted);
            String name = "HanniBomb-WiFi-Backup-" + new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(new Date()) + ".hbwifi";
            uri = save(context, name, file.array());
            result.put("ok", true).put("filename", name).put("count", networks.length()).put("uri", uri.toString());
        } catch (Exception e) {
            if (uri != null) try { context.getContentResolver().delete(uri, null, null); } catch (Exception ignored) { }
            try { result.put("ok", false).put("error", safeMessage(e)); } catch (Exception ignored) { }
        } finally { if (keyBytes != null) java.util.Arrays.fill(keyBytes, (byte) 0); }
        return result;
    }

    static RestoreData decryptForRestore(Context context, Uri uri, String passphrase) throws Exception {
        validatePassphrase(passphrase);
        byte[] file = readLimited(context, uri, MAX_FILE_BYTES);
        int head = MAGIC.length + 4 + 16 + 12 + 16;
        if (file.length < head || file.length > MAX_FILE_BYTES) throw new IllegalArgumentException("Ukuran file backup tidak valid.");
        ByteBuffer b = ByteBuffer.wrap(file);
        byte[] magic = new byte[MAGIC.length]; b.get(magic);
        if (!java.util.Arrays.equals(MAGIC, magic)) throw new IllegalArgumentException("Format file bukan backup Wi-Fi HanniBomb.");
        int iterations = b.getInt();
        if (iterations < MIN_ITERATIONS || iterations > MAX_ITERATIONS) throw new IllegalArgumentException("Parameter enkripsi backup tidak valid.");
        byte[] salt = new byte[16], iv = new byte[12], encrypted = new byte[b.remaining() - 28];
        b.get(salt).get(iv).get(encrypted);
        byte[] keyBytes = null;
        byte[] plain;
        try {
            keyBytes = deriveKey(passphrase, salt, iterations);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(keyBytes, "AES"), new GCMParameterSpec(128, iv));
            cipher.updateAAD(MAGIC);
            plain = cipher.doFinal(encrypted);
        } catch (AEADBadTagException e) {
            throw new IllegalArgumentException("Password backup salah atau file telah berubah.");
        } finally { if (keyBytes != null) java.util.Arrays.fill(keyBytes, (byte) 0); }
        JSONObject payload;
        try { payload = new JSONObject(new String(plain, StandardCharsets.UTF_8)); }
        finally { java.util.Arrays.fill(plain, (byte) 0); }
        if (!"HanniBomb Wi-Fi backup".equals(payload.optString("format")) || payload.optInt("formatVersion", -1) != 1)
            throw new IllegalArgumentException("Versi format backup tidak didukung.");
        JSONArray networks = payload.optJSONArray("networks");
        if (networks == null || networks.length() == 0 || networks.length() > MAX_NETWORKS)
            throw new IllegalArgumentException("Daftar jaringan pada backup tidak valid.");
        ArrayList<WifiNetworkSuggestion> suggestions = new ArrayList<>();
        int skipped = 0;
        for (int i = 0; i < networks.length(); i++) {
            JSONObject n = networks.optJSONObject(i);
            if (n == null) { skipped++; continue; }
            String ssid = n.optString("ssid", "");
            String security = n.optString("security", "").toUpperCase(Locale.ROOT);
            String password = n.optString("password", "");
            if (!validSsid(ssid) || hasControl(ssid)) { skipped++; continue; }
            try {
                WifiNetworkSuggestion.Builder builder = new WifiNetworkSuggestion.Builder().setSsid(ssid);
                if ("OPEN".equals(security)) {
                    // No passphrase is required for an open network.
                } else if ("WPA3".equals(security) && Build.VERSION.SDK_INT >= 29 && validPassphrase(password) && !hasControl(password)) {
                    builder.setWpa3Passphrase(password);
                } else if ("WPA2".equals(security) && validPassphrase(password) && !hasControl(password)) {
                    if (password.matches("[0-9A-Fa-f]{64}")) { skipped++; continue; }
                    builder.setWpa2Passphrase(password);
                } else { skipped++; continue; }
                suggestions.add(builder.build());
            } catch (Exception ignored) { skipped++; }
        }
        if (suggestions.isEmpty()) throw new IllegalArgumentException("Tidak ada jaringan personal yang kompatibel untuk dipulihkan. Enterprise/WEP dan format PSK mentah perlu konfigurasi manual.");
        return new RestoreData(suggestions, skipped, networks.length());
    }

    private static byte[] deriveKey(String passphrase, byte[] salt, int iterations) throws Exception {
        PBEKeySpec spec = new PBEKeySpec(passphrase.toCharArray(), salt, iterations, 256);
        try { return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded(); }
        finally { spec.clearPassword(); }
    }

    private static void validatePassphrase(String passphrase) {
        if (passphrase == null || passphrase.length() < 12 || passphrase.length() > 256)
            throw new IllegalArgumentException("Password backup harus 12–256 karakter.");
    }
    private static boolean validPassphrase(String p) { return p != null && p.length() >= 8 && p.length() <= 63; }
    private static boolean validSsid(String s) { return s != null && !s.isEmpty() && s.getBytes(StandardCharsets.UTF_8).length <= 32 && !s.contains("\u0000"); }
    private static boolean hasControl(String s) {
        if (s == null) return true;
        for (int i = 0; i < s.length(); i++) if (Character.isISOControl(s.charAt(i))) return true;
        return false;
    }

    private static byte[] readLimited(Context context, Uri uri, int limit) throws Exception {
        try (InputStream in = context.getContentResolver().openInputStream(uri); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            if (in == null) throw new IllegalStateException("File backup tidak dapat dibuka.");
            byte[] buf = new byte[8192]; int n;
            while ((n = in.read(buf)) != -1) {
                if (out.size() + n > limit) throw new IllegalArgumentException("File backup terlalu besar.");
                out.write(buf, 0, n);
            }
            return out.toByteArray();
        }
    }

    private static Uri save(Context context, String name, byte[] bytes) throws Exception {
        if (Build.VERSION.SDK_INT >= 29) {
            ContentValues v = new ContentValues();
            v.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
            v.put(MediaStore.MediaColumns.MIME_TYPE, "application/vnd.hannibomb.wifi-backup");
            v.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/HanniBomb");
            v.put(MediaStore.MediaColumns.IS_PENDING, 1);
            Uri uri = context.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
            if (uri == null) throw new IllegalStateException("Tidak bisa membuat file di Download/HanniBomb.");
            try {
                try (OutputStream os = context.getContentResolver().openOutputStream(uri, "w")) {
                    if (os == null) throw new IllegalStateException("Tidak bisa menulis file backup.");
                    os.write(bytes); os.flush();
                }
                ContentValues done = new ContentValues(); done.put(MediaStore.MediaColumns.IS_PENDING, 0);
                context.getContentResolver().update(uri, done, null, null);
                return uri;
            } catch (Exception e) {
                try { context.getContentResolver().delete(uri, null, null); } catch (Exception ignored) { }
                throw e;
            }
        }
        File base = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS);
        if (base == null) throw new IllegalStateException("Penyimpanan dokumen aplikasi tidak tersedia.");
        if (!base.exists() && !base.mkdirs()) throw new IllegalStateException("Folder backup tidak bisa dibuat.");
        File target = new File(base, name);
        try (FileOutputStream os = new FileOutputStream(target)) { os.write(bytes); os.flush(); }
        return Uri.fromFile(target);
    }

    private static String safeMessage(Exception e) {
        String m = e.getMessage();
        if (m == null || m.trim().isEmpty()) return e.getClass().getSimpleName();
        String clean = m.replaceAll("[\\r\\n]", " ");
        return clean.substring(0, Math.min(240, clean.length()));
    }
}
