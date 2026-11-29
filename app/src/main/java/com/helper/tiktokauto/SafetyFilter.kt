package com.helper.tiktokauto

object SafetyFilter {
    private val VIOLATION_PATTERNS = listOf(
        "sex[a-z]*", "porn[a-z]*", "nude[a-z]*", "nudit[a-z]*", "naked[a-z]*",
        "hentai[a-z]*", "xxx+", "nsfw", "erotic[a-z]*", "fetish[a-z]*",
        "pedophil[a-z]*", "paedophil[a-z]*", "csam", "incest[a-z]*", "rape[a-z]*", "raping", "rapist[a-z]*",
        "molest[a-z]*", "orgasm[a-z]*", "masturbat[a-z]*", "ejaculat[a-z]*", "penis[a-z]*", "vagina[a-z]*",
        "boob[a-z]*", "tit(?:s|ties|ty)?", "dick[a-z]*", "cock[a-z]*", "puss(?:y|ies)", "clit[a-z]*",
        "blowjob[a-z]*", "handjob[a-z]*", "anal", "bdsm", "onlyfans", "jav",
        "bokep[a-z]*", "bugil[a-z]*", "mesum[a-z]*", "sange[a-z]*", "memek[a-z]*",
        "kontol[a-z]*", "ngentot[a-z]*", "entot[a-z]*", "col[il][a-z]*", "tobrut[a-z]*",
        "pelacur[a-z]*", "open\\s*bo", "vcs", "syur", "cabul[a-z]*", "perkosa[a-z]*",
        "kill[a-z]*", "murder[a-z]*", "homicid[a-z]*", "suicid[a-z]*", "self\\s*harm[a-z]*",
        "cut\\s*my\\s*wrist[a-z]*", "hang\\s*myself", "overdos[a-z]*", "gore", "behead[a-z]*",
        "decapitat[a-z]*", "slaughter[a-z]*", "tortur[a-z]*", "massacr[a-z]*", "blood[a-z]*",
        "terroris[a-z]*", "isis", "al\\s*qaeda", "bomb[a-z]*", "explosiv[a-z]*",
        "shoot[a-z]*", "shot", "gunshot[a-z]*", "stab[a-z]*", "assault[a-z]*", "abus[a-z]*",
        "bunuh[a-z]*", "membunuh", "dibunuh", "penggal[a-z]*", "tembak[a-z]*", "menembak",
        "bacok[a-z]*", "santet[a-z]*", "darah[a-z]*", "mayat[a-z]*", "tewas[a-z]*", "mutilasi[a-z]*",
        "nigg[ae]r[a-z]*", "fagg?ot[a-z]*", "retard[a-z]*", "kike[a-z]*", "chink[a-z]*",
        "spic[a-z]*", "trann(?:y|ies)", "racis[a-z]*", "nazi[a-z]*", "hitler", "holocaust",
        "white\\s*supremac[a-z]*", "kys", "kill\\s*your\\s*self", "die\\s*bitch",
        "fuck[a-z]*", "bitch[a-z]*", "whore[a-z]*", "slut[a-z]*", "cunt[a-z]*", "bastard[a-z]*",
        "lonte[a-z]*", "perek[a-z]*", "jablay[a-z]*", "babi", "anjing", "anjir", "monyet",
        "bangsat[a-z]*", "bajingan[a-z]*", "kafir[a-z]*", "cina", "pribumi", "tolol[a-z]*", "goblok[a-z]*",
        "cocain[a-z]*", "heroin[a-z]*", "meth[a-z]*", "fentanyl", "weed", "marijuana",
        "cannabis", "ecstasy", "lsd", "overdose", "narkoba[a-z]*", "narkotik[a-z]*",
        "shabu[a-z]*", "sabu", "ganja[a-z]*", "ekstasi", "pil\\s*koplo", "tembakau\\s*sintetis",
        "gambl[a-z]*", "casin[a-z]*", "betting", "slot[a-z]*", "judol", "judi[a-z]*",
        "gacor[a-z]*", "maxwin", "pragmatic", "zeus", "scatter", "togel[a-z]*",
        "scam[a-z]*", "fraud[a-z]*", "phishing", "carding", "hack[a-z]*", "counterfeit[a-z]*",
        "weapon[a-z]*", "firearm[a-z]*", "ammunition", "senjata\\s*api", "narkotika"
    ).map { Regex("\\b$it\\b", RegexOption.IGNORE_CASE) }

    fun isViolating(text: String): Boolean {
        if (text.isBlank()) return false
        val normalized = text.lowercase()
            .replace('1', 'i')
            .replace('0', 'o')
            .replace('3', 'e')
            .replace('4', 'a')
            .replace('@', 'a')
            .replace('$', 's')
        val collapsed = normalized.replace(Regex("(?<=\\b[a-z])[\\W_]+(?=[a-z]\\b)"), "")
        val dedup = collapsed.replace(Regex("([a-z])\\1{2,}"), "$1$1")

        for (variant in setOf(normalized, collapsed, dedup)) {
            for (regex in VIOLATION_PATTERNS) {
                if (regex.containsMatchIn(variant)) return true
            }
        }
        return false
    }

    fun getRandomHashtags(): String {
        val tags = listOf(
            "#fyp", "#viral", "#trending", "#foryou", "#foryoupage",
            "#worldwide", "#usa", "#uk", "#canada", "#reels",
            "#photodump", "#storytime", "#relatable"
        ).shuffled()
        return tags.take(10).joinToString(" ")
    }
}