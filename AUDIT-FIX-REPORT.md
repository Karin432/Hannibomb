# HanniBomb 1.2.3 — Full Security & Compatibility Audit Fix

## Scope

This source tree retains both delivery surfaces:

- Android companion application: `com.hannibomb`
- Magisk / KernelSU module: `hannibomb`

The shared module mount path remains `/data/adb/modules/hannibomb`, and the existing `tools/build-termux-all.sh` remains the single Termux build entry point. Module installation is not restricted to one root manager; feature operations are capability-checked at runtime.

## Fixes applied

### Root command boundary

- Android WebView root execution is limited to the fixed HanniBomb module executables (`hannibomb` and `uplite`).
- Shell operators, command substitution, backticks, redirection, control characters, unquoted shell metacharacters, and non-HanniBomb executables are rejected by the Java bridge.
- App actions that previously required direct shell commands use narrow module APIs: `launch_game`, `open_telegram`, and `power_action`.
- Sensitive Wi-Fi inventory/export/reveal operations use native bridge methods in the APK; the module WebUI uses dedicated module commands.

### Wi-Fi data handling

- Initial inventory is redacted metadata only; no passphrase is returned for the list view.
- A single selected password is returned only after an explicit reveal action, and the selected SSID is checked again to detect a changed list before returning the credential.
- Encrypted export is explicit and uses AES-256-GCM with PBKDF2-HMAC-SHA256 (210,000 iterations), random salt and nonce, and authenticated format metadata.
- Restore decrypts in memory and uses Android's system add-networks confirmation flow in the APK, or the Android Wi-Fi shell command in module WebUI. No writes are made directly to ROM-owned Wi-Fi database files.
- OPEN/WPA2/WPA3 classification is explicit. Enterprise/EAP, WEP, OWE, WAPI, DPP, Suite-B and unknown modes are not silently downgraded to an open network. WebUI credential arrays are cleared in `finally` blocks even when export fails; Java key and plaintext byte buffers are zeroed after use where possible.
- Reads and exports are bounded; logs and module settings do not contain saved passwords.

### DNS and network performance

- Smart Auto DNS follows the active default-route interface and handles Wi-Fi, cellular, VPN, and unknown routes without pretending Android can hold two simultaneous Private DNS hostnames.
- The original Private DNS state is saved and restored only if HanniBomb still owns the live override; changes made by the user/ROM are preserved.
- DNS hostnames are validated before reaching the root command path.
- Network Boost only attempts BBR when the kernel advertises it, verifies the effective value, and reports a rejected write as unchanged.
- Socket-buffer, packet-backlog, and server-side TCP queue inflation are not forced on phones. Congestion control is restored only when the active value still matches the HanniBomb value.
- High-impact IRQ, NIC offload, conntrack, traffic shaping, per-app firewall, and VPN aggregation are not blanket-enabled. Their existing module capabilities are retained where present; they are not silently forced as a default.

### Game-event and WebView hardening

- Game-event broadcasts require the per-install 256-bit token and a recent timestamp; comparison is constant-time.
- The APK WebView blocks remote/file/content loads, mixed content, remote scripts/fonts, and arbitrary new windows; it serves packaged local assets only.
- Module and app WebUI source copies are byte-identical.

## Compatibility boundaries

- Magisk and KernelSU retain the same module ID and standard `/data/adb/modules/hannibomb` path.
- APK and module share the same feature backend but have surface-appropriate UI APIs. The APK uses Android system file picker and network confirmation; the module WebUI uses manager root execution.
- Wi-Fi parser supports common AOSP `WifiConfigStore.xml` and legacy `wpa_supplicant.conf` locations. Vendor-specific, encrypted, moved, or SELinux-inaccessible stores may not be readable; the code reports this rather than changing permissions or disabling SELinux.
- Automatic Wi-Fi restore supports OPEN, WPA2-PSK and WPA3-PSK profiles that match platform validation. Enterprise/EAP, WEP, OWE, WAPI, DPP, Suite-B, unknown vendor encodings and raw 64-hex PSKs are skipped for manual setup.
- Module restore depends on the ROM's `cmd wifi add-network` support. APK restore requires Android 11+ and user approval through system settings.
- Private DNS is global Android state, not two independent per-network values. Smart Auto switches the single resolver as the default route changes.

## Validation performed

- All 23 shell regression scripts passed.
- Root bridge allowlist test compiled and passed with JDK 17.
- `Root.java` and `WifiBackup.java` compiled against Android/JSON/XMLPull API stubs with JDK 17.
- `node --check` passed for the extracted inline WebUI scripts.
- Shell syntax checks passed for module shell entry points.
- APK and module WebUI assets compared byte-identical.
- Source ZIP integrity and generated checksum manifest verified.

## Not yet verified on device

This audit environment does not have the Android SDK/NDK, Magisk, KernelSU, or a test handset. Therefore it has not performed a full Gradle APK build, installation, real root-manager WebUI session, Wi-Fi store read against a live ROM, Private DNS route switching, system Wi-Fi restore prompt, or latency/battery benchmarking. Those require Termux/device validation. Passing static/regression tests is not a guarantee of behaviour on every vendor ROM.

## Signing material

No `keystore.properties`, JKS, signing password, Wi-Fi credential, or personal backup is included in this source package. Copy the user's private `keystore.properties` and existing JKS into the local build environment only.
