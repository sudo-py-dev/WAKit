package com.wakit.app.split

enum class Problem { NOT_A_VIDEO, VIDEO_GONE, NO_SPACE, TOO_SHARP, CANNOT_DECODE, CANNOT_SAVE, FAILED }

class SplitException(
    val problem: Problem,
    cause: Throwable? = null,
) : Exception(problem.name, cause)

sealed interface Work {
    data object Idle : Work

    data class Making(
        val part: Int,
        val progress: Float,
    ) : Work

    data object Saving : Work

    data class Stopped(
        val problem: Problem,
        val missingBytes: Long = 0,
    ) : Work
}

data class SplitState(
    val job: SplitJob? = null,
    val done: Set<Int> = emptySet(),
    val work: Work = Work.Idle,
) {
    val isBusy get() = work is Work.Making || work is Work.Saving
    val isReady get() = job != null && done.size == job.parts.size

    /** How the work ended. Null when it goes on, or the person stopped it. */
    val isGood: Boolean?
        get() =
            when {
                work is Work.Stopped -> false
                !isBusy && isReady && (job?.saved == true || job?.next == Next.SEND) -> true
                else -> null
            }

    val firstMissing get() = job?.parts?.firstOrNull { it.number !in done }?.number ?: 1

    /** From 0 to 1, over all the parts. */
    val progress: Float
        get() {
            val total = job?.parts?.size ?: return 0f
            val now = (work as? Work.Making)?.progress ?: 0f
            return ((done.size + now) / total).coerceIn(0f, 1f)
        }
}
