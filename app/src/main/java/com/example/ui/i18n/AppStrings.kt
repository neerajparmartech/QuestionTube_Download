package com.example.ui.i18n

import com.example.domain.model.AppLang

/**
 * Simple, rural- and urban-friendly Hindi + English copy helper for GharSeva India.
 */
object AppStrings {
    fun t(lang: AppLang, en: String, hi: String): String =
        if (lang == AppLang.HINDI) hi else en

    fun navHome(lang: AppLang) = t(lang, "Home", "होम")
    fun navBookings(lang: AppLang) = t(lang, "Bookings", "बुकिंग")
    fun navProvider(lang: AppLang) = t(lang, "Provider", "कारीगर")
    fun navAdmin(lang: AppLang) = t(lang, "Admin", "एडमिन")
    fun navProfile(lang: AppLang) = t(lang, "Profile", "प्रोफ़ाइल")

    fun brandTagline(lang: AppLang) = t(
        lang,
        "Trusted home services for every village, town & city",
        "हर गाँव, कस्बे और शहर के लिए भरोसेमंद होम सेवाएँ",
    )

    fun selectLocation(lang: AppLang) = t(lang, "Select Location", "स्थान चुनें")
    fun searchHint(lang: AppLang) = t(lang, "Search AC, electrician, plumber...", "खोजें: एसी, बिजली मिस्त्री, प्लंबर...")
    fun popularServices(lang: AppLang) = t(lang, "All Home Services", "सभी घरेलू सेवाएँ")
    fun nearbyProviders(lang: AppLang) = t(lang, "Verified Providers Near You", "आपके पास भरोसेमंद कारीगर")
    fun activeOffers(lang: AppLang) = t(lang, "Free Marketplace Offers", "मुफ़्त मार्केटप्लेस ऑफर")
    fun bookNow(lang: AppLang) = t(lang, "Book Now", "बुक करें")
    fun freeBookingBadge(lang: AppLang) = t(lang, "₹0 Booking Fee • Free Launch", "₹0 बुकिंग शुल्क • मुफ़्त लॉन्च")
    fun call(lang: AppLang) = t(lang, "Call", "कॉल")
    fun whatsapp(lang: AppLang) = t(lang, "WhatsApp", "व्हाट्सएप")
    fun detectGps(lang: AppLang) = t(lang, "Use GPS Location", "GPS से स्थान पहचानें")
    fun saveLocation(lang: AppLang) = t(lang, "Save Location", "स्थान सेव करें")
    fun confirmBooking(lang: AppLang) = t(lang, "Confirm Booking", "बुकिंग पक्की करें")
    fun instantService(lang: AppLang) = t(lang, "Instant", "तुरंत")
    fun scheduledService(lang: AppLang) = t(lang, "Schedule Later", "बाद में बुक करें")
    fun cashPayment(lang: AppLang) = t(lang, "Cash after service", "काम के बाद नकद")
    fun upiPayment(lang: AppLang) = t(lang, "UPI / Online", "UPI / ऑनलाइन")
    fun noBookingsYet(lang: AppLang) = t(lang, "No bookings yet. Book your first home service!", "अभी कोई बुकिंग नहीं है। अपनी पहली सेवा बुक करें!")
    fun providerDashboard(lang: AppLang) = t(lang, "Provider Dashboard", "कारीगर डैशबोर्ड")
    fun superAdmin(lang: AppLang) = t(lang, "Super Admin Panel", "सुपर एडमिन पैनल")
    fun supportComplaints(lang: AppLang) = t(lang, "Support & Complaints", "सहायता व शिकायतें")
    fun logout(lang: AppLang) = t(lang, "Log Out", "लॉग आउट")
    fun cancel(lang: AppLang) = t(lang, "Cancel", "रद्द करें")
    fun submit(lang: AppLang) = t(lang, "Submit", "भेजें")
}
