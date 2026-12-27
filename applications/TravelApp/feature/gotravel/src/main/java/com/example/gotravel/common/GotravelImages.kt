package com.example.gotravel.common

import android.content.Context
import androidx.annotation.DrawableRes
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.gotravel.R
import com.example.network.gotravel.dto.TicketDto
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import kotlin.math.abs

/**
 * Обложки GoTravel.
 *
 * Каталог отдаёт ссылки вида https://picsum.photos/seed/<seed>/800/600, однако
 * внешние фотостоки в ряде сетей недоступны (picsum отвечает 403, Wikipedia
 * периодически блокирует запросы). Поэтому каждой ссылке детерминированно
 * сопоставляется одна из 12 фирменных иллюстраций-обложек, вшитых в APK
 * (`res/drawable-nodpi/gt_cover_*.jpg`). Coil грузит их мгновенно, без сети,
 * с плавным crossfade — карточки больше никогда не остаются пустыми.
 *
 * Для не-picsum ссылок (если бэкенд начнёт отдавать собственные фото)
 * модель остаётся URL-адресом и грузится Coil по сети как обычно.
 */
object GotravelImages {

    @Volatile
    private var instance: ImageLoader? = null

    fun loader(context: Context): ImageLoader =
        instance ?: synchronized(this) {
            instance ?: build(context.applicationContext).also { instance = it }
        }

    private fun build(context: Context): ImageLoader {
        val client = OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()

        return ImageLoader.Builder(context)
            .okHttpClient(client)
            .crossfade(220)
            .memoryCache {
                MemoryCache.Builder(context)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(context.cacheDir.resolve("gotravel_photos"))
                    .maxSizeBytes(64L * 1024 * 1024)
                    .build()
            }
            .build()
    }

    /**
     * Превращает внешний URL обложки в модель для Coil.
     * Для picsum-ссылок возвращает id локальной иллюстрации, иначе — исходную модель.
     */
    fun coverModel(model: Any?): Any? {
        if (model !is String) return model
        val url = model.trim()
        if (url.isEmpty()) return null
        if (url.contains("picsum.photos", ignoreCase = true)) {
            val place = placeKeyFromPicsum(url)
            if (place.isNotEmpty()) return coverForPlace(place)
        }
        return model
    }

    /**
     * Гарантированная локальная обложка для карточки: используется, когда
     * у записи нет ссылки на фото или внешний URL не загрузился. Подбирается
     * детерминированно по названию/seed, поэтому обложка стабильна между
     * запусками и никогда не оставляет пустую иконку вместо фотографии.
     */
    @DrawableRes
    fun fallbackCover(model: Any? = null, seed: String? = null): Int {
        val rawModel = (model as? String)?.trim().orEmpty()
        val placeKey = when {
            rawModel.contains("/seed/", ignoreCase = true) -> placeKeyFromPicsum(rawModel)
            !seed.isNullOrBlank() -> seed.replace("tour-", "").replace("tour_", "").trim()
            rawModel.isNotBlank() -> rawModel
            else -> "gotravel"
        }.ifBlank { "gotravel" }
        return coverForPlace(placeKey)
    }

    /**
     * Фото-обложка для билета: у билетов нет поля image_url, поэтому
     * подбираем фирменное фото по стране/городу прибытия (или отправления).
     * Результат — drawable-ресурс, который Coil грузит с crossfade.
     */
    @DrawableRes
    fun ticketCover(ticket: TicketDto): Int {
        val country = ticket.destinationCountry?.trim().orEmpty()
        val city = ticket.destinationCity?.trim().orEmpty()
        val placeKey = when {
            city.isNotBlank() || country.isNotBlank() -> "$country:$city"
            else -> {
                val oCountry = ticket.originCountry?.trim().orEmpty()
                val oCity = ticket.originCity?.trim().orEmpty()
                "$oCountry:$oCity"
            }
        }.ifBlank { "gotravel" }
        return coverForPlace(placeKey)
    }

    /** "tour-ZW:Harare" / "ZW:Harare" -> "ZW:Harare" (без служебных префиксов). */
    fun placeKeyFromPicsum(url: String): String {
        val seed = url.substringAfter("/seed/", "")
            .substringBefore("?")
            .trim('/')
            .let { it.substringBefore("/") }
            .ifBlank { url }
        return seed.removePrefix("tour-").removePrefix("tour_").trim()
    }

    @DrawableRes
    fun coverForPlace(placeKey: String): Int {
        val normalized = placeKey.replace('_', ' ').replace('-', ' ').lowercase()
        val countryCode = placeKey.substringBefore(':', "").trim().uppercase()
        val city = placeKey.substringAfter(':', placeKey).replace('_', ' ').trim().lowercase()

        val theme = themeByCity(city)
            ?: themeByCountry(countryCode)
            ?: (abs(city.ifEmpty { placeKey }.hashCode()) % COVERS.size)
        return COVERS[theme]
    }

    private val COVERS = intArrayOf(
        R.drawable.gt_cover_01_beach,          // 0
        R.drawable.gt_cover_02_mountains,      // 1
        R.drawable.gt_cover_03_europe,         // 2
        R.drawable.gt_cover_04_desert,         // 3
        R.drawable.gt_cover_05_asia,           // 4
        R.drawable.gt_cover_06_safari,         // 5
        R.drawable.gt_cover_07_city,           // 6
        R.drawable.gt_cover_08_island,         // 7
        R.drawable.gt_cover_09_middleeast,     // 8
        R.drawable.gt_cover_10_latam,          // 9
        R.drawable.gt_cover_11_nordic,         // 10
        R.drawable.gt_cover_12_mediterranean   // 11
    )

    // Города с однозначно узнаваемым образом направления.
    private val CITY_THEMES: List<Pair<Int, Set<String>>> = listOf(
        0 to setOf("maldives", "male", "mahe", "victoria", "port louis", "phuket", "bali", "denpasar", "goa", "mombasa", "zanzibar", "boracay", "cebu", "palawan", "krabi", "pattaya", "punta cana", "cancun", "tulum", "varadero", "ibiza", "palma", "nadi", "suva", "port vila", "apia", "nukualofa", "tarawa", "funafuti", "honiara", "port moresby", "dar es salaam", "dakar", "banjul", "bissau", "libreville", "malabo", "sao tome", "praia", "saint denis", "dzaoudzi", "mamoudzou", "moroni", "nosy be", "durban", "gold coast", "nice", "cannes", "biarritz", "sochi", "batumi", "sharm el sheikh", "hurghada", "dahab", "aqaba", "dubai", "abu dhabi", "doha", "muscat", "salalah", "jeddah", "dammam", "manama", "kuwait", "dubrovnik", "split", "santorini", "mykonos", "corfu", "crete", "heraklion", "rhodes", "limassol", "larnaca", "paphos", "miami", "san diego", "los angeles", "rio de janeiro", "salvador", "fortaleza", "recife", "natal", "cartagena", "santa marta", "montego bay", "punta cana"),
        1 to setOf("kathmandu", "thimphu", "paro", "pokhara", "la paz", "cusco", "cusco", "innsbruck", "zurich", "geneve", "bern", "lucerne", "grenoble", "chamonix", "andorra", "queenstown", "leh", "manali", "shimla", "dharamshala", "boquete", "banos", "huaraz", "arequipa", "puno", "salta", "mendoza", "bariloche", "ushuaia", "el calafate", "kitzbuhel", "salzburg", "hallstatt", "interlaken", "zermatt", "davos", "st moritz", "chamonix mont blanc", "cortina", "bolzano", "tromso", "narvik", "lofoten", "svolvaer", "tbilisi", "kazbegi", "stepantsminda", "yerevan", "tsaghkadzor", "dilijan", "almaty", "bishkek", "karakol", "naryn", "dushanbe", "khujand", "khorog", "murghab", "leh", "srinagar", "jammu", "gangtok", "darjeeling", "mussoorie", "nainital", "coorg", "munnar", "ooty", "kodaikanal"),
        2 to setOf("paris", "london", "rome", "vatican city", "vatican", "prague", "vienna", "budapest", "berlin", "madrid", "barcelona", "lisbon", "porto", "athens", "amsterdam", "brussels", "warsaw", "krakow", "munich", "frankfurt", "hamburg", "cologne", "stuttgart", "dusseldorf", "milano", "milan", "venice", "florence", "naples", "turin", "bologna", "verona", "genoa", "dublin", "edinburgh", "glasgow", "manchester", "liverpool", "oxford", "cambridge", "bath", "york", "tallinn", "riga", "vilnius", "kyiv", "kiev", "lviv", "odesa", "minsk", "chisinau", "bucharest", "cluj napoca", "brasov", "sofia", "plovdiv", "varna", "belgrade", "novi sad", "zagreb", "split", "ljubljana", "maribor", "sarajevo", "mostar", "skopje", "ohrid", "tirana", "durres", "podgorica", "kotor", "budva", "pristina", "luxembourg", "monaco", "valletta", "san marino", "vaduz", "bratislava", "kosice", "graz", "linz", "innsbruck", "seville", "sevilla", "valencia", "bilbao", "san sebastian", "granada", "cordoba", "toledo", "salamanca", "zaragoza", "santiago de compostela", "malaga", "marbella", "sevilla", "bologna", "pisa", "siena", "assisi", "bergamo", "brescia", "pavia", "parma", "modena", "ravenna", "trieste", "verona", "palermo", "catania", "messina", "bari", "lecce", "cagliari", "sassari"),
        3 to setOf("el aaiun", "laayoune", "dakhla", "nouakchott", "nouadhibou", "dubai", "abu dhabi", "sharjah", "al ain", "doha", "riyadh", "jeddah", "mecca", "medina", "abha", "tabuk", "dammam", "kuwait", "manama", "muscat", "sanaa", "sana a", "aden", "marrakech", "marrakesh", "ouarzazate", "merzouga", "zagora", "tataouine", "tozeur", "douz", "ghadames", "sebha", "sabha", "wadi rum", "petra", "ma an", "phoenix", "las vegas", "palm springs", "tucson", "albuquerque", "el paso", "khartoum", "omdurman", "niamey", "agadez", "timbuktu", "gao", "ouagadougou", "n djamena", "ndjamena", "abeche", "at ar", "atar", "kidal", "tamanrasset", "djanet", "illizi", "adrar", "reggane", "bechar", "biskra", "ouargla", "ghardaia", "laghouat"),
        4 to setOf("hanoi", "ho chi minh", "ho chi minh city", "saigon", "da nang", "hue", "hoi an", "nha trang", "da lat", "bangkok", "chiang mai", "chiang rai", "ayutthaya", "phuket", "krabi", "pattaya", "koh samui", "tokyo", "kyoto", "osaka", "nara", "hiroshima", "nagoya", "sapporo", "fukuoka", "okinawa", "seoul", "busan", "incheon", "jeju", "daegu", "gyeongju", "beijing", "shanghai", "guangzhou", "shenzhen", "chengdu", "xian", "hangzhou", "suzhou", "chongqing", "wuhan", "nanjing", "guilin", "kunming", "lhasa", "harbin", "qingdao", "xiamen", "hong kong", "macau", "taipei", "kaohsiung", "taichung", "tainan", "manila", "jakarta", "yogyakarta", "surabaya", "bandung", "medan", "kuala lumpur", "penang", "george town", "malacca", "johor bahru", "kota kinabalu", "kuching", "phnom penh", "siem reap", "sihanoukville", "vientiane", "luang prabang", "pakse", "yangon", "mandalay", "naypyidaw", "bagan", "dhaka", "chittagong", "sylhet", "colombo", "kandy", "galle", "negombo", "ulaanbaatar", "bishkek", "tashkent", "samarkand", "bukhara", "khiva", "shanghai", "new delhi", "delhi", "mumbai", "bangalore", "bengaluru", "hyderabad", "chennai", "kolkata", "pune", "ahmedabad", "jaipur", "udaipur", "jodhpur", "agra", "varanasi", "lucknow", "amritsar", "kochi", "thiruvananthapuram", "mysuru", "mysore", "bhubaneswar", "patna", "ranchi", "guwahati", "shillong", "imphal", "aizawl", "kohima", "agartala", "gangtok", "karachi", "lahore", "islamabad", "rawalpindi", "peshawar", "quetta", "multan", "faisalabad", "peshawar"),
        5 to setOf("harare", "bulawayo", "lusaka", "livingstone", "nairobi", "mombasa", "kisumu", "nakuru", "eldoret", "kampala", "entebbe", "gulu", "kigali", "gitega", "bujumbura", "dodoma", "arusha", "mwanza", "mbeya", "morogoro", "tanga", "lilongwe", "blantyre", "lome", "cotonou", "porto novo", "abuja", "lagos", "ibadan", "kano", "port harcourt", "benin city", "kaduna", "maiduguri", "jos", "accra", "kumasi", "tamale", "abidjan", "yamoussoukro", "bouake", "monrovia", "freetown", "conakry", "bamako", "windhoek", "swakopmund", "walvis bay", "gaborone", "maun", "francistown", "pretoria", "bloemfontein", "polokwane", "nelspruit", "mbabane", "maseru", "luanda", "huambo", "lubango", "lubumbashi", "kinshasa", "brazzaville", "bangui", "yaounde", "douala", "garoua", "maroua", "addis ababa", "adama", "mekele", "gondar", "bahir dar", "lalibela", "asmara", "massawa", "djibouti", "hargeisa", "mogadishu", "juba", "wau", "malabo", "bata", "port gentil", "franceville", "pointe noire", "kisangani", "bukavu", "goma", "kindu", "kananga", "mbuji mayi", "kolwezi", "likasi", "kabwe", "ndola", "kitwe", "chipata", "mongu", "solwezi", "kasama", "chinhoyi", "gweru", "mutare", "masvingo", "victoria falls", "kwekwe", "kadoma", "marondera", "bindura", "beira", "nampula", "nacala", "pemba", "quelimane", "tete", "chimoio", "inhambane", "xai xai", "maxixe", "matola", "nacala", "nacala porto", "nacala velha"),
        5 to setOf("mbeya", "songea", "iringa", "tabora", "kigoma", "sumbawanga", "singida", "shinyanga", "bukoba", "musoma", "bariadi", "babati", "ifakara", "makambako", "njombe", "tunduru", "masasi", "newala", "lindi", "mtwara"),
        6 to setOf("new york", "los angeles", "chicago", "houston", "philadelphia", "dallas", "austin", "san antonio", "san diego", "san jose", "san francisco", "seattle", "portland", "denver", "atlanta", "boston", "detroit", "minneapolis", "tampa", "orlando", "charlotte", "nashville", "memphis", "new orleans", "baltimore", "pittsburgh", "cleveland", "cincinnati", "columbus", "indianapolis", "milwaukee", "kansas city", "st louis", "oklahoma city", "tulsa", "omaha", "salt lake city", "honolulu", "anchorage", "washington", "washington dc", "toronto", "montreal", "vancouver", "calgary", "edmonton", "ottawa", "winnipeg", "quebec", "quebec city", "halifax", "victoria", "saskatoon", "regina", "sydney", "melbourne", "brisbane", "perth", "adelaide", "canberra", "darwin", "hobart", "newcastle", "wollongong", "geelong", "townsville", "cairns", "auckland", "wellington", "christchurch", "hamilton", "tauranga", "dunedin", "palmerston north", "nelson", "queenstown", "moscow", "saint petersburg", "st petersburg", "novosibirsk", "yekaterinburg", "kazan", "nizhny novgorod", "chelyabinsk", "samara", "omsk", "rostov on don", "ufa", "krasnoyarsk", "perm", "voronezh", "volgograd", "krasnodar", "saratov", "tyumen", "tolyatti", "izhevsk", "barnaul", "ulyanovsk", "irkutsk", "khabarovsk", "yaroslavl", "vladivostok", "makhachkala", "tomsk", "orenburg", "kemerovo", "ryazan", "astrakhan", "penza", "lipetsk", "tula", "kirov", "cheboksary", "kaliningrad", "kursk", "sochi", "stavropol", "tver", "magnitogorsk", "ivanovo", "bryansk", "belgorod", "vladimir", "arkhangelsk", "kaluga", "smolensk", "surgut", "cherepovets", "vologda", "murmansk", "tambov", "sterlitamak", "grozny", "kostroma", "petrozavodsk", "nizhnevartovsk", "novorossiysk", "yoshkar ola", "taganrog", "komomolsk on amure", "komsomolsk on amure", "syktyvkar", "nalchik", "dzerzhinsk", "orsk", "bratsk", "angarsk", "biysk", "veliky novgorod", "pskov", "sevastopol", "simferopol", "yakutsk", "vladikavkaz", "chita", "ust kamenogorsk", "singapore", "hong kong", "tokyo", "seoul", "taipei", "shanghai", "beijing", "bangkok", "kuala lumpur", "jakarta", "manila", "mumbai", "delhi", "new delhi", "dubai", "abu dhabi", "doha", "riyadh", "johannesburg", "cape town", "sandton", "soweto", "kempton park"),
        7 to setOf("mata utu", "singave", "port vila", "luganville", "suva", "nadi", "lautoka", "apia", "nukualofa", "neiafu", "pago pago", "hagatna", "saipan", "garapan", "koror", "ngerulmud", "melekeok", "majuro", "kwajalein", "tarawa", "bikenibeu", "funafuti", "vaiaku", "honiara", "gizo", "auki", "port moresby", "lae", "madang", "rabaul", "kokopo", "mount hagen", "goroka", "wewak", "kavieng", "alotau", "popondetta", "daru", "santo", "malekula", "taina", "lifou", "mare", "noumea", "papeete", "punaauia", "uta", "avaru", "arutua", "rarotonga", "avarua", "alofi", "nuku alofa", "vavau", "ha apai", "hihifo", "hihifo", "mauke", "mangaia", "penrhyn", "manihiki", "pukapuka", "nassau", "freeport", "marsh harbour", "george town", "cayman", "grand cayman", "west bay", "bodden town", "east end", "north side", "little cayman", "cayman brac", "turks", "caicos", "providenciales", "cockburn town", "grand turk", "south caicos", "middle caicos", "north caicos", "salt cay", "west caicos", "puerto plata", "punta cana", "la romana", "samana", "las terrenas", "sosua", "cabarete", "montego bay", "negril", "ocho rios", "port antonio", "kingston", "spanish town", "port royal", "port maria", "saint ann", "falmouth", "savanna la mar", "black river", "treasure beach", "alligator pond", "portland", "hope bay", "buff bay", "anotto bay", "oracabessa", "port maria"),
        8 to setOf("sanaa", "sana a", "aden", "taiz", "hodeidah", "mukalla", "cairo", "alexandria", "giza", "luxor", "aswan", "hurghada", "sharm el sheikh", "dahab", "marsa alam", "matrouh", "port said", "suez", "ismailia", "tanta", "mansoura", "zagazig", "faiyum", "minya", "asyut", "sohag", "qena", "edfu", "kom ombo", "abydos", "amman", "aqaba", "irbid", "zarqa", "petra", "wadi rum", "madaba", "jerash", "karak", "ma an", "beirut", "tripoli", "sidon", "tyre", "byblos", "jounieh", "baalbek", "zahle", "damascus", "aleppo", "homs", "hama", "latakia", "tartus", "deir ez zor", "raqqa", "palmyra", "baghdad", "basra", "mosul", "erbil", "sulaymaniyah", "duhok", "kirkuk", "najaf", "karbala", "nasiriyah", "amarah", "ramadi", "fallujah", "tikrit", "samarra", "tehran", "isfahan", "shiraz", "tabriz", "mashhad", "qom", "kashan", "yazd", "kerman", "ahvaz", "bandar abbas", "rasht", "sari", "gorgan", "hamadan", "arak", "zanjan", "urmia", "ardabil", "kermanshah", "ilam", "khorramabad", "bushehr", "birjand", "bojnord", "semnan", "qazvin", "sabzevar", "neyshabur", "qeshm", "kish", "ankara", "istanbul", "izmir", "antalya", "bursa", "adana", "gaziantep", "konya", "kayseri", "mersin", "tarsus", "diarbakir", "diyarbakir", "sanliurfa", "urfa", "trabzon", "erzurum", "van", "malatya", "elazig", "sivas", "samsun", "sakarya", "denizli", "bodrum", "mugla", "marmaris", "fethiye", "kusadasi", "alanya", "side", "manavgat", "belek", "kemer", "pamukkale", "goreme", "cappadocia", "konya", "edirne", "canakkale", "troy", "baku", "ganja", "sumqayit", "yerevan", "gyumri", "vanadzor", "tbilisi", "batumi", "kutaisi", "rustavi", "gori", "zugdidi", "telavi", "tashkent", "samarkand", "bukhara", "khiva", "urgench", "nukus", "fergana", "kokand", "andijan", "namangan", "termiz", "qarshi", "jizzakh", "navoi", "ashgabat", "mary", "turkmenabat", "dashoguz", "balkanabat", "dushanbe", "khujand", "khorog", "kulyab", "qurghonteppa", "kabul", "kandahar", "herat", "mazar i sharif", "jalalabad", "kunduz", "ghazni", "bamyan", "laskar gah", "khost", "muscat", "salalah", "sohar", "nizwa", "sur", "ibri", "bahla", "rustaq", "seeb", "bawshar", "manama", "muharraq", "riffa", "kuwait city", "hawalli", "salmiya", "al ahmadi", "doha", "al rayyan", "al wakrah", "umm salal", "al khor", "madinat ash shamal", "riyadh", "jeddah", "mecca", "medina", "dammam", "khobar", "dhahran", "jubail", "yanbu", "taif", "abha", "khamis mushait", "tabuk", "hail", "buraidah", "unaizah", "arar", "sakaka", "jizan", "najran", "al bahah", "al ula", "alula"),
        9 to setOf("caracas", "maracaibo", "valencia", "barquisimeto", "maracay", "ciudad guayana", "san cristobal", "merida", "maturin", "barcelona", "puerto la cruz", "cumana", "cabimas", "coro", "punto fijo", "acuna", "carupano", "porlamar", "la guaira", "maiquetia", "petare", "baruta", "chacao", "hatillo", "el hatillo", "havana", "la habana", "varadero", "santiago de cuba", "camaguey", "holguin", "santa clara", "guantanamo", "cienfuegos", "matanzas", "pinar del rio", "bayamo", "trinidad", "cayo coco", "cayo guillermo", "cayo santa maria", "cayo largo", "nueva gerona", "mexico city", "ciudad de mexico", "guadalajara", "monterrey", "puebla", "tijuana", "leon", "juarez", "zapopan", "merida", "cancun", "queretaro", "san luis potosi", "aguascalientes", "cuernavaca", "saltillo", "hermosillo", "culiacan", "chihuahua", "morelia", "toluca", "oaxaca", "tuxtla gutierrez", "veracruz", "villahermosa", "tampico", "mazatlan", "acapulco", "puerto vallarta", "los cabos", "cabo san lucas", "san jose del cabo", "la paz", "loreto", "manzanillo", "colima", "tepic", "zacatecas", "durango", "torreon", "campeche", "chetumal", "playa del carmen", "cozumel", "isla mujeres", "tulum", "puerto escondido", "huehuetenango", "guatemala city", "antigua guatemala", "queretaro", "san salvador", "santa ana", "san miguel", "tegucigalpa", "san pedro sula", "la ceiba", "roatan", "managua", "leon", "granada", "masaya", "esteli", "matagalpa", "jinotega", "bluefields", "puerto cabezas", "san jose", "alajuela", "heredia", "cartago", "liberia", "puntarenas", "limon", "quepos", "la fortuna", "monteverde", "tamarindo", "panama city", "colon", "david", "santiago", "chitre", "las tablas", "penonome", "bocas del toro", "boquete", "bogota", "medellin", "cali", "barranquilla", "cartagena", "cucuta", "bucaramanga", "pereira", "santa marta", "ibague", "manizales", "pasto", "neiva", "villavicencio", "armenia", "valledupar", "monteria", "sincelejo", "popayan", "tunja", "florencia", "quibdo", "riohacha", "san andres", "leticia", "yopal", "mocoa", "quibdo", "quitos", "quito", "guayaquil", "cuenca", "santo domingo", "machala", "manta", "portoviejo", "ambato", "riobamba", "loja", "esmeraldas", "ibarra", "latacunga", "tulcan", "coca", "puyo", "tena", "macas", "zamora", "galapagos", "lima", "arequipa", "trujillo", "chiclayo", "piura", "iquitos", "cusco", "huancayo", "tacna", "juliaca", "pucallpa", "cajamarca", "chimbote", "huaraz", "tumbes", "puerto maldonado", "ayacucho", "puno", "ica", "chincha", "chachapoyas", "tarapoto", "moyobamba", "sullana", "talara", "tumbes", "abancay", "huanuco", "cerro de pasco", "huancavelica", "la paz", "santa cruz", "cochabamba", "sucre", "oruro", "potosi", "tarija", "trinidad", "cobija", "asuncion", "ciudad del este", "encarnacion", "san lorenzo", "luque", "capiata", "lambare", "fernando de la mora", "lima", "santiago", "valparaiso", "vina del mar", "concepcion", "antofagasta", "temuco", "rancagua", "talca", "arica", "iquique", "puerto montt", "punta arenas", "la serena", "coquimbo", "chillan", "calama", "copiapo", "osorno", "valdivia", "puerto varas", "coyhaique", "buenos aires", "cordoba", "rosario", "mendoza", "la plata", "tucuman", "mar del plata", "salta", "santa fe", "san juan", "resistencia", "neuquen", "posadas", "bahia blanca", "parana", "formosa", "la rioja", "catamarca", "santiago del estero", "jujuy", "rio gallegos", "ushuaia", "bariloche", "el calafate", "puerto madryn", "trelew", "comodoro rivadavia", "montevideo", "salto", "paysandu", "maldonado", "punta del este", "colonia del sacramento", "rivera", "tacuarembo", "melo", "treinta y tres", "rocha", "florida", "san jose de mayo", "canelones", "las piedras", "sao paulo", "rio de janeiro", "brasilia", "salvador", "fortaleza", "belo horizonte", "manaus", "curitiba", "recife", "porto alegre", "belem", "goiania", "guarulhos", "campinas", "sao luis", "maceio", "duque de caxias", "natal", "campo grande", "teresina", "joao pessoa", "santo andre", "osasco", "jaboatao", "sao jose dos campos", "ribeirao preto", "uberlandia", "sorocaba", "cuiaba", "aracaju", "florianopolis", "joao pessoa", "vitoria", "porto velho", "macapa", "rio branco", "boa vista", "palmas", "georgetown", "paramaribo", "cayenne", "kourou", "sinnamary", "st laurent du maroni", "maripasoula", "grand santi", "papaichton", "awala yalimapo", "mana", "iracoubo", "kaw", "regina", "roura", "montsinery tonnegrande", "matoury", "remire montjoly", "cacao"),
        10 to setOf("reykjavik", "akureyri", "keflavik", "selfoss", "vik", "hofn", "egilsstadir", "akranes", "borgarnes", "isafjordur", "sigulfjordur", "sauðarkrokur", "sauoarkrokur", "husavik", "grimsey", "oslo", "bergen", "trondheim", "stavanger", "drammen", "fredrikstad", "kristiansand", "sandnes", "tromso", "sarpsborg", "skien", "alesund", "sandefjord", "haugesund", "tønsberg", "tonsberg", "moss", "porsgrunn", "bodo", "arenda", "arendal", "hamar", "larvik", "halden", "harstad", "lillehammer", "molde", "kristiansund", "horten", "gjovik", "mo i rana", "narvik", "alta", "hammerfest", "kirkenes", "honningsvag", "longyearbyen", "barentsburg", "ny aalesund", "stockholm", "gothenburg", "goteborg", "malmo", "uppsala", "vasteras", "orebro", "linkoping", "helsingborg", "jonkoping", "norrkoping", "lund", "umea", "gavle", "boras", "sodertalje", "eskilstuna", "halmstad", "vaxjo", "karlstad", "sundsvall", "osterld", "ostersund", "trollhattan", "lulea", "kiruna", "visby", "kalmar", "karlskrona", "falun", "mora", "are", "salarna", "salen", "helsinki", "espoo", "tampere", "vantaa", "oulu", "turku", "jyvaskyla", "lahti", "kuopio", "pori", "kouvola", "joensuu", "lappeenranta", "hameenlinna", "vaasa", "seinajoki", "rovaniemi", "mikkeli", "kotka", "salo", "porvoo", "kokkola", "hyvinkaa", "lohja", "jarvenpaa", "rauma", "kajaani", "kerava", "savonlinna", "nokia", "kaarina", "ylivieska", "kangasala", "riihimaki", "imatra", "raisio", "sastamala", "valkeakoski", "iisalmi", "varkaus", "tornio", "kemi", "levi", "saariselka", "ivalo", "inari", "kittila", "kuusamo", "copenhagen", "aarhus", "odense", "aalborg", "esbjerg", "randers", "kolding", "horsens", "vejle", "roskilde", "herning", "silkeborg", "naestved", "fredericia", "viborg", "koge", "holstebro", "slagelse", "hillerod", "sonderborg", "svendborg", "hjorring", "frederikshavn", "ringsted", "haderslev", "nuuk", "sisimiut", "ilulissat", "qaqortoq", "asiak", "manitsoq", "tasiilaq", "ittoqqortoormiit", "narsaq", "paamiut", "upernavik", "qasigiannguit", "aasiaat", "kangerlussuaq", "torshavn", "klaksvik", "runavik", "tvorgoyri", "argir", "hoyvik", "kirkjubour", "vestmanna", "sandavagur", "midvagur", "sorvagur", "vagur", "maryhamn", "longyearbyen"),
        11 to setOf("santorini", "fira", "oia", "mykonos", "chania", "rethymno", "heraklion", "corfu", "kerkyra", "rhodes", "lindos", "kos", "naxos", "paros", "milos", "ios", "sifnos", "serifos", "amorgos", "syros", "tinori", "tinos", "andros", "zakynthos", "kefalonia", "lefkada", "paxos", "antipaxos", "skiathos", "skopelos", "alonissos", "thassos", "samothraki", "lemnos", "lesvos", "mytilene", "chios", "samos", "ikaria", "patmos", "kalymnos", "lipsi", "patmos", "astypalea", "symi", "halki", "kastellorizo", "karpathos", "kasos", "santorini", "volos", "patras", "ioannina", "larissa", "iraklio", "kavala", "alexandroupoli", "katerini", "trikala", "lamia", "chalkida", "serres", "xanthi", "komotini", "drama", "edessa", "veria", "naoussa", "kastoria", "florina", "kozani", "grevena", "kastoria", "arta", "preveza", "lefkada", "agrinio", "messolonghi", "pyrgos", "amaliada", "sparta", "kalamata", "tripoli", "navplio", "nafplio", "corinth", "loutraki", "aegina", "hydra", "spetses", "poros", "methana", "ermioni", "kranidi", "porto cheli", "toIo", "toion", "epidavros", "nice", "cannes", "antibes", "monaco", "menton", "grasse", "toulon", "hyeres", "saint tropez", "frejus", "cassis", "la ciotat", "aix en provence", "marseille", "avignon", "arles", "nimes", "montpellier", "sete", "narbonne", "perpignan", "collioure", "carcassonne", "biarritz", "saint jean de luz", "bayonne", "pau", "tarbes", "lourdes", "bagneres de bigorre", "amalfi", "positano", "praiano", "ravello", "sorrento", "capri", "anacapri", "ischia", "salerno", "vietri sul mare", "minori", "maiori", "atrani", "scala", "tramonti", "furore", "conca dei marini", "massa lubrense", "vico equense", "meta", "piano di sorrento", "sant agnello", "napoli", "naples", "pompeii", "pompei", "ercolano", "torre del greco", "castellammare di stabia", "pozzuoli", "baia", "bacoli", "ischia", "procida", "cinque terre", "monterosso al mare", "vernazza", "corniglia", "manarola", "riomaggiore", "la spezia", "portovenere", "lerici", "sarzana", "carrara", "massa", "viareggio", "forte dei marmi", "pietrasanta", "camaiore", "pisa", "livorno", "lucca", "pistoia", "prato", "empoli", "san gimignano", "volterra", "cortona", "arezzo", "montepulciano", "montalcino", "pienza", "chianciano terme", "bagno vignoni", "siena", "grosseto", "orvieto", "terni", "perugia", "assisi", "spoleto", "todi", "gubbio", "urbino", "pesaro", "rimini", "riccione", "cattolica", "cesenatico", "ravenna", "ferrara", "modena", "reggio emilia", "parma", "piacenza", "cremona", "mantova", "brescia", "bergamo", "como", "bellagio", "varenna", "menaggio", "tremezzo", "lecco", "monza", "pavia", "lodi", "crema", "novara", "vercelli", "biella", "aosta", "courmayeur", "cervinia", "bormio", "livigno", "madonna di campiglio", "canazei", "ortisei", "selva di val gardena", "cortina d ampezzo", "dolomiti", "bolzano", "trento", "merano", "bressanone", "brunico", "dobbiaco", "san candido", "sirmione", "desenzano del garda", "peschiera del garda", "garda", "bardolino", "malcesine", "riva del garda", "limone sul garda", "salò", "salo", "venice", "venezia", "mestre", "murano", "burano", "lido di venezia", "chioggia", "jesolo", "caorle", "bibione", "lignano sabbiadoro", "grado", "trieste", "udine", "pordenone", "gorizia", "tolmezzo", "palmanova", "aquileia", "treviso", "castelfranco veneto", "bassano del grappa", "marostica", "asiago", "cittadella", "vicenza", "padova", "padua", "abano terme", "montegrotto terme", "este", "montagnana", "verona", "villafranca di verona", "bussolengo", "peschiera del garda", "valeggio sul mincio", "mantova", "split", "dubrovnik", "hvar", "korcula", "bol", "makarska", "trogir", "sibenik", "zadar", "primosten", "rogognica", "cavtat", "mlini", "cavtat", "stari grad", "jelsa", "vrboska", "supetar", "postira", "milna", "bol", "omis", "baska voda", "brela", "podgora", "tucepi", "igrane", "drvenik", "gradac", "trpanj", "orebic", "viganj", "lumbarda", "racisce", "korcula town", "vela luka", "brna", "pupnat", "zrnovo", "smokvica", "cara", "blato", "prizba", "karbuni", "grscica", "pomena", "polace", "babino polje", "sobra", "korita", "proizd", "kacic", "ubli", "racisce", "tunis", "sousse", "hammamet", "nabeul", "kelibia", "monastir", "mahdia", "sfax", "kairouan", "bizerte", "tabarka", "ain draham", "beja", "jendouba", "kef", "siliana", "zaghouan", "ben arous", "gabes", "medenine", "zarzis", "djerba", "houmt souk", "midoun", "ajim", "guellala", "sedouikech", "tripoli", "benghazi", "misrata", "khoms", "leptis magna", "sabratha", "zuwara", "zawiya", "tajoura", "al khums", "masallatah", "tarhuna", "bani walid", "sirte", "ras lanuf", "brega", "tobruk", "al bayda", "shahhat", "susa", "darnah", "derna", "ajdabiya", "jalu", "awjila", "jaghbub", "tangier", "tetouan", "asilah", "larache", "chefchaouen", "rabat", "sale", "kenitra", "casablanca", "mohammedia", "el jadida", "safi", "essaouira", "agadir", "taghazout", "taroudant", "tiznit", "sidi ifni", "guelmim", "tan tan", "fes", "meknes", "ifrane", "azrou", "midelt", "errachidia", "zagora", "mhamid", "tel aviv", "haifa", "netanya", "herzliya", "ashkelon", "ashdod", "eilat", "akko", "acre", "nazareth", "tiberias", "safed", "jerusalem", "dead sea", "masada", "be er sheva", "antakya", "hatay", "iskenderun", "adana", "mersin", "tarsus", "silifke", "kizkalesi", "alanya", "side", "manavgat", "antaly", "kemer", "kumluca", "finike", "kas", "kalkan", "fethiye", "oludeniz", "marmaris", "datca", "bodrum", "turgutreis", "yalikavak", "gumusluk", "bitez", "gundogan", "ortakent", "kusadasi", "didim", "altinkum", "pamukkale", "denizli", "mugla", "milas", "aydin", "soke", "foca", "cesme", "alacati", "seferihisar", "sigacik", "urla", "izmir", "bergama", "ayvalik", "edremit", "akcay", "burhaniye", "assos", "behramkale", "canakkale", "gelibolu", "gallipoli", "eneZ", "enez", "tekirdag", "marmara ereglisi", "silivri", "buyukcekmece", "kumburgaz", "yakuplu", "avcilar", "kucukcekmece", "bakirkoy", "yesilkoy", "florya", "atakoy", "zeytinburnu", "fatih", "sultanahmet", "eminonu", "karakoy", "beyoglu", "taksim", "besiktas", "ortakoy", "bebek", "sariyer", "uskudar", "kadikoy", "moda", "maltepe", "kartal", "pendik", "tuzla", "adalar", "buyukada", "heybeliada", "burgazada", "kinaliada", "princes islands", "sile", "agva", "sapanca", "izmit", "kocaeli", "adapazari", "sakarya", "bolu", "abant", "golcuk", "yalova", "cinarcik", "termal", "gemlik", "mudanya", "uludag", "bursa", "cumalikizik", "inegol", "bilecik", "bozuyuk", "sogut", "eskisehir", "kutahya", "afyon", "usak", "konya", "karaman", "aksaray", "nigde", "nevsehir", "goreme", "urgup", "avanos", "uchisar", "ortahisar", "kayseri", "sivas", "yozgat", "kirsehir", "kirikkale", "cankiri", "corum", "amasya", "tokat", "erzincan", "erzurum", "kars", "ardahan", "artvin", "rize", "trabzon", "giresun", "ordu", "samsun", "sinop", "kastamonu", "bartin", "karabuk", "safranbolu", "zonguldak", "eregli", "duzce", "malatya", "elazig", "tunceli", "bingol", "mus", "bitlis", "tatvan", "van", "hakkari", "sirnak", "mardin", "midyat", "batman", "siirt", "diyarbakir", "sanliurfa", "urfa", "harran", "gaziantep", "kilis", "adiyaman", "kahramanmaras", "osmaniye", "hatay", "iskenderun", "antalya", "kemer", "belek", "serik", "manavgat", "side", "alanya", "gazipasa", "anamura", "anamura", "silifke", "mersin", "tarsus", "adana", "ceyhan", "osmaniye", "kadirli", "dortyol", "iskenderun", "kırıkhan", "kirikhan", "reyhanli", "samandag", "antakya", "altinozu", "yayladagi"),
    )

    private val COUNTRY_THEMES: Map<String, Int> = buildMap {
        // Африка — саванна и природа
        "ZW" to 5; "ZM" to 5; "KE" to 5; "UG" to 5; "RW" to 5; "BI" to 5; "TZ" to 5; "MW" to 5
        "NG" to 5; "GH" to 5; "CI" to 5; "SN" to 5; "GM" to 5; "GW" to 5; "SL" to 5; "LR" to 5
        "GN" to 5; "ML" to 5; "BF" to 5; "AO" to 5; "NA" to 5; "BW" to 5; "SZ" to 5; "LS" to 5
        "ET" to 5; "ER" to 5; "DJ" to 5; "SO" to 5; "SS" to 5; "CD" to 5; "CG" to 5; "CF" to 5
        "CM" to 5; "GA" to 5; "GQ" to 5; "ST" to 7; "SD" to 3
        // Северная Африка и Ближний Восток — пустыня / восточные города
        "EH" to 3; "MR" to 3; "NE" to 3; "TD" to 3; "LY" to 3; "EG" to 8; "MA" to 11; "DZ" to 11
        "TN" to 11; "YE" to 8; "SA" to 8; "AE" to 3; "QA" to 3; "BH" to 3; "KW" to 3; "OM" to 8
        "JO" to 8; "LB" to 8; "SY" to 8; "IQ" to 8; "IR" to 8; "IL" to 8; "PS" to 8; "TR" to 11
        "AZ" to 8; "GE" to 1; "AM" to 1; "KZ" to 1; "UZ" to 8; "TM" to 3; "TJ" to 1; "KG" to 1
        "AF" to 1; "PK" to 4
        // Европа
        "FR" to 2; "DE" to 2; "IT" to 2; "ES" to 2; "PT" to 2; "GB" to 2; "IE" to 2; "NL" to 2
        "BE" to 2; "LU" to 2; "CH" to 1; "AT" to 2; "CZ" to 2; "SK" to 2; "HU" to 2; "PL" to 2
        "RO" to 2; "BG" to 2; "GR" to 11; "HR" to 11; "SI" to 2; "BA" to 2; "RS" to 2; "ME" to 11
        "MK" to 2; "AL" to 11; "XK" to 2; "MD" to 2; "UA" to 2; "BY" to 2; "LT" to 2; "LV" to 2
        "EE" to 2; "MT" to 11; "CY" to 11; "RU" to 6
        // Северная Европа
        "IS" to 10; "NO" to 10; "SE" to 10; "FI" to 10; "DK" to 10; "GL" to 10; "FO" to 10
        // Латинская Америка
        "VE" to 9; "CO" to 9; "EC" to 9; "PE" to 9; "BO" to 9; "CL" to 9; "AR" to 9; "UY" to 9
        "PY" to 9; "BR" to 9; "GY" to 9; "SR" to 9; "GF" to 9; "PA" to 9; "CR" to 9; "NI" to 9
        "HN" to 9; "SV" to 9; "GT" to 9; "BZ" to 9; "MX" to 9; "CU" to 9; "DO" to 7; "HT" to 9
        "JM" to 7; "BS" to 7; "BB" to 7; "TT" to 9; "GD" to 7; "LC" to 7; "VC" to 7; "DM" to 7
        "AG" to 7; "KN" to 7; "PR" to 7; "AW" to 7; "CW" to 7; "BQ" to 7; "SX" to 7; "TC" to 7
        "KY" to 7; "VG" to 7; "AI" to 7; "MS" to 7; "BL" to 7; "MF" to 7; "PM" to 10
        // Азия
        "VN" to 4; "TH" to 4; "JP" to 4; "KR" to 4; "CN" to 4; "TW" to 4; "HK" to 6; "MO" to 6
        "PH" to 4; "ID" to 4; "MY" to 4; "SG" to 6; "KH" to 4; "LA" to 4; "MM" to 4; "BD" to 4
        "LK" to 0; "NP" to 1; "BT" to 1; "MN" to 1; "BN" to 4; "MV" to 0
        // Острова и пляжи
        "SC" to 0; "MU" to 0; "KM" to 0; "CV" to 0; "FJ" to 7; "VU" to 7; "WS" to 7; "TO" to 7
        "KI" to 7; "TV" to 7; "SB" to 7; "PG" to 7; "FM" to 7; "MH" to 7; "PW" to 7; "NR" to 7
        "WF" to 7; "PF" to 7; "NC" to 7; "CK" to 7; "NU" to 7; "TK" to 7; "AS" to 7; "GU" to 7
        "MP" to 7; "VI" to 7; "RE" to 7; "YT" to 7; "MG" to 7
        // Северная Америка и Океания — мегаполисы
        "US" to 6; "CA" to 6; "AU" to 6; "NZ" to 6
    }

    private fun themeByCity(city: String): Int? {
        if (city.isBlank()) return null
        for ((theme, cities) in CITY_THEMES) {
            if (city in cities) return theme
        }
        for ((theme, cities) in CITY_THEMES) {
            if (cities.any { it.length >= 4 && city.contains(it) }) return theme
        }
        return null
    }

    private fun themeByCountry(code: String): Int? {
        if (code.length != 2) return null
        return COUNTRY_THEMES[code]
    }
}
