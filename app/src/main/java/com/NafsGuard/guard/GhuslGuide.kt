package com.NafsGuard.guard

import android.animation.ValueAnimator
import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.LinearLayout
import android.widget.TextView

/**
 * "ফরজ গোসলের নিয়ম" — হানাফি মাজহাব অনুযায়ী শিক্ষামূলক গাইড।
 * এটি শুধু পড়ে শেখার পেজ: কোনো চেকবক্স, সম্পন্ন বোতাম বা অগ্রগতি ট্র্যাকিং নেই।
 */
object GhuslGuide {

    private class Info(val title: String, val body: String)
    private class Step(val icon: String, val title: String, val body: String, val fard: String? = null, val sunnah: Boolean = true)

    // ---------- কনটেন্ট ----------

    private val WHEN = listOf(
        Info("স্বপ্নদোষের কারণে বীর্যপাত হলে",
            "ঘুমের মধ্যে বীর্যপাত হলে গোসল ফরজ। ঘুম থেকে উঠে শরীরে বা কাপড়ে বীর্য দেখতে পেলে গোসল করতে হবে, স্বপ্নের কথা মনে থাকুক বা না থাকুক। আর স্বপ্ন দেখেছেন কিন্তু কোনো আর্দ্রতা পাননি, তাহলে গোসল ফরজ হয় না। ভেজা জিনিসটি বীর্য না মযি, সেই সন্দেহ থাকলে আলেমের কাছে জেনে নিন।"),
        Info("জাগ্রত অবস্থায় বীর্যপাত হলে",
            "কামভাব ও উত্তেজনার সাথে জাগ্রত অবস্থায় বীর্য বের হলে গোসল ফরজ। তবে কামভাব ছাড়া, যেমন অসুস্থতা, প্রচণ্ড ঠান্ডা বা ভারী কিছু তোলার কারণে বীর্য বের হলে হানাফি মাজহাবে গোসল ফরজ হয় না; কিন্তু অজু ভেঙে যায়, তাই অজু করতে হবে।"),
        Info("স্বামী-স্ত্রীর সহবাস হলে, বীর্যপাত না হলেও",
            "স্বামী-স্ত্রীর সহবাসে পুরুষাঙ্গের অগ্রভাগ (সুপারি) প্রবেশ করলেই স্বামী ও স্ত্রী উভয়ের ওপর গোসল ফরজ হয়ে যায়। বীর্যপাত হোক বা না হোক, এতে কোনো পার্থক্য নেই।"),
        Info("নারীদের হায়েজ (মাসিক) শেষ হলে",
            "হায়েজের রক্ত পুরোপুরি বন্ধ হয়ে গেলে গোসল করা ফরজ। গোসল করার পরই নামাজ পড়া শুরু করতে হবে। হায়েজ চলা অবস্থায় নারীর ওপর নামাজ পড়া জায়েজ নয়।"),
        Info("নিফাস (সন্তান প্রসব-পরবর্তী রক্তপাত) শেষ হলে",
            "সন্তান প্রসবের পর রক্তপাত বন্ধ হলে গোসল ফরজ। নিফাসের সর্বোচ্চ মেয়াদ ৪০ দিন। এর আগেই রক্ত বন্ধ হলে তখনই গোসল করে নামাজ শুরু করতে হবে। ৪০ দিন পার হয়েও রক্ত চলতে থাকলে ৪০ দিন পূর্ণ হওয়ার পর গোসল করে নামাজ পড়তে হবে। এ বিষয়ে সন্দেহ থাকলে আলেম বা অভিজ্ঞ কোনো নারীর কাছ থেকে জেনে নিন।")
    )

    private val FARDS = listOf(
        Info("কুলি করা",
            "মুখের ভেতরে ভালোভাবে পানি পৌঁছাতে হবে। হানাফি মাজহাব অনুযায়ী কুলি করা ফরজ। রোজা না থাকলে গড়গড়া করে নেওয়া সুন্নাত; রোজা অবস্থায় গড়গড়া করবেন না।"),
        Info("নাকে পানি দেওয়া",
            "নাকের নরম অংশ পর্যন্ত পানি পৌঁছাতে হবে। নাকের ভেতরে শুকনো ময়লা বা শক্ত হয়ে যাওয়া শ্লেষ্মা থাকলে আগে তা পরিষ্কার করে নিন, যাতে পানি ঠিকমতো পৌঁছায়।"),
        Info("পুরো শরীর ধোয়া",
            "মাথার চুল থেকে পায়ের আঙুল পর্যন্ত শরীরের প্রতিটি অংশে পানি পৌঁছাতে হবে। কোনো অংশ শুকনো রাখা যাবে না।")
    )

    private val STEPS = listOf(
        Step("sparkle", "নিয়ত করা",
            "অপবিত্রতা থেকে পবিত্র হওয়ার উদ্দেশ্যে মনে মনে নিয়ত করা। মুখে নিয়ত উচ্চারণ করা বাধ্যতামূলক নয়।"),
        Step("book", "বিসমিল্লাহ বলা",
            "গোসল শুরু করার আগে বিসমিল্লাহ বলা।"),
        Step("drop", "দুই হাত ধোয়া",
            "দুই হাত কবজি পর্যন্ত তিনবার ধোয়া।"),
        Step("shield_check", "গোপনাঙ্গ পরিষ্কার করা",
            "শরীরের গোপনাঙ্গে কোনো অপবিত্রতা লেগে থাকলে বাম হাত দিয়ে তা ভালোভাবে পরিষ্কার করা। শরীর বা কাপড়ে নাপাকি লেগে থাকলে সেটুকুও ধুয়ে ফেলা জরুরি।"),
        Step("drop", "অজু করা",
            "নামাজের অজুর মতো পূর্ণ অজু করুন:\n\n১. মনে মনে নিয়ত করে \"বিসমিল্লাহ\" বলুন (গোসলখানা ও টয়লেট একসাথে হলে মুখে উচ্চারণ না করে মনে মনে)।\n\n২. দুই হাত কবজি পর্যন্ত ৩ বার ধুয়ে নিন। সম্ভব হলে মিসওয়াক করুন।\n\n৩. কুলি ৩ বার: ডান হাতে পানি নিয়ে মুখের ভেতরের সব জায়গায়, গলার গোড়া পর্যন্ত পানি পৌঁছান। দাঁতের ফাঁকে খাবার আটকে থাকলে বের করুন। রোজা থাকলে গড়গড়া করবেন না।\n\n৪. নাকে পানি ৩ বার: ডান হাতে পানি নিয়ে শ্বাস টেনে নাকের নরম অংশের শেষ (যেখানে শক্ত হাড় শুরু) পর্যন্ত পৌঁছান। বাম হাতের আঙুল দিয়ে পরিষ্কার করে নাক ঝাড়ুন। ভেতরে শুকনো ময়লা থাকলে তুলে ফেলুন, যেন নিচে পানি পৌঁছায়। রোজা থাকলে জোরে টানবেন না।\n\n৫. মুখমণ্ডল ৩ বার: কপালের চুলের গোড়া থেকে থুতনির নিচ পর্যন্ত এবং এক কানের লতি থেকে অন্য কানের লতি পর্যন্ত। ঘন দাড়ি খিলাল করুন।\n\n৬. প্রথমে ডান, পরে বাম হাত কনুইসহ ৩ বার ধুয়ে নিন। আঙুল খিলাল করুন; আংটি বা চুড়ির নিচে পানি পৌঁছান।\n\n৭. ভেজা হাতে পুরো মাথা ১ বার মাসেহ করুন, সাথে কানের ভেতর ও বাইরে মাসেহ করুন।\n\n৮. প্রথমে ডান, পরে বাম পা টাখনুসহ ৩ বার ধুয়ে নিন, আঙুলের ফাঁকসহ। গোসলের স্থানে পানি জমলে পা গোসল শেষে ধুতে পারেন।\n\nমনে রাখুন: গোসলে কুলি করা ও নাকে পানি দেওয়া ফরজ (হানাফি মাযহাব অনুযায়ী)।"),
        Step("drop", "মাথায় পানি দেওয়া",
            "মাথার ওপর তিনবার পানি ঢালা এবং চুলের গোড়ায় পানি পৌঁছানো নিশ্চিত করা।",
            fard = "চুলের গোড়ায় ও মাথার চামড়ায় পানি পৌঁছানো ফরজের অংশ"),
        Step("arrow_forward", "শরীরের ডান পাশ ৩ বার ধোয়া",
            "শরীরের ডান পাশে ৩ বার পানি ঢেলে ভালোভাবে ধোয়া। প্রতিবার ডান কাঁধ থেকে শুরু করে পা পর্যন্ত।"),
        Step("arrow_back", "শরীরের বাম পাশ ৩ বার ধোয়া",
            "শরীরের বাম পাশে ৩ বার পানি ঢেলে ভালোভাবে ধোয়া। প্রতিবার বাম কাঁধ থেকে শুরু করে পা পর্যন্ত।"),
        Step("check", "পুরো শরীর ধোয়া",
            "শরীরের প্রতিটি অংশে পানি পৌঁছানো নিশ্চিত করা। বিশেষভাবে নাভি, বগল, কানের পেছন, আঙুলের ফাঁক, হাঁটুর পেছন এবং শরীরের ভাঁজগুলো ভালোভাবে ধোয়া।",
            fard = "সারা শরীরে পানি পৌঁছানো ফরজ; হাত দিয়ে ঘষে ধোয়া সুন্নাত", sunnah = false),
        Step("steps", "পা ধোয়া",
            "অজুর সময় পা না ধুয়ে থাকলে এবার দুই পা ভালোভাবে ধুয়ে নেওয়া।")
    )

    private class Tip(val icon: String, val color: Int, val title: String, val body: String)

    private fun tips(): List<Tip> = listOf(
        Tip("warning", PmUi.GOLD, "শরীরের কোনো অংশ শুকনো রাখা যাবে না",
            "চুল পরিমাণ জায়গাও শুকনো থাকলে গোসল শুদ্ধ হবে না। শেষে একবার ভেবে দেখুন, কোনো অংশ বাদ পড়েছে কিনা।"),
        Tip("block", Color.parseColor("#E5675F"), "পানি পৌঁছাতে বাধা দেয় এমন পদার্থ থাকা যাবে না",
            "নখপালিশ, রং, আঠা, মোম বা শক্ত হয়ে যাওয়া আটা-ময়দার খামির নখে বা শরীরে লেগে থাকলে আগে তা তুলে ফেলুন। সাধারণ ময়লা যদি পানি পৌঁছাতে বাধা না দেয় তবে সমস্যা নেই; মেহেদির রঙ থেকে গেলেও গোসল শুদ্ধ হয়।"),
        Tip("compass", PmUi.GREEN, "চুলের গোড়ায় পানি পৌঁছাতে হবে",
            "চুলের গোড়া ও মাথার চামড়া ভিজেছে কিনা নিশ্চিত হন। পুরুষের চুল ও দাড়ির গোড়া এবং ভেতরের চামড়াতেও পানি পৌঁছাতে হবে। আঙুল চালিয়ে পানি পৌঁছালে নিশ্চিত হওয়া সহজ হয়।"),
        Tip("search", PmUi.GREEN, "সাবান বা শ্যাম্পু ব্যবহার করা ফরজ নয়",
            "শুধু পানি দিয়েই গোসল শুদ্ধ হয়ে যায়। পরিচ্ছন্নতার জন্য সাবান বা শ্যাম্পু ব্যবহার করা যায়, তবে তা ভালোভাবে ধুয়ে ফেলতে হবে।"),
        Tip("book", PmUi.GREEN, "গোসলের নির্দিষ্ট কোনো দোয়া নেই",
            "গোসলের জন্য আলাদা কোনো নির্দিষ্ট দোয়া নেই। শুরুতে বিসমিল্লাহ বলাই যথেষ্ট।"),
        Tip("check", PmUi.GREEN, "সব অংশে পানি পৌঁছানো নিশ্চিত করতে হবে",
            "নাভির ভেতর, বগল, কানের পেছন, আঙুলের ফাঁক ও শরীরের ভাঁজে পানি পৌঁছেছে কিনা দেখুন। আংটি, চুড়ি, কানের দুল বা নাকফুল আঁটসাঁট হলে সেগুলো নাড়িয়ে নিচে পানি পৌঁছান।")
    )

    private val FAQ = listOf(
        Info("শুধু গোসল করলে কি অজু হয়ে যাবে?",
            "হানাফি মাজহাব অনুযায়ী ফরজ গোসল ঠিকভাবে করলে, অর্থাৎ মুখ ও নাকসহ সারা শরীরে পানি পৌঁছালে, অজুও আদায় হয়ে যায়। তখন আলাদা অজু ছাড়াই নামাজ পড়া যায়, যদি গোসলের পর অজু ভাঙার মতো কিছু না ঘটে।\n\nতবে সুন্নাত হলো গোসলের আগে পূর্ণ অজু করে নেওয়া, তাই সম্ভব হলে সেটা করুন। গোসলের পর অজু ভেঙে গেলে (যেমন বায়ু বের হলে) নতুন করে অজু করতে হবে।"),
        Info("সাবান ও শ্যাম্পু ব্যবহার করা কি বাধ্যতামূলক?",
            "না। সাবান বা শ্যাম্পু ব্যবহার করা ফরজও নয়, ওয়াজিবও নয়। শুধু পানি দিয়েই ফরজ আদায় হয়ে যায়।\n\nপরিচ্ছন্নতার জন্য ব্যবহার করলে অসুবিধা নেই। তবে সাবানের ফেনা বা শ্যাম্পুর আস্তরণ যেন চুল বা চামড়ায় না থেকে যায়, সেজন্য শেষে ভালোভাবে ধুয়ে নিন, যাতে পানি ঠিকমতো পৌঁছায়।"),
        Info("মযি বের হলে কি গোসল ফরজ হয়?",
            "না, মযি বের হলে গোসল ফরজ হয় না।\n\nমযি হলো কামভাব, কামচিন্তা বা স্পর্শের কারণে বের হওয়া পাতলা, আঠালো ও স্বচ্ছ পানি। এটি সাধারণত তীব্র উত্তেজনা বা স্খলন ছাড়াই বের হয়। মযি নাপাক এবং এটি বের হলে অজু ভেঙে যায়। তাই গোপনাঙ্গ ও কাপড়ের লাগা অংশ ধুয়ে অজু করে নিতে হবে।\n\nবীর্য (মনি) হলো ঘন তরল, যা কামভাব ও উত্তেজনার সাথে সাধারণত ঝলকে ঝলকে বের হয় এবং এরপর উত্তেজনা কমে যায়। এটি বের হলে গোসল ফরজ।\n\nপ্রস্রাবের পরে বের হওয়া ঘন ও ঘোলা পানিকে ওদি বলে। এতেও শুধু অজু ভাঙে, গোসল ফরজ হয় না।\n\nকোনটি বীর্য আর কোনটি মযি, সেই বিষয়ে সন্দেহ থাকলে আলেমের কাছে জেনে নিন।"),
        Info("গোসলের সময় কাপড় পরা যাবে কি?",
            "কাপড় পরেও গোসল করা যায়, তবে শর্ত হলো পানি যেন কাপড় ভেদ করে শরীরের চামড়া ও চুলে পৌঁছায়। শুধু কাপড় ভিজলে চলবে না।\n\nআশেপাশে কেউ দেখার সম্ভাবনা থাকলে সতর ঢেকে রাখা জরুরি। একা নির্জন জায়গায় হলে কাপড় ছাড়াও গোসল করা জায়েজ, তবে লজ্জা রক্ষার জন্য সতর ঢেকে রাখা ভালো। গোসল শেষে পবিত্র কাপড় পরুন।"),
        Info("নারীদের চুল বাঁধা থাকলে কি খুলতে হবে?",
            "বেণি বা খোঁপা বাঁধা থাকলে তা খুলে ফেলা জরুরি নয়, যদি চুলের গোড়া ও মাথার চামড়া পুরোপুরি ভিজে যায়। এ বিষয়ে উম্মে সালামা (রা.)-এর হাদিস সহিহ মুসলিমে আছে। তিনি জানাবাতের গোসলের জন্য চুলের বেণি খুলতে হবে কিনা জিজ্ঞেস করলে রাসূলুল্লাহ ﷺ বলেছিলেন, খুলতে হবে না; মাথায় তিন আঁজলা পানি ঢেলে নেওয়াই যথেষ্ট।\n\nচুল এত শক্ত করে বাঁধা বা জট পাকানো থাকলে যে ভেতরে পানি পৌঁছায় না, তখন খুলে নিতে হবে। চুল খোলা থাকলে সব চুল ভিজিয়ে নেওয়া উচিত।\n\nহায়েজ ও নিফাসের গোসলেও পদ্ধতি একই। তবে সেখানে রক্তের জায়গা সুগন্ধিযুক্ত তুলা বা কাপড় দিয়ে মুছে নেওয়া মুস্তাহাব। চুলের বিষয়ে সন্দেহ থাকলে আলেমের কাছে জেনে নিন।"),
        Info("গোসলের সময় শরীরের কোনো অংশ শুকনো থাকলে কী হবে?",
            "তাহলে গোসল পূর্ণ হয়নি। পুরো গোসল আবার করতে হবে না, শুধু যে অংশ শুকনো ছিল সেই অংশ ধুয়ে নিলেই গোসল পূর্ণ হবে। মুখ বা নাকে পানি না পৌঁছে থাকলে কুলি করে ও নাকে পানি দিয়ে নিতে হবে।\n\nশুকনো থাকার বিষয়টি জানার আগে যে নামাজগুলো পড়েছেন, সেগুলো শুদ্ধ হয়নি, তাই আবার পড়ে নিতে হবে।\n\nশুধু সন্দেহ হলে অযথা ওয়াসওয়াসায় পড়বেন না। তবে নিশ্চিত হলে বা যেসব জায়গায় পানি পৌঁছানো কঠিন, সেখানে আবার পানি ঢেলে নেওয়া নিরাপদ।"),
        Info("শুধু তিনটি ফরজ আদায় করলেই কি গোসল সম্পন্ন হবে?",
            "হ্যাঁ। কুলি করা, নাকে পানি দেওয়া এবং পুরো শরীর ধোয়া, এই তিনটি ফরজ ঠিকভাবে আদায় করলে গোসল শুদ্ধ হয়ে যায় এবং অপবিত্রতা দূর হয়। শর্ত হলো, শরীরে পানি পৌঁছাতে বাধা দেয় এমন কিছু যেন না থাকে।\n\nতবে সুন্নাত পদ্ধতিতে গোসল করলে রাসূলুল্লাহ ﷺ-এর অনুসরণের সওয়াব পাওয়া যায়। তাই ফরজ আদায় হলেও সুন্নাতগুলো ছেড়ে দেওয়ার অভ্যাস করা উচিত নয়।")
    )

    // ---------- ছোট UI উপাদান ----------

    private fun mp(c: Context, top: Int = 0) =
        LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = PmUi.dp(c, top) }

    private fun para(c: Context, s: String, size: Float = 13.8f, color: Int = PmUi.TXT2, top: Int = 0) =
        PmUi.tv(c, s, size, color).apply { setLineSpacing(0f, 1.28f); setPadding(0, PmUi.dp(c, top), 0, 0) }

    private fun circle(c: Context, text: String, size: Int, fill: Int, txt: Int, ring: Int? = null) = TextView(c).apply {
        this.text = text; textSize = if (size >= 40) 18f else 15f; setTextColor(txt); typeface = Ui.tf(c, true); gravity = Gravity.CENTER
        background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL; setColor(fill)
            if (ring != null) setStroke(PmUi.dp(c, 2), ring)
        }
        layoutParams = LinearLayout.LayoutParams(PmUi.dp(c, size), PmUi.dp(c, size))
    }

    private fun heading(c: Context, title: String, sub: String? = null) = LinearLayout(c).apply {
        orientation = LinearLayout.VERTICAL
        layoutParams = mp(c, 22)
        addView(PmUi.tv(c, title, 17.5f, PmUi.TXT, true))
        // সবুজ ছোট রেখা
        addView(View(c).apply {
            background = GradientDrawable().apply { setColor(PmUi.GREEN); cornerRadius = PmUi.dp(c, 3).toFloat() }
        }, LinearLayout.LayoutParams(PmUi.dp(c, 34), PmUi.dp(c, 3)).apply { topMargin = PmUi.dp(c, 6) })
        if (sub != null) addView(para(c, sub, 12.8f, PmUi.TXT2, 8))
    }

    private fun fardChip(c: Context) = PmUi.chip(c, "ফরজ", PmUi.GOLD, true)
    private fun sunnahChip(c: Context) = PmUi.chip(c, "সুন্নাত", PmUi.GREEN, true)

    // ---------- পেজ ----------

    fun page(a: Activity): LinearLayout {
        val c: Context = a
        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }

        // ১. শিরোনাম ও ভূমিকা
        val hero = PmUi.card(c, 12).apply {
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(Color.parseColor("#0F3A2D"), PmUi.CARD)).apply {
                cornerRadius = PmUi.dp(c, 22).toFloat(); setStroke(PmUi.dp(c, 1), Ui.withAlpha(PmUi.GREEN, 110))
            }
            setPadding(PmUi.dp(c, 18), PmUi.dp(c, 18), PmUi.dp(c, 18), PmUi.dp(c, 18))
        }
        val top = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        top.addView(Ui.tile(c, "shower", 54, PmUi.GREEN), LinearLayout.LayoutParams(PmUi.dp(c, 54), PmUi.dp(c, 54)))
        val tcol = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        tcol.addView(PmUi.tv(c, "ফরজ গোসলের নিয়ম", 21f, PmUi.TXT, true))
        tcol.addView(PmUi.tv(c, "অপবিত্রতা থেকে পবিত্র হওয়ার সঠিক পদ্ধতি।", 13.2f, PmUi.GREEN).apply { setPadding(0, PmUi.dp(c, 3), 0, 0) })
        top.addView(tcol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = PmUi.dp(c, 14) })
        hero.addView(top)
        hero.addView(para(c,
            "ইসলামে পবিত্রতা ঈমানের গুরুত্বপূর্ণ অংশ। রাসূলুল্লাহ ﷺ বলেছেন, “পবিত্রতা ঈমানের অর্ধেক।” (সহিহ মুসলিম) বীর্যপাত, সহবাস, হায়েজ বা নিফাসের পর মানুষ বড় অপবিত্রতার (জানাবাত বা হায়েজ-নিফাসের) অবস্থায় থাকে। এ অবস্থায় নামাজ পড়া, কুরআন স্পর্শ করা বা তিলাওয়াত করা এবং মসজিদে প্রবেশ করা জায়েজ নয়। তাই গোসলের সঠিক নিয়ম জানা প্রত্যেক মুসলিমের জন্য জরুরি।",
            14f, PmUi.TXT, 14))
        // কুরআনের আয়াত
        val ayah = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(PmUi.dp(c, 14), PmUi.dp(c, 8), PmUi.dp(c, 14), PmUi.dp(c, 12))
            background = GradientDrawable().apply { cornerRadius = PmUi.dp(c, 16).toFloat(); setColor(Ui.withAlpha(PmUi.GREEN, 22)) }
            layoutParams = mp(c, 14)
        }
        ayah.addView(PmUi.arabic(c, "وَإِن كُنتُمْ جُنُبًا فَاطَّهَّرُوا", 22f))
        ayah.addView(para(c, "“আর যদি তোমরা অপবিত্র (জুনুব) হও, তবে ভালোভাবে পবিত্র হও।”", 13.5f, PmUi.TXT, 6))
        ayah.addView(PmUi.tv(c, "সূরা আল-মায়িদা, ৫:৬", 11.5f, Ui.withAlpha(PmUi.GOLD, 220)).apply { setPadding(0, PmUi.dp(c, 6), 0, 0) })
        hero.addView(ayah)
        root.addView(hero)

        // ফরজ ও সুন্নাতের পার্থক্য
        val legend = PmUi.card(c, 10)
        val lr = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        lr.addView(fardChip(c))
        lr.addView(para(c, "ছাড়লে গোসল শুদ্ধ হয় না।", 12.8f).apply { setPadding(PmUi.dp(c, 8), 0, 0, 0) })
        legend.addView(lr)
        val lr2 = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        lr2.addView(sunnahChip(c))
        lr2.addView(para(c, "ছাড়লেও গোসল হয়ে যায়, তবে পূর্ণতা ও সওয়াব কমে যায়।", 12.8f).apply { setPadding(PmUi.dp(c, 8), 0, 0, 0) })
        legend.addView(lr2, mp(c, 8))
        legend.addView(para(c, "নিচের ১০টি ধাপ সুন্নাত পদ্ধতির পূর্ণ রূপ। এর প্রতিটি ধাপ আলাদাভাবে ফরজ নয়; ফরজ মাত্র তিনটি।", 12.8f, PmUi.TXT, 10))
        root.addView(legend)

        // ২. কখন গোসল ফরজ হয়
        root.addView(heading(c, "কখন গোসল ফরজ হয়?", "নিচের যেকোনো একটি ঘটলে গোসল করা ফরজ হয়ে যায়।"))
        WHEN.forEachIndexed { i, w ->
            val card = PmUi.card(c, 10)
            val row = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL }
            row.addView(circle(c, PmUi.dg(c, "${i + 1}"), 34, Ui.withAlpha(PmUi.GREEN, 40), PmUi.GREEN, Ui.withAlpha(PmUi.GREEN, 110)),
                LinearLayout.LayoutParams(PmUi.dp(c, 34), PmUi.dp(c, 34)).apply { topMargin = PmUi.dp(c, 1) })
            val col = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
            col.addView(PmUi.tv(c, w.title, 15.5f, PmUi.TXT, true).apply { setLineSpacing(0f, 1.1f) })
            col.addView(para(c, w.body, 13.5f, PmUi.TXT2, 6))
            row.addView(col, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = PmUi.dp(c, 12) })
            card.addView(row)
            root.addView(card)
        }

        // ৩. গোসলের তিন ফরজ
        root.addView(heading(c, "গোসলের তিনটি ফরজ", "এই তিনটির একটিও বাদ পড়লে গোসল শুদ্ধ হয় না। এগুলো মনে রাখুন।"))
        FARDS.forEachIndexed { i, f ->
            val card = PmUi.card(c, 10).apply {
                background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(Color.parseColor("#123D30"), PmUi.CARD)).apply {
                    cornerRadius = PmUi.dp(c, 22).toFloat(); setStroke(PmUi.dp(c, 1), Ui.withAlpha(PmUi.GOLD, 150))
                }
                setPadding(PmUi.dp(c, 16), PmUi.dp(c, 16), PmUi.dp(c, 16), PmUi.dp(c, 16))
            }
            val head = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            head.addView(circle(c, PmUi.dg(c, "${i + 1}"), 44, Ui.withAlpha(PmUi.GOLD, 40), PmUi.GOLD, PmUi.GOLD),
                LinearLayout.LayoutParams(PmUi.dp(c, 44), PmUi.dp(c, 44)))
            head.addView(PmUi.tv(c, f.title, 18f, PmUi.TXT, true),
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = PmUi.dp(c, 12) })
            head.addView(fardChip(c))
            card.addView(head)
            card.addView(para(c, f.body, 14f, PmUi.TXT, 12))
            root.addView(card)
        }

        // ৪. সুন্নাত পদ্ধতিতে ধাপে ধাপে
        root.addView(heading(c, "সুন্নাত পদ্ধতিতে গোসলের ধাপ", "রাসূলুল্লাহ ﷺ-এর গোসলের পদ্ধতি সহিহ বুখারি ও সহিহ মুসলিমে আয়িশা (রা.) থেকে বর্ণিত হয়েছে। সেই অনুযায়ী ধাপগুলো সাজানো। প্রতিটি ধাপে ফরজ ও সুন্নাত আলাদা চিহ্নে দেখানো আছে।"))
        STEPS.forEachIndexed { i, s ->
            val card = PmUi.card(c, 10)
            val head = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            val num = TextView(c).apply {
                text = PmUi.dg(c, "%02d".format(i + 1)); textSize = 17f; setTextColor(PmUi.ON_GREEN); typeface = Ui.tf(c, true); gravity = Gravity.CENTER
                background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(PmUi.GREEN, Color.parseColor("#0AA57C"))).apply { cornerRadius = PmUi.dp(c, 14).toFloat() }
            }
            head.addView(num, LinearLayout.LayoutParams(PmUi.dp(c, 44), PmUi.dp(c, 44)))
            val mid = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
            mid.addView(PmUi.tv(c, "ধাপ " + PmUi.dg(c, "%02d".format(i + 1)), 11.5f, PmUi.GREEN))
            mid.addView(PmUi.tv(c, s.title, 16.5f, PmUi.TXT, true))
            head.addView(mid, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = PmUi.dp(c, 12); marginEnd = PmUi.dp(c, 8) })
            val tile = Ui.tile(c, if (s.icon == "arrow_back") "arrow_forward" else s.icon, 36, PmUi.GREEN)
            if (s.icon == "arrow_back") tile.getChildAt(0)?.rotation = 180f   // বাম দিক বোঝাতে তীর উল্টে দেওয়া
            head.addView(tile, LinearLayout.LayoutParams(PmUi.dp(c, 36), PmUi.dp(c, 36)))
            card.addView(head)
            card.addView(PmUi.divider(c), mp(c, 12).apply { height = PmUi.dp(c, 1) })
            card.addView(para(c, s.body, 14f, PmUi.TXT, 12))
            val chips = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            if (s.sunnah) chips.addView(sunnahChip(c))
            if (s.fard != null) {
                chips.addView(fardChip(c), LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                    .apply { if (s.sunnah) marginStart = PmUi.dp(c, 6) })
                chips.addView(PmUi.tv(c, s.fard, 11.5f, Ui.withAlpha(PmUi.GOLD, 220)),
                    LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = PmUi.dp(c, 8) })
            }
            card.addView(chips, mp(c, 12))
            root.addView(card)
        }
        root.addView(PmUi.note(c, "ধাপগুলোর মধ্যে শুধু তিনটি ফরজ আছে: কুলি, নাকে পানি দেওয়া ও পুরো শরীর ধোয়া। বাকি সবকিছু সুন্নাত। ধারাবাহিকতা বা ক্রম রক্ষা করাও সুন্নাত, ফরজ নয়।", gold = true))

        // ৫. গুরুত্বপূর্ণ নির্দেশনা
        root.addView(heading(c, "গুরুত্বপূর্ণ নির্দেশনা", "গোসল শুদ্ধ করতে এই বিষয়গুলোর দিকে খেয়াল রাখুন।"))
        tips().forEach { t ->
            val card = PmUi.card(c, 10).apply {
                background = GradientDrawable().apply {
                    setColor(Ui.withAlpha(t.color, 16)); setStroke(PmUi.dp(c, 1), Ui.withAlpha(t.color, 90)); cornerRadius = PmUi.dp(c, 20).toFloat()
                }
            }
            val row = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL }
            row.addView(Ui.tile(c, t.icon, 40, t.color), LinearLayout.LayoutParams(PmUi.dp(c, 40), PmUi.dp(c, 40)))
            val col = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
            col.addView(PmUi.tv(c, t.title, 15f, PmUi.TXT, true).apply { setLineSpacing(0f, 1.1f) })
            col.addView(para(c, t.body, 13.3f, PmUi.TXT2, 5))
            row.addView(col, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = PmUi.dp(c, 12) })
            card.addView(row)
            root.addView(card)
        }

        // ৬. সাধারণ জিজ্ঞাসা
        root.addView(heading(c, "সাধারণ জিজ্ঞাসা", "প্রশ্নে চাপ দিলে উত্তর দেখা যাবে।"))
        FAQ.forEach { root.addView(faqItem(c, it)) }

        root.addView(PmUi.note(c, "এই পেজের মাসআলাগুলো হানাফি মাজহাব অনুযায়ী। অন্য মাজহাবে কিছু পার্থক্য আছে। নির্দিষ্ট কোনো পরিস্থিতিতে সন্দেহ হলে নির্ভরযোগ্য আলেমের কাছ থেকে জেনে নিন।"))
        return root
    }

    /** প্রশ্ন চাপলে উত্তর মসৃণভাবে নেমে আসে/গুটিয়ে যায় */
    private fun faqItem(c: Context, f: Info): LinearLayout {
        val card = PmUi.card(c, 10)
        val head = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        head.addView(PmUi.tv(c, f.title, 14.8f, PmUi.TXT, true).apply { setLineSpacing(0f, 1.12f) },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = PmUi.dp(c, 10) })
        val arrow = Ui.iconView(c, "chevron", 18, PmUi.GREEN).apply { rotation = 90f }
        head.addView(arrow)
        card.addView(head)

        val ans = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; visibility = View.GONE }
        ans.addView(PmUi.divider(c), mp(c, 12).apply { height = PmUi.dp(c, 1) })
        f.body.split("\n\n").forEachIndexed { i, p -> ans.addView(para(c, p, 13.6f, PmUi.TXT, if (i == 0) 12 else 10)) }
        card.addView(ans, mp(c))

        var animating = false
        head.setOnClickListener {
            if (animating) return@setOnClickListener
            val opening = ans.visibility != View.VISIBLE
            val w = card.width - card.paddingLeft - card.paddingRight
            val lp = ans.layoutParams
            val from: Int
            val to: Int
            if (opening) {
                ans.visibility = View.VISIBLE
                ans.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED))
                from = 0; to = ans.measuredHeight
            } else { from = ans.height; to = 0 }
            lp.height = from; ans.layoutParams = lp
            animating = true
            arrow.animate().rotation(if (opening) 270f else 90f).setDuration(220).start()
            ValueAnimator.ofInt(from, to).apply {
                duration = 240; interpolator = DecelerateInterpolator()
                addUpdateListener { ans.layoutParams = ans.layoutParams.apply { height = it.animatedValue as Int } }
                addListener(object : android.animation.AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: android.animation.Animator) {
                        ans.layoutParams = ans.layoutParams.apply { height = ViewGroup.LayoutParams.WRAP_CONTENT }
                        if (!opening) ans.visibility = View.GONE
                        animating = false
                    }
                })
                start()
            }
        }
        return card
    }
}
