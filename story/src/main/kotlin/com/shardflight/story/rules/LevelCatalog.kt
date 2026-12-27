package com.shardflight.story.rules

enum class Pattern { Wander, Alternate }

enum class Challenge { NoHit, AllStars }

/** One hand-tuned story level. Values are data so levels can be tuned without touching the game code. */
data class LevelSpec(
    val number: Int,
    val name: String,
    val obstacles: Int,
    val gapStart: Float,
    val gapEnd: Float,
    val pattern: Pattern = Pattern.Wander,
    /** Strength of the gentle up and down breeze. 0 means none. */
    val wind: Float = 0f,
    /** Every Nth obstacle sways up and down. 0 means none move. */
    val movingEvery: Int = 0,
    val moveAmplitude: Float = 0f,
    val starTarget: Int,
    val challenge: Challenge,
    val challengeText: String,
    val seed: Long = number * 977L + 13L,
)

data class WorldSpec(val id: String, val name: String, val levels: List<LevelSpec>)

object LevelCatalog {
    val sunnyForest = WorldSpec(
        id = "forest",
        name = "Sunny Forest",
        levels = listOf(
            LevelSpec(1, "First Flap", 8, 200f, 188f, starTarget = 3, challenge = Challenge.NoHit, challengeText = "Finish without a hit"),
            LevelSpec(2, "Flower Path", 10, 184f, 170f, starTarget = 4, challenge = Challenge.AllStars, challengeText = "Collect every Sky Star"),
            LevelSpec(3, "Winding Woods", 12, 170f, 156f, Pattern.Alternate, starTarget = 5, challenge = Challenge.AllStars, challengeText = "Don't miss a Sky Star"),
            LevelSpec(4, "Gentle Breeze", 12, 176f, 162f, wind = 90f, starTarget = 5, challenge = Challenge.NoHit, challengeText = "Finish without a hit"),
            LevelSpec(5, "Vine Swing", 12, 174f, 160f, movingEvery = 4, moveAmplitude = 50f, starTarget = 5, challenge = Challenge.NoHit, challengeText = "Pass the swinging vines cleanly"),
            LevelSpec(6, "Leafy Lanes", 13, 168f, 154f, starTarget = 6, challenge = Challenge.AllStars, challengeText = "Collect every Sky Star"),
            LevelSpec(7, "Branch Bridge", 14, 162f, 148f, starTarget = 6, challenge = Challenge.NoHit, challengeText = "Finish without a hit"),
            LevelSpec(8, "Pollen Party", 14, 162f, 150f, wind = 50f, starTarget = 7, challenge = Challenge.AllStars, challengeText = "Collect the whole pollen trail"),
            LevelSpec(9, "Forest Flight", 15, 160f, 146f, wind = 60f, movingEvery = 3, moveAmplitude = 55f, starTarget = 7, challenge = Challenge.NoHit, challengeText = "Finish without a hit"),
            LevelSpec(10, "The Old Oak", 18, 160f, 146f, wind = 40f, movingEvery = 3, moveAmplitude = 50f, starTarget = 8, challenge = Challenge.NoHit, challengeText = "Finish without a hit"),
        ),
    )

    /** Worlds shown on the map. Only Sunny Forest has levels in this first version. */
    val worlds = listOf(
        sunnyForest,
        WorldSpec("ocean", "Bubble Ocean", emptyList()),
        WorldSpec("candy", "Candy Kingdom", emptyList()),
        WorldSpec("galaxy", "Star Galaxy", emptyList()),
    )

    fun level(number: Int): LevelSpec? = sunnyForest.levels.firstOrNull { it.number == number }
}
