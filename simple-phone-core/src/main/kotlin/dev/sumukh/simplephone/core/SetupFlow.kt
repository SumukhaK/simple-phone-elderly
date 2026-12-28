package dev.sumukh.simplephone.core

/** Pure linear setup wizard step machine. */
object SetupFlow {
    val steps: List<SetupStep> = SetupStep.entries

    fun next(step: SetupStep): SetupStep? {
        val index = steps.indexOf(step)
        return if (index in 0 until steps.lastIndex) steps[index + 1] else null
    }

    fun previous(step: SetupStep): SetupStep? {
        val index = steps.indexOf(step)
        return if (index > 0) steps[index - 1] else null
    }

    fun progress(step: SetupStep): Int = steps.indexOf(step) + 1

    fun total(): Int = steps.size
}
