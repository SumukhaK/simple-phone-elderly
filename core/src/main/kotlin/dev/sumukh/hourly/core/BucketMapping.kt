package dev.sumukh.hourly.core

/** Maps raw AppStandbyManager bucket values to the engine's conservative bucket enum. */
object BucketMapping {
    fun fromValue(value: Int): Bucket =
        when (value) {
            10 -> Bucket.ACTIVE
            20 -> Bucket.WORKING_SET
            30 -> Bucket.FREQUENT
            40 -> Bucket.RARE
            else -> Bucket.RESTRICTED
        }
}
