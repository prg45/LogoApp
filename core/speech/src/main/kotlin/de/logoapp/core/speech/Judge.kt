package de.logoapp.core.speech

/** What the app concludes from one attempt of the child. */
sealed interface Judgement {
    /** The target word was heard. */
    data object Correct : Judgement

    /** A likely confusion (e.g. the minimal-pair partner) was heard instead. */
    data class Confused(val heard: String) : Judgement

    /** Something was said, but neither the target nor a known confusion. */
    data object Unclear : Judgement

    /** Nothing was said. */
    data object Silence : Judgement

    /** Recognition failed technically. */
    data object Failed : Judgement
}

/**
 * Turns a recognition result into a [Judgement]. Deliberately lenient (children's speech is
 * recognised less reliably than adults'): the target counts as soon as it appears anywhere
 * in what was heard with at least [minConfidence], even next to unknown sounds.
 */
object Judge {
    fun judge(
        result: RecognitionResult,
        target: String,
        confusions: List<String> = emptyList(),
        minConfidence: Float = 0.4f,
    ): Judgement = when (result) {
        is RecognitionResult.Failed -> Judgement.Failed
        RecognitionResult.Silence -> Judgement.Silence
        is RecognitionResult.Words -> {
            val heard = result.words.filter { it.word != HeardWord.UNKNOWN && it.confidence >= minConfidence }
            val t = target.lowercase()
            val c = confusions.map { it.lowercase() }
            when {
                heard.any { it.word == t } -> Judgement.Correct
                heard.any { it.word in c } -> Judgement.Confused(heard.first { it.word in c }.word)
                result.words.isEmpty() -> Judgement.Silence
                else -> Judgement.Unclear
            }
        }
    }
}
