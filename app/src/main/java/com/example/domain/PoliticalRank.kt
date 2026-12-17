package com.example.domain

import com.example.data.db.HiddenRankThresholdEntity
import kotlin.random.Random

enum class PoliticalRank(
    val index: Int,
    val title: String,
    val subtitle: String,
    val ministryPerkTitle: String,
    val ministryPerkDescription: String
) {
    CADET(
        index = 0,
        title = "Cadet / Karyakarta",
        subtitle = "Grassroots Rank",
        ministryPerkTitle = "Basic Oath",
        ministryPerkDescription = "Earn 1 coin every 10 minutes of deep study to begin your ascent."
    ),
    MLA(
        index = 1,
        title = "MLA",
        subtitle = "Legislative Assembly",
        ministryPerkTitle = "Constituency Resolve",
        ministryPerkDescription = "Official Legislative Cabinet status unlocked."
    ),
    MP(
        index = 2,
        title = "MP",
        subtitle = "Member of Parliament",
        ministryPerkTitle = "Parliamentary Seal",
        ministryPerkDescription = "National Assembly representation on your Political ID."
    ),
    CM(
        index = 3,
        title = "CM",
        subtitle = "Chief Minister",
        ministryPerkTitle = "State Command",
        ministryPerkDescription = "Executive state mandate unlocked."
    ),
    SENIOR_MINISTER(
        index = 4,
        title = "Senior Minister",
        subtitle = "Union Cabinet",
        ministryPerkTitle = "Cabinet Portfolio",
        ministryPerkDescription = "Elevated ministerial seniority in the Council."
    ),
    DEFENCE_MINISTER(
        index = 5,
        title = "Defence Minister",
        subtitle = "Ministry of Defence",
        ministryPerkTitle = "Free Streak Shield",
        ministryPerkDescription = "Unlocks +1 Free Streak Shield that protects against 1 No-Confidence demotion."
    ),
    HOME_MINISTER(
        index = 6,
        title = "Home Minister",
        subtitle = "Ministry of Home Affairs",
        ministryPerkTitle = "Daily Habit Dividend",
        ministryPerkDescription = "Awards +1 Bonus Coin whenever you complete your non-study daily habits."
    ),
    PM(
        index = 7,
        title = "PM",
        subtitle = "Prime Minister",
        ministryPerkTitle = "2x Coin Hour Booster",
        ministryPerkDescription = "Unlocks a weekly '2x Coin Hour' booster button for double study coin rewards."
    ),
    PRESIDENT(
        index = 8,
        title = "President",
        subtitle = "Head of State",
        ministryPerkTitle = "Presidential Veto",
        ministryPerkDescription = "Unlocks Presidential Veto to automatically cancel 1 No-Confidence demotion."
    ),
    SUPREME_LEADER(
        index = 9,
        title = "Supreme Leader",
        subtitle = "Sovereign Apex",
        ministryPerkTitle = "Neon Gold & Hall of Fame",
        ministryPerkDescription = "Unlocks exclusive Neon Gold & Obsidian UI accent + Permanent Hall of Fame Certificate."
    );

    companion object {
        fun fromIndex(index: Int): PoliticalRank {
            return entries.firstOrNull { it.index == index } ?: CADET
        }

        /**
         * Generates 9 strictly increasing random thresholds for promotions 1..9
         * spanning ~0 to ~780 coins. These are stored in Room and never shown numerically in UI.
         */
        fun generateHiddenThresholds(random: Random = Random.Default): List<HiddenRankThresholdEntity> {
            val ranges = listOf(
                1 to (8..16),
                2 to (28..45),
                3 to (65..95),
                4 to (125..170),
                5 to (215..275),
                6 to (330..405),
                7 to (460..540),
                8 to (600..680),
                9 to (730..780)
            )
            var prev = 0
            return ranges.map { (rankIdx, range) ->
                val minVal = maxOf(range.first, prev + 5)
                val maxVal = maxOf(minVal, range.last)
                val chosen = random.nextInt(minVal, maxVal + 1)
                prev = chosen
                HiddenRankThresholdEntity(
                    rankIndex = rankIdx,
                    rankTitle = fromIndex(rankIdx).title,
                    requiredSemesterCoins = chosen
                )
            }
        }
    }
}
