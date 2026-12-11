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
    val appName get() = "Badboda IPTV"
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
    val welcomeTitle get() = t("Welcome to Badboda IPTV", "أهلًا بك في Badboda IPTV")
    val welcomeBody get() = t(
        "Add an Xtream Codes account or an M3U playlist to start.",
        "أضف حساب Xtream Codes أو قائمة M3U عشان تبدأ.",
    )
    val disclaimer get() = t(
        "Badboda IPTV is only a media player. It doesn't provide or include any channels or content.",
        "Badboda IPTV مشغّل وسائط فقط، ولا يوفّر أو يحتوي على أي قنوات أو محتوى.",
    )
    val loading get() = t("Loading playlist…", "جاري تحميل القائمة…")
    val errorTitle get() = t("Couldn't load the playlist", "تعذّر تحميل القائمة")
    val retry get() = t("Retry", "إعادة المحاولة")
    val empty get() = t("Nothing here", "لا يوجد شيء هنا")
    val favoritesHint get() = t(
        "Click the heart on any channel, movie or series to add it here.",
        "دوس على القلب في أي قناة أو فيلم أو مسلسل عشان يتضاف هنا.",
    )
    val xtream get() = "Xtream Codes"
    val m3u get() = t("M3U playlist", "قائمة M3U")
    val fieldName get() = t("Name", "الاسم")
    val fieldServer get() = t("Server URL (http://host:port)", "رابط السيرفر (http://host:port)")
    val fieldUser get() = t("Username", "اسم المستخدم")
    val fieldPass get() = t("Password", "كلمة المرور")
    val fieldM3u get() = t("M3U link or file", "رابط أو ملف M3U")
    val pickFile get() = t("Pick a file", "اختيار ملف")
    val advanced get() = t("Advanced", "خيارات متقدمة")
    val fieldUserAgent get() = t("User-Agent (optional)", "User-Agent (اختياري)")
    val liveFormat get() = t("Live stream format", "صيغة البث المباشر")
    val save get() = t("Save", "حفظ")
    val checking get() = t("Checking…", "جاري التحقق…")
    val loginFailed get() = t(
        "Login failed. Check the server, username and password.",
        "فشل تسجيل الدخول. راجع السيرفر واسم المستخدم وكلمة المرور.",
    )
    val fillFields get() = t("Fill in all the fields.", "املأ كل الخانات.")
    fun season(n: Int) = t("Season $n", "الموسم $n")
    fun itemsCount(n: Int) = t("%,d items".format(n), "%,d عنصر".format(n))
    val continueWatching get() = t("Continue watching", "كمّل المشاهدة")
    val recentChannels get() = t("Recent channels", "القنوات الأخيرة")
    val recentlyAdded get() = t("Recently added", "اتضاف حديثًا")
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
    val watched get() = t("✓ Watched", "✓ اتشافت")
    fun resumePercent(p: Int) = t("▶ Resume from $p%", "▶ كمّل من $p%")
    val markWatched get() = t("Mark as watched", "علّم إنها اتشافت")
    val markUnwatched get() = t("Mark as not watched", "شيل علامة اتشافت")
    val removeFromContinue get() = t("Remove from Continue watching", "إزالة من كمّل المشاهدة")
    val badgeMovie get() = t("Movie", "فيلم")
    val badgeSeries get() = t("Series", "مسلسل")
    val badgeLive get() = t("Live", "مباشر")
    val addFavorite get() = t("Add to favorites", "إضافة للمفضلة")
    val removeFavorite get() = t("Remove from favorites", "إزالة من المفضلة")
    val sortDefault get() = t("Playlist order", "ترتيب المصدر")
    val sortNewest get() = t("Newest", "الأحدث")
    val sortAz get() = t("A–Z", "أ–ي")
    val noResults get() = t("No results", "مفيش نتايج")
    val typeToSearch get() = t("Type at least 2 letters", "اكتب حرفين على الأقل")

    // Settings
    val appearance get() = t("Appearance", "الشكل")
    val theme get() = t("Theme", "الثيم")
    val themeSystem get() = t("System", "حسب الجهاز")
    val themeLight get() = t("Light", "فاتح")
    val themeDark get() = t("Dark", "غامق")
    val themeAmoled get() = t("AMOLED black", "أسود AMOLED")
    val language get() = t("Language", "اللغة")
    val langAuto get() = t("Automatic", "تلقائي")
    val lightEffects get() = t("Light effects (faster on slow PCs)", "مؤثرات خفيفة (أسرع على الأجهزة الضعيفة)")
    val playback get() = t("Playback", "التشغيل")
    val openLastChannel get() = t("Open Live TV on the last channel", "افتح القنوات المباشرة على آخر قناة")
    val tmdbTitle get() = t("Online movie & episode info (TMDB)", "بيانات الأفلام والحلقات أونلاين (TMDB)")
    val tmdbOn get() = t("On: story, cast and pictures come from TMDB.", "مفعّل: القصة والممثلين والصور جاية من TMDB.")
    val tmdbOff get() = t(
        "Off: paste your TMDB API Read Access Token to turn it on.",
        "مش مفعّل: الصق الـ API Read Access Token بتاع TMDB عشان يشتغل.",
    )
    val tmdbToken get() = "TMDB API Key / Read Access Token"
    val tmdbCredit get() = "This product uses the TMDB API but is not endorsed or certified by TMDB."
    val saved get() = t("Saved", "اتحفظ")
    val about get() = t("About", "عن التطبيق")
    fun version(v: String) = t("Version $v", "النسخة $v")
    fun updatedAgo(text: String) = t("Updated $text", "اتحدّثت $text")
    val justNow get() = t("just now", "دلوقتي")
    fun minutesAgo(n: Long) = t("$n min ago", "من $n دقيقة")
    fun hoursAgo(n: Long) = t("$n h ago", "من $n ساعة")
    fun daysAgo(n: Long) = t("$n days ago", "من $n يوم")
    val dataFolder get() = t("Data folder", "فولدر البيانات")
    val openFolder get() = t("Open folder", "افتح الفولدر")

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
    val exitFullscreen get() = t("Exit full screen", "خروج من ملء الشاشة")
    val mute get() = t("Mute", "كتم")
    val nextEpisode get() = t("Next episode", "الحلقة الجاية")
    val previous get() = t("Previous", "السابق")
    val next get() = t("Next", "التالي")
    fun nextEpisodeIn(sec: Int) = t("Next episode in $sec s", "الحلقة الجاية خلال $sec ثانية")
    val playNow get() = t("Play now", "شغّل دلوقتي")
    val buffering get() = t("Buffering…", "جاري التحميل…")
    fun playbackError(msg: String) = t("Playback error: $msg", "خطأ في التشغيل: $msg")
    val streamFailed get() = t(
        "The stream didn't open. The channel may be down, or the subscription is in use on another device.",
        "البث مش راضي يفتح. ممكن القناة واقفة، أو الاشتراك شغّال على جهاز تاني.",
    )
    val vlcMissing get() = t(
        "The video engine (VLC) wasn't found. Reinstall the app, or install VLC media player (64-bit).",
        "محرك الفيديو (VLC) مش موجود. ثبّت التطبيق تاني، أو نزّل VLC media player نسخة 64-bit.",
    )
    val nowOn get() = t("Now", "دلوقتي")
    val nextOn get() = t("Next", "بعدها")
    val keysHelp get() = t(
        "Space: play/pause · ←/→: seek · ↑/↓: volume · PgUp/PgDn: channel · F: full screen · Esc: back",
        "Space: تشغيل/إيقاف · ←/→: تقديم وتأخير · ↑/↓: الصوت · PgUp/PgDn: القناة · F: ملء الشاشة · Esc: رجوع",
    )

    val layoutStyle get() = t("Layout", "شكل التطبيق")
    val layoutGlass get() = t("Floating glass", "زجاج طاير")
    val layoutCinematic get() = t("Cinematic (Apple TV style)", "سينمائي (زي Apple TV)")
    val myList get() = t("My list", "قايمتي")
    val trending get() = t("Trending", "الأكثر مشاهدة")
    val newOnes get() = t("New", "جديد")
    val watch get() = t("Watch", "مشاهدة")
    val details get() = t("Details", "التفاصيل")
    val youMightLike get() = t("You might like", "ممكن يعجبك")
    val newEpisodes get() = t("New series", "مسلسلات جديدة")
    fun minutesLeft(n: Long) = t("$n min left", "باقي $n دقيقة")

    // Downloads
    val downloads get() = t("Downloads", "التحميلات")
    val download get() = t("Download", "تحميل")
    val downloadQueued get() = t("Waiting…", "في الانتظار…")
    fun downloading(p: Int) = t("Downloading $p%", "جاري التحميل $p%")
    val downloadingNoSize get() = t("Downloading…", "جاري التحميل…")
    val downloaded get() = t("Downloaded · plays without internet", "تم التحميل · يشتغل من غير نت")
    val downloadPaused get() = t("Paused", "متوقف مؤقتًا")
    val downloadFailed get() = t("Download failed", "فشل التحميل")
    val pause get() = t("Pause", "إيقاف مؤقت")
    val resumeDownload get() = t("Resume", "كمّل")
    val retryDownload get() = t("Try again", "جرّب تاني")
    val downloadsEmpty get() = t("No downloads yet", "مفيش تحميلات لسه")
    val downloadsEmptyHint get() = t(
        "Click the download button on any movie or episode to watch it without internet.",
        "دوس على زرار التحميل في أي فيلم أو حلقة عشان تتفرج عليها من غير نت.",
    )
    fun downloadsSummary(n: Int, size: String) = t("$n items · $size", "$n عنصر · $size")
    val downloadFolder get() = t("Download folder", "فولدر التحميلات")
    val change get() = t("Change", "تغيير")
    val deleteDownloadQ get() = t("Delete the downloaded file?", "حذف الملف المحمّل؟")
    val downloadSeason get() = t("Download season", "تحميل الموسم")

    // Subtitles online
    val searchSubtitles get() = t("Search subtitles online…", "دوّر على ترجمة أونلاين…")
    val onlineSubtitles get() = t("Online subtitles (OpenSubtitles)", "ترجمة أونلاين (OpenSubtitles)")
    val subtitleSize get() = t("Subtitle size", "حجم الترجمة")
    val sizeSmall get() = t("Small", "صغير")
    val sizeNormal get() = t("Normal", "عادي")
    val sizeLarge get() = t("Large", "كبير")
    val sizeXLarge get() = t("Very large", "كبير جدًا")
    val searchLanguages get() = t("Search in", "دوّر بلغة")
    val osKey get() = "OpenSubtitles API key"
    val osUser get() = t("OpenSubtitles username (optional)", "اسم المستخدم في OpenSubtitles (اختياري)")
    val osPass get() = t("Password (optional)", "كلمة المرور (اختياري)")
    val osHint get() = t(
        "Free key from opensubtitles.com/consumers. Without an account: 5 downloads a day; with a free account: 20.",
        "مفتاح مجاني من opensubtitles.com/consumers. من غير حساب: 5 تحميلات في اليوم، وبحساب مجاني: 20.",
    )
    val osNoKey get() = t("Add an OpenSubtitles API key in Settings first.", "حط مفتاح OpenSubtitles في الإعدادات الأول.")
    val osBadKey get() = t("The OpenSubtitles key isn't accepted.", "مفتاح OpenSubtitles مش مقبول.")
    val osLoginFailed get() = t("OpenSubtitles login failed. Check the username and password.", "تسجيل الدخول في OpenSubtitles فشل. راجع الاسم والباسورد.")
    val osLimit get() = t("Today's download limit is used up. Try tomorrow, or add a free account in Settings.", "خلصت تحميلات النهارده. جرّب بكرة، أو ضيف حساب مجاني في الإعدادات.")
    val osNetwork get() = t("Couldn't reach OpenSubtitles.", "مش قادر يوصل لـ OpenSubtitles.")
    val searching get() = t("Searching…", "بيدوّر…")
    val subtitleLoaded get() = t("Subtitle on", "الترجمة اشتغلت")
    val savedSubtitlesTitle get() = t("Downloaded subtitles", "ترجمات محمّلة")

    // Sync
    val sync get() = t("Sync & account", "المزامنة والحساب")
    val syncOff get() = t(
        "Sync isn't set up in this build (the GOOGLE_SERVICES_JSON secret is missing).",
        "المزامنة مش متظبطة في النسخة دي (السر GOOGLE_SERVICES_JSON ناقص).",
    )
    val syncHint get() = t(
        "Favorites, continue watching and watched marks stay the same as on your phone and TV.",
        "المفضلة وكمّل المشاهدة وعلامات اتشافت بتبقى نفسها زي الموبايل والتلفزيون.",
    )
    val signInGoogle get() = t("Sign in with Google", "تسجيل الدخول بجوجل")
    val signInBrowser get() = t("Finish signing in in the browser that opened…", "كمّل تسجيل الدخول في المتصفح اللي اتفتح…")
    val linkPhone get() = t("Link with my phone", "اربط بالموبايل")
    fun linkCode(code: String) = t(
        "On your phone (signed in with Google): Settings → Link a TV, and enter this code: $code",
        "من موبايلك (وإنت مسجّل بجوجل): الإعدادات ← ربط تي في، واكتب الكود ده: $code",
    )
    fun signedInAs(who: String) = t("Signed in as $who", "مسجّل دخول باسم $who")
    val linkedToPhone get() = t("Linked to your phone's account", "مربوط بحساب الموبايل")
    val signOut get() = t("Sign out", "تسجيل الخروج")
    val syncNow get() = t("Sync now", "زامن دلوقتي")
    fun lastSync(text: String) = t("Last sync $text", "آخر مزامنة $text")
    val googleNotSetUp get() = t(
        "Google sign-in in the browser needs the GOOGLE_DESKTOP_CLIENT_ID secret; linking with the phone works now.",
        "تسجيل الدخول بجوجل من المتصفح محتاج السر GOOGLE_DESKTOP_CLIENT_ID؛ الربط بالموبايل شغّال دلوقتي.",
    )

    // Errors
    fun errForbidden(code: Int) = t(
        "The server refused access (code $code). Check the subscription with your provider.",
        "السيرفر منع الدخول (كود $code). راجع الاشتراك مع مزود الخدمة.",
    )
    val errNotFound get() = t("The server address looks wrong. Check the server URL.", "عنوان السيرفر شكله غلط. راجع رابط السيرفر.")
    fun errBlocked(code: Int) = t(
        "The server refused the request (code $code). The subscription may be blocked for a while, expired, or in use on its maximum number of devices.",
        "السيرفر رفض الطلب (كود $code). غالبًا الاشتراك محظور مؤقتًا، أو منتهي، أو شغّال على أقصى عدد أجهزة. استنى شوية أو كلّم مزود الخدمة.",
    )
    fun errServer(code: Int) = t("The server has a problem right now (code $code). Try later.", "السيرفر فيه مشكلة دلوقتي (كود $code). جرّب بعدين.")
    fun errHttp(code: Int) = t("The server answered with an error (code $code).", "السيرفر رد بخطأ (كود $code).")
    val errNoHost get() = t("Can't find the server. Check the URL and the internet.", "مش لاقي السيرفر. راجع الرابط والنت.")
    val errTimeout get() = t("The server isn't answering. Try again in a bit.", "السيرفر مش بيرد. جرّب كمان شوية.")
    val errConnect get() = t("Can't connect to the server. Check the URL and port.", "مش قادر يتصل بالسيرفر. راجع الرابط ورقم البورت.")
    val errSsl get() = t("The secure connection failed. Try http:// instead of https://.", "الاتصال الآمن فشل. جرّب http:// بدل https://.")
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
