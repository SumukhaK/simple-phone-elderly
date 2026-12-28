package dev.sumukh.hourly.core

import org.junit.Assert.assertEquals
import org.junit.Test

class BucketMappingTest {
    @Test
    fun exemptedMapsConservativelyToRestricted() {
        assertEquals(Bucket.RESTRICTED, BucketMapping.fromValue(5))
    }

    @Test
    fun knownBucketsMapToTheirValues() {
        assertEquals(Bucket.ACTIVE, BucketMapping.fromValue(10))
        assertEquals(Bucket.WORKING_SET, BucketMapping.fromValue(20))
        assertEquals(Bucket.FREQUENT, BucketMapping.fromValue(30))
        assertEquals(Bucket.RARE, BucketMapping.fromValue(40))
    }

    @Test
    fun unknownBucketsMapToRestricted() {
        assertEquals(Bucket.RESTRICTED, BucketMapping.fromValue(45))
        assertEquals(Bucket.RESTRICTED, BucketMapping.fromValue(50))
        assertEquals(Bucket.RESTRICTED, BucketMapping.fromValue(0))
        assertEquals(Bucket.RESTRICTED, BucketMapping.fromValue(-1))
        assertEquals(Bucket.RESTRICTED, BucketMapping.fromValue(99))
    }
}
