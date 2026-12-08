# HanniBomb network and Wi-Fi backup hardening

Reference: https://github.com/fuckyoustan/PingPimp. The current branch was inspected for the DNS provider catalog and networking approach; the latest published release observed during this work was v12.10.0, while the `main` branch reported a newer development version. The Wi-Fi list/backup concept is documented in PingPimp v5.0. HanniBomb uses its own Android and module implementations rather than copying PingPimp's full app or VPN engine.

## Included

- DNS-over-TLS provider catalog adapted from PingPimp's current `DnsProviders` list.
- Manual DNS and Smart Auto DNS for Wi-Fi/mobile default routes. The module checks the route every 30 seconds and only applies DNS when the route/provider signature changes.
- Private DNS values are verified after writes. HanniBomb stores the original mode/hostname and tracks the exact setting it last applied. Intermediate values are recorded between multi-step settings writes so a rejected second write can be rolled back safely. If the user or ROM changes Private DNS independently, rollback leaves that newer value untouched.
- In Smart Auto mode, VPN/unknown routes release a HanniBomb-owned DNS override and restore the saved system setting rather than imposing a stale Wi-Fi/mobile resolver. Private DNS is a global Android setting, not two simultaneous per-network settings.
- Hostname validation is performed before values reach the root shell. The Android WebView bridge accepts only commands to the fixed HanniBomb module entry points; shell operators, substitutions, redirections, escapes and newlines are rejected. UI operations that previously needed direct shell access now use narrow module actions (`launch_game`, `open_telegram`, and `power_action`) so the allowlist protects the root bridge without removing those app features. The game package, power action, and arguments are separately validated in the module entry point.
- The APK WebView loads only the packaged local manager/gate assets. Remote scripts, remote fonts, mixed content, arbitrary file/content URLs, and new windows are blocked. The Magisk/KernelSU module still exposes its own WebUI through the manager's standard interface.
- Network Boost is deliberately conservative: it optionally selects BBR only when the kernel advertises it, then reads the effective value back before reporting the result. A rejected/unsupported write is reported as unchanged. It does not inflate socket buffers, packet backlog or server-oriented TCP parameters. It restores the previous congestion-control algorithm only while the live value still matches the value HanniBomb applied.
- Wi-Fi Low Latency uses Android Wi-Fi controls and does not globally disable background scanning, roaming or Wi-Fi power management.
- The Android app and Magisk/KernelSU WebUI both support reading saved Wi-Fi profiles, revealing a password only after an explicit action, encrypted `.hbwifi` export, and restore workflows. The initial inventory is metadata-only: the password value is redacted and only a “password stored” flag is exposed. The APK returns one selected credential only after the user taps **Lihat sandi**; full credentials are read for encrypted export only after an explicit backup action. Module WebUI similarly uses the separate `wifi_read_secrets` operation only for reveal/export. Reads are bounded to 8 MiB and up to 1,000 profiles; secrets are not written to logs, module config, or plain-text backup files.
- `.hbwifi` uses PBKDF2-HMAC-SHA256 (210,000 iterations) and AES-256-GCM with a random salt and IV. The format is the same on Android and WebCrypto-enabled module WebUI, so backups are interchangeable.
- APK restore uses Android's `Settings.ACTION_WIFI_ADD_NETWORKS` confirmation flow in batches of at most five suggestions; the system presents the confirmation to the user. Module WebUI restore uses `cmd wifi add-network` with quoted arguments after decryption in memory. The two restore paths keep secrets in memory and clear the JS-side credential fields after completion; no direct writes are made to ROM-owned Wi-Fi database files.

## Wi-Fi restore compatibility

Automatic restore currently supports open, WPA2-PSK and WPA3-PSK networks with compatible passphrases. Enterprise/EAP, WEP, Enhanced Open (OWE), WAPI/DPP/Suite-B, unknown vendor key-management modes and raw 64-hex WPA PSKs are skipped and need to be configured manually. This prevents unsupported secured networks from being misclassified and re-added as open networks. The APK path requires Android 11 or newer for the system add-networks flow. The module path depends on the ROM's `cmd wifi add-network` implementation and permissions; if the command is unavailable or rejected, HanniBomb reports the network as failed instead of modifying `WifiConfigStore.xml` directly.

The parser checks common AOSP paths for `WifiConfigStore.xml` and legacy `wpa_supplicant.conf`. Some vendor ROMs move or encrypt their store differently; inability to read those files is reported, not worked around by weakening SELinux or changing file permissions. The Wi-Fi reader does not change the device's saved network store itself.

## Intentionally not enabled as blanket defaults

PingPimp's VPN-based Wi-Fi + mobile data aggregation (`netmerge`) is not copied: it adds a VPN datapath, CPU/battery use, routing complexity and possible incompatibility with other VPNs. High-impact IRQ, NIC-offload, conntrack, CAKE/fq_codel and per-app firewall controls are not applied as global defaults. They require per-kernel capability checks and device-specific validation; HanniBomb keeps its Magisk/KernelSU feature hooks available without forcing those controls.

## Rollback and diagnostics

- Private DNS: use **Default ROM** to restore the saved Private DNS state. If the live state no longer equals the value HanniBomb applied, the newer external value is preserved.
- Network Boost: turn it off to restore the original congestion-control value, provided another service has not changed it since HanniBomb applied BBR.
- Wi-Fi backup: keep the `.hbwifi` file and backup passphrase in separate places. No backup key is stored in the module configuration.
- Validate DNS using the effective Private DNS mode/hostname and test name resolution, not ping alone. DNS choice can affect lookup latency; it does not reduce ICMP latency or radio packet loss by itself.

## App/module compatibility and scope

- The companion APK and the module retain the stable package/module identities `com.hannibomb` and `hannibomb`. The module uses the standard `/data/adb/modules/hannibomb` mount path shared by Magisk and KernelSU; the build task bundles the companion APK into the All-in-One module ZIP when the APK output is available.
- The APK is the native UI and uses Android APIs for file picking, encrypted backup, and the system network-add confirmation. The Magisk/KernelSU WebUI is the module-native interface and uses the manager's `ksu.exec` bridge for fixed module actions. Neither route runs arbitrary commands supplied by page content.
- Compatibility is capability-based, not a blanket device restriction: unsupported DNS providers, Wi-Fi store paths, shell subcommands, kernel controls, or restore security types report failure/skip rather than weakening SELinux, writing undocumented vendor nodes, or forcing a global setting. This preserves module operation across Magisk/KernelSU while avoiding false success reports.
- Current restore coverage is personal OPEN/WPA2-PSK/WPA3-PSK only. Enterprise/EAP, WEP, unknown vendor encodings and raw 64-hex PSKs require manual reconfiguration. VPN/unknown default routes release the module-owned Private DNS override because Android Private DNS remains a global setting.
