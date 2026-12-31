package com.r2vstudios.trump.ui.sound

import android.content.Context
import android.media.AudioAttributes
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import com.r2vstudios.trump.domain.model.GamePhase
import com.r2vstudios.trump.domain.model.MatchState
import com.r2vstudios.trump.domain.model.Rank
import com.r2vstudios.trump.domain.model.Suit
import java.util.Locale

internal data class CommentaryCallout(
    val text: String,
    val bypassCooldown: Boolean = false,
    val excited: Boolean = false
)

/**
 * Cricket/sports-broadcast style TextToSpeech commentary for high-drama moments,
 * preferring high-quality network male voices when online and falling back offline.
 */
class CommentaryManager(
    context: Context,
    private val isOnline: () -> Boolean = { true }
) {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var pendingCallout: CommentaryCallout? = null
    private var networkVoiceSelected = false

    @Volatile
    private var enabled = true

    @Volatile
    private var appInForeground = true

    private var lastSpokenAtMs = 0L

    fun setEnabled(isEnabled: Boolean) {
        enabled = isEnabled
        if (!isEnabled) {
            pendingCallout = null
            runCatching { tts?.stop() }
        }
    }

    fun setAppForeground(inForeground: Boolean) {
        appInForeground = inForeground
        if (!inForeground) {
            pendingCallout = null
            runCatching { tts?.stop() }
        }
    }

    fun speak(text: String, bypassCooldown: Boolean = false, excited: Boolean = false) {
        if (!enabled || !appInForeground || text.isBlank()) return
        val now = System.currentTimeMillis()
        if (!bypassCooldown && now - lastSpokenAtMs < COOLDOWN_MS) return
        lastSpokenAtMs = now

        val callout = CommentaryCallout(text = text, bypassCooldown = bypassCooldown, excited = excited)
        val engine = tts
        if (engine == null) {
            pendingCallout = callout
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    tts?.let { initialized ->
                        val langResult = initialized.setLanguage(Locale.US)
                        if (langResult == TextToSpeech.LANG_MISSING_DATA ||
                            langResult == TextToSpeech.LANG_NOT_SUPPORTED
                        ) {
                            initialized.setLanguage(Locale.getDefault())
                        }
                        initialized.setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_GAME)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                .build()
                        )
                        applyBestVoice(initialized)
                        ttsReady = true
                        val queued = pendingCallout
                        pendingCallout = null
                        if (queued != null && enabled && appInForeground) {
                            speakNow(initialized, queued)
                        }
                    }
                }
            }
            return
        }
        if (!ttsReady) {
            pendingCallout = callout
            return
        }
        // Re-evaluate voice if connectivity changed between offline and online.
        if (isOnline() != networkVoiceSelected) {
            applyBestVoice(engine)
        }
        speakNow(engine, callout)
    }

    private fun applyBestVoice(engine: TextToSpeech) {
        val online = isOnline()
        val chosen = selectBroadcastMaleVoice(engine, allowNetwork = online)
        if (chosen != null) {
            engine.voice = chosen
            networkVoiceSelected = chosen.isNetworkConnectionRequired
        } else {
            networkVoiceSelected = false
        }
    }

    private fun selectBroadcastMaleVoice(engine: TextToSpeech, allowNetwork: Boolean): Voice? {
        val voices = runCatching { engine.voices }.getOrNull().orEmpty()
        val usable = voices.filter { voice ->
            voice.locale?.language == "en" && (allowNetwork || !voice.isNetworkConnectionRequired)
        }
        val femaleHints = listOf(
            "female", "woman", "-sfg", "-tpf", "-gba", "-gbb", "-gbc", "-ena", "-enb",
            "-iol", "samantha", "karen", "moira", "tessa", "victoria", "veena", "allison"
        )
        val maleHints = listOf(
            "male", "man", "guy", "david", "mark", "george", "daniel", "rishi", "arthur", "ryan",
            "-gbd", "-rjs", "-enc", "-iom", "-tpd", "-tpc", "-ebd", "-ind"
        )
        val explicitMale = usable.filter { voice ->
            maleHints.any { hint -> voice.name.contains(hint, ignoreCase = true) } &&
                femaleHints.none { f -> voice.name.contains(f, ignoreCase = true) }
        }
        val pool = explicitMale.ifEmpty {
            usable.filter { voice ->
                femaleHints.none { f -> voice.name.contains(f, ignoreCase = true) }
            }
        }
        return pool.maxWithOrNull(
            compareBy<Voice>(
                { allowNetwork && it.isNetworkConnectionRequired },
                { it.quality },
                { it.locale?.country in setOf("GB", "IN", "US") }
            )
        )
    }

    private fun speakNow(engine: TextToSpeech, callout: CommentaryCallout) {
        runCatching {
            engine.setSpeechRate(if (callout.excited) 1.04f else 0.98f)
            engine.setPitch(if (callout.excited) 0.80f else 0.76f)
            val params = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 0.92f)
            }
            engine.speak(callout.text, TextToSpeech.QUEUE_FLUSH, params, "trump_commentary_${System.nanoTime()}")
        }
    }

    companion object {
        private const val COOLDOWN_MS = 4_000L
    }
}

private fun pickLine(seed: Int, vararg lines: String): String =
    lines[(seed and 0x7FFFFFFF) % lines.size]

internal fun buildCommentaryLine(
    previous: MatchState?,
    current: MatchState,
    viewerId: String
): CommentaryCallout? {
    if (previous == null || previous.matchId != current.matchId) return null

    if (previous.phase != GamePhase.BIDDING && current.phase == GamePhase.BIDDING) {
        return if (current.currentRound == current.totalRounds) {
            CommentaryCallout("Final round! Put the poker face on, everything counts now.", excited = true)
        } else {
            CommentaryCallout("Round ${current.currentRound}, fresh thirteen cards. No blaming the dealer this time!")
        }
    }

    if (previous.phase == GamePhase.BIDDING && current.phase == GamePhase.PLAYING) {
        val totalBids = current.bids.values.sum()
        val seed = current.currentRound + totalBids
        return when {
            totalBids > current.cardsPerHand -> CommentaryCallout(
                pickLine(
                    seed,
                    "$totalBids bids on ${current.cardsPerHand} tricks. Math says somebody is in trouble!",
                    "Whoa, $totalBids bids on the table. Grab some popcorn, this is gonna get messy!"
                ),
                excited = true
            )
            totalBids == current.cardsPerHand -> CommentaryCallout(
                "${current.cardsPerHand} for ${current.cardsPerHand}. No spare tricks lying around here!"
            )
            totalBids <= 10 -> CommentaryCallout(
                "Only $totalBids bids? Somebody at this table is definitely sandbagging."
            )
            else -> CommentaryCallout(
                "$totalBids bids locked in. Let's see who actually has the cards!"
            )
        }
    }

    if (current.phase == GamePhase.TRICK_COMPLETE &&
        (previous.phase != GamePhase.TRICK_COMPLETE || previous.trickNumber != current.trickNumber)
    ) {
        val trick = current.lastCompletedTrick
        val winnerId = current.lastTrickWinnerId ?: return null
        val winnerCard = trick.firstOrNull { it.playerId == winnerId }?.card
        val ledSuit = trick.firstOrNull()?.card?.suit
        val winnerName = current.playerById(winnerId)?.name
            ?.removeSuffix(" (Bot)")
            ?.trim()
            ?.substringBefore(' ')
            ?: "Player"
        val seed = current.currentRound * 13 + current.trickNumber

        val ourSide = current.sideOf(viewerId)
        val ourTarget = current.sideBid(viewerId).takeIf { ourSide.all { it.id in current.bids } }
        val wonBefore = current.sideWon(viewerId)
        val winnerOnOurSide = ourSide.any { it.id == winnerId }
        val wonAfter = wonBefore + if (winnerOnOurSide) 1 else 0

        if (ourTarget != null && winnerOnOurSide) {
            if (wonBefore < ourTarget && wonAfter == ourTarget && current.trickNumber < current.cardsPerHand) {
                return CommentaryCallout(
                    pickLine(
                        seed,
                        "Boom! Exact bid locked. Now please, stop winning tricks!",
                        "Right on the number! Time to play your smallest cards and pray."
                    ),
                    excited = true
                )
            }
            if (wonBefore <= ourTarget && wonAfter == ourTarget + 1) {
                return CommentaryCallout(
                    pickLine(
                        seed,
                        "Uh oh, one too many. Quick, act like that was the plan!",
                        "Over the line! Somebody forgot how to duck."
                    )
                )
            }
        }

        if (winnerCard != null && ledSuit != null) {
            val earlierSpades = trick.takeWhile { it.playerId != winnerId }.any { it.card.suit == Suit.SPADES }
            if (winnerCard.suit == Suit.SPADES && ledSuit != Suit.SPADES) {
                return if (earlierSpades) {
                    CommentaryCallout(
                        pickLine(
                            seed,
                            "Ouch! $winnerName just brought a bigger Spade to a Spade fight!",
                            "Over-trumped! Nothing personal, just a bigger Spade."
                        ),
                        excited = true
                    )
                } else {
                    CommentaryCallout(
                        pickLine(
                            seed,
                            "Spade cut! $winnerName just crashed the party!",
                            "No suit, no problem! $winnerName drops the Spade and steals it."
                        ),
                        excited = true
                    )
                }
            }
            if (winnerCard.rank == Rank.ACE && winnerCard.suit != Suit.SPADES) {
                return CommentaryCallout(
                    pickLine(
                        seed,
                        "$winnerName slams the Ace down. Subtle!",
                        "Big Ace from $winnerName. Good luck beating that!"
                    ),
                    excited = true
                )
            }
        }

        if (current.config.teamMode && winnerOnOurSide && winnerId != viewerId) {
            return CommentaryCallout(
                pickLine(
                    seed,
                    "Nice save by $winnerName! Teamwork makes the dream work.",
                    "$winnerName steps up! Your partner's got your back."
                )
            )
        }

        return when {
            current.trickNumber == 1 -> CommentaryCallout("$winnerName grabs the opening trick. First blood!")
            current.trickNumber >= current.cardsPerHand - 2 -> CommentaryCallout(
                pickLine(
                    seed,
                    "$winnerName takes trick ${current.trickNumber}. Getting spicy down the stretch!",
                    "Late trick goes to $winnerName. Every card's a nail-biter now."
                ),
                excited = true
            )
            else -> CommentaryCallout(
                pickLine(
                    seed,
                    "$winnerName scoops up trick ${current.trickNumber}.",
                    "Another one in the bag for $winnerName.",
                    "$winnerName pockets that trick nicely."
                )
            )
        }
    }

    if (previous.phase != GamePhase.MATCH_OVER && current.phase == GamePhase.MATCH_OVER) {
        val ranked = current.standings(viewerId)
        val topScore = ranked.firstOrNull()?.let { current.scores[it.id] ?: 0 } ?: 0
        val tied = current.teamsTied || ranked.count { (current.scores[it.id] ?: 0) == topScore } > 1
        if (tied) return CommentaryCallout("Dead heat! Nobody wins, nobody loses, everybody argues.", bypassCooldown = true, excited = true)
        val leader = ranked.firstOrNull() ?: return null
        return if (leader.id == viewerId) {
            CommentaryCallout(
                if (current.config.teamMode) "And that's game! Your team owns the table tonight!" else "What a finish! Take a bow, that table is yours!",
                bypassCooldown = true,
                excited = true
            )
        } else {
            val leaderName = leader.name.removeSuffix(" (Bot)").trim().substringBefore(' ')
            CommentaryCallout("$leaderName walks away with the match. Better luck next deal!", bypassCooldown = true)
        }
    }

    return null
}
