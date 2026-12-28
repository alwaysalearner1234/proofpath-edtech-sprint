package com.conceptforge

data class Source(val id: String, val title: String, val publisher: String, val url: String, val concept: Misconception, val note: String, val checked: String)

private const val URL = "https://developers.google.com/machine-learning/crash-course/linear-regression/hyperparameters?authuser=0"

private const val MLCC = "https://developers.google.com/machine-learning/crash-course/"

val SOURCES = listOf(
    Source("GML-EQUATION", "Linear regression", "Google", MLCC + "ml-intro?authuser=1", Misconception.LR_SLOPE_INT,
        "In y' = b + w1*x1, b is the bias (intercept) and w1 is the weight (slope).", "2026-12-26"),
    Source("GML-RESIDUAL", "Linear regression: Loss", "Google", MLCC + "linear-regression/loss?authuser=6", Misconception.LR_RESIDUAL_SIGN,
        "Loss compares actual and predicted values; this app defines a residual as actual minus predicted.", "2026-12-26"),
    Source("GML-MSE", "Linear regression: Loss", "Google", MLCC + "linear-regression/loss?authuser=6", Misconception.LR_MSE_SQUARE,
        "MSE is the average of the squared differences between actual and predicted values.", "2026-12-26"),
    Source("GML-DIRECTION", "Linear regression: Hyperparameters", "Google", URL, Misconception.GD_UPDATE_DIRECTION,
        "Each step moves a small amount in the direction of the negative slope, which is downhill on the loss.", "2026-12-26"),
    Source("GML-RATE", "Linear regression: Hyperparameters", "Google", URL, Misconception.GD_LEARNING_RATE,
        "A rate that is too small converges slowly; one that is too large can bounce around or increase the loss.", "2026-12-26"),
)

sealed interface TutorReply {
    data class Grounded(val text: String, val sourceId: String, val url: String) : TutorReply
    data class Abstain(val reason: String) : TutorReply
}

/** Offline only: returns registered notes. No model generates text here. */
object Tutor {
    fun source(id: String): Source = requireNotNull(SOURCES.find { it.id == id }) { "unregistered source $id" }

    fun explain(misconceptionId: String): TutorReply {
        val s = SOURCES.find { it.concept.id == misconceptionId }
            ?: return TutorReply.Abstain("No validated source for this topic.")
        return TutorReply.Grounded(s.note, s.id, s.url)
    }
}

/** Offline note tied to the learner's own answers. Deterministic; no network. */
fun tutorFor(report: Report): TutorReply {
    val wrong = report.evidence.filter { it.indicates == report.misconception }
    if (wrong.isEmpty()) return TutorReply.Abstain("No answer shows this gap.")
    val s = SOURCES.find { it.concept == report.misconception } ?: return TutorReply.Abstain("No validated source.")
    val why = wrong.joinToString(" ") { e ->
        "On ${e.questionId}: " + QUESTIONS.first { it.id == e.questionId }.options.first { it.id == e.optionId }.why + "."
    }
    return TutorReply.Grounded("$why ${s.note}", s.id, s.url)
}

/**
 * Asynchronous model path. Keeps the deterministic offline note unless the model returns a reply
 * that cites the supplied source. Cancellation propagates; timeouts become the offline note.
 */
suspend fun tutorForAsync(report: Report, tutor: AsyncTutor?): TutorReply {
    val offline = tutorFor(report)
    if (tutor == null || offline !is TutorReply.Grounded) return offline
    val reply = tutor.explain(offline.text, Tutor.source(offline.sourceId))
    return if (reply is TutorReply.Grounded) reply else offline
}
