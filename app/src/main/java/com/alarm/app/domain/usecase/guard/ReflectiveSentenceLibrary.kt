package com.alarm.app.domain.usecase.guard

/**
 * Curated library of metacognitive, reflective, and self-questioning sentences.
 * Designed to interrupt half-asleep rationalization before disabling backup alarms.
 */
object ReflectiveSentenceLibrary {

    val sentences: List<String> = listOf(
        "Am I truly awake right now, or am I negotiating with my sleepy self?",
        "I am turning off this backup alarm on purpose and accept the risk of oversleeping.",
        "Did my awake self set this safety net for a reason I am trying to ignore?",
        "Will I still feel confident about closing this alarm twenty minutes from now?",
        "Am I already out of bed, or am I convincing myself to rest just a minute?",
        "I know exactly what I am doing by removing my next layer of protection.",
        "Is five more minutes of comfort worth rushing through the rest of my day?",
        "My tired brain wants sleep right now, not what my waking self planned.",
        "Have I physically stood up yet, or am I disabling backups from under the blanket?",
        "If I fall back asleep after closing this, I chose this outcome consciously.",
        "Am I silencing this alarm with clear intent or running on morning autopilot?",
        "What happens to my morning schedule if my eyes close right after this tap?",
        "I set a backup alarm because I know how easily I drift back to sleep.",
        "Am I choosing convenience for the next five minutes over control of my day?",
        "Before I disable this backup, can I honestly say I am fully alert and moving?",
        "Closing this alarm is deliberate, and I am not fooling myself about staying awake.",
        "Would the version of me who set this last night agree with turning it off now?",
        "Sleep inertia makes lying down feel harmless right before it makes me late.",
        "I am consciously giving up this backup alarm and taking full responsibility.",
        "If I still feel heavy and tempted to close my eyes, I should leave this alarm on.",
        "Am I proving I am awake by getting up, or just trying to quiet my phone?",
        "This extra alarm exists to protect me from the exact excuse I am making now.",
        "I understand that disabling succeeding backups removes my margin for error.",
        "Am I acting on today's goals or surrendering to a half-awake impulse?",
        "Once this safety net is gone, nothing else will wake me up in time.",
        "Have I turned on the lights and started my morning, or am I still in bed?",
        "I am choosing to close this alarm intentionally, not out of groggy habit.",
        "Stopping now means trusting myself completely not to drift back to sleep."
    )

    fun randomSentence(excluding: String? = null): String {
        val candidates = if (excluding != null && sentences.size > 1) {
            sentences.filter { it != excluding }
        } else {
            sentences
        }
        return candidates.random()
    }
}
