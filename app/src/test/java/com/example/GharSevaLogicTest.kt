package com.example

import com.example.data.remote.GsBookingDto
import com.example.data.remote.GsCategoryDto
import com.example.data.remote.GsProviderDto
import com.example.data.remote.SupabaseClient
import com.example.data.repository.GharSevaRepository
import com.example.domain.data.IndiaLocations
import com.example.domain.model.CouponItem
import com.example.domain.model.ServiceProvider
import com.example.domain.model.UserLocation
import com.example.domain.model.VerificationStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GharSevaLogicTest {

    @Test
    fun normalizeIndianMobile_acceptsValidFormats() {
        assertEquals("9876543210", GharSevaRepository.normalizeIndianMobile("9876543210"))
        assertEquals("9876543210", GharSevaRepository.normalizeIndianMobile("+91 98765-43210"))
        assertEquals("9876543210", GharSevaRepository.normalizeIndianMobile("09876543210"))
        assertEquals("6123456789", GharSevaRepository.normalizeIndianMobile("916123456789"))
        assertEquals("5987654321", GharSevaRepository.normalizeIndianMobile("5987654321"))
    }

    @Test
    fun normalizeIndianMobile_rejectsInvalidNumbers() {
        assertNull(GharSevaRepository.normalizeIndianMobile("12345"))
        assertNull(GharSevaRepository.normalizeIndianMobile("4876543210"))
        assertNull(GharSevaRepository.normalizeIndianMobile("9876543210123"))
        assertNull(GharSevaRepository.normalizeIndianMobile(""))
    }

    @Test
    fun mobileToSyntheticEmail_usesGharSevaDomain() {
        assertEquals(
            "mobile_9876543210@gharseva.in",
            GharSevaRepository.mobileToSyntheticEmail("9876543210"),
        )
    }

    @Test
    fun couponComputeDiscount_respectsMinMaxAndActiveFlag() {
        val active = CouponItem(
            id = 1,
            code = "GAON10",
            titleEn = "10% off",
            titleHi = "10% छूट",
            discountPercent = 10.0,
            maxDiscountInr = 100.0,
            minOrderInr = 200.0,
            isActive = true,
        )
        assertEquals(0.0, active.computeDiscount(150.0), 0.001)
        assertEquals(50.0, active.computeDiscount(500.0), 0.001)
        assertEquals(100.0, active.computeDiscount(2000.0), 0.001)

        val inactive = active.copy(isActive = false)
        assertEquals(0.0, inactive.computeDiscount(500.0), 0.001)
    }

    @Test
    fun providerServesLocation_matchesPincodeVillageServiceAreaAndDistrict() {
        val provider = ServiceProvider(
            id = 10,
            userId = "u-1",
            businessName = "Sharma Electricals",
            ownerName = "Ramesh Sharma",
            phone = "+919876543210",
            whatsapp = "919876543210",
            categories = listOf("electrician", "ac_repair"),
            bio = "Fast home service",
            experienceYears = 5,
            state = "Uttar Pradesh",
            district = "Lucknow",
            tehsil = "Mohanlalganj",
            cityOrVillage = "Rampur",
            pincode = "226301",
            serviceAreas = listOf("Sadar", "Gosainganj", "226501"),
            workingHours = "8 AM - 8 PM",
            isAvailable = true,
            verificationStatus = VerificationStatus.APPROVED,
            adminNote = "",
            idDocType = "Aadhaar Card",
            idDocUrl = "",
            photoUrl = "",
            ratingAvg = 4.8,
            ratingsCount = 12,
            completedJobs = 20,
            totalEarningsInr = 8500.0,
        )

        // Exact PIN match
        assertTrue(provider.servesLocation(UserLocation(state = "Uttar Pradesh", pincode = "226301")))
        // Nearby served PIN match
        assertTrue(provider.servesLocation(UserLocation(state = "Uttar Pradesh", pincode = "226501")))
        // Village name match
        assertTrue(provider.servesLocation(UserLocation(state = "Uttar Pradesh", cityOrVillage = "rampur")))
        // Served nearby kasba match
        assertTrue(provider.servesLocation(UserLocation(state = "Uttar Pradesh", cityOrVillage = "Gosainganj")))
        // District match
        assertTrue(provider.servesLocation(UserLocation(state = "Uttar Pradesh", district = "Lucknow")))
        // Unrelated state/district/PIN
        assertFalse(provider.servesLocation(UserLocation(state = "Maharashtra", district = "Pune", cityOrVillage = "Kothrud", pincode = "411038")))
        // Empty location must NOT match all providers
        assertFalse(provider.servesLocation(UserLocation()))
        // Same city name in a different state must NOT match
        assertFalse(provider.servesLocation(UserLocation(state = "Bihar", cityOrVillage = "Rampur")))
    }

    @Test
    fun indiaLocations_containsAll36StatesAndUTs() {
        assertEquals(36, IndiaLocations.allStates.size)
        assertTrue(IndiaLocations.districtsFor("Uttar Pradesh").isNotEmpty())
        assertTrue(IndiaLocations.districtsFor("Maharashtra").isNotEmpty())
        assertTrue(IndiaLocations.districtsFor("Delhi").isNotEmpty())
    }

    @Test
    fun moshiAdapters_parseSupabaseDtos() {
        val categoryJson = """
            {"id":1,"slug":"electrician","name_en":"Electrician","name_hi":"इलेक्ट्रीशियन","base_price_inr":199.0,"is_active":true,"sort_order":1}
        """.trimIndent()
        val category = SupabaseClient.moshi.adapter(GsCategoryDto::class.java).fromJson(categoryJson)
        assertNotNull(category)
        assertEquals("electrician", category?.slug)
        assertEquals(199.0, category?.basePriceInr ?: 0.0, 0.001)

        val providerJson = """
            {"id":2,"user_id":"abc","business_name":"Singh Plumbing","categories":["plumber"],"service_areas":["226001","Alambagh"],"verification_status":"approved","rating_avg":4.9,"completed_jobs":15}
        """.trimIndent()
        val provider = SupabaseClient.moshi.adapter(GsProviderDto::class.java).fromJson(providerJson)
        assertNotNull(provider)
        assertEquals("Singh Plumbing", provider?.businessName)
        assertEquals(listOf("226001", "Alambagh"), provider?.serviceAreas)

        val bookingJson = """
            {"id":7,"customer_id":"c1","category_slug":"ac_repair","service_name_en":"AC Repair","status":"on_the_way","price_inr":499.0,"final_price_inr":449.0,"payment_method":"cash"}
        """.trimIndent()
        val booking = SupabaseClient.moshi.adapter(GsBookingDto::class.java).fromJson(bookingJson)
        assertNotNull(booking)
        assertEquals(7L, booking?.id)
        assertEquals("on_the_way", booking?.status)
        assertEquals(449.0, booking?.finalPriceInr ?: 0.0, 0.001)
    }

    @Test
    fun orderAlertAnnouncement_formatsHindiAndEnglish() {
        val sample = com.example.domain.model.Booking(
            id = 42L,
            customerId = "c1",
            providerId = null,
            providerName = "",
            providerPhone = "",
            categorySlug = "electrician",
            serviceNameEn = "Electrician",
            serviceNameHi = "इलेक्ट्रीशियन",
            bookingType = "instant",
            scheduledDate = "Today",
            scheduledTime = "ASAP",
            status = com.example.domain.model.BookingStatus.PENDING,
            priceInr = 250.0,
            discountInr = 0.0,
            commissionInr = 0.0,
            finalPriceInr = 250.0,
            couponCode = "",
            paymentMethod = "cash",
            paymentStatus = "pending",
            customerName = "Ramesh",
            customerPhone = "+919876543210",
            state = "Uttar Pradesh",
            district = "Lucknow",
            tehsil = "",
            cityOrVillage = "Alambagh",
            locality = "",
            pincode = "226005",
            addressLine = "Main Road",
            notes = "",
            cancelReason = "",
            ratingSubmitted = false,
            createdAt = "",
        )
        val hi = com.example.util.OrderAlertManager.buildIncomingOrderAnnouncement(
            sample,
            com.example.domain.model.AppLang.HINDI,
        )
        assertTrue(hi.contains("इलेक्ट्रीशियन"))
        assertTrue(hi.contains("Alambagh"))
        assertTrue(hi.contains("250"))

        val en = com.example.util.OrderAlertManager.buildIncomingOrderAnnouncement(
            sample,
            com.example.domain.model.AppLang.ENGLISH,
        )
        assertTrue(en.contains("Electrician"))
        assertTrue(en.contains("Alambagh"))
        assertTrue(en.contains("250"))
    }
}
