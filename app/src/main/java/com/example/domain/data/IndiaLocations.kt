package com.example.domain.data

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import com.example.domain.model.UserLocation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Complete All-India States & Union Territories registry (28 States + 8 UTs = 36).
 * Users can pick any state/district AND enter any village, kasba, tehsil, locality, or 6-digit PIN code.
 */
object IndiaLocations {

    val placeTypes = listOf("Village", "Kasba", "Town", "City", "Metro", "Locality")

    val statesAndDistricts: Map<String, List<String>> = linkedMapOf(
        "Andhra Pradesh" to listOf("Anantapur", "Chittoor", "East Godavari", "Guntur", "Kadapa", "Krishna", "Kurnool", "Nellore", "Prakasam", "Srikakulam", "Visakhapatnam", "Vizianagaram", "West Godavari"),
        "Arunachal Pradesh" to listOf("Itanagar Capital Complex", "Tawang", "West Kameng", "Papum Pare", "East Siang", "Lower Subansiri", "Lohit", "Changlang"),
        "Assam" to listOf("Kamrup Metropolitan", "Kamrup", "Dibrugarh", "Jorhat", "Nagaon", "Cachar", "Barpeta", "Sonitpur", "Sivasagar", "Tinsukia"),
        "Bihar" to listOf("Patna", "Gaya", "Muzaffarpur", "Bhagalpur", "Darbhanga", "Purnia", "Nalanda", "Begusarai", "Saran", "Samastipur", "Rohtas", "Vaishali", "Sitamarhi", "Madhubani", "Motihari"),
        "Chhattisgarh" to listOf("Raipur", "Bilaspur", "Durg", "Korba", "Raigarh", "Rajnandgaon", "Bastar", "Surguja", "Dhamtari", "Janjgir-Champa"),
        "Goa" to listOf("North Goa", "South Goa"),
        "Gujarat" to listOf("Ahmedabad", "Surat", "Vadodara", "Rajkot", "Bhavnagar", "Jamnagar", "Junagadh", "Gandhinagar", "Anand", "Mehsana", "Kutch", "Navsari", "Bharuch"),
        "Haryana" to listOf("Gurugram", "Faridabad", "Karnal", "Panipat", "Hisar", "Rohtak", "Ambala", "Sonipat", "Kurukshetra", "Sirsa", "Rewari", "Jhajjar"),
        "Himachal Pradesh" to listOf("Shimla", "Kangra", "Mandi", "Kullu", "Solan", "Hamirpur", "Una", "Chamba", "Bilaspur", "Sirmaur"),
        "Jharkhand" to listOf("Ranchi", "East Singhbhum (Jamshedpur)", "Dhanbad", "Bokaro", "Hazaribagh", "Giridih", "Deoghar", "Palamu", "Dumka", "Ramgarh"),
        "Karnataka" to listOf("Bengaluru Urban", "Bengaluru Rural", "Mysuru", "Mangaluru (Dakshina Kannada)", "Hubballi-Dharwad", "Belagavi", "Kalaburagi", "Shivamogga", "Tumakuru", "Udupi", "Ballari"),
        "Kerala" to listOf("Thiruvananthapuram", "Ernakulam", "Kozhikode", "Thrissur", "Kollam", "Alappuzha", "Kottayam", "Kannur", "Palakkad", "Malappuram"),
        "Madhya Pradesh" to listOf("Indore", "Bhopal", "Gwalior", "Jabalpur", "Ujjain", "Sagar", "Rewa", "Satna", "Dewas", "Ratlam", "Chhindwara", "Sehore", "Vidisha", "Khargone", "Mandsaur", "Neemuch"),
        "Maharashtra" to listOf("Mumbai", "Mumbai Suburban", "Pune", "Nagpur", "Thane", "Nashik", "Chhatrapati Sambhajinagar", "Solapur", "Kolhapur", "Satara", "Sangli", "Ahmednagar", "Jalgaon", "Amravati"),
        "Manipur" to listOf("Imphal West", "Imphal East", "Bishnupur", "Thoubal", "Churachandpur", "Ukhrul"),
        "Meghalaya" to listOf("East Khasi Hills", "West Garo Hills", "Ri-Bhoi", "West Jaintia Hills"),
        "Mizoram" to listOf("Aizawl", "Lunglei", "Champhai", "Kolasib"),
        "Nagaland" to listOf("Kohima", "Dimapur", "Mokokchung", "Wokha"),
        "Odisha" to listOf("Khordha", "Cuttack", "Puri", "Sambalpur", "Ganjam", "Balasore", "Sundargarh", "Mayurbhanj", "Jajpur", "Bhadrak"),
        "Punjab" to listOf("Ludhiana", "Amritsar", "Jalandhar", "Patiala", "Bathinda", "SAS Nagar (Mohali)", "Hoshiarpur", "Gurdaspur", "Ferozepur", "Sangrur"),
        "Rajasthan" to listOf("Jaipur", "Jodhpur", "Udaipur", "Kota", "Ajmer", "Bikaner", "Alwar", "Bhilwara", "Sikar", "Bharatpur", "Nagaur", "Pali", "Chittorgarh", "Sri Ganganagar", "Jhunjhunu"),
        "Sikkim" to listOf("Gangtok", "Namchi", "Mangan", "Gyalshing"),
        "Tamil Nadu" to listOf("Chennai", "Coimbatore", "Madurai", "Tiruchirappalli", "Salem", "Tirunelveli", "Vellore", "Erode", "Thanjavur", "Kanyakumari", "Kanchipuram"),
        "Telangana" to listOf("Hyderabad", "Rangareddy", "Medchal-Malkajgiri", "Warangal", "Nizamabad", "Karimnagar", "Khammam", "Nalgonda", "Mahabubnagar"),
        "Tripura" to listOf("West Tripura", "Gomati", "South Tripura", "North Tripura"),
        "Uttar Pradesh" to listOf("Lucknow", "Varanasi", "Prayagraj", "Kanpur Nagar", "Agra", "Gorakhpur", "Meerut", "Ghaziabad", "Gautam Buddha Nagar", "Bareilly", "Aligarh", "Moradabad", "Jhansi", "Mathura", "Ayodhya", "Azamgarh", "Jaunpur", "Sitapur", "Hardoi", "Unnao", "Saharanpur", "Muzaffarnagar"),
        "Uttarakhand" to listOf("Dehradun", "Haridwar", "Nainital", "Udham Singh Nagar", "Almora", "Pauri Garhwal", "Tehri Garhwal", "Chamoli", "Rishikesh (Dehradun)"),
        "West Bengal" to listOf("Kolkata", "North 24 Parganas", "South 24 Parganas", "Howrah", "Hooghly", "Paschim Bardhaman", "Purba Medinipur", "Darjeeling", "Jalpaiguri", "Murshidabad", "Nadia", "Malda"),
        // 8 Union Territories
        "Andaman and Nicobar Islands" to listOf("South Andaman", "North and Middle Andaman", "Nicobar"),
        "Chandigarh" to listOf("Chandigarh"),
        "Dadra and Nagar Haveli and Daman and Diu" to listOf("Daman", "Diu", "Dadra and Nagar Haveli"),
        "Delhi" to listOf("New Delhi", "Central Delhi", "North Delhi", "South Delhi", "East Delhi", "West Delhi", "North West Delhi", "South West Delhi", "Dwarka"),
        "Jammu and Kashmir" to listOf("Srinagar", "Jammu", "Anantnag", "Baramulla", "Udhampur", "Kathua", "Pulwama"),
        "Ladakh" to listOf("Leh", "Kargil"),
        "Lakshadweep" to listOf("Kavaratti", "Agatti", "Minicoy"),
        "Puducherry" to listOf("Puducherry", "Karaikal", "Mahe", "Yanam"),
    )

    val allStates: List<String> = statesAndDistricts.keys.sorted()

    fun districtsFor(state: String): List<String> =
        statesAndDistricts[state].orEmpty()

    /**
     * Reads last known GPS/Network location using Android's native LocationManager
     * and reverse-geocodes via Geocoder (zero paid API keys).
     */
    @SuppressLint("MissingPermission")
    suspend fun detectCurrentLocation(context: Context): Result<UserLocation> = withContext(Dispatchers.IO) {
        runCatching {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val providers = lm.getProviders(true)
            var best: Location? = null
            for (p in providers) {
                val loc = runCatching { lm.getLastKnownLocation(p) }.getOrNull() ?: continue
                if (best == null || loc.accuracy < best.accuracy) {
                    best = loc
                }
            }
            if (best == null) {
                throw IllegalStateException("GPS signal not found yet. Please enter your location manually.")
            }
            val geocoder = Geocoder(context, Locale("en", "IN"))
            @Suppress("DEPRECATION")
            val addresses = runCatching { geocoder.getFromLocation(best.latitude, best.longitude, 1) }.getOrNull()
            val addr = addresses?.firstOrNull()
            if (addr == null) {
                return@runCatching UserLocation(
                    latitude = best.latitude,
                    longitude = best.longitude,
                )
            }
            val matchedState = allStates.firstOrNull {
                it.equals(addr.adminArea, ignoreCase = true) ||
                    (addr.adminArea?.contains(it, ignoreCase = true) == true)
            } ?: addr.adminArea.orEmpty()

            UserLocation(
                state = matchedState,
                district = addr.subAdminArea.orEmpty().ifBlank { addr.locality.orEmpty() },
                tehsil = "",
                cityOrVillage = addr.locality.orEmpty().ifBlank { addr.subLocality.orEmpty() },
                locality = addr.subLocality.orEmpty(),
                pincode = addr.postalCode.orEmpty().filter { it.isDigit() }.take(6),
                addressLine = addr.getAddressLine(0).orEmpty().take(120),
                latitude = best.latitude,
                longitude = best.longitude,
            )
        }
    }
}
