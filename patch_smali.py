#!/usr/bin/env python3
"""Apply the offline-backend patches to the apktool project. Idempotent."""
import re
import sys

DECODED = sys.argv[1]

HOOK_SIG = (".method protected executeHttpRequest("
            "Lorg/apache/http/client/HttpClient;Lcom/storm8/base/ApiCall;"
            "Ljava/lang/String;Ljava/lang/String;I)Lcom/storm8/base/StormHashMap;")

HOOK_BODY = HOOK_SIG + """
    .locals 1

    invoke-static {p2, p4}, Lcom/nightclub/offline/OfflineServer;->handle(Lcom/storm8/base/ApiCall;Ljava/lang/String;)Lcom/storm8/base/StormHashMap;

    move-result-object v0

    return-object v0
.end method
"""


def patch_api_hook():
    path = DECODED + "/smali/com/storm8/base/StormApiBase.smali"
    src = open(path).read()
    if "OfflineServer" in src:
        print("  hook: already applied")
        return
    start = src.index(HOOK_SIG)
    end = src.index(".end method", start) + len(".end method\n")
    open(path, "w").write(src[:start] + HOOK_BODY + src[end:])
    print("  hook: executeHttpRequest -> OfflineServer.handle")


def patch_logging():
    """v3 holds 0x0 and v4 holds 0x1 in AppConfig.<clinit>; flip the flags we want."""
    path = DECODED + "/smali/com/storm8/app/AppConfig.smali"
    src = open(path).read()
    changed = []
    for flag in ("API_LOGGING", "INFO_LOGGING"):
        off = "sput-boolean v3, Lcom/storm8/app/AppConfig;->%s:Z" % flag
        on = "sput-boolean v4, Lcom/storm8/app/AppConfig;->%s:Z" % flag
        if on in src:
            continue
        if off not in src:
            raise SystemExit("could not find flag %s" % flag)
        src = src.replace(off, on)
        changed.append(flag)
    open(path, "w").write(src)
    print("  logging: " + (", ".join(changed) if changed else "already applied"))


def patch_remove_native_lib():
    """
    The only two native methods in the whole game -- calculateHash and
    calculateHmac -- exist purely to sign outgoing requests to the dead
    TeamLava API. Our offline server ignores that signature entirely, so
    the native lib is dead weight that also happens to be armeabi-only
    (32-bit ARM), which is what makes the APK refuse to install on
    64-bit-only devices. Stub the two methods out and drop the
    loadLibrary() call so the APK becomes pure Dalvik bytecode -- which
    runs on any architecture ART supports.
    """
    path = DECODED + "/smali/com/storm8/base/StormApiBase.smali"
    src = open(path).read()
    if "native calculateHash" not in src:
        print("  native-lib: already applied")
        return

    def stub(signature, params, body):
        old = ".method public static native %s\n.end method\n" % signature
        assert old in src, "missing native method %s" % signature
        new = ".method public static %s\n    .locals 1\n\n%s\n.end method\n" % (signature, body)
        return old, new

    old, new = stub(
        "calculateHash(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;",
        4, '    const-string v0, ""\n\n    return-object v0')
    src = src.replace(old, new)

    old, new = stub(
        "calculateHmac(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;",
        2, '    const-string v0, ""\n\n    return-object v0')
    src = src.replace(old, new)
    open(path, "w").write(src)

    path = DECODED + "/smali/com/storm8/dolphin/AppBase.smali"
    src = open(path).read()
    old = ('    const-string v0, "s8"\n\n'
           '    invoke-static {v0}, Ljava/lang/System;->loadLibrary(Ljava/lang/String;)V\n')
    assert old in src, "loadLibrary call site not found"
    src = src.replace(old, "")
    open(path, "w").write(src)
    print("  native-lib: removed (calculateHash/calculateHmac stubbed, loadLibrary dropped)")


patch_api_hook()
patch_logging()
patch_remove_native_lib()
