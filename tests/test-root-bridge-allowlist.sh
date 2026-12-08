#!/system/bin/sh
set -eu
ROOT=$(CDPATH= cd -- "$(dirname "$0")/.." && pwd)
TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT
mkdir -p "$TMP/src/com/hannibomb" "$TMP/classes"
cp "$ROOT/app/src/main/java/com/hannibomb/Root.java" "$TMP/src/com/hannibomb/Root.java"
cat > "$TMP/src/com/hannibomb/RootBridgeTest.java" <<'JAVA'
package com.hannibomb;
public final class RootBridgeTest {
  private static final String MAIN = "sh /data/adb/modules/hannibomb/system/bin/hannibomb";
  private static final String LITE = "sh /data/adb/modules/hannibomb/system/bin/uplite";
  private static void expect(boolean want, String command) {
    boolean got = Root.isAllowedManagerCommand(command);
    if (got != want) throw new AssertionError("expected="+want+" got="+got+" command="+command);
  }
  public static void main(String[] args) {
    expect(true, MAIN+" status </dev/null");
    expect(true, MAIN+" wifi_read_secrets </dev/null");
    expect(true, MAIN+" wifi_restore QUJDRA== wpa2 UGFzc3dvcmQxMjM= </dev/null");
    expect(true, MAIN+" launch_game com.example.game </dev/null");
    expect(true, MAIN+" open_telegram </dev/null");
    expect(true, MAIN+" power_action recovery </dev/null");
    expect(true, MAIN+" spoofapp add com.example.game 'OnePlus Ace 2V' 'OnePlus' 'PHP110' 0 </dev/null");
    expect(true, LITE+" status </dev/null");
    expect(false, MAIN+" status; id </dev/null");
    expect(false, MAIN+" status && id </dev/null");
    expect(false, MAIN+" status | id </dev/null");
    expect(false, MAIN+" status $(id) </dev/null");
    expect(false, MAIN+" status `id` </dev/null");
    expect(false, MAIN+" status > /data/local/tmp/x </dev/null");
    expect(false, "sh /system/bin/sh -c id </dev/null");
    expect(false, MAIN+" status\nid </dev/null");
    expect(false, MAIN+" status");
    System.out.println("PASS: HanniBomb-only root bridge allows app/module manager actions and rejects shell injection");
  }
}
JAVA
javac -source 17 -target 17 -d "$TMP/classes" "$TMP/src/com/hannibomb/Root.java" "$TMP/src/com/hannibomb/RootBridgeTest.java"
java -cp "$TMP/classes" com.hannibomb.RootBridgeTest
