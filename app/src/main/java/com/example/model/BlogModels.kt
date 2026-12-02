package com.example.model

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class BlogCategory(
    val labelHi: String,
    val labelEn: String,
) {
    SPACE("अंतरिक्ष", "Space"),
    EARTH("पृथ्वी", "Earth"),
    ENVIRONMENT("पर्यावरण", "Environment"),
    PHYSICS("भौतिकी", "Physics"),
    BIOLOGY("जीव विज्ञान", "Biology"),
    GENERAL("सामान्य विज्ञान", "General");

    companion object {
        fun fromRaw(raw: String?): BlogCategory {
            return entries.firstOrNull { it.name == raw } ?: GENERAL
        }
    }
}

@Keep
@IgnoreExtraProperties
data class BlogPost(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val content: String = "",
    val category: String = BlogCategory.GENERAL.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedCategory: BlogCategory
        get() = BlogCategory.fromRaw(category)
}

@Keep
@IgnoreExtraProperties
data class FactBookmark(
    @DocumentId val id: String = "",
    val userId: String = "",
    val factId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

data class ScienceFact(
    val id: String,
    val emoji: String,
    val title: String,
    val summary: String,
    val detail: String,
    val category: BlogCategory,
)

data class CuratedArticle(
    val id: String,
    val emoji: String,
    val title: String,
    val summary: String,
    val content: String,
    val category: BlogCategory,
    val readMinutes: Int,
    @DrawableRes val coverResId: Int,
)

object CuratedScienceContent {
    val facts: List<ScienceFact> = listOf(
        ScienceFact(
            id = "fact_sun",
            emoji = "☀️",
            title = "सूर्य (The Sun)",
            summary = "सूर्य हमारे सौरमंडल का तारा है। यह पृथ्वी को प्रकाश और गर्मी देता है।",
            detail = "सूर्य हाइड्रोजन और हीलियम गैसों का एक विशाल गोला है। इसके केंद्र में नाभिकीय संलयन (Nuclear Fusion) होता है, जिससे अपार ऊर्जा उत्पन्न होती है। सूर्य का प्रकाश पृथ्वी तक पहुँचने में लगभग 8 मिनट 20 सेकंड लेता है।",
            category = BlogCategory.SPACE,
        ),
        ScienceFact(
            id = "fact_water",
            emoji = "🌊",
            title = "पानी (Water)",
            summary = "पानी प्रकृति में ठोस, तरल और गैस तीन अवस्थाओं में पाया जाता है।",
            detail = "पानी (H₂O) पृथ्वी पर जीवन का आधार है। 0°C पर यह जमकर बर्फ (ठोस) बन जाता है, सामान्य तापमान पर तरल रहता है और 100°C पर उबलकर भाप (गैस) में बदल जाता है। हमारी पृथ्वी की लगभग 71% सतह पानी से ढकी है।",
            category = BlogCategory.EARTH,
        ),
        ScienceFact(
            id = "fact_light",
            emoji = "⚡",
            title = "प्रकाश की गति (Speed of Light)",
            summary = "निर्वात में प्रकाश लगभग 3,00,000 किलोमीटर प्रति सेकंड की गति से चलता है।",
            detail = "ब्रह्मांड में प्रकाश की गति सबसे तेज़ मानी जाती है। इस गति से प्रकाश एक सेकंड में पृथ्वी के लगभग 7.5 चक्कर लगा सकता है। तारों की दूरी मापने के लिए वैज्ञानिक 'प्रकाश वर्ष' (Light Year) का उपयोग करते हैं।",
            category = BlogCategory.PHYSICS,
        ),
        ScienceFact(
            id = "fact_photosynthesis",
            emoji = "🌿",
            title = "प्रकाश संश्लेषण (Photosynthesis)",
            summary = "हरे पौधे सूर्य के प्रकाश की सहायता से अपना भोजन स्वयं बनाते हैं और ऑक्सीजन छोड़ते हैं।",
            detail = "पौधों की पत्तियों में मौजूद क्लोरोफिल सूर्य के प्रकाश को सोखता है और पानी तथा कार्बन डाइऑक्साइड की मदद से ग्लूकोज बनाता है। इस प्रक्रिया से निकलने वाली ऑक्सीजन पृथ्वी के सभी जीवों के सांस लेने के लिए आवश्यक है।",
            category = BlogCategory.BIOLOGY,
        ),
        ScienceFact(
            id = "fact_ozone",
            emoji = "🛡️",
            title = "ओज़ोन परत (Ozone Layer)",
            summary = "ओज़ोन परत हमें सूर्य की हानिकारक पराबैंगनी (UV) किरणों से बचाती है।",
            detail = "पृथ्वी के समताप मंडल (Stratosphere) में स्थित ओज़ोन गैस की परत एक सुरक्षा कवच की तरह काम करती है। पर्यावरण प्रदूषण और CFC गैसों को कम करके हम इस परत की रक्षा कर सकते हैं।",
            category = BlogCategory.ENVIRONMENT,
        ),
        ScienceFact(
            id = "fact_gravity",
            emoji = "🪐",
            title = "गुरुत्वाकर्षण (Gravity)",
            summary = "गुरुत्वाकर्षण वह बल है जो ग्रहों को सूर्य के चारों ओर अपनी कक्षा में बांधे रखता है।",
            detail = "जिस वस्तु का द्रव्यमान जितना अधिक होता है, उसका गुरुत्वाकर्षण बल भी उतना ही अधिक होता है। चंद्रमा पर गुरुत्वाकर्षण पृथ्वी की तुलना में लगभग छठा हिस्सा (1/6) है, इसलिए वहाँ आपका वजन काफी कम होगा।",
            category = BlogCategory.PHYSICS,
        ),
    )

    val articles: List<CuratedArticle> = listOf(
        CuratedArticle(
            id = "article_water_cycle",
            emoji = "🌍",
            title = "जल चक्र क्या है?",
            summary = "जल चक्र वह प्रक्रिया है जिसमें पानी भाप बनता है, बादल बनाता है और फिर बारिश के रूप में धरती पर लौटता है।",
            content = """
                जल चक्र (Water Cycle) प्रकृति की एक अद्भुत और निरंतर चलने वाली प्रक्रिया है। इसी प्रक्रिया के कारण पृथ्वी पर मीठे पानी का संतुलन बना रहता है।

                1. वाष्पीकरण (Evaporation): सूर्य की गर्मी से समुद्रों, नदियों और झीलों का पानी गर्म होकर भाप (जलवाष्प) बनकर ऊपर आकाश में उठता है।

                2. संघनन (Condensation): जैसे-जैसे जलवाष्प ऊपर जाता है, ठंडी हवा के संपर्क में आकर वह पानी की छोटी-छोटी बूंदों में बदल जाता है और बादल बनते हैं।

                3. वर्षण (Precipitation): जब बादलों में पानी की बूंदें भारी हो जाती हैं, तो वे बारिश, ओले या बर्फ के रूप में वापस धरती पर गिरती हैं।

                4. संग्रहण (Collection): बारिश का पानी नदियों, झीलों और भूमिगत जल के रूप में जमा होता है और अंत में फिर से समुद्र में मिल जाता है।
            """.trimIndent(),
            category = BlogCategory.EARTH,
            readMinutes = 3,
            coverResId = R.drawable.img_article_water,
        ),
        CuratedArticle(
            id = "article_space",
            emoji = "🚀",
            title = "अंतरिक्ष के बारे में",
            summary = "अंतरिक्ष में अनेक ग्रह, तारे और आकाशगंगाएँ मौजूद हैं।",
            content = """
                हमारी पृथ्वी एक विशाल और रहस्यमय ब्रह्मांड का हिस्सा है। अंतरिक्ष में अरबों तारे, ग्रह, उपग्रह, क्षुद्रग्रह और अनगिनत आकाशगंगाएँ (Galaxies) स्थित हैं।

                • हमारा सौरमंडल (Solar System): इसके केंद्र में सूर्य है और इसके चारों ओर बुध, शुक्र, पृथ्वी, मंगल, बृहस्पति, शनि, अरुण और वरुण जैसे 8 ग्रह परिक्रमा करते हैं।

                • आकाशगंगा (Milky Way): हमारा सौरमंडल 'मंदाकिनी' या मिल्की वे आकाशगंगा में स्थित है, जिसमें करोड़ों तारे हैं।

                • अंतरिक्ष अन्वेषण: भारत के ISRO ने चंद्रयान और मंगलयान जैसे मिशनों से अंतरिक्ष विज्ञान में ऐतिहासिक उपलब्धियाँ हासिल की हैं। नई दूरबीनों से वैज्ञानिक दूर के ग्रहों पर जीवन की संभावनाओं की खोज कर रहे हैं।
            """.trimIndent(),
            category = BlogCategory.SPACE,
            readMinutes = 4,
            coverResId = R.drawable.img_article_space,
        ),
        CuratedArticle(
            id = "article_environment",
            emoji = "🌱",
            title = "पर्यावरण और हरित ऊर्जा",
            summary = "सौर ऊर्जा, पवन ऊर्जा और वृक्षारोपण से हम अपनी पृथ्वी को स्वच्छ और सुरक्षित रख सकते हैं।",
            content = """
                आज के समय में जलवायु परिवर्तन और ग्लोबल वार्मिंग सबसे बड़ी वैज्ञानिक चुनौतियों में से एक हैं। इन्हें रोकने के लिए स्वच्छ ऊर्जा और पर्यावरण संरक्षण अत्यंत आवश्यक है।

                • सौर ऊर्जा (Solar Energy): सूर्य से मिलने वाली ऊर्जा असीम और प्रदूषण-मुक्त है। सोलर पैनल से बिजली बनाना इसका सबसे अच्छा उदाहरण है।

                • पवन ऊर्जा (Wind Energy): हवा की गति से टरबाइन घुमाकर स्वच्छ बिजली पैदा की जाती है।

                • हमारा योगदान: प्लास्टिक का उपयोग कम करना, पानी बचाना और अधिक से अधिक पेड़ लगाना पृथ्वी के भविष्य को सुरक्षित बनाने में बड़ी भूमिका निभाता है।
            """.trimIndent(),
            category = BlogCategory.ENVIRONMENT,
            readMinutes = 3,
            coverResId = R.drawable.img_hero_science,
        ),
    )
}
