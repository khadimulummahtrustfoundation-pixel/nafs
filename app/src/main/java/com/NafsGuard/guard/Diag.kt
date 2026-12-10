package com.NafsGuard.guard

/** পরীক্ষার জন্য: পেজের লেখা পাহারা কেন কাজ করছে বা করছে না, সেটা হোমে দেখানোর তথ্য */
object Diag {
    @Volatile var show = false         // স্ট্যাটাস কার্ড দেখানো হবে কিনা (লোগোর নামে ৫ বার চাপলে)
    @Volatile var loopAt = 0L          // স্ক্যান লুপ সর্বশেষ কখন চলেছে
    @Volatile var pkg = ""             // সর্বশেষ দেখা (NafsGuard ছাড়া) অ্যাপ
    @Volatile var watched = false      // সেই অ্যাপে পাহারা চলছে কিনা
    @Volatile var rootNull = 0         // স্ক্রিনের তথ্য পাওয়া যায়নি এমন বার
    @Volatile var textNodes = 0        // সর্বশেষ পেজে কতগুলো লেখার অংশ পাওয়া গেছে
    @Volatile var textChars = 0
    @Volatile var textBad = -1         // সর্বশেষ পেজে খারাপ শব্দের সংখ্যা
    @Volatile var textAt = 0L
    @Volatile var reelPkg = ""         // Reels পাহারায় সর্বশেষ দেখা Facebook/Instagram অ্যাপ
    @Volatile var reelHit = "-"        // কোন সংকেত মিলে Reels ধরা পড়েছে
    @Volatile var reelAt = 0L
    @Volatile var reelWin = ""         // Facebook/Instagram-এর সর্বশেষ স্ক্রিনের ক্লাস নাম
    @Volatile var reelDump = ""        // স্ক্রিনে দেখা id/লেখার নমুনা (সংকেত ঠিক করার জন্য)
    @Volatile var lastBlock = "-"      // সর্বশেষ কোন সংকেতে ব্লক হয়েছিল
    @Volatile var lastBlockAt = 0L
    @Volatile var liteVideo = "-"      // Lite-এ সর্বশেষ দেখা video_view কতটা জায়গা জুড়ে ছিল
    @Volatile var liteVideoAt = 0L
    @Volatile var liteOcr = "-"        // Lite স্ক্রিনের ওপরের অংশে পড়া লেখা
    @Volatile var liteOcrAt = 0L
    @Volatile var imgInfo = "-"        // ছবি ব্লারের অবস্থা (কয়টা ছবি ধরা পড়ল)
    @Volatile var chatMode = "-"       // মেসেজিং অ্যাপে ইনবক্স না খোলা চ্যাট
    @Volatile var hideNote = ""        // ফেসবুক পোস্ট লুকানো কেন হয়নি তার কারণ/আশেপাশের বাটন
    @Volatile var hideNoteAt = 0L
    @Volatile var liteErr = ""         // স্ক্রিনশট/লেখা-পড়ায় সমস্যা হলে কারণ
}
