package com.shardflight.story.rules

enum class Pattern { Wander, Alternate }

enum class Challenge { NoHit, AllStars, Rescue, Rings, Pads }

enum class CurrentDirection { Up, Alternate }

/** Bubble streams between walls that push Pip up, or up then down. */
data class CurrentSpec(val every: Int, val direction: CurrentDirection, val strength: Float)

/** Jellyfish that drift up and down in the gaps between walls. */
data class JellySpec(val every: Int, val amplitude: Float, val speed: Float, val radius: Float)

/** Peppermint wheels: a bar that turns around its middle. */
data class SpinnerSpec(val every: Int, val length: Float, val speed: Float)

/** Small planets circling a point between walls. */
data class OrbitSpec(val every: Int, val radius: Float, val speed: Float)

/** Meteors swinging along a marked line. */
data class MeteorSpec(val every: Int, val length: Float, val speed: Float)

/** One hand-tuned story level. Values are data so levels can be tuned without touching the game code. */
data class LevelSpec(
    /** Number across the whole story, 1 to 40. */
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
    val note: String = "",
    val currents: CurrentSpec? = null,
    val jellies: JellySpec? = null,
    val spinners: SpinnerSpec? = null,
    val orbits: OrbitSpec? = null,
    val meteors: MeteorSpec? = null,
    /** Every Nth gap has a marshmallow on the floor that bounces Pip up. 0 means none. */
    val padsEvery: Int = 0,
    /** Obstacle indexes where a gravity gate starts; each gate covers two walls. */
    val gravityGates: List<Int> = emptyList(),
    /** Obstacle indexes covered by low gravity. */
    val lowGravity: IntRange? = null,
    /** Rings to fly through at every second wall. */
    val rings: Boolean = false,
    /** A chick hides in one gap. */
    val rescue: Boolean = false,
    val speed: Float = 150f,
    /** How far Sky Stars sit above or below the straight path, switching side each time. Gaps with a hazard place their own star. */
    val starOffset: Float = 0f,
    /** Falling sprinkles, only for looks. */
    val sprinkles: Boolean = false,
    val seed: Long = number * 977L + 13L,
) {
    /** 0 forest, 1 ocean, 2 candy, 3 galaxy. */
    val worldIndex: Int get() = (number - 1) / 10
}

data class WorldSpec(val index: Int, val id: String, val name: String, val levels: List<LevelSpec>)

private const val NO_HIT = "Finish without a hit"
private const val ALL_STARS = "Collect every Sky Star"
private const val NO_SHIELD = "Finish without using the shield"

object LevelCatalog {
    val sunnyForest = WorldSpec(
        index = 0,
        id = "forest",
        name = "Sunny Forest",
        levels = listOf(
            LevelSpec(1, "First Flap", 8, 190f, 178f, speed = 160f, starTarget = 4, challenge = Challenge.NoHit, challengeText = NO_HIT),
            LevelSpec(2, "Flower Path", 10, 170f, 156f, speed = 164f, starOffset = 20f, starTarget = 6, challenge = Challenge.AllStars, challengeText = ALL_STARS),
            LevelSpec(3, "Winding Woods", 12, 165f, 151f, Pattern.Alternate, speed = 162f, starOffset = 20f, starTarget = 7, challenge = Challenge.AllStars, challengeText = "Don't miss a Sky Star"),
            LevelSpec(4, "Gentle Breeze", 12, 162f, 148f, wind = 90f, speed = 170f, starOffset = 25f, starTarget = 7, challenge = Challenge.NoHit, challengeText = NO_HIT, note = "A soft breeze pushes Pip up and down"),
            LevelSpec(5, "Vine Swing", 12, 158f, 144f, movingEvery = 3, moveAmplitude = 60f, speed = 174f, starOffset = 30f, starTarget = 7, challenge = Challenge.NoHit, challengeText = "Pass the swinging vines cleanly", note = "Every third branch swings"),
            LevelSpec(6, "Leafy Lanes", 13, 158f, 144f, movingEvery = 4, moveAmplitude = 45f, speed = 172f, starOffset = 30f, starTarget = 8, challenge = Challenge.AllStars, challengeText = ALL_STARS, note = "Some branches swing"),
            LevelSpec(7, "Branch Bridge", 14, 157f, 143f, movingEvery = 3, moveAmplitude = 45f, speed = 172f, starOffset = 30f, starTarget = 8, challenge = Challenge.NoHit, challengeText = NO_HIT),
            LevelSpec(8, "Pollen Party", 14, 152f, 140f, wind = 50f, movingEvery = 4, moveAmplitude = 50f, speed = 177f, starOffset = 35f, starTarget = 8, challenge = Challenge.AllStars, challengeText = "Collect the whole pollen trail"),
            LevelSpec(9, "Forest Flight", 15, 150f, 136f, wind = 60f, movingEvery = 2, moveAmplitude = 60f, speed = 178f, starOffset = 35f, starTarget = 9, challenge = Challenge.NoHit, challengeText = NO_HIT, note = "Breeze and swinging branches together"),
            LevelSpec(10, "The Old Oak", 18, 152f, 138f, wind = 40f, movingEvery = 3, moveAmplitude = 55f, speed = 178f, starOffset = 35f, starTarget = 11, challenge = Challenge.NoHit, challengeText = NO_HIT, note = "The longest forest flight"),
        ),
    )

    val bubbleOcean = WorldSpec(
        index = 1,
        id = "ocean",
        name = "Bubble Ocean",
        levels = listOf(
            LevelSpec(11, "Bubble Bay", 10, 190f, 178f, starTarget = 4, challenge = Challenge.AllStars, challengeText = "Collect every bubble star", note = "Wide coral gaps with harmless bubbles"),
            LevelSpec(12, "Jellyfish Jive", 10, 186f, 174f, jellies = JellySpec(2, 50f, 1.2f, 16f), starTarget = 5, challenge = Challenge.NoHit, challengeText = "Avoid every jellyfish", note = "Jellyfish drift slowly up and down"),
            LevelSpec(13, "Upward Current", 11, 182f, 170f, currents = CurrentSpec(2, CurrentDirection.Up, 650f), starTarget = 5, challenge = Challenge.NoHit, challengeText = NO_HIT, note = "Bubble streams lift Pip"),
            LevelSpec(14, "Coral Corners", 12, 176f, 164f, starTarget = 6, challenge = Challenge.AllStars, challengeText = "Collect the coral trail"),
            LevelSpec(15, "Bubble Tunnel", 12, 178f, 166f, rings = true, starTarget = 6, challenge = Challenge.Rings, challengeText = "Swim through every bubble ring", note = "Bubble rings mark the way"),
            LevelSpec(16, "Floating Friends", 12, 176f, 164f, jellies = JellySpec(4, 45f, 1.2f, 16f), rescue = true, starTarget = 6, challenge = Challenge.Rescue, challengeText = "Rescue the hidden chick"),
            LevelSpec(17, "Current Crossing", 13, 176f, 162f, currents = CurrentSpec(1, CurrentDirection.Alternate, 600f), starTarget = 7, challenge = Challenge.NoHit, challengeText = NO_SHIELD, note = "Currents push up, then down"),
            LevelSpec(18, "Jellyfish Garden", 13, 178f, 164f, jellies = JellySpec(1, 42f, 1.3f, 15f), starTarget = 7, challenge = Challenge.AllStars, challengeText = ALL_STARS),
            LevelSpec(19, "Deep Sky", 14, 172f, 158f, currents = CurrentSpec(3, CurrentDirection.Alternate, 600f), jellies = JellySpec(2, 44f, 1.3f, 15f), starTarget = 8, challenge = Challenge.NoHit, challengeText = NO_HIT, note = "Currents, coral and jellyfish together"),
            LevelSpec(20, "The Bubble Guardian", 16, 172f, 158f, movingEvery = 2, moveAmplitude = 55f, jellies = JellySpec(3, 44f, 1.4f, 16f), starTarget = 8, challenge = Challenge.NoHit, challengeText = NO_HIT, note = "The guardian sends slow waves of coral"),
        ),
    )

    val candyKingdom = WorldSpec(
        index = 2,
        id = "candy",
        name = "Candy Kingdom",
        levels = listOf(
            LevelSpec(21, "Sweet Start", 10, 186f, 174f, starTarget = 5, challenge = Challenge.AllStars, challengeText = "Collect the candy trail"),
            LevelSpec(22, "Lollipop Lane", 11, 178f, 166f, Pattern.Alternate, starTarget = 6, challenge = Challenge.AllStars, challengeText = "Don't miss a Sky Star"),
            LevelSpec(23, "Marshmallow Bounce", 11, 180f, 168f, padsEvery = 2, starTarget = 6, challenge = Challenge.Pads, challengeText = "Bounce on every marshmallow", note = "Marshmallows bounce Pip back up"),
            LevelSpec(24, "Peppermint Spin", 11, 182f, 170f, spinners = SpinnerSpec(2, 80f, 1.4f), starTarget = 6, challenge = Challenge.NoHit, challengeText = "Pass every spinning mint", note = "Mint wheels turn slowly"),
            LevelSpec(25, "Gumdrop Steps", 12, 172f, 160f, Pattern.Alternate, starTarget = 7, challenge = Challenge.NoHit, challengeText = NO_SHIELD),
            LevelSpec(26, "Taffy Twist", 12, 176f, 162f, movingEvery = 2, moveAmplitude = 50f, starTarget = 7, challenge = Challenge.AllStars, challengeText = "Collect the bonus trail", note = "Taffy gates slide up and down"),
            LevelSpec(27, "Sprinkle Storm", 13, 174f, 160f, spinners = SpinnerSpec(4, 80f, 1.4f), sprinkles = true, rescue = true, starTarget = 8, challenge = Challenge.Rescue, challengeText = "Rescue the candy chick"),
            LevelSpec(28, "Sugar Rush", 14, 196f, 184f, speed = 205f, starTarget = 8, challenge = Challenge.NoHit, challengeText = NO_HIT, note = "Faster flight with wider gaps"),
            LevelSpec(29, "Candy Maze", 14, 184f, 170f, movingEvery = 2, moveAmplitude = 40f, spinners = SpinnerSpec(3, 80f, 1.5f), starTarget = 8, challenge = Challenge.AllStars, challengeText = ALL_STARS, note = "Mint wheels and sliding gates"),
            LevelSpec(30, "The Gumdrop Guardian", 16, 176f, 162f, movingEvery = 2, moveAmplitude = 50f, spinners = SpinnerSpec(3, 80f, 1.5f), padsEvery = 4, starTarget = 9, challenge = Challenge.NoHit, challengeText = NO_HIT, note = "The guardian mixes every candy trick"),
        ),
    )

    val starGalaxy = WorldSpec(
        index = 3,
        id = "galaxy",
        name = "Star Galaxy",
        levels = listOf(
            LevelSpec(31, "Starlight Path", 11, 188f, 176f, starTarget = 5, challenge = Challenge.AllStars, challengeText = ALL_STARS),
            LevelSpec(32, "Tiny Planets", 11, 182f, 170f, orbits = OrbitSpec(2, 58f, 1.1f), starTarget = 6, challenge = Challenge.NoHit, challengeText = "Avoid every planet", note = "Small planets circle in the gaps"),
            LevelSpec(33, "Meteor Mingle", 12, 180f, 168f, meteors = MeteorSpec(2, 120f, 1.2f), starTarget = 6, challenge = Challenge.NoHit, challengeText = NO_SHIELD, note = "Meteors swing along marked paths"),
            LevelSpec(34, "Gravity Gate", 12, 184f, 172f, gravityGates = listOf(3, 8), starTarget = 6, challenge = Challenge.NoHit, challengeText = "Pass both gravity gates cleanly", note = "Inside a gate, up is down: taps push Pip down"),
            LevelSpec(35, "Moonlight Drift", 12, 176f, 164f, lowGravity = 2..9, starTarget = 7, challenge = Challenge.AllStars, challengeText = "Collect the full trail", note = "Low gravity: Pip floats and flaps softly"),
            LevelSpec(36, "Comet Crossing", 13, 178f, 166f, meteors = MeteorSpec(2, 130f, 1.3f), rescue = true, starTarget = 7, challenge = Challenge.Rescue, challengeText = "Rescue the galaxy chick"),
            LevelSpec(37, "Constellation Run", 13, 176f, 164f, orbits = OrbitSpec(4, 58f, 1.1f), rings = true, starTarget = 8, challenge = Challenge.Rings, challengeText = "Follow the whole constellation", note = "Star rings show the safe route"),
            LevelSpec(38, "Orbiting Maze", 14, 176f, 162f, orbits = OrbitSpec(2, 58f, 1.2f), gravityGates = listOf(6), starTarget = 8, challenge = Challenge.NoHit, challengeText = NO_HIT, note = "Planets and a gravity gate"),
            LevelSpec(39, "Whirlwind's Trail", 15, 174f, 160f, wind = 40f, orbits = OrbitSpec(3, 56f, 1.2f), meteors = MeteorSpec(3, 120f, 1.3f), lowGravity = 9..12, starTarget = 9, challenge = Challenge.NoHit, challengeText = NO_SHIELD),
            LevelSpec(40, "Home Among Stars", 18, 176f, 162f, wind = 30f, orbits = OrbitSpec(3, 56f, 1.1f), meteors = MeteorSpec(4, 120f, 1.2f), gravityGates = listOf(3), lowGravity = 8..11, starTarget = 10, challenge = Challenge.AllStars, challengeText = "Collect the full star trail", note = "Calm the Whirlwind and fly home"),
        ),
    )

    /** The four story worlds, in the order they appear on the map. */
    val worlds = listOf(sunnyForest, bubbleOcean, candyKingdom, starGalaxy)

    val allLevels: List<LevelSpec> = worlds.flatMap { it.levels }

    fun level(number: Int): LevelSpec? = allLevels.firstOrNull { it.number == number }

    fun worldOf(level: LevelSpec): WorldSpec = worlds[level.worldIndex]
}
