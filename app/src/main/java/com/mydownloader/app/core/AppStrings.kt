package com.mydownloader.app.core

data class AppLanguageOption(
    val code: String,
    val nativeName: String,
    val englishName: String
)

data class UiStrings(
    val tabHome: String,
    val tabUrl: String,
    val tabHistory: String,
    val tabProfile: String,
    val searchHint: String,
    val recentSearches: String,
    val clearAll: String,
    val download: String,
    val share: String,
    val copyLink: String,
    val noVideosYet: String,
    val tryAgain: String,
    val views: String,
    val subscribers: String,
    val like: String,
    val relatedVideos: String,
    val loadingVideo: String,
    val pasteLinkTitle: String,
    val pasteHint: String,
    val paste: String,
    val fetch: String,
    val fetching: String,
    val cancel: String,
    val musicAudio: String,
    val videoMerged: String,
    val best: String,
    val noVideoStreams: String,
    val downloads: String,
    val urlHistory: String,
    val all: String,
    val video: String,
    val music: String,
    val noDownloadsYet: String,
    val noUrlHistoryYet: String,
    val rename: String,
    val delete: String,
    val save: String,
    val nowPlaying: String,
    val profile: String,
    val editProfile: String,
    val yourName: String,
    val appearanceLang: String,
    val themeMode: String,
    val themeLight: String,
    val themeDark: String,
    val themeSystem: String,
    val appLanguage: String,
    val downloadSettings: String,
    val wifiOnly: String,
    val wifiOnlySub: String,
    val defaultQuality: String,
    val askEveryTime: String,
    val saveFolder: String,
    val privacyStorage: String,
    val connectedAccounts: String,
    val cookiesActive: String,
    val notSignedIn: String,
    val clearCache: String,
    val appInfo: String,
    val updateEngine: String,
    val updating: String,
    val shareApp: String,
    val version: String
)

object AppStrings {

    val supportedLanguages = listOf(
        AppLanguageOption("en", "English", "English"),
        AppLanguageOption("hi", "हिन्दी", "Hindi"),
        AppLanguageOption("or", "ଓଡ଼ିଆ", "Odia"),
        AppLanguageOption("bn", "বাংলা", "Bengali"),
        AppLanguageOption("mr", "मराठी", "Marathi"),
        AppLanguageOption("gu", "ગુજરાતી", "Gujarati"),
        AppLanguageOption("ta", "தமிழ்", "Tamil"),
        AppLanguageOption("te", "తెలుగు", "Telugu"),
        AppLanguageOption("pa", "ਪੰਜਾਬੀ", "Punjabi"),
        AppLanguageOption("ur", "اردو", "Urdu"),
        AppLanguageOption("kn", "ಕನ್ನಡ", "Kannada"),
        AppLanguageOption("ml", "മലയാളം", "Malayalam"),
        AppLanguageOption("es", "Español", "Spanish"),
        AppLanguageOption("ar", "العربية", "Arabic")
    )

    private val en = UiStrings(
        tabHome = "Home",
        tabUrl = "URL",
        tabHistory = "History",
        tabProfile = "Profile",
        searchHint = "Search YouTube videos...",
        recentSearches = "Recent Searches",
        clearAll = "Clear All",
        download = "Download",
        share = "Share",
        copyLink = "Copy Link",
        noVideosYet = "Pull down to load trending videos",
        tryAgain = "Retry",
        views = "views",
        subscribers = "subscribers",
        like = "Like",
        relatedVideos = "Up Next",
        loadingVideo = "Loading player...",
        pasteLinkTitle = "Paste Video or Music Link",
        pasteHint = "YouTube, Instagram, Facebook, X link...",
        paste = "Paste",
        fetch = "Fetch",
        fetching = "Fetching...",
        cancel = "Cancel",
        musicAudio = "Music (MP3)",
        videoMerged = "Video (MP4)",
        best = "Best",
        noVideoStreams = "Audio only link",
        downloads = "Downloads",
        urlHistory = "URL History",
        all = "All",
        video = "Video",
        music = "Music",
        noDownloadsYet = "No downloads yet.\nDownload from Home or URL tab.",
        noUrlHistoryYet = "No pasted links yet.\nLinks fetched in URL tab appear here.",
        rename = "Rename",
        delete = "Delete",
        save = "Save",
        nowPlaying = "Now Playing",
        profile = "Profile",
        editProfile = "Edit Profile",
        yourName = "Your Name",
        appearanceLang = "Appearance & Language",
        themeMode = "Theme Mode",
        themeLight = "Light",
        themeDark = "Dark",
        themeSystem = "System",
        appLanguage = "App Language",
        downloadSettings = "Download Settings",
        wifiOnly = "Wi-Fi Only Download",
        wifiOnlySub = "Save mobile data on large videos",
        defaultQuality = "Default Quality",
        askEveryTime = "Ask every time",
        saveFolder = "Save Folder",
        privacyStorage = "Privacy & Storage",
        connectedAccounts = "Connected Accounts",
        cookiesActive = "Signed in (On-device)",
        notSignedIn = "Optional login for restricted links",
        clearCache = "Clear Cache",
        appInfo = "App Info",
        updateEngine = "Update Download Engine",
        updating = "Updating...",
        shareApp = "Share QYVRO",
        version = "Version"
    )

    private val hi = UiStrings(
        tabHome = "होम",
        tabUrl = "URL",
        tabHistory = "हिस्ट्री",
        tabProfile = "प्रोफ़ाइल",
        searchHint = "YouTube वीडियो खोजें...",
        recentSearches = "हाल की खोजें",
        clearAll = "सब हटाएँ",
        download = "डाउनलोड",
        share = "शेयर",
        copyLink = "लिंक कॉपी करें",
        noVideosYet = "वीडियो लोड करने के लिए नीचे खींचें",
        tryAgain = "फिर कोशिश करें",
        views = "व्यूज़",
        subscribers = "सब्सक्राइबर्स",
        like = "लाइक",
        relatedVideos = "अगले वीडियो",
        loadingVideo = "प्लेयर लोड हो रहा है...",
        pasteLinkTitle = "वीडियो या म्यूज़िक लिंक पेस्ट करें",
        pasteHint = "YouTube, Instagram, Facebook, X लिंक...",
        paste = "पेस्ट",
        fetch = "लाएँ",
        fetching = "खोज रहा है...",
        cancel = "रद्द करें",
        musicAudio = "म्यूज़िक (MP3)",
        videoMerged = "वीडियो (MP4)",
        best = "बेस्ट",
        noVideoStreams = "केवल ऑडियो उपलब्ध",
        downloads = "डाउनलोड्स",
        urlHistory = "URL हिस्ट्री",
        all = "सभी",
        video = "वीडियो",
        music = "म्यूज़िक",
        noDownloadsYet = "अभी कोई डाउनलोड नहीं है।\nहोम या URL टैब से डाउनलोड करें।",
        noUrlHistoryYet = "अभी कोई लिंक सेव नहीं है।\nURL टैब के लिंक यहाँ दिखेंगे।",
        rename = "नाम बदलें",
        delete = "डिलीट",
        save = "सेव करें",
        nowPlaying = "चल रहा है",
        profile = "प्रोफ़ाइल",
        editProfile = "प्रोफ़ाइल बदलें",
        yourName = "आपका नाम",
        appearanceLang = "थीम और भाषा",
        themeMode = "थीम मोड",
        themeLight = "लाइट",
        themeDark = "डार्क",
        themeSystem = "सिस्टम",
        appLanguage = "ऐप की भाषा",
        downloadSettings = "डाउनलोड सेटिंग्स",
        wifiOnly = "केवल Wi-Fi डाउनलोड",
        wifiOnlySub = "मोबाइल डेटा बचाने के लिए",
        defaultQuality = "डिफ़ॉल्ट क्वालिटी",
        askEveryTime = "हर बार पूछें",
        saveFolder = "सेव फ़ोल्डर",
        privacyStorage = "प्राइवेसी और स्टोरेज",
        connectedAccounts = "जुड़े हुए अकाउंट",
        cookiesActive = "लॉग-इन सक्रिय",
        notSignedIn = "प्राइवेट लिंक के लिए वैकल्पिक लॉग-इन",
        clearCache = "कैश साफ़ करें",
        appInfo = "ऐप जानकारी",
        updateEngine = "डाउनलोड इंजन अपडेट करें",
        updating = "अपडेट हो रहा है...",
        shareApp = "QYVRO शेयर करें",
        version = "वर्ज़न"
    )

    private val orLang = UiStrings(
        tabHome = "ହୋମ୍",
        tabUrl = "URL",
        tabHistory = "ହିଷ୍ଟ୍ରି",
        tabProfile = "ପ୍ରୋଫାଇଲ୍",
        searchHint = "YouTube ଭିଡିଓ ଖୋଜନ୍ତୁ...",
        recentSearches = "ନିକଟତମ ସର୍ଚ୍ଚ",
        clearAll = "ସବୁ ସଫା କରନ୍ତୁ",
        download = "ଡାଉନଲୋଡ୍",
        share = "ସେୟାର୍",
        copyLink = "ଲିଙ୍କ୍ କପି କରନ୍ତୁ",
        noVideosYet = "ଭିଡିଓ ଲୋଡ୍ କରିବାକୁ ତଳକୁ ଟାଣନ୍ତୁ",
        tryAgain = "ପୁଣି ଚେଷ୍ଟା କରନ୍ତୁ",
        views = "ଭ୍ୟୁଜ୍",
        subscribers = "ସବସ୍କ୍ରାଇବର୍",
        like = "ଲାଇକ୍",
        relatedVideos = "ପରବର୍ତ୍ତୀ ଭିଡିଓ",
        loadingVideo = "ପ୍ଲେୟାର୍ ଲୋଡ୍ ହେଉଛି...",
        pasteLinkTitle = "ଭିଡିଓ କିମ୍ବା ମ୍ୟୁଜିକ୍ ଲିଙ୍କ୍ ପେଷ୍ଟ କରନ୍ତୁ",
        pasteHint = "YouTube, Instagram, Facebook, X ଲିଙ୍କ୍...",
        paste = "ପେଷ୍ଟ",
        fetch = "ଆଣନ୍ତୁ",
        fetching = "ଖୋଜୁଛି...",
        cancel = "ବାତିଲ୍",
        musicAudio = "ମ୍ୟୁଜିକ୍ (MP3)",
        videoMerged = "ଭିଡିଓ (MP4)",
        best = "ବେଷ୍ଟ",
        noVideoStreams = "କେବଳ ଅଡିଓ ଉପଲବ୍ଧ",
        downloads = "ଡାଉନଲୋଡ୍ସ",
        urlHistory = "URL ହିଷ୍ଟ୍ରି",
        all = "ସବୁ",
        video = "ଭିଡିଓ",
        music = "ମ୍ୟୁଜିକ୍",
        noDownloadsYet = "ଏପର୍ଯ୍ୟନ୍ତ କୌଣସି ଡାଉନଲୋଡ୍ ନାହିଁ।",
        noUrlHistoryYet = "ଏପର୍ଯ୍ୟନ୍ତ କୌଣସି ଲିଙ୍କ୍ ସେଭ୍ ହୋଇନାହିଁ।",
        rename = "ନାମ ବଦଳାନ୍ତୁ",
        delete = "ଡିଲିଟ୍",
        save = "ସେଭ୍",
        nowPlaying = "ବର୍ତ୍ତମାନ ଚାଲୁଛି",
        profile = "ପ୍ରୋଫାଇଲ୍",
        editProfile = "ପ୍ରୋଫାଇଲ୍ ସମ୍ପାଦନା",
        yourName = "ଆପଣଙ୍କ ନାମ",
        appearanceLang = "ଥିମ୍ ଏବଂ ଭାଷା",
        themeMode = "ଥିମ୍ ମୋଡ୍",
        themeLight = "ଲାଇଟ୍",
        themeDark = "ଡାର୍କ",
        themeSystem = "ସିଷ୍ଟମ୍",
        appLanguage = "ଆପ୍ ଭାଷା",
        downloadSettings = "ଡାଉନଲୋଡ୍ ସେଟିଂସ୍",
        wifiOnly = "କେବଳ Wi-Fi ଡାଉନଲୋଡ୍",
        wifiOnlySub = "ମୋବାଇଲ୍ ଡାଟା ବଞ୍ଚାନ୍ତୁ",
        defaultQuality = "ଡିଫଲ୍ଟ କ୍ୱାଲିଟି",
        askEveryTime = "ପ୍ରତିଥର ପଚାରନ୍ତୁ",
        saveFolder = "ସେଭ୍ ଫୋଲ୍ଡର୍",
        privacyStorage = "ପ୍ରାଇଭେସି ଓ ଷ୍ଟୋରେଜ୍",
        connectedAccounts = "ସଂଯୁକ୍ତ ଆକାଉଣ୍ଟ୍",
        cookiesActive = "ଲଗଇନ୍ ସକ୍ରିୟ ଅଛି",
        notSignedIn = "ବୈକଳ୍ପିକ ଲଗଇନ୍",
        clearCache = "କ୍ୟାସ୍ ସଫା କରନ୍ତୁ",
        appInfo = "ଆପ୍ ସୂଚନା",
        updateEngine = "ଇଞ୍ଜିନ୍ ଅପଡେଟ୍ କରନ୍ତୁ",
        updating = "ଅପଡେଟ୍ ହେଉଛି...",
        shareApp = "QYVRO ସେୟାର୍ କରନ୍ତୁ",
        version = "ଭର୍ସନ୍"
    )

    private val bn = en.copy(
        tabHome = "হোম", tabUrl = "URL", tabHistory = "হিস্ট্রি", tabProfile = "প্রোফাইল",
        searchHint = "YouTube ভিডিও খুঁজুন...", recentSearches = "সাম্প্রতিক অনুসন্ধান", clearAll = "সব মুছুন",
        download = "ডাউনলোড", share = "শেয়ার", copyLink = "লিঙ্ক কপি", tryAgain = "আবার চেষ্টা করুন",
        pasteLinkTitle = "ভিডিও বা মিউজিক লিঙ্ক পেস্ট করুন", paste = "পেস্ট", fetch = "খুঁজুন", fetching = "লোড হচ্ছে...",
        cancel = "বাতিল", musicAudio = "মিউজিক (MP3)", videoMerged = "ভিডিও (MP4)", downloads = "ডাউনলোডস",
        urlHistory = "URL হিস্ট্রি", all = "সব", video = "ভিডিও", music = "মিউজিক",
        rename = "নাম বদলান", delete = "মুছুন", save = "সেভ", profile = "প্রোফাইল",
        appearanceLang = "থিম ও ভাষা", themeMode = "থিম মোড", themeLight = "লাইট", themeDark = "ডার্ক", themeSystem = "সিস্টেম",
        appLanguage = "অ্যাপের ভাষা", downloadSettings = "ডাউনলোড সেটিংস", wifiOnly = "শুধু Wi-Fi ডাউনলোড",
        defaultQuality = "ডিফল্ট কোয়ালিটি", askEveryTime = "প্রতিবার জিজ্ঞাসা করুন", saveFolder = "সেভ ফোল্ডার",
        privacyStorage = "প্রাইভেসি ও স্টোরেজ", connectedAccounts = "যুক্ত অ্যাকাউন্ট", clearCache = "ক্যাশ পরিষ্কার",
        appInfo = "অ্যাপ তথ্য", updateEngine = "ইঞ্জিন আপডেট", shareApp = "QYVRO শেয়ার করুন", version = "ভার্সন"
    )

    private val mr = en.copy(
        tabHome = "होम", tabUrl = "URL", tabHistory = "हिस्ट्री", tabProfile = "प्रोफाइल",
        searchHint = "YouTube व्हिडिओ शोधा...", recentSearches = "अलीकडील शोध", clearAll = "सर्व साफ करा",
        download = "डाउनलोड", share = "शेअर", copyLink = "लिंक कॉपी करा", tryAgain = "पुन्हा प्रयत्न करा",
        pasteLinkTitle = "व्हिडिओ किंवा म्युझिक लिंक पेस्ट करा", paste = "पेस्ट", fetch = "आणा", fetching = "शोधत आहे...",
        cancel = "रद्द करा", musicAudio = "म्युझिक (MP3)", videoMerged = "व्हिडिओ (MP4)", downloads = "डाउनलोड्स",
        urlHistory = "URL हिस्ट्री", all = "सर्व", video = "व्हिडिओ", music = "म्युझिक",
        rename = "नाव बदला", delete = "डिलीट", save = "सेव्ह", profile = "प्रोफाइल",
        appearanceLang = "थीम आणि भाषा", themeMode = "थीम मोड", themeLight = "लाइट", themeDark = "डार्क", themeSystem = "सिस्टम",
        appLanguage = "अॅप भाषा", downloadSettings = "डाउनलोड सेटिंग्ज", wifiOnly = "फक्त Wi-Fi डाउनलोड",
        defaultQuality = "डिफॉल्ट क्वालिटी", askEveryTime = "प्रत्येक वेळी विचारा", saveFolder = "सेव्ह फोल्डर",
        privacyStorage = "प्रायव्हसी आणि स्टोरेज", connectedAccounts = "जोडलेली खाती", clearCache = "कॅश साफ करा",
        appInfo = "अॅप माहिती", updateEngine = "इंजिन अपडेट करा", shareApp = "QYVRO शेअर करा", version = "आवृत्ती"
    )

    private val gu = en.copy(
        tabHome = "હોમ", tabUrl = "URL", tabHistory = "હિસ્ટ્રી", tabProfile = "પ્રોફાઇલ",
        searchHint = "YouTube વિડિઓ શોધો...", clearAll = "બધું સાફ કરો", download = "ડાઉનલોડ", share = "શેર",
        copyLink = "લિંક કોપી", pasteLinkTitle = "વિડિઓ અથવા મ્યુઝિક લિંક પેસ્ટ કરો", paste = "પેસ્ટ", fetch = "લાવો",
        cancel = "રદ કરો", downloads = "ડાઉનલોડ્સ", urlHistory = "URL હિસ્ટ્રી", all = "બધા", video = "વિડિઓ", music = "મ્યુઝિક",
        rename = "નામ બદલો", delete = "ડિલીટ", save = "સેવ", profile = "પ્રોફાઇલ", appearanceLang = "થીમ અને ભાષા",
        themeMode = "થીમ મોડ", themeLight = "લાઇટ", themeDark = "ડાર્ક", themeSystem = "સિસ્ટમ", appLanguage = "એપ ભાષા",
        downloadSettings = "ડાઉનલોડ સેટિંગ્સ", wifiOnly = "માત્ર Wi-Fi ડાઉનલોડ", defaultQuality = "ડિફોલ્ટ ક્વોલિટી",
        clearCache = "કેશ સાફ કરો", updateEngine = "એન્જિન અપડેટ", shareApp = "QYVRO શેર કરો", version = "વર્ઝન"
    )

    private val ta = en.copy(
        tabHome = "முகப்பு", tabUrl = "URL", tabHistory = "வரலாறு", tabProfile = "சுயவிவரம்",
        searchHint = "YouTube வீடியோ தேடுங்கள்...", clearAll = "அனைத்தும் அழி", download = "பதிவிறக்கு", share = "பகிர்",
        copyLink = "இணைப்பை நகலெடு", pasteLinkTitle = "வீடியோ / இசை இணைப்பை ஒட்டுக", paste = "ஒட்டு", fetch = "எடு",
        cancel = "ரத்து", downloads = "பதிவிறக்கங்கள்", urlHistory = "URL வரலாறு", all = "அனைத்தும்", video = "வீடியோ", music = "இசை",
        rename = "பெயர் மாற்று", delete = "நீக்கு", save = "சேமி", profile = "சுயவிவரம்", appearanceLang = "தீம் & மொழி",
        themeMode = "தீம்", themeLight = "லைட்", themeDark = "டார்க்", themeSystem = "சிஸ்டம்", appLanguage = "மொழி",
        downloadSettings = "பதிவிறக்க அமைப்புகள்", wifiOnly = "Wi-Fi மட்டும்", clearCache = "கேச் அழி",
        updateEngine = "இயந்திரம் புதுப்பி", shareApp = "QYVRO பகிர்", version = "பதிப்பு"
    )

    private val te = en.copy(
        tabHome = "హోమ్", tabUrl = "URL", tabHistory = "హిస్టరీ", tabProfile = "ప్రొఫైల్",
        searchHint = "YouTube వీడియోలు వెతకండి...", clearAll = "అన్నీ తొలగించు", download = "డౌన్‌లోడ్", share = "షేర్",
        copyLink = "లింక్ కాపీ", pasteLinkTitle = "వీడియో లేదా మ్యూజిక్ లింక్ పేస్ట్ చేయండి", paste = "పేస్ట్", fetch = "తీసుకురా",
        cancel = "రద్దు", downloads = "డౌన్‌లోడ్లు", urlHistory = "URL హిస్టరీ", all = "అన్నీ", video = "వీడియో", music = "మ్యూజిక్",
        rename = "పేరు మార్చు", delete = "తొలగించు", save = "సేవ్", profile = "ప్రొఫైల్", appearanceLang = "థీమ్ & భాష",
        themeMode = "థీమ్ మోడ్", themeLight = "లైట్", themeDark = "డార్క్", themeSystem = "సిస్టమ్", appLanguage = "యాప్ భాష",
        downloadSettings = "డౌన్‌లోడ్ సెట్టింగ్‌లు", wifiOnly = "Wi-Fi మాత్రమే", clearCache = "క్యాష్ క్లియర్",
        updateEngine = "ఇంజిన్ అప్‌డేట్", shareApp = "QYVRO షేర్", version = "వెర్షన్"
    )

    private val pa = en.copy(
        tabHome = "ਹੋਮ", tabUrl = "URL", tabHistory = "ਹਿਸਟਰੀ", tabProfile = "ਪ੍ਰੋਫ਼ਾਈਲ",
        searchHint = "YouTube ਵੀਡੀਓ ਖੋਜੋ...", clearAll = "ਸਭ ਸਾਫ਼ ਕਰੋ", download = "ਡਾਊਨਲੋਡ", share = "ਸ਼ੇਅਰ",
        copyLink = "ਲਿੰਕ ਕਾਪੀ", pasteLinkTitle = "ਵੀਡੀਓ ਜਾਂ ਮਿਊਜ਼ਿਕ ਲਿੰਕ ਪੇਸਟ ਕਰੋ", paste = "ਪੇਸਟ", fetch = "ਲਿਆਓ",
        cancel = "ਰੱਦ ਕਰੋ", downloads = "ਡਾਊਨਲੋਡਸ", urlHistory = "URL ਹਿਸਟਰੀ", all = "ਸਭ", video = "ਵੀਡੀਓ", music = "ਮਿਊਜ਼ਿਕ",
        rename = "ਨਾਮ ਬਦਲੋ", delete = "ਮਿਟਾਓ", save = "ਸੇਵ", profile = "ਪ੍ਰੋਫ਼ਾਈਲ", appearanceLang = "ਥੀਮ ਅਤੇ ਭਾਸ਼ਾ",
        themeMode = "ਥੀਮ ਮੋਡ", themeLight = "ਲਾਈਟ", themeDark = "ਡਾਰਕ", themeSystem = "ਸਿਸਟਮ", appLanguage = "ਐਪ ਭਾਸ਼ਾ",
        downloadSettings = "ਡਾਊਨਲੋਡ ਸੈਟਿੰਗਾਂ", wifiOnly = "ਸਿਰਫ਼ Wi-Fi ਡਾਊਨਲੋਡ", clearCache = "ਕੈਸ਼ ਸਾਫ਼ ਕਰੋ",
        updateEngine = "ਇੰਜਣ ਅੱਪਡੇਟ", shareApp = "QYVRO ਸ਼ੇਅਰ ਕਰੋ", version = "ਵਰਜ਼ਨ"
    )

    private val ur = en.copy(
        tabHome = "ہوم", tabUrl = "URL", tabHistory = "ہسٹری", tabProfile = "پروفائل",
        searchHint = "YouTube ویڈیوز تلاش کریں...", clearAll = "سب صاف کریں", download = "ڈاؤن لوڈ", share = "شیئر",
        copyLink = "لنک کاپی کریں", pasteLinkTitle = "ویڈیو یا میوزک لنک پیسٹ کریں", paste = "پیسٹ", fetch = "لائیں",
        cancel = "منسوخ", downloads = "ڈاؤن لوڈز", urlHistory = "URL ہسٹری", all = "سب", video = "ویڈیو", music = "میوزک",
        rename = "نام بدلیں", delete = "حذف کریں", save = "محفوظ کریں", profile = "پروفائل", appearanceLang = "تھیم اور زبان",
        themeMode = "تھیم موڈ", themeLight = "لائٹ", themeDark = "ڈارک", themeSystem = "سسٹم", appLanguage = "ایپ کی زبان",
        downloadSettings = "ڈاؤن لوڈ سیٹنگز", wifiOnly = "صرف Wi-Fi ڈاؤن لوڈ", clearCache = "کیش صاف کریں",
        updateEngine = "انجن اپ ڈیٹ کریں", shareApp = "QYVRO شیئر کریں", version = "ورژن"
    )

    private val kn = en.copy(
        tabHome = "ಹೋಮ್", tabUrl = "URL", tabHistory = "ಇತಿಹಾಸ", tabProfile = "ಪ್ರೊಫೈಲ್",
        searchHint = "YouTube ವೀಡಿಯೊ ಹುಡುಕಿ...", clearAll = "ಎಲ್ಲಾ ಅಳಿಸಿ", download = "ಡೌನ್‌ಲೋಡ್", share = "ಹಂಚಿಕೊಳ್ಳಿ",
        paste = "ಪೇಸ್ಟ್", fetch = "ತನ್ನಿ", cancel = "ರದ್ದು", downloads = "ಡೌನ್‌ಲೋಡ್‌ಗಳು", urlHistory = "URL ಇತಿಹಾಸ",
        all = "ಎಲ್ಲಾ", video = "ವೀಡಿಯೊ", music = "ಸಂಗೀತ", rename = "ಹೆಸರು ಬದಲಿಸಿ", delete = "ಅಳಿಸಿ", save = "ಉಳಿಸಿ",
        profile = "ಪ್ರೊಫೈಲ್", themeMode = "ಥೀಮ್", themeLight = "ಲೈಟ್", themeDark = "ಡಾರ್ಕ್", themeSystem = "ಸಿಸ್ಟಮ್",
        appLanguage = "ಭಾಷೆ", clearCache = "ಕ್ಯಾಶ್ ಅಳಿಸಿ", updateEngine = "ಎಂಜಿನ್ ಅಪ್‌ಡೇಟ್", shareApp = "QYVRO ಹಂಚಿಕೊಳ್ಳಿ"
    )

    private val ml = en.copy(
        tabHome = "ഹോം", tabUrl = "URL", tabHistory = "ഹിസ്റ്ററി", tabProfile = "പ്രൊഫൈൽ",
        searchHint = "YouTube വീഡിയോ തിരയുക...", clearAll = "എല്ലാം മായ്ക്കുക", download = "ഡൗൺലോഡ്", share = "ഷെയർ",
        paste = "പേസ്റ്റ്", fetch = "കൊണ്ടുവരിക", cancel = "റദ്ദാക്കുക", downloads = "ഡൗൺലോഡുകൾ", urlHistory = "URL ഹിസ്റ്ററി",
        all = "എല്ലാം", video = "വീഡിയോ", music = "സംഗീതം", rename = "പേര് മാറ്റുക", delete = "ഡിലീറ്റ്", save = "സേവ്",
        profile = "പ്രൊഫൈൽ", themeMode = "തീം", themeLight = "ലൈറ്റ്", themeDark = "ഡാർക്ക്", themeSystem = "സിസ്റ്റം",
        appLanguage = "ഭാഷ", clearCache = "കാഷെ മായ്ക്കുക", updateEngine = "എഞ്ചിൻ അപ്ഡേറ്റ്", shareApp = "QYVRO ഷെയർ"
    )

    private val es = en.copy(
        tabHome = "Inicio", tabUrl = "URL", tabHistory = "Historial", tabProfile = "Perfil",
        searchHint = "Buscar videos en YouTube...", recentSearches = "Búsquedas recientes", clearAll = "Borrar todo",
        download = "Descargar", share = "Compartir", copyLink = "Copiar enlace", tryAgain = "Reintentar",
        pasteLinkTitle = "Pegar enlace de video o música", paste = "Pegar", fetch = "Buscar", fetching = "Cargando...",
        cancel = "Cancelar", downloads = "Descargas", urlHistory = "Historial URL", all = "Todo", video = "Video", music = "Música",
        rename = "Renombrar", delete = "Eliminar", save = "Guardar", profile = "Perfil", appearanceLang = "Tema e idioma",
        themeMode = "Tema", themeLight = "Claro", themeDark = "Oscuro", themeSystem = "Sistema", appLanguage = "Idioma",
        downloadSettings = "Ajustes de descarga", wifiOnly = "Solo Wi-Fi", defaultQuality = "Calidad predeterminada",
        askEveryTime = "Preguntar siempre", saveFolder = "Carpeta", privacyStorage = "Privacidad y almacenamiento",
        connectedAccounts = "Cuentas conectadas", clearCache = "Limpiar caché", appInfo = "Información",
        updateEngine = "Actualizar motor", shareApp = "Compartir QYVRO", version = "Versión"
    )

    private val ar = en.copy(
        tabHome = "الرئيسية", tabUrl = "رابط", tabHistory = "السجل", tabProfile = "الملف",
        searchHint = "ابحث في يوتيوب...", recentSearches = "عمليات البحث الأخيرة", clearAll = "مسح الكل",
        download = "تنزيل", share = "مشاركة", copyLink = "نسخ الرابط", tryAgain = "إعادة المحاولة",
        pasteLinkTitle = "الصق رابط الفيديو أو الموسيقى", paste = "لصق", fetch = "جلب", fetching = "جاري التحميل...",
        cancel = "إلغاء", downloads = "التنزيلات", urlHistory = "سجل الروابط", all = "الكل", video = "فيديو", music = "موسيقى",
        rename = "إعادة تسمية", delete = "حذف", save = "حفظ", profile = "الملف الشخصي", appearanceLang = "المظهر واللغة",
        themeMode = "السمة", themeLight = "فاتح", themeDark = "داكن", themeSystem = "النظام", appLanguage = "لغة التطبيق",
        downloadSettings = "إعدادات التنزيل", wifiOnly = "Wi-Fi فقط", defaultQuality = "الجودة الافتراضية",
        askEveryTime = "اسأل كل مرة", saveFolder = "مجلد الحفظ", privacyStorage = "الخصوصية والتخزين",
        connectedAccounts = "الحسابات المتصلة", clearCache = "مسح الذاكرة المؤقتة", appInfo = "معلومات التطبيق",
        updateEngine = "تحديث المحرك", shareApp = "مشاركة QYVRO", version = "الإصدار"
    )

    fun forCode(code: String): UiStrings = when (code) {
        "hi" -> hi
        "or" -> orLang
        "bn" -> bn
        "mr" -> mr
        "gu" -> gu
        "ta" -> ta
        "te" -> te
        "pa" -> pa
        "ur" -> ur
        "kn" -> kn
        "ml" -> ml
        "es" -> es
        "ar" -> ar
        else -> en
    }

    fun displayNameFor(code: String): String =
        supportedLanguages.firstOrNull { it.code == code }?.let { "${it.nativeName} (${it.englishName})" }
            ?: "English"
}
