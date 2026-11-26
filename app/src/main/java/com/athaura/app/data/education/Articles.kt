package com.athaura.app.data.education

/**
 * Education library. Written as general wellbeing information, deliberately without dosing,
 * diagnosis or named studies we cannot verify offline. Every article ends with the same
 * reminder: this is not medical advice.
 */
data class ArticleSection(
    val heading: String,
    val paragraphs: List<String> = emptyList(),
    val bullets: List<String> = emptyList()
)

data class Article(
    val id: String,
    val title: String,
    val category: String,
    val summary: String,
    val readMinutes: Int,
    val sections: List<ArticleSection>
) {
    /** Used by search: everything a user might type. */
    val searchText: String
        get() = (title + " " + category + " " + summary + " " +
            sections.joinToString(" ") { it.heading + " " + it.paragraphs.joinToString(" ") + " " + it.bullets.joinToString(" ") })
            .lowercase()
}

object Articles {

    val categories = listOf("All", "Basics", "Cycle", "Symptoms", "Care", "Wellbeing")

    val all: List<Article> = listOf(

        Article(
            id = "cycle-basics",
            title = "What a menstrual cycle actually is",
            category = "Basics",
            summary = "A cycle is counted from the first day of one period to the day before the next one starts.",
            readMinutes = 3,
            sections = listOf(
                ArticleSection(
                    heading = "The short version",
                    paragraphs = listOf(
                        "A menstrual cycle starts on the first day of bleeding and ends the day before the next period begins. That is why a \"28-day cycle\" means 28 days between the start of one period and the start of the next, not 28 days of bleeding.",
                        "Bleeding itself usually lasts somewhere between two and seven days. Outside that window the body is still doing something: an egg is maturing, ovulation may happen, and the lining of the uterus is being prepared or shed."
                    )
                ),
                ArticleSection(
                    heading = "What is not a cycle",
                    paragraphs = listOf(
                        "Spotting between periods, bleeding after sex, or bleeding that starts again days after a period ended are not part of a normal rhythm. They are worth mentioning to a clinician, especially if they happen more than once."
                    )
                ),
                ArticleSection(
                    heading = "Why the count matters",
                    paragraphs = listOf(
                        "Once you know your own length, predictions stop being generic. Athaura only estimates a next period after you enter the first day of your last period; before that it keeps predictions off instead of inventing a date."
                    )
                )
            )
        ),

        Article(
            id = "cycle-phases",
            title = "The four phases, in plain language",
            category = "Cycle",
            summary = "Menstrual, follicular, ovulation and luteal — what changes in each one, and why the length varies.",
            readMinutes = 4,
            sections = listOf(
                ArticleSection(
                    heading = "Menstrual",
                    paragraphs = listOf(
                        "The lining of the uterus is shed. Energy is often lower on the first days, and cramping is common. The phase ends when bleeding stops."
                    )
                ),
                ArticleSection(
                    heading = "Follicular",
                    paragraphs = listOf(
                        "Oestrogen rises and an egg matures inside a follicle in an ovary. Many people notice more energy and steadier mood in this stretch. Its length is the main reason cycles differ between people."
                    )
                ),
                ArticleSection(
                    heading = "Ovulation",
                    paragraphs = listOf(
                        "An egg is released. It survives roughly 12 to 24 hours. Sperm can survive several days in the reproductive tract, which is why the days before ovulation matter more than the day itself if pregnancy is possible."
                    )
                ),
                ArticleSection(
                    heading = "Luteal",
                    paragraphs = listOf(
                        "Progesterone rises, then falls if no pregnancy begins. This phase is fairly stable at about two weeks for most people, which is why apps estimate ovulation as roughly two weeks before the next period rather than two weeks after the last one.",
                        "The fall in hormones at the end of this phase is what produces premenstrual symptoms for many people."
                    )
                )
            )
        ),

        Article(
            id = "ovulation-honest",
            title = "Ovulation: what an app can and cannot tell you",
            category = "Cycle",
            summary = "Calendar estimates are educated guesses. They are not a fertility test and not contraception.",
            readMinutes = 3,
            sections = listOf(
                ArticleSection(
                    heading = "How the estimate is made",
                    paragraphs = listOf(
                        "Athaura places the estimated ovulation day roughly 14 days before your predicted next period. That is a statistical habit of cycles, not a measurement of your body."
                    )
                ),
                ArticleSection(
                    heading = "What real evidence looks like",
                    bullets = listOf(
                        "A rise in basal body temperature, measured before getting out of bed, after ovulation has already happened.",
                        "Cervical mucus becoming clearer and stretchier in the days before ovulation.",
                        "Ovulation predictor kits, which detect a hormone surge in urine.",
                        "A clinician's ultrasound or blood test, which is the only way to confirm ovulation directly."
                    )
                ),
                ArticleSection(
                    heading = "The safety point",
                    paragraphs = listOf(
                        "Do not use a calendar estimate as contraception. Cycle apps are not birth control, and ovulation can shift earlier or later than predicted in any given month."
                    )
                )
            )
        ),

        Article(
            id = "cycle-length-varies",
            title = "Why your cycle length changes",
            category = "Cycle",
            summary = "Stress, sleep, travel, illness and age all move the date — a shifting cycle is usually not a fault.",
            readMinutes = 3,
            sections = listOf(
                ArticleSection(
                    heading = "Common reasons a cycle shifts",
                    bullets = listOf(
                        "A short-term illness or a few nights of bad sleep.",
                        "Travel across time zones, or a change in shift work.",
                        "Sustained stress, which affects the hormones that trigger ovulation.",
                        "Significant weight change, or a change in training load.",
                        "Coming off hormonal contraception, where the first cycles can be irregular.",
                        "Perimenopause, when cycles often become shorter, longer, or unpredictable."
                    )
                ),
                ArticleSection(
                    heading = "What is worth checking",
                    paragraphs = listOf(
                        "Cycles shorter than about 21 days or longer than about 35 days, bleeding that lasts more than seven days, or cycles that suddenly change and stay changed are all reasonable reasons to talk to a clinician."
                    )
                )
            )
        ),

        Article(
            id = "period-pain",
            title = "Period pain: what is typical and what is not",
            category = "Symptoms",
            summary = "Cramps are common. Pain that stops you living normally is not something to push through silently.",
            readMinutes = 3,
            sections = listOf(
                ArticleSection(
                    heading = "Typical cramping",
                    paragraphs = listOf(
                        "The uterus contracts to shed its lining, and those contractions can be felt as cramps in the lower belly, sometimes radiating to the lower back or thighs. They usually peak on the first day or two."
                    )
                ),
                ArticleSection(
                    heading = "Things that often help",
                    bullets = listOf(
                        "Heat on the lower abdomen.",
                        "Gentle movement, which some people find reduces pain.",
                        "Rest and hydration.",
                        "Over-the-counter pain relief, following the label — ask a pharmacist if unsure."
                    )
                ),
                ArticleSection(
                    heading = "Reasons to get it checked",
                    bullets = listOf(
                        "Pain that does not improve with pain relief.",
                        "Pain that keeps you off work or school every cycle.",
                        "Pain during sex, or pain that is worse than it used to be.",
                        "Bleeding between periods, or very heavy bleeding."
                    ),
                    paragraphs = listOf(
                        "These patterns can have treatable causes, including endometriosis and fibroids, and they are not something you have to simply live with."
                    )
                )
            )
        ),

        Article(
            id = "pms",
            title = "PMS, and when it is more than PMS",
            category = "Symptoms",
            summary = "Premenstrual symptoms are common. A severe, predictable pattern has its own name and its own treatment.",
            readMinutes = 3,
            sections = listOf(
                ArticleSection(
                    heading = "Ordinary premenstrual symptoms",
                    paragraphs = listOf(
                        "In the days before a period, changing hormone levels can bring irritability, low mood, bloating, breast tenderness, headaches, appetite changes and trouble sleeping. Symptoms usually ease within a few days of bleeding starting."
                    )
                ),
                ArticleSection(
                    heading = "Tracking helps more than guessing",
                    paragraphs = listOf(
                        "Because premenstrual symptoms are predictable, a log for two or three cycles shows the pattern clearly. Athaura's Patterns tab groups your symptoms by cycle day so the pattern is visible instead of remembered."
                    )
                ),
                ArticleSection(
                    heading = "PMDD",
                    paragraphs = listOf(
                        "Premenstrual dysphoric disorder is a more severe form: marked depression, anxiety, anger or hopelessness in the luteal phase that lifts after bleeding starts. It is a recognised condition with effective treatment, so it is worth raising with a clinician rather than assuming you have to cope."
                    )
                )
            )
        ),

        Article(
            id = "iron-energy",
            title = "Iron, energy and the days around your period",
            category = "Wellbeing",
            summary = "Bleeding costs iron. Fatigue that lasts past your period is worth investigating.",
            readMinutes = 3,
            sections = listOf(
                ArticleSection(
                    heading = "Why tiredness shows up",
                    paragraphs = listOf(
                        "Menstrual bleeding removes iron from the body. If intake is low or bleeding is heavy, iron stores can fall, and low iron is a common cause of tiredness, breathlessness on stairs, and difficulty concentrating."
                    )
                ),
                ArticleSection(
                    heading = "Food first, tests second",
                    bullets = listOf(
                        "Iron from meat and fish is absorbed more easily than iron from plants.",
                        "Plant sources: lentils, beans, spinach, fortified cereals, tofu.",
                        "Vitamin C alongside plant iron improves absorption; tea and coffee with meals reduce it."
                    ),
                    paragraphs = listOf(
                        "Persistent fatigue deserves a blood test rather than guesswork — supplements are not harmless in excess."
                    )
                )
            )
        ),

        Article(
            id = "tracking-that-helps",
            title = "Tracking that actually helps you",
            category = "Basics",
            summary = "Three fields beat thirty. Record what you would act on.",
            readMinutes = 2,
            sections = listOf(
                ArticleSection(
                    heading = "Start narrow",
                    paragraphs = listOf(
                        "A log is only useful if you would change something based on it. Flow, pain and mood cover most practical questions: when your period is coming, whether pain is getting worse, and whether your mood follows your cycle."
                    )
                ),
                ArticleSection(
                    heading = "Consistency beats completeness",
                    paragraphs = listOf(
                        "A mood logged on the same day each week tells you more than a perfect entry once a month. Athaura's Patterns tab only reports on days you actually logged, and says so instead of filling the gaps."
                    )
                ),
                ArticleSection(
                    heading = "Keep it private",
                    paragraphs = listOf(
                        "Your entries live only on this phone, under your account. Nothing is uploaded, and each account sees only its own data."
                    )
                )
            )
        ),

        Article(
            id = "when-to-see-someone",
            title = "When to see a clinician",
            category = "Care",
            summary = "A short, practical list of patterns that deserve a professional look.",
            readMinutes = 2,
            sections = listOf(
                ArticleSection(
                    heading = "Cycle pattern",
                    bullets = listOf(
                        "Cycles shorter than 21 days or longer than 35 days.",
                        "Periods that stop for three months or more without pregnancy.",
                        "Bleeding that lasts more than seven days."
                    )
                ),
                ArticleSection(
                    heading = "Bleeding",
                    bullets = listOf(
                        "Soaking through a pad or tampon every hour for several hours.",
                        "Bleeding between periods or after sex.",
                        "Bleeding after menopause."
                    )
                ),
                ArticleSection(
                    heading = "Pain and mood",
                    bullets = listOf(
                        "Pain that disrupts work, school or sleep every cycle.",
                        "Sudden severe pelvic pain, especially with fever — seek care promptly.",
                        "Mood symptoms that feel unmanageable in the week before your period."
                    )
                ),
                ArticleSection(
                    heading = "A note on urgency",
                    paragraphs = listOf(
                        "Sudden severe pain, heavy bleeding with dizziness, or fainting are reasons to seek urgent care rather than wait for an appointment."
                    )
                )
            )
        ),

        Article(
            id = "apps-and-contraception",
            title = "Apps, predictions and contraception",
            category = "Care",
            summary = "Why a cycle app is not a birth control method, and what to use instead.",
            readMinutes = 2,
            sections = listOf(
                ArticleSection(
                    heading = "Predictions are not measurements",
                    paragraphs = listOf(
                        "Athaura estimates dates from the pattern you enter. It cannot detect ovulation, and ovulation can shift by several days in any cycle. Relying on an estimate to avoid pregnancy carries a real risk."
                    )
                ),
                ArticleSection(
                    heading = "What is designed for contraception",
                    bullets = listOf(
                        "Condoms, which also reduce the risk of sexually transmitted infections.",
                        "Hormonal methods prescribed by a clinician: pills, patches, rings, implants, injections.",
                        "An intrauterine device, fitted by a clinician.",
                        "Emergency contraception, which is time-sensitive — ask a pharmacist or clinic promptly."
                    )
                ),
                ArticleSection(
                    heading = "What Athaura is for",
                    paragraphs = listOf(
                        "Seeing your own pattern, bringing better information to an appointment, and noticing changes early. Those are worthwhile on their own."
                    )
                )
            )
        )
    )

    fun byId(id: String): Article? = all.firstOrNull { it.id == id }

    fun search(query: String, category: String): List<Article> {
        val trimmed = query.trim().lowercase()
        return all.filter { article ->
            (category == "All" || article.category == category) &&
                (trimmed.isEmpty() || article.searchText.contains(trimmed))
        }
    }
}
