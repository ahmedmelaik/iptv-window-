package com.badboda.iptv.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.badboda.iptv.data.HttpStatusException
import com.badboda.iptv.data.Language
import com.badboda.iptv.data.LoginFailedException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.Locale
import javax.net.ssl.SSLException

/** The UI language. Arabic also turns the layout right-to-left. */
object Lang {
    var arabic by mutableStateOf(Locale.getDefault().language == "ar")

    fun apply(choice: Language) {
        arabic = when (choice) {
            Language.AR -> true
            Language.EN -> false
            Language.AUTO -> Locale.getDefault().language == "ar"
        }
    }
}

fun isArabic(): Boolean = Lang.arabic

private fun t(en: String, ar: String) = if (Lang.arabic) ar else en

/** Every text in the app, in English and Arabic. */
object S {
    val appName get() = "Bod TV - IPTV Player"
    val shortName get() = "Bod TV"
    val home get() = t("Home", "الرئيسية")
    val live get() = t("Live TV", "قنوات مباشرة")
    val movies get() = t("Movies", "أفلام")
    val series get() = t("Series", "مسلسلات")
    val favorites get() = t("Favorites", "المفضلة")
    val search get() = t("Search", "بحث")
    val settings get() = t("Settings", "الإعدادات")
    val all get() = t("All", "الكل")
    val other get() = t("Other", "أخرى")
    val back get() = t("Back", "رجوع")
    val close get() = t("Close", "إغلاق")
    val refresh get() = t("Refresh", "تحديث")
    val searchHint get() = t("Search channels, movies, series…", "ابحث عن قناة أو فيلم أو مسلسل…")
    fun searchIn(what: String) = t("Search in $what…", "ابحث في $what…")
    val searchCategories get() = t("Search categories…", "ابحث في الأقسام…")
    val categories get() = t("Categories", "الأقسام")
    val playlists get() = t("Playlists", "قوائم التشغيل")
    val addPlaylist get() = t("Add playlist", "إضافة قائمة")
    val editPlaylist get() = t("Edit playlist", "تعديل القائمة")
    val active get() = t("Active", "مفعّلة")
    val use get() = t("Use", "استخدام")
    val edit get() = t("Edit", "تعديل")
    val delete get() = t("Delete", "حذف")
    val cancel get() = t("Cancel", "إلغاء")
    fun deleteConfirm(name: String) = t("Delete “$name”?", "حذف «$name»؟")
    val welcomeTitle get() = t("Welcome to Bod TV", "مرحبًا بك في Bod TV")
    val welcomeBody get() = t(
        "Add an Xtream Codes account or an M3U playlist to start.",
        "أضف حساب Xtream Codes أو قائمة M3U للبدء.",
    )
    val disclaimer get() = t(
        "Bod TV is only a media player. It doesn't provide or include any channels or content.",
        "Bod TV مشغّل وسائط فقط، ولا يوفّر أي قنوات أو محتوى ولا يحتوي عليها.",
    )
    val loading get() = t("Loading playlist…", "جارٍ تحميل القائمة…")
    val errorTitle get() = t("Couldn't load the playlist", "تعذّر تحميل القائمة")
    val retry get() = t("Retry", "إعادة المحاولة")
    val empty get() = t("Nothing here", "لا يوجد شيء هنا")
    val favoritesHint get() = t(
        "Click the heart on any channel, movie or series to add it here.",
        "انقر على القلب في أي قناة أو فيلم أو مسلسل لإضافته هنا.",
    )
    val xtream get() = "Xtream Codes"
    val m3u get() = t("M3U playlist", "قائمة M3U")
    val fieldName get() = t("Name", "الاسم")
    val fieldServer get() = t("Server URL (http://host:port)", "عنوان الخادم (http://host:port)")
    val fieldUser get() = t("Username", "اسم المستخدم")
    val fieldPass get() = t("Password", "كلمة المرور")
    val fieldM3u get() = t("M3U link or file", "رابط أو ملف M3U")
    val pickFile get() = t("Pick a file", "اختيار ملف")
    val advanced get() = t("Advanced", "خيارات متقدمة")
    val fieldUserAgent get() = t("User-Agent (optional)", "User-Agent (اختياري)")
    val liveFormat get() = t("Live stream format", "صيغة البث المباشر")
    val save get() = t("Save", "حفظ")
    val checking get() = t("Checking…", "جارٍ التحقق…")
    val loginFailed get() = t(
        "Login failed. Check the server, username and password.",
        "فشل تسجيل الدخول. تحقّق من الخادم واسم المستخدم وكلمة المرور.",
    )
    val fillFields get() = t("Fill in all the fields.", "يُرجى ملء جميع الحقول.")
    fun season(n: Int) = t("Season $n", "الموسم $n")
    fun itemsCount(n: Int) = t("%,d items".format(n), "%,d عنصر".format(n))
    val continueWatching get() = t("Continue watching", "متابعة المشاهدة")
    val recentChannels get() = t("Recent channels", "القنوات الأخيرة")
    val recentlyAdded get() = t("Recently added", "أُضيف حديثًا")
    val newMovies get() = t("New movies", "أفلام جديدة")
    val newSeries get() = t("New series", "مسلسلات جديدة")
    val viewAll get() = t("View all", "عرض الكل")
    val play get() = t("Play", "تشغيل")
    fun resumeFrom(time: String) = t("Resume from $time", "متابعة من $time")
    fun playEpisode(s: Int, e: Int) = t("Play S$s · E$e", "تشغيل م$s · ح$e")
    val story get() = t("Story", "القصة")
    val cast get() = t("Cast", "الممثلون")
    val director get() = t("Director", "الإخراج")
    val episodes get() = t("Episodes", "الحلقات")
    fun episodesCount(n: Int) = t("$n episodes", "$n حلقة")
    fun seasonsCount(n: Int) = t("$n seasons", "$n مواسم")
    val watched get() = t("✓ Watched", "✓ تمت المشاهدة")
    fun resumePercent(p: Int) = t("▶ Resume from $p%", "▶ متابعة من $p%")
    val markWatched get() = t("Mark as watched", "تعليم كمُشاهَد")
    val markUnwatched get() = t("Mark as not watched", "إزالة علامة المشاهدة")
    val removeFromContinue get() = t("Remove from Continue watching", "إزالة من متابعة المشاهدة")
    val badgeMovie get() = t("Movie", "فيلم")
    val badgeSeries get() = t("Series", "مسلسل")
    val badgeLive get() = t("Live", "مباشر")
    val addFavorite get() = t("Add to favorites", "إضافة إلى المفضلة")
    val removeFavorite get() = t("Remove from favorites", "إزالة من المفضلة")
    val sortDefault get() = t("Playlist order", "ترتيب المصدر")
    val sortNewest get() = t("Newest", "الأحدث")
    val sortAz get() = t("A–Z", "أ–ي")
    val noResults get() = t("No results", "لا توجد نتائج")
    val typeToSearch get() = t("Type at least 2 letters", "اكتب حرفين على الأقل")

    // Settings
    val appearance get() = t("Appearance", "الشكل")
    val theme get() = t("Theme", "السمة")
    val themeSystem get() = t("System", "حسب الجهاز")
    val themeLight get() = t("Light", "فاتح")
    val themeDark get() = t("Dark", "داكن")
    val themeAmoled get() = t("AMOLED black", "أسود AMOLED")
    val language get() = t("Language", "اللغة")
    val langAuto get() = t("Automatic", "تلقائي")
    val lightEffects get() = t("Light effects (faster on slow PCs)", "تأثيرات خفيفة (أسرع على الأجهزة الضعيفة)")
    val playback get() = t("Playback", "التشغيل")
    val openLastChannel get() = t("Open Live TV on the last channel", "فتح القنوات المباشرة على آخر قناة")
    val tmdbTitle get() = t("Online movie & episode info (TMDB)", "معلومات الأفلام والحلقات من الإنترنت (TMDB)")
    val tmdbOn get() = t("On: story, cast and pictures come from TMDB.", "مفعّل: القصة والممثلون والصور من TMDB.")
    val tmdbOff get() = t(
        "Off: paste your TMDB API Read Access Token to turn it on.",
        "غير مفعّل: الصق رمز API Read Access Token من TMDB لتفعيله.",
    )
    val tmdbToken get() = "TMDB API Key / Read Access Token"
    val tmdbCredit get() = "This product uses the TMDB API but is not endorsed or certified by TMDB."
    val saved get() = t("Saved", "تم الحفظ")
    val about get() = t("About", "عن التطبيق")
    fun version(v: String) = t("Version $v", "الإصدار $v")
    fun updatedAgo(text: String) = t("Updated $text", "آخر تحديث $text")
    val justNow get() = t("just now", "الآن")
    fun minutesAgo(n: Long) = t("$n min ago", "منذ $n دقيقة")
    fun hoursAgo(n: Long) = t("$n h ago", "منذ $n ساعة")
    fun daysAgo(n: Long) = t("$n days ago", "منذ $n يوم")
    val dataFolder get() = t("Data folder", "مجلد البيانات")
    val openFolder get() = t("Open folder", "فتح المجلد")

    // Player
    val audio get() = t("Audio", "الصوت")
    val subtitles get() = t("Subtitles", "الترجمة")
    val off get() = t("Off", "إيقاف")
    val speed get() = t("Speed", "السرعة")
    val pictureSize get() = t("Picture size", "حجم الصورة")
    val sizeFit get() = t("Fit", "ملائمة")
    val sizeZoom get() = t("Zoom (crop)", "تكبير (قص)")
    val sizeFill get() = t("Stretch", "ملء الشاشة")
    val channelList get() = t("Channels", "القنوات")
    val fullscreen get() = t("Full screen", "ملء الشاشة")
    val exitFullscreen get() = t("Exit full screen", "الخروج من ملء الشاشة")
    val mute get() = t("Mute", "كتم")
    val nextEpisode get() = t("Next episode", "الحلقة التالية")
    val previous get() = t("Previous", "السابق")
    val next get() = t("Next", "التالي")
    fun nextEpisodeIn(sec: Int) = t("Next episode in $sec s", "الحلقة التالية خلال $sec ثانية")
    val playNow get() = t("Play now", "تشغيل الآن")
    val buffering get() = t("Buffering…", "جارٍ التحميل…")
    fun playbackError(msg: String) = t("Playback error: $msg", "خطأ في التشغيل: $msg")
    val streamFailed get() = t(
        "The stream didn't open. The channel may be down, or the subscription is in use on another device.",
        "تعذّر فتح البث. قد تكون القناة متوقفة، أو أن الاشتراك مستخدم على جهاز آخر.",
    )
    val vlcMissing get() = t(
        "The video engine (VLC) wasn't found. Reinstall the app, or install VLC media player (64-bit).",
        "لم يُعثر على محرك الفيديو (VLC). أعد تثبيت التطبيق، أو ثبّت VLC media player بإصدار 64-bit.",
    )
    val nowOn get() = t("Now", "الآن")
    val nextOn get() = t("Next", "التالي")
    val keysHelp get() = t(
        "Space: play/pause · ←/→: seek · ↑/↓: volume · PgUp/PgDn: channel · F: full screen · Esc: back",
        "Space: تشغيل/إيقاف · ←/→: تقديم وإرجاع · ↑/↓: مستوى الصوت · PgUp/PgDn: القناة · F: ملء الشاشة · Esc: رجوع",
    )

    val layoutStyle get() = t("Layout", "تخطيط الواجهة")
    val layoutGlass get() = t("Floating glass", "زجاج عائم")
    val layoutCinematic get() = t("Cinematic (Apple TV style)", "سينمائي (بأسلوب Apple TV)")
    val myList get() = t("My list", "قائمتي")
    val trending get() = t("Trending", "الأكثر مشاهدة")
    val newOnes get() = t("New", "جديد")
    val watch get() = t("Watch", "مشاهدة")
    val details get() = t("Details", "التفاصيل")
    val youMightLike get() = t("You might like", "قد يعجبك")
    val newEpisodes get() = t("New series", "مسلسلات جديدة")
    fun minutesLeft(n: Long) = t("$n min left", "متبقٍّ $n دقيقة")

    // Downloads
    val downloads get() = t("Downloads", "التنزيلات")
    val download get() = t("Download", "تنزيل")
    val downloadQueued get() = t("Waiting…", "في الانتظار…")
    fun downloading(p: Int) = t("Downloading $p%", "جارٍ التنزيل $p%")
    val downloadingNoSize get() = t("Downloading…", "جارٍ التنزيل…")
    val downloaded get() = t("Downloaded · plays without internet", "تم التنزيل · يعمل دون إنترنت")
    val downloadPaused get() = t("Paused", "متوقف مؤقتًا")
    val downloadFailed get() = t("Download failed", "فشل التنزيل")
    val pause get() = t("Pause", "إيقاف مؤقت")
    val resumeDownload get() = t("Resume", "استئناف")
    val retryDownload get() = t("Try again", "إعادة المحاولة")
    val downloadsEmpty get() = t("No downloads yet", "لا توجد تنزيلات بعد")
    val downloadsEmptyHint get() = t(
        "Click the download button on any movie or episode to watch it without internet.",
        "انقر على زر التنزيل في أي فيلم أو حلقة لمشاهدتها دون إنترنت.",
    )
    fun downloadsSummary(n: Int, size: String) = t("$n items · $size", "$n عنصر · $size")
    val downloadFolder get() = t("Download folder", "مجلد التنزيلات")
    val change get() = t("Change", "تغيير")
    val deleteDownloadQ get() = t("Delete the downloaded file?", "حذف الملف الذي تم تنزيله؟")
    val downloadSeason get() = t("Download season", "تنزيل الموسم")

    // Subtitles online
    val searchSubtitles get() = t("Search subtitles online…", "البحث عن ترجمة عبر الإنترنت…")
    val onlineSubtitles get() = t("Online subtitles (OpenSubtitles)", "ترجمات عبر الإنترنت (OpenSubtitles)")
    val subtitleSize get() = t("Subtitle size", "حجم الترجمة")
    val sizeSmall get() = t("Small", "صغير")
    val sizeNormal get() = t("Normal", "عادي")
    val sizeLarge get() = t("Large", "كبير")
    val sizeXLarge get() = t("Very large", "كبير جدًا")
    val searchLanguages get() = t("Search in", "البحث بلغة")
    val osKey get() = "OpenSubtitles API key"
    val osUser get() = t("OpenSubtitles username (optional)", "اسم المستخدم في OpenSubtitles (اختياري)")
    val osPass get() = t("Password (optional)", "كلمة المرور (اختياري)")
    val osHint get() = t(
        "Free key from opensubtitles.com/consumers. Without an account: 5 downloads a day; with a free account: 20.",
        "مفتاح مجاني من opensubtitles.com/consumers. دون حساب: 5 تنزيلات يوميًا، وبحساب مجاني: 20.",
    )
    val osNoKey get() = t("Add an OpenSubtitles API key in Settings first.", "أضف مفتاح OpenSubtitles في الإعدادات أولًا.")
    val osBadKey get() = t("The OpenSubtitles key isn't accepted.", "مفتاح OpenSubtitles غير مقبول.")
    val osLoginFailed get() = t("OpenSubtitles login failed. Check the username and password.", "فشل تسجيل الدخول إلى OpenSubtitles. تحقّق من اسم المستخدم وكلمة المرور.")
    val osLimit get() = t("Today's download limit is used up. Try tomorrow, or add a free account in Settings.", "استُنفد حد التنزيلات اليومي. حاول غدًا، أو أضف حسابًا مجانيًا في الإعدادات.")
    val osNetwork get() = t("Couldn't reach OpenSubtitles.", "تعذّر الاتصال بـ OpenSubtitles.")
    val searching get() = t("Searching…", "جارٍ البحث…")
    val subtitleLoaded get() = t("Subtitle on", "تم تفعيل الترجمة")
    val savedSubtitlesTitle get() = t("Downloaded subtitles", "ترجمات تم تنزيلها")

    // Sync
    val sync get() = t("Sync & account", "المزامنة والحساب")
    val syncOff get() = t(
        "Sync isn't set up in this build (the GOOGLE_SERVICES_JSON secret is missing).",
        "المزامنة غير مُعدّة في هذا الإصدار (السر GOOGLE_SERVICES_JSON مفقود).",
    )
    val syncHint get() = t(
        "Favorites, continue watching and watched marks stay the same as on your phone and TV.",
        "تبقى المفضلة ومتابعة المشاهدة وعلامات المشاهدة متطابقة مع هاتفك وتلفازك.",
    )
    val signInGoogle get() = t("Sign in with Google", "تسجيل الدخول باستخدام Google")
    val signInBrowser get() = t("Finish signing in in the browser that opened…", "أكمل تسجيل الدخول في المتصفح الذي فُتح…")
    val linkPhone get() = t("Link with my phone", "الربط بالهاتف")
    fun linkCode(code: String) = t(
        "On your phone (signed in with Google): Settings → Link a TV, and enter this code: $code",
        "من هاتفك (مع تسجيل الدخول بحساب Google): الإعدادات ← ربط تلفاز، ثم أدخل هذا الرمز: $code",
    )
    fun signedInAs(who: String) = t("Signed in as $who", "تم تسجيل الدخول باسم $who")
    val linkedToPhone get() = t("Linked to your phone's account", "مرتبط بحساب الهاتف")
    val signOut get() = t("Sign out", "تسجيل الخروج")
    val syncNow get() = t("Sync now", "مزامنة الآن")
    fun lastSync(text: String) = t("Last sync $text", "آخر مزامنة $text")
    val googleNotSetUp get() = t(
        "Google sign-in in the browser needs the GOOGLE_DESKTOP_CLIENT_ID secret; linking with the phone works now.",
        "يتطلب تسجيل الدخول باستخدام Google من المتصفح السر GOOGLE_DESKTOP_CLIENT_ID؛ أما الربط بالهاتف فيعمل الآن.",
    )

    // Errors
    fun errForbidden(code: Int) = t(
        "The server refused access (code $code). Check the subscription with your provider.",
        "رفض الخادم الوصول (الرمز $code). تحقّق من الاشتراك مع مزوّد الخدمة.",
    )
    val errNotFound get() = t("The server address looks wrong. Check the server URL.", "يبدو أن عنوان الخادم غير صحيح. تحقّق من عنوان الخادم.")
    fun errBlocked(code: Int) = t(
        "The server refused the request (code $code). The subscription may be blocked for a while, expired, or in use on its maximum number of devices.",
        "رفض الخادم الطلب (الرمز $code). قد يكون الاشتراك محظورًا مؤقتًا، أو منتهيًا، أو مستخدمًا على الحد الأقصى من الأجهزة. انتظر قليلًا أو تواصل مع مزوّد الخدمة.",
    )
    fun errServer(code: Int) = t("The server has a problem right now (code $code). Try later.", "يواجه الخادم مشكلة حاليًا (الرمز $code). حاول لاحقًا.")
    fun errHttp(code: Int) = t("The server answered with an error (code $code).", "ردّ الخادم بخطأ (الرمز $code).")
    val errNoHost get() = t("Can't find the server. Check the URL and the internet.", "تعذّر العثور على الخادم. تحقّق من العنوان والاتصال بالإنترنت.")
    val errTimeout get() = t("The server isn't answering. Try again in a bit.", "الخادم لا يستجيب. حاول مرة أخرى بعد قليل.")
    val errConnect get() = t("Can't connect to the server. Check the URL and port.", "تعذّر الاتصال بالخادم. تحقّق من العنوان ورقم المنفذ.")
    val errSsl get() = t("The secure connection failed. Try http:// instead of https://.", "فشل الاتصال الآمن. جرّب http:// بدلًا من https://.")
}

/** Turns a network / server failure into a sentence the user can act on (instead of "HTTP 469"). */
fun describeError(e: Throwable): String = when (e) {
    is LoginFailedException -> S.loginFailed
    is HttpStatusException -> when (e.code) {
        401 -> S.loginFailed
        403 -> S.errForbidden(e.code)
        404 -> S.errNotFound
        429, in 452..499 -> S.errBlocked(e.code)
        in 500..599 -> S.errServer(e.code)
        else -> S.errHttp(e.code)
    }
    is UnknownHostException -> S.errNoHost
    is SocketTimeoutException -> S.errTimeout
    is ConnectException -> S.errConnect
    is SSLException -> S.errSsl
    else -> e.message ?: e.javaClass.simpleName
}

/** "1:02:03" or "02:03". */
fun formatTime(ms: Long): String {
    val total = (ms.coerceAtLeast(0) / 1000)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}

fun ago(time: Long): String {
    val d = (System.currentTimeMillis() - time).coerceAtLeast(0) / 60_000
    return when {
        d < 1 -> S.justNow
        d < 60 -> S.minutesAgo(d)
        d < 24 * 60 -> S.hoursAgo(d / 60)
        else -> S.daysAgo(d / (24 * 60))
    }
}
