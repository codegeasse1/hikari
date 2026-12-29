# ---------------------------------------------------------------------------
# Hikari — release shrinking rules.
#
# Read this before changing anything in here.
#
# Hikari is a HOST: its job is to load code that the user installs later.
#
#   - CloudStream plugins  (plugin APKs / `.jar`s, compiled against the
#     `com.lagradost.cloudstream3.*` API shipped in app/libs/cloudstream3.jar)
#   - Aniyomi / Mihon extensions (`*.ext` APKs, compiled against the
#     `eu.kanade.tachiyomi.*` API vendored in this module's own source tree)
#   - Hikari's own `.hiki` plugins (compiled against `com.hikari.ext.*`)
#   - Nuvio / SkyStream providers, which run JavaScript in an embedded engine
#     and call back into Java by NAME
#
# None of that code is in this APK. It arrives later, and every reference it
# makes to a class we ship is a *string* inside somebody else's bytecode — a
# reference R8 cannot see. So R8 cannot know which of our classes they need.
# That gives the two rules this whole file is built on:
#
#   1. `-dontobfuscate` — nothing is ever renamed. A name we change is a name
#      their bytecode still asks for, which is the classic way a plugin host
#      breaks on its own release build. (Aniyomi — the most widely used
#      extension host there is — ships exactly this combination: shrink, but
#      never obfuscate.)
#   2. Every API a plugin or an extension can touch is kept WHOLE (`{ *; }`),
#      not just its public members: external bytecode calls members we never
#      call ourselves, and those are precisely the members R8 would drop.
#
# What is still shrunk, and where the saving comes from: everything nothing
# outside this APK can reach — Compose and the rest of our own UI stack,
# media3's unused internals, our own unreachable code — plus unused resources.
#
# If shrinking ever breaks a plugin or an extension, the fix is a *kept
# namespace* below, not a flag: add the package the plugin is complaining
# about, and re-test. And if it ever has to be turned off entirely, it is two
# lines in app/build.gradle.kts (isMinifyEnabled / isShrinkResources).
# ---------------------------------------------------------------------------

# Never rename anything (see above).
-dontobfuscate

# Work around Kotlin 2.4.21 + R8 8.10.x bytecode optimizer register-coalescing bug
# (ART VerifyError: register v303 String vs Integer in DetailScreenKt.DetailScreen).
# Class and resource shrinking stay enabled; only the buggy optimize pass is skipped.
-dontoptimize

-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,MethodParameters,Exceptions

# Keep line numbers: Hikari's own crash logger writes stack traces to a file
# the user can send in, and a trace without them is guesswork.
-keepattributes SourceFile,LineNumberTable

# ---------------------------------------------------------------------------
# 1. CloudStream plugin API (app/libs/cloudstream3.jar)
#
# Plugins are compiled against this jar and call into it by name — including
# `Class.forName("com.lagradost.cloudstream3.MainAPI")` and
# `...MainActivityKt`, which HikariApp and MainActivity resolve as strings.
# ---------------------------------------------------------------------------
-keep class com.lagradost.** { *; }
-dontwarn com.lagradost.**

# ---------------------------------------------------------------------------
# 2. Aniyomi / Mihon extension API (vendored in this module's source tree)
#
# `eu.kanade.tachiyomi.animesource.model.*` and `eu.kanade.tachiyomi.source.*`
# are shipped as source here because that is what an `.ext` APK links against.
# Extensions are loaded through a PathClassLoader and instantiated by name
# (`Class.forName(className, false, loader)`), and Injekt resolves their
# dependencies by walking the call stack — so these names, and these members,
# have to survive exactly as written.
# ---------------------------------------------------------------------------
-keep class eu.kanade.** { *; }
-keep class tachiyomi.** { *; }
-keep class mihon.** { *; }
-keep class dev.mihon.** { *; }
-dontwarn eu.kanade.**
-dontwarn tachiyomi.**
-dontwarn dev.mihon.**

# The one DI container an extension can ask for (`Injekt.get<T>()`).
-keep class uy.kohesive.injekt.** { *; }
-dontwarn uy.kohesive.injekt.**

# The JavaScript engine extensions link against by name (Aniyomi bundles
# `app.cash.quickjs`; Hikari bridges it to the `com.dokar.quickjs` runtime it
# already ships — see app/cash/quickjs/QuickJs.kt). Its members are called
# directly from extension bytecode, so no renaming and no shrinking.
-keep class app.cash.** { *; }
-dontwarn app.cash.**
-keep class com.dokar.quickjs.** { *; }
-dontwarn com.dokar.quickjs.**

# ---------------------------------------------------------------------------
# 3. Hikari's own plugin API
#
# `com.hikari.ext.*` is what a `.hiki` plugin is compiled against, and a
# built-in provider is instantiated BY NAME (HikariRuntime: Class.forName of
# the class name stored in the provider config).
# ---------------------------------------------------------------------------
-keep class com.hikari.ext.** { *; }

# ---------------------------------------------------------------------------
# 3b. androidx.biometric (the in-app lock's fingerprint prompt)
#
# The prompt is a fragment `androidx.biometric.BiometricFragment` that the
# library instantiates FROM A STRING ("androidx.biometric.BiometricFragment")
# and attaches to the host activity's FragmentManager, so R8 cannot see the
# reference and would remove the class — the lock would then stop offering the
# fingerprint in the release build only, which is the worst possible place for
# that bug to live. `-dontobfuscate` is already on above, so keeping the classes
# is all that is needed.
# ---------------------------------------------------------------------------
-keep class androidx.biometric.** { *; }
-dontwarn androidx.biometric.**

# ---------------------------------------------------------------------------
# 3b2. InnerTubeX + ktor-cio (music streaming, reflective use only)
#
# InnerTubeXExtractor reaches com.metrolist.innertubex and io.ktor.client
# purely by reflection (Class.forName / Method.invoke), so R8 would strip
# or rename them in the release build. Keep both whole, like biometric.
# ---------------------------------------------------------------------------
-keep class com.metrolist.innertubex.** { *; }
-dontwarn com.metrolist.innertubex.**
-keep class io.ktor.client.** { *; }
-dontwarn io.ktor.client.**

# ---------------------------------------------------------------------------
# 3c. TDLib (the Telegram client's bindings)
#
# The native library finds the Java side by NAME, not by reference: libtdjni.so
# registers its natives against `org.drinkless.tdlib.Client` in JNI_OnLoad, and
# every object TDLib hands back (`TdApi.UpdateNewMessage`, …) is constructed by
# looking the class up from its own type name and matching a constructor by
# parameter types. R8 sees almost none of that — Client's native methods have no
# callers it can follow, and TdApi's ~2000 classes are only ever named as
# strings — so without these two lines the release build would sign in, receive
# nothing, and report an internal error for every update. The package is ~5 MB
# of generated Java, and keeping it whole is the price of the client working.
# ---------------------------------------------------------------------------
-keep class org.drinkless.tdlib.** { *; }
-dontwarn org.drinkless.tdlib.**

# ---------------------------------------------------------------------------
# 3d. HikariApp's companion object — the one app class a `.hiki` reads
#
# A `.hiki` extension is compiled against a stub of `com.hikari.app.HikariApp`
# (the extensions repo's `stubs/HikariAppStub.kt`) so it can hand CloudStream
# plugins a live Activity: `HikariApp.mainActivity` / `HikariApp.instance`. That
# compiles to exactly three references, read out of the built extension's dex:
#
#   field   Lcom/hikari/app/HikariApp;->Companion:Lcom/hikari/app/HikariApp$Companion;
#   method  Lcom/hikari/app/HikariApp$Companion;->getMainActivity()
#   method  Lcom/hikari/app/HikariApp$Companion;->getInstance()
#
# R8's full mode rewrites every access THIS APP makes to those properties into
# static fields on HikariApp (`instance`, `mainActivity`) and then deletes the
# companion class and the `Companion` field with it. Nothing inside the app
# breaks — every call site was rewritten — but the extension's three references
# are strings R8 cannot see, so it dies on every plugin load with
#
#   NoSuchFieldError: No field Companion of type
#   Lcom/hikari/app/HikariApp$Companion; in class Lcom/hikari/app/HikariApp
#
# and every bridged extension (.hiki → bundled .cs3) answered an empty catalogue.
# Verified in the shipped dex: HikariApp had `static HikariApp instance` and
# `static MainActivity mainActivity` and NO companion at all.
#
# The whole class is kept (it is a HOST class the same way `com.hikari.ext.**`
# and `com.lagradost.**` are), and the field is pinned explicitly, because
# `-keep class com.hikari.app.HikariApp` alone does not match the nested
# `HikariApp$Companion` class name.
# ---------------------------------------------------------------------------
-keep class com.hikari.app.HikariApp { *; }
-keep class com.hikari.app.HikariApp$Companion { *; }
-keepclassmembers class com.hikari.app.HikariApp {
    public static ** Companion;
}

# ---------------------------------------------------------------------------
# 4. Libraries third-party code links against by name
#
# Not one of these is referenced by Hikari's own source — they are here so
# that plugin/extension bytecode finds them at runtime. That is also why each
# one has to be kept whole: R8 sees no reference at all, so left alone it
# would happily delete the lot.
# ---------------------------------------------------------------------------
-keep class kotlin.** { *; }
-keep class kotlinx.coroutines.** { *; }
-keep class kotlinx.serialization.** { *; }
-keep class okhttp3.** { *; }
-keep class okio.** { *; }
-keep class org.jsoup.** { *; }
-keep class com.squareup.zstd.** { *; }
-dontwarn com.squareup.zstd.**
-dontwarn org.brotli.**
-keep class rx.** { *; }
-keep class io.reactivex.** { *; }
-keep class fi.iki.elonen.** { *; }
-keep class org.nanohttpd.** { *; }
-keep class org.mozilla.javascript.** { *; }
-keep class com.fasterxml.jackson.** { *; }
-keep class com.google.gson.** { *; }
-keep class io.ktor.** { *; }
-keep class com.fleeksoft.** { *; }
-keep class org.conscrypt.** { *; }
-keep class io.github.anilbeesetti.** { *; }
-keep class coil.** { *; }
-keep class io.coil-kt.** { *; }
-keep class org.schabi.newpipe.** { *; }

# ---------------------------------------------------------------------------
# 5. The AndroidX / Material surface a plugin's own settings screen and dialogs
#    are built from. A CloudStream plugin is a small app: it extends
#    AppCompatActivity, inflates AppCompat/RecyclerView/Material views, uses
#    PreferenceFragmentCompat for its settings sheet and casts the host
#    activity to AppCompatActivity to get a Context.
#
#    androidx.navigation.**, androidx.datastore.** and the other libraries
#    only Hikari's own UI uses — that is where the shrinking actually happens.
#    (androidx.compose.** is also plugin-facing — see the keep rule below — so
#    it is no longer shrunk either.)
# ---------------------------------------------------------------------------
-keep class androidx.appcompat.** { *; }
-keep class androidx.fragment.** { *; }
-keep class androidx.recyclerview.** { *; }
-keep class androidx.preference.** { *; }
-keep class androidx.cardview.** { *; }
-keep class androidx.viewbinding.** { *; }
-keep class androidx.annotation.** { *; }
-keep class androidx.activity.** { *; }
-keep class androidx.lifecycle.** { *; }
-keep class androidx.webkit.** { *; }
-keep class androidx.media3.** { *; }
-keep class com.google.android.material.** { *; }

# Keep the Compose surface whole: CloudStream extensions (Phisher's
# StreamPlay, XDMovies, etc.) build their settings screens with Compose in
# their own DEX. They reference Compose classes/methods by exact name and
# signature (Class.forName("androidx.compose.runtime.Composer"),
# ComposableLambdaKt.composableLambdaInstance, Material3 Text-Nvy7gAk, ...).
# With shrinking on, R8 was rewriting/stripping those methods in the APK, so
# every gear tap died before the dialog fragment was even queued.
-keep class androidx.compose.** { *; }
-keep interface androidx.compose.** { *; }
-keep class androidx.compose.runtime.SnapshotMutableStateImpl { *; }
-keep class androidx.compose.runtime.ParcelableSnapshotMutableState { *; }
-keep class androidx.compose.runtime.SnapshotStateKt__SnapshotStateKt { *; }
-keep class androidx.compose.runtime.StructuralEqualityPolicy { *; }
-keep class androidx.compose.runtime.NeverEqualPolicy { *; }
-keep class androidx.compose.runtime.ReferentialEqualityPolicy { *; }
-keep interface androidx.compose.runtime.SnapshotMutationPolicy { *; }
-keep class androidx.compose.runtime.SnapshotMutationPolicy { *; }
-keep class * implements androidx.compose.runtime.SnapshotMutationPolicy { *; }
-dontwarn androidx.compose.**

# ---------------------------------------------------------------------------
# 5b. The androidx SUPPORT classes a PLUGIN's own screens link against
#
# Section 5 keeps what Hikari's own UI uses. This keeps what a plugin's UI uses,
# and it exists because of one specific crash report (0.10.41):
#
#   java.lang.NoSuchMethodError: No static method
#     getDrawable(Landroid/content/res/Resources;ILandroid/content/res/Resources$Theme;)Landroid/graphics/drawable/Drawable;
#     in class Landroidx/core/content/res/ResourcesCompat;
#     ... (declaration of 'androidx.core.content.res.ResourcesCompat' appears in base.apk)
#       at com.cncverse.Settings.getDrawable(Settings.kt:47)
#       at com.cncverse.Settings.makeTvCompatible(Settings.kt:40)
#       at com.cncverse.Settings.onViewCreated(Settings.kt:94)
#       at androidx.fragment.app.Fragment.performViewCreated(...)
#       at androidx.fragment.app.FragmentManager.execPendingActions(...)
#       at android.os.Handler.handleCallback(...)
#
# The method is NOT missing from androidx.core: it is in the pinned 1.13.1
# (verified by reading `ResourcesCompat.class` out of the AAR — 19 methods,
# `getDrawable(Resources,int,Theme)` among them) and androidx.core's own consumer
# ProGuard rules do not keep it (`allowshrinking` on a handful of `Api*Impl`
# classes, nothing more). It is missing because THIS BUILD deleted it: with R8
# full-mode shrinking on, a member nothing in this APK calls is removed even
# when the class survives — and `ResourcesCompat` survives only because some
# kept class (AppCompatResources) references it. Hikari's own code never calls
# `ResourcesCompat.getDrawable`, so it went. The plugin's call is a bytecode
# reference R8 cannot see, so it has to be kept by name — exactly the rule the
# header of this file is about.
#
# The list below is not guesswork: `app/libs/cloudstream3.jar` carries the
# `androidx.**.R` classes of CloudStream's own build, so the namespaces in it
# are the ones a plugin author had on their compile classpath and can therefore
# be calling. Each is on our classpath too (via appcompat / material /
# preference / recyclerview / media3, directly or transitively). A namespace that
# is NOT on the classpath is a no-op line, so the cost of an entry is nothing;
# the cost of a MISSING entry is another "the gear crashes the app" report.
# Deliberately still shrunk (nothing outside this APK can see them, and they are
# where the size is): androidx.navigation.**, androidx.datastore.**,
# androidx.room.**, androidx.sqlite.**, androidx.work.**. (androidx.compose.**
# is kept above because external Compose-based plugins call it directly.)
-keep class androidx.core.** { *; }
-keep class androidx.legacy.** { *; }
-keep class androidx.localbroadcastmanager.** { *; }
-keep class androidx.mediarouter.** { *; }
-keep class androidx.palette.** { *; }
-keep class androidx.customview.** { *; }
-keep class androidx.cursoradapter.** { *; }
-keep class androidx.interpolator.** { *; }
-keep class androidx.vectordrawable.** { *; }
-keep class androidx.documentfile.** { *; }
-keep class androidx.dynamicanimation.** { *; }
-keep class androidx.transition.** { *; }
-keep class androidx.constraintlayout.** { *; }
-keep class androidx.coordinatorlayout.** { *; }
-keep class androidx.drawerlayout.** { *; }
-keep class androidx.slidingpanelayout.** { *; }
-keep class androidx.swiperefreshlayout.** { *; }
-keep class androidx.viewpager.** { *; }
-keep class androidx.viewpager2.** { *; }
-keep class androidx.emoji2.** { *; }
-keep class androidx.autofill.** { *; }
-keep class androidx.savedstate.** { *; }
-keep class androidx.arch.core.** { *; }
-keep class androidx.tracing.** { *; }
-keep class androidx.startup.** { *; }
-keep class androidx.profileinstaller.** { *; }
-keep class androidx.resourceinspection.** { *; }
-keep class androidx.versionedparcelable.** { *; }
-keep class androidx.collection.** { *; }
-keep class androidx.print.** { *; }
-keep class androidx.loader.** { *; }
-keep class androidx.asynclayoutinflater.** { *; }
-keep class androidx.window.** { *; }
-keep class androidx.exifinterface.** { *; }
-keep class androidx.graphics.** { *; }
-keep class androidx.media.** { *; }
# Keeping more of androidx reachable can surface references to optional
# integrations that are not on the classpath; a missing class in code nothing
# calls at runtime is not a reason to fail a build (see section 7).
-dontwarn androidx.**

# ---------------------------------------------------------------------------
# 6. Reflection anchors
# ---------------------------------------------------------------------------

# XML-inflated views: a plugin's layout may name one of our types, and
# <view class="..."> is a string Android resolves at inflate time.
-keepclasseswithmembers class * {
    public <init>(android.content.Context, android.util.AttributeSet);
}
-keepclasseswithmembers class * {
    public <init>(android.content.Context, android.util.AttributeSet, int);
}

# The Nuvio / SkyStream JavaScript bridges: the WebView calls these by name.
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# Enums read back from a stored string (settings, downloads, history) use
# valueOf()/values() reflectively.
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Saved state and download records.
-keepclassmembers class * implements android.os.Parcelable {
    public static final ** CREATOR;
}

# kotlinx.serialization: the serializer for a class is looked up through a
# generated companion, so the annotation on a class is what keeps it alive.
-keepattributes RuntimeVisibleAnnotations,RuntimeInvisibleAnnotations
-keep,includedescriptorclasses class **$$serializer { *; }
-keepclasseswithmembers class * {
    kotlinx.serialization.KSerializer serializer(...);
}
-if @kotlinx.serialization.Serializable class **
-keep class <1> { *; }

# ---------------------------------------------------------------------------
# 7. Warnings
#
# The libraries above are full of optional integrations (slf4j, Apache
# Commons, javax.script, java.awt, GraalVM, test frameworks, …) that are not
# on the classpath and are never called on Android. R8 treats a missing class
# in *reachable* code as a build failure, and keeping whole namespaces makes a
# lot of that code reachable, so the noise is suppressed by package rather
# than case by case.
# ---------------------------------------------------------------------------
-dontwarn org.slf4j.**
-dontwarn org.apache.**
-dontwarn org.codehaus.**
-dontwarn javax.**
-dontwarn java.awt.**
-dontwarn java.beans.**
-dontwarn sun.misc.**
-dontwarn org.w3c.**
-dontwarn org.xml.**
-dontwarn org.ietf.**
-dontwarn org.jetbrains.**
-dontwarn com.sun.**
-dontwarn com.oracle.**
-dontwarn com.google.errorprone.**
-dontwarn com.google.j2objc.**
-dontwarn com.google.common.**
-dontwarn com.google.protobuf.**
-dontwarn org.checkerframework.**
-dontwarn org.bouncycastle.**
-dontwarn org.gnu.**
-dontwarn org.graalvm.**
-dontwarn org.joda.**
-dontwarn org.hamcrest.**
-dontwarn org.junit.**
-dontwarn org.mockito.**
-dontwarn org.objenesis.**
-dontwarn org.robolectric.**
-dontwarn net.bytebuddy.**
-dontwarn android.test.**
-dontwarn com.fasterxml.jackson.**
-dontwarn com.google.gson.**
-dontwarn io.ktor.**
-dontwarn io.reactivex.**
-dontwarn rx.**
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.mozilla.javascript.**
-dontwarn org.json.**
-dontwarn org.jsoup.**
-dontwarn org.conscrypt.**
-dontwarn com.fleeksoft.**
-dontwarn fi.iki.elonen.**
-dontwarn uy.kohesive.injekt.**
-dontwarn eu.kanade.**
-dontwarn tachiyomi.**
-dontwarn dev.mihon.**
-dontwarn com.lagradost.**
-dontwarn org.nanohttpd.**
-dontwarn io.github.anilbeesetti.**
-dontwarn io.coil-kt.**
-dontwarn coil.**
-dontwarn org.schabi.newpipe.**
-dontwarn kotlin.**
-dontwarn kotlinx.**

## ---- RxJava 1.x (Aniyomi's `fetch*` bridge) --------------------------------
-keepclassmembers class rx.internal.util.unsafe.*ArrayQueue*Field* {
   long producerIndex;
   long consumerIndex;
}
-keepclassmembers class rx.internal.util.unsafe.BaseLinkedQueueProducerNodeRef {
    rx.internal.util.atomic.LinkedQueueNode producerNode;
}
-keepclassmembers class rx.internal.util.unsafe.BaseLinkedQueueConsumerNodeRef {
    rx.internal.util.atomic.LinkedQueueNode consumerNode;
}
-dontnote rx.internal.util.PlatformDependent

## ---- OkHttp ---------------------------------------------------------------
-keepclasseswithmembers class okhttp3.MultipartBody$Builder { *; }

## ---- kotlinx.serialization-json ------------------------------------------
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-dontnote kotlinx.serialization.**

## ---- Kotatsu fork parsers (skepsun via JitPack, hany18h vendored) -----------
# The skepsun KSP factory is internal and reached reflectively, so R8 cannot
# see the reference — keep it and the filter it builds. The vendored hany18h
# parsers are called directly and shrink normally; only warnings are silenced.
-keep class org.skepsun.kototoro.parsers.ContentParserFactoryKt { *; }
-keep class org.skepsun.kototoro.parsers.model.ContentListFilter { *; }
-keep class org.skepsun.kototoro.parsers.model.ContentListFilter$Companion { *; }
-dontwarn org.skepsun.kototoro.parsers.**
-dontwarn org.hany18h.parsers.**

# ---------------------------------------------------------------------------
# Dub audio / AI Dub (sherpa-onnx offline voices, speaker scan, subtitle from voice)
# The speaker / speech-to-text classes are reached by NAME (reflection) and the
# voice classes call into native code, so shrinking must leave them whole.
# ---------------------------------------------------------------------------
-keep class com.k2fsa.sherpa.onnx.** { *; }
-keepclasseswithmembernames class * { native <methods>; }
-dontwarn org.apache.commons.compress.**
-dontwarn org.tukaani.**
-dontwarn com.github.luben.**
-dontwarn org.brotli.**
-dontwarn org.objectweb.**

# ---------------------------------------------------------------------------
# youtubedl-android (yt-dlp fallback in StreamProbe): the python runtime and
# extractor glue are reached by name/reflection, so shrinking must keep them.
# ---------------------------------------------------------------------------
-keep class com.yausername.youtubedl_android.** { *; }
-dontwarn com.yausername.**
-dontwarn org.schabi.newpipe.extractor.**

# ---------------------------------------------------------------------------
# On-device GGUF LLM runtime (llamacpp-kotlin): native callbacks & JNI classes
# ---------------------------------------------------------------------------
-keep class org.nehuatl.llamacpp.** { *; }
-dontwarn org.nehuatl.llamacpp.**

# ---------------------------------------------------------------------------
# libmpv (mpv-android-lib): MPV, MPVNode, and EventObserver are invoked from
# native C++ via JNI reflection; R8 must keep their names, constructors,
# fields, and callback methods intact in minified release builds.
# ---------------------------------------------------------------------------
-keep class is.xyz.mpv.** { *; }
-dontwarn is.xyz.mpv.**
