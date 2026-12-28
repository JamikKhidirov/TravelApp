package com.example.gotravel.common

/*
 * Локализация отображаемых названий GoTravel.
 *
 * Каталог API хранит города, страны и заголовки на английском (часть — уже
 * на русском). Запросы и фильтры должны уходить на сервер в исходном виде,
 * поэтому перевод выполняется только на слое отображения: перед показом
 * в UI, в share-текстах и подписях.
 */
object GotravelText {

    private val COUNTRIES: Map<String, String> = mapOf(
        "Afghanistan" to "Афганистан",
        "Aland Islands" to "Аландские острова",
        "Åland Islands" to "Аландские острова",
        "Albania" to "Албания",
        "Algeria" to "Алжир",
        "American Samoa" to "Американское Самоа",
        "Andorra" to "Андорра",
        "Angola" to "Ангола",
        "Anguilla" to "Ангилья",
        "Antigua and Barbuda" to "Антигуа и Барбуда",
        "Argentina" to "Аргентина",
        "Armenia" to "Армения",
        "Aruba" to "Аруба",
        "Australia" to "Австралия",
        "Austria" to "Австрия",
        "Azerbaijan" to "Азербайджан",
        "Bahamas" to "Багамы",
        "Bahamas, The" to "Багамы",
        "Bahrain" to "Бахрейн",
        "Bangladesh" to "Бангладеш",
        "Barbados" to "Барбадос",
        "Belarus" to "Беларусь",
        "Belgium" to "Бельгия",
        "Belize" to "Белиз",
        "Benin" to "Бенин",
        "Bermuda" to "Бермуды",
        "Bhutan" to "Бутан",
        "Bolivia" to "Боливия",
        "Bosnia and Herzegovina" to "Босния и Герцеговина",
        "Botswana" to "Ботсвана",
        "Brazil" to "Бразилия",
        "British Indian Ocean Territory" to "Британская территория в Индийском океане",
        "British Virgin Islands" to "Британские Виргинские острова",
        "Brunei" to "Бруней",
        "Brunei Darussalam" to "Бруней",
        "Bulgaria" to "Болгария",
        "Burkina Faso" to "Буркина-Фасо",
        "Burundi" to "Бурунди",
        "Cabo Verde" to "Кабо-Верде",
        "Cambodia" to "Камбоджа",
        "Cameroon" to "Камерун",
        "Canada" to "Канада",
        "Cape Verde" to "Кабо-Верде",
        "Caribbean Netherlands" to "Карибские Нидерланды",
        "Cayman Islands" to "Каймановы острова",
        "Central African Republic" to "Центральноафриканская Республика",
        "Chad" to "Чад",
        "Chile" to "Чили",
        "China" to "Китай",
        "Christmas Island" to "Остров Рождества",
        "Cocos (Keeling) Islands" to "Кокосовые острова",
        "Colombia" to "Колумбия",
        "Comoros" to "Коморы",
        "Congo" to "Конго",
        "Congo, Dem. Rep." to "ДР Конго",
        "Congo, Rep." to "Республика Конго",
        "Cook Islands" to "Острова Кука",
        "Costa Rica" to "Коста-Рика",
        "Cote d'Ivoire" to "Кот-д’Ивуар",
        "Croatia" to "Хорватия",
        "Cuba" to "Куба",
        "Curacao" to "Кюрасао",
        "Curaçao" to "Кюрасао",
        "Cyprus" to "Кипр",
        "Czech Republic" to "Чехия",
        "Czechia" to "Чехия",
        "Democratic Republic of the Congo" to "ДР Конго",
        "Denmark" to "Дания",
        "Djibouti" to "Джибути",
        "Dominica" to "Доминика",
        "Dominican Republic" to "Доминиканская Республика",
        "DR Congo" to "ДР Конго",
        "Ecuador" to "Эквадор",
        "Egypt" to "Египет",
        "Egypt, Arab Rep." to "Египет",
        "El Salvador" to "Сальвадор",
        "Equatorial Guinea" to "Экваториальная Гвинея",
        "Eritrea" to "Эритрея",
        "Estonia" to "Эстония",
        "Eswatini" to "Эсватини",
        "Ethiopia" to "Эфиопия",
        "Falkland Islands" to "Фолклендские острова",
        "Faroe Islands" to "Фарерские острова",
        "Fiji" to "Фиджи",
        "Finland" to "Финляндия",
        "France" to "Франция",
        "French Guiana" to "Французская Гвиана",
        "French Polynesia" to "Французская Полинезия",
        "French Southern and Antarctic Lands" to "Французские Южные и Антарктические территории",
        "French Southern Territories" to "Французские Южные территории",
        "Gabon" to "Габон",
        "Gambia" to "Гамбия",
        "Gambia, The" to "Гамбия",
        "Georgia" to "Грузия",
        "Germany" to "Германия",
        "Ghana" to "Гана",
        "Gibraltar" to "Гибралтар",
        "Greece" to "Греция",
        "Greenland" to "Гренландия",
        "Grenada" to "Гренада",
        "Guadeloupe" to "Гваделупа",
        "Guam" to "Гуам",
        "Guatemala" to "Гватемала",
        "Guernsey" to "Гернси",
        "Guinea" to "Гвинея",
        "Guinea-Bissau" to "Гвинея-Бисау",
        "Guyana" to "Гайана",
        "Haiti" to "Гаити",
        "Honduras" to "Гондурас",
        "Hong Kong" to "Гонконг",
        "Hungary" to "Венгрия",
        "Iceland" to "Исландия",
        "India" to "Индия",
        "Indonesia" to "Индонезия",
        "Iran" to "Иран",
        "Iran, Islamic Rep." to "Иран",
        "Iraq" to "Ирак",
        "Ireland" to "Ирландия",
        "Isle of Man" to "Остров Мэн",
        "Israel" to "Израиль",
        "Italy" to "Италия",
        "Ivory Coast" to "Кот-д’Ивуар",
        "Jamaica" to "Ямайка",
        "Japan" to "Япония",
        "Jersey" to "Джерси",
        "Jordan" to "Иордания",
        "Kazakhstan" to "Казахстан",
        "Kenya" to "Кения",
        "Kiribati" to "Кирибати",
        "Korea, Dem. People's Rep." to "Северная Корея",
        "Korea, Rep." to "Южная Корея",
        "Kosovo" to "Косово",
        "Kuwait" to "Кувейт",
        "Kyrgyz Republic" to "Киргизия",
        "Kyrgyzstan" to "Киргизия",
        "Lao PDR" to "Лаос",
        "Laos" to "Лаос",
        "Latvia" to "Латвия",
        "Lebanon" to "Ливан",
        "Lesotho" to "Лесото",
        "Liberia" to "Либерия",
        "Libya" to "Ливия",
        "Liechtenstein" to "Лихтенштейн",
        "Lithuania" to "Литва",
        "Luxembourg" to "Люксембург",
        "Macau" to "Макао",
        "Macedonia" to "Северная Македония",
        "Madagascar" to "Мадагаскар",
        "Malawi" to "Малави",
        "Malaysia" to "Малайзия",
        "Maldives" to "Мальдивы",
        "Mali" to "Мали",
        "Malta" to "Мальта",
        "Marshall Islands" to "Маршалловы Острова",
        "Martinique" to "Мартиника",
        "Mauritania" to "Мавритания",
        "Mauritius" to "Маврикий",
        "Mayotte" to "Майотта",
        "Mexico" to "Мексика",
        "Micronesia" to "Микронезия",
        "Micronesia, Fed. Sts." to "Микронезия",
        "Moldova" to "Молдова",
        "Monaco" to "Монако",
        "Mongolia" to "Монголия",
        "Montenegro" to "Черногория",
        "Montserrat" to "Монтсеррат",
        "Morocco" to "Марокко",
        "Mozambique" to "Мозамбик",
        "Myanmar" to "Мьянма",
        "Namibia" to "Намибия",
        "Naoero" to "Науру",
        "Nauru" to "Науру",
        "Nepal" to "Непал",
        "Netherlands" to "Нидерланды",
        "New Caledonia" to "Новая Каледония",
        "New Zealand" to "Новая Зеландия",
        "Nicaragua" to "Никарагуа",
        "Niger" to "Нигер",
        "Nigeria" to "Нигерия",
        "Niue" to "Ниуэ",
        "Norfolk Island" to "Остров Норфолк",
        "North Korea" to "Северная Корея",
        "North Macedonia" to "Северная Македония",
        "Northern Mariana Islands" to "Северные Марианские острова",
        "Norway" to "Норвегия",
        "Oman" to "Оман",
        "Pakistan" to "Пакистан",
        "Palau" to "Палау",
        "Palestinian Territory" to "Палестина",
        "Panama" to "Панама",
        "Papua New Guinea" to "Папуа — Новая Гвинея",
        "Paraguay" to "Парагвай",
        "Peru" to "Перу",
        "Philippines" to "Филиппины",
        "Pitcairn" to "Острова Питкэрн",
        "Poland" to "Польша",
        "Portugal" to "Португалия",
        "Puerto Rico" to "Пуэрто-Рико",
        "Puerto Rico (US)" to "Пуэрто-Рико",
        "Qatar" to "Катар",
        "Réunion" to "Реюньон",
        "Romania" to "Румыния",
        "Russia" to "Россия",
        "Russian Federation" to "Россия",
        "Rwanda" to "Руанда",
        "Saint Barthelemy" to "Сен-Бартелеми",
        "Saint Helena" to "Остров Святой Елены",
        "Saint Kitts and Nevis" to "Сент-Китс и Невис",
        "Saint Lucia" to "Сент-Люсия",
        "Saint Martin" to "Сен-Мартен",
        "Saint Pierre and Miquelon" to "Сен-Пьер и Микелон",
        "Saint Vincent and the Grenadines" to "Сент-Винсент и Гренадины",
        "Samoa" to "Самоа",
        "San Marino" to "Сан-Марино",
        "Sao Tome and Principe" to "Сан-Томе и Принсипи",
        "Saudi Arabia" to "Саудовская Аравия",
        "Senegal" to "Сенегал",
        "Serbia" to "Сербия",
        "Seychelles" to "Сейшельские Острова",
        "Sierra Leone" to "Сьерра-Леоне",
        "Singapore" to "Сингапур",
        "Sint Maarten" to "Синт-Мартен",
        "Sint Maarten (Dutch part)" to "Синт-Мартен",
        "Slovak Republic" to "Словакия",
        "Slovakia" to "Словакия",
        "Slovenia" to "Словения",
        "Solomon Islands" to "Соломоновы Острова",
        "Somalia" to "Сомали",
        "Somalia, Fed. Rep." to "Сомали",
        "South Africa" to "ЮАР",
        "South Georgia and the South Sandwich Islands" to "Южная Георгия и Южные Сандвичевы Острова",
        "South Korea" to "Южная Корея",
        "South Sudan" to "Южный Судан",
        "Spain" to "Испания",
        "Sri Lanka" to "Шри-Ланка",
        "St. Kitts and Nevis" to "Сент-Китс и Невис",
        "St. Lucia" to "Сент-Люсия",
        "St. Martin (French part)" to "Сен-Мартен",
        "St. Vincent and the Grenadines" to "Сент-Винсент и Гренадины",
        "Sudan" to "Судан",
        "Suriname" to "Суринам",
        "Svalbard and Jan Mayen" to "Шпицберген и Ян-Майен",
        "Swaziland" to "Эсватини",
        "Sweden" to "Швеция",
        "Switzerland" to "Швейцария",
        "Syria" to "Сирия",
        "Syrian Arab Republic" to "Сирия",
        "Taiwan" to "Тайвань",
        "Tajikistan" to "Таджикистан",
        "Tanzania" to "Танзания",
        "Testland" to "Тестовая страна",
        "Thailand" to "Таиланд",
        "Timor-Leste" to "Восточный Тимор",
        "Togo" to "Того",
        "Tonga" to "Тонга",
        "Trinidad and Tobago" to "Тринидад и Тобаго",
        "Tunisia" to "Тунис",
        "Turkey" to "Турция",
        "Turkiye" to "Турция",
        "Turkmenistan" to "Туркменистан",
        "Turks and Caicos Islands" to "Тёркс и Кайкос",
        "Tuvalu" to "Тувалу",
        "U.S. Virgin Islands" to "Виргинские Острова (США)",
        "UAE" to "ОАЭ",
        "Uganda" to "Уганда",
        "Ukraine" to "Украина",
        "United Arab Emirates" to "ОАЭ",
        "United Kingdom" to "Великобритания",
        "United States" to "США",
        "Uruguay" to "Уругвай",
        "USA" to "США",
        "Uzbekistan" to "Узбекистан",
        "Vanuatu" to "Вануату",
        "Vatican" to "Ватикан",
        "Venezuela" to "Венесуэла",
        "Venezuela, RB" to "Венесуэла",
        "Viet Nam" to "Вьетнам",
        "Vietnam" to "Вьетнам",
        "Virgin Islands (U.S.)" to "Виргинские Острова (США)",
        "Wallis and Futuna" to "Уоллис и Футуна",
        "Western Sahara" to "Западная Сахара",
        "Yemen" to "Йемен",
        "Yemen, Rep." to "Йемен",
        "Zambia" to "Замбия",
        "Zimbabwe" to "Зимбабве",
        // Русские варианты-дубликаты приводим к единому написанию.
        "Тайланд" to "Таиланд"
    )

    private val CITIES: Map<String, String> = mapOf(
        "Abu Dhabi" to "Абу-Даби",
        "Abuja" to "Абуджа",
        "Accra" to "Аккра",
        "Adamstown" to "Адамстаун",
        "Addis Ababa" to "Аддис-Абеба",
        "Agana" to "Аганья",
        "Algiers" to "Алжир",
        "Almaty" to "Алматы",
        "Alofi" to "Алофи",
        "Amman" to "Амман",
        "Amsterdam" to "Амстердам",
        "Andorra la Vella" to "Андорра-ла-Велья",
        "Ankara" to "Анкара",
        "Antananarivo" to "Антананариву",
        "Apia" to "Апиа",
        "Ashgabat" to "Ашхабад",
        "Asmara" to "Асмэра",
        "Astana" to "Астана",
        "Asuncion" to "Асунсьон",
        "Athens" to "Афины",
        "Avarua" to "Аваруа",
        "Baghdad" to "Багдад",
        "Baku" to "Баку",
        "Bamako" to "Бамако",
        "Bandar Seri Begawan" to "Бандар-Сери-Бегаван",
        "Bangkok" to "Бангкок",
        "Bangui" to "Банги",
        "Banjul" to "Банжул",
        "Barcelona" to "Барселона",
        "Basse-Terre" to "Бас-Тер",
        "Basseterre" to "Бастер",
        "Beijing" to "Пекин",
        "Beirut" to "Бейрут",
        "Belgrade" to "Белград",
        "Belmopan" to "Бельмопан",
        "Berlin" to "Берлин",
        "Bern" to "Берн",
        "Berne" to "Берн",
        "Bishkek" to "Бишкек",
        "Bissau" to "Бисау",
        "Bogota" to "Богота",
        "Bogotá" to "Богота",
        "Brasilia" to "Бразилиа",
        "Brasília" to "Бразилиа",
        "Bratislava" to "Братислава",
        "Brazzaville" to "Браззавиль",
        "Bridgetown" to "Бриджтаун",
        "Brussels" to "Брюссель",
        "Bucharest" to "Бухарест",
        "Budapest" to "Будапешт",
        "Buenos Aires" to "Буэнос-Айрес",
        "Bujumbura" to "Бужумбура",
        "Cairo" to "Каир",
        "Canberra" to "Канберра",
        "Caracas" to "Каракас",
        "Castries" to "Кастри",
        "Cayenne" to "Кайенна",
        "Charlotte Amalie" to "Шарлотта-Амалия",
        "Chisinau" to "Кишинёв",
        "City of Victoria" to "Виктория",
        "Cockburn Town" to "Коберн-Таун",
        "Colombo" to "Коломбо",
        "Conakry" to "Конакри",
        "Copenhagen" to "Копенгаген",
        "Dakar" to "Дакар",
        "Damascus" to "Дамаск",
        "Dhaka" to "Дакка",
        "Diego Garcia" to "Диего-Гарсия",
        "Dili" to "Дили",
        "Djibouti" to "Джибути",
        "Dodoma" to "Додома",
        "Doha" to "Доха",
        "Douglas" to "Дуглас",
        "Douglas, Isle of Man" to "Дуглас (остров Мэн)",
        "Dubai" to "Дубай",
        "Dublin" to "Дублин",
        "Dushanbe" to "Душанбе",
        "East Jerusalem" to "Восточный Иерусалим",
        "El-Aaiun" to "Эль-Аюн",
        "Flying Fish Cove" to "Флайинг-Фиш-Коув",
        "Fort-de-France" to "Фор-де-Франс",
        "Freetown" to "Фритаун",
        "Funafuti" to "Фунафути",
        "Gaborone" to "Габороне",
        "George Town" to "Джорджтаун",
        "Georgetown" to "Джорджтаун",
        "Gibraltar" to "Гибралтар",
        "Gitega" to "Гитега",
        "Grand Turk" to "Гранд-Терк",
        "Grytviken" to "Грютвикен",
        "Guatemala City" to "Гватемала",
        "Gustavia" to "Густавия",
        "Hagatna" to "Хагатна",
        "Hagåtña" to "Хагатна",
        "Hamilton" to "Гамильтон",
        "Hanoi" to "Ханой",
        "Harare" to "Хараре",
        "Havana" to "Гавана",
        "Helsinki" to "Хельсинки",
        "Hong Kong" to "Гонконг",
        "Honiara" to "Хониара",
        "Islamabad" to "Исламабад",
        "Istanbul" to "Стамбул",
        "Jakarta" to "Джакарта",
        "Jamestown" to "Джеймстаун",
        "Jerusalem" to "Иерусалим",
        "Juba" to "Джуба",
        "Kabul" to "Кабул",
        "Kampala" to "Кампала",
        "Kathmandu" to "Катманду",
        "Kazan" to "Казань",
        "Khartoum" to "Хартум",
        "Kiev" to "Киев",
        "Kigali" to "Кигали",
        "Kingston" to "Кингстон",
        "Kingstown" to "Кингстаун",
        "Kinshasa" to "Киншаса",
        "Koror" to "Корор",
        "Kralendijk" to "Кралендейк",
        "Kuala Lumpur" to "Куала-Лумпур",
        "Kuwait City" to "Эль-Кувейт",
        "La Paz" to "Ла-Пас",
        "Libreville" to "Либревиль",
        "Lilongwe" to "Лилонгве",
        "Lima" to "Лима",
        "Lisbon" to "Лиссабон",
        "Ljubljana" to "Любляна",
        "Lobamba" to "Лобамба",
        "Lome" to "Ломе",
        "London" to "Лондон",
        "Longyearbyen" to "Лонгйир",
        "Luanda" to "Луанда",
        "Lusaka" to "Лусака",
        "Luxembourg" to "Люксембург",
        "Macao" to "Макао",
        "Madrid" to "Мадрид",
        "Majuro" to "Маджуро",
        "Malabo" to "Малабо",
        "Male" to "Мале",
        "Mamoudzou" to "Мамудзу",
        "Managua" to "Манагуа",
        "Manama" to "Манама",
        "Manila" to "Манила",
        "Maputo" to "Мапуту",
        "Mariehamn" to "Мариехамн",
        "Marigot" to "Мариго",
        "Maseru" to "Масеру",
        "Mata Utu" to "Мата-Уту",
        "Mbabane" to "Мбабане",
        "Melekeok" to "Мелекеок",
        "Mexico City" to "Мехико",
        "Milan" to "Милан",
        "Minsk" to "Минск",
        "Mogadishu" to "Могадишо",
        "Monaco" to "Монако",
        "Monrovia" to "Монровия",
        "Montevideo" to "Монтевидео",
        "Moroni" to "Морони",
        "Moscow" to "Москва",
        "Muscat" to "Маскат",
        "N'Djamena" to "Нджамена",
        "Nairobi" to "Найроби",
        "Nassau" to "Нассау",
        "Nay Pyi Taw" to "Нейпьидо",
        "Naypyidaw" to "Нейпьидо",
        "New Delhi" to "Нью-Дели",
        "New York" to "Нью-Йорк",
        "Niamey" to "Ниамей",
        "Nicosia" to "Никосия",
        "Nouakchott" to "Нуакшот",
        "Noum'ea" to "Нумеа",
        "Noumea" to "Нумеа",
        "Nuku'alofa" to "Нукуалофа",
        "Nuuk" to "Нуук",
        "Oranjestad" to "Ораньестад",
        "Oslo" to "Осло",
        "Ottawa" to "Оттава",
        "Ouagadougou" to "Уагадугу",
        "Pago Pago" to "Паго-Паго",
        "Palikir" to "Паликир",
        "Panama City" to "Панама",
        "Papeete" to "Папеэте",
        "Papeetē" to "Папеэте",
        "Paramaribo" to "Парамарибо",
        "Paris" to "Париж",
        "Philipsburg" to "Филипсбург",
        "Phnom Penh" to "Пномпень",
        "Plymouth" to "Плимут",
        "Podgorica" to "Подгорица",
        "Port Louis" to "Порт-Луи",
        "Port Moresby" to "Порт-Морсби",
        "Port of Spain" to "Порт-оф-Спейн",
        "Port Vila" to "Порт-Вила",
        "Port-au-Prince" to "Порт-о-Пренс",
        "Port-aux-Francais" to "Порт-о-Франсэ",
        "Port-aux-Français" to "Порт-о-Франсэ",
        "Port-of-Spain" to "Порт-оф-Спейн",
        "Port-Vila" to "Порт-Вила",
        "Porto-Novo" to "Порто-Ново",
        "Prague" to "Прага",
        "Praia" to "Прая",
        "Pretoria" to "Претория",
        "Pristina" to "Приштина",
        "Pyongyang" to "Пхеньян",
        "Quito" to "Кито",
        "Rabat" to "Рабат",
        "Reykjavik" to "Рейкьявик",
        "Riga" to "Рига",
        "Riyadh" to "Эр-Рияд",
        "Road Town" to "Род-Таун",
        "Rome" to "Рим",
        "Roseau" to "Розо",
        "Saint George's" to "Сент-Джорджес",
        "Saint Helier" to "Сент-Хелиер",
        "Saint John's" to "Сент-Джонс",
        "Saint Petersburg" to "Санкт-Петербург",
        "Saint-Denis" to "Сен-Дени",
        "Saint-Pierre" to "Сен-Пьер",
        "Saipan" to "Сайпан",
        "San Jose" to "Сан-Хосе",
        "San José" to "Сан-Хосе",
        "San Juan" to "Сан-Хуан",
        "San Marino" to "Сан-Марино",
        "San Salvador" to "Сан-Сальвадор",
        "Sana'a" to "Сана",
        "Sanaa" to "Сана",
        "Santiago" to "Сантьяго",
        "Santo Domingo" to "Санто-Доминго",
        "Sao Tome" to "Сан-Томе",
        "Sarajevo" to "Сараево",
        "Seoul" to "Сеул",
        "Singapore" to "Сингапур",
        "Singapur" to "Сингапур",
        "Skopje" to "Скопье",
        "Sochi" to "Сочи",
        "Sofia" to "София",
        "St Peter Port" to "Сент-Питер-Порт",
        "St. George's" to "Сент-Джорджес",
        "St. John's" to "Сент-Джонс",
        "St. Peter Port" to "Сент-Питер-Порт",
        "Stanley" to "Стэнли",
        "Stockholm" to "Стокгольм",
        "Sucre" to "Сукре",
        "Suva" to "Сува",
        "Taipei" to "Тайбэй",
        "Tallinn" to "Таллин",
        "Tarawa" to "Тарава",
        "Tashkent" to "Ташкент",
        "Tbilisi" to "Тбилиси",
        "Tegucigalpa" to "Тегусигальпа",
        "Tehran" to "Тегеран",
        "Test City" to "Тестовый город",
        "The Valley" to "Валли",
        "Thimphu" to "Тхимпху",
        "Tirana" to "Тирана",
        "Tirane" to "Тирана",
        "Tokyo" to "Токио",
        "Torshavn" to "Торсхавн",
        "Tórshavn" to "Торсхавн",
        "Tripoli" to "Триполи",
        "Tripolis" to "Триполи",
        "Tunis" to "Тунис",
        "Ulaanbaatar" to "Улан-Батор",
        "Ulan Bator" to "Улан-Батор",
        "Vaduz" to "Вадуц",
        "Valletta" to "Валлетта",
        "Vatican City" to "Ватикан",
        "Victoria" to "Виктория",
        "Vienna" to "Вена",
        "Vientiane" to "Вьентьян",
        "Vilnius" to "Вильнюс",
        "Warsaw" to "Варшава",
        "Washington" to "Вашингтон",
        "Washington D.C." to "Вашингтон",
        "Wellington" to "Веллингтон",
        "West Island" to "Уэст-Айленд",
        "Willemstad" to "Виллемстад",
        "Windhoek" to "Виндхук",
        "Yamoussoukro" to "Ямусукро",
        "Yaounde" to "Яунде",
        "Yaoundé" to "Яунде",
        "Yaren" to "Ярен",
        "Yaren District" to "Ярен",
        "Yekaterinburg" to "Екатеринбург",
        "Yerevan" to "Ереван",
        "Zagreb" to "Загреб"
    )

    /** Префиксы англоязычных заголовков туров. */
    private val TOUR_PREFIXES: Map<String, String> = mapOf(
        "ABAC Tour Updated" to "Авторский тур",
        "Adventure and Nature Trip" to "Приключения на природе",
        "Business and Leisure" to "Бизнес и отдых",
        "Capital Highlights" to "Столичные впечатления",
        "City Break" to "Городской уик-энд",
        "City Highlights Tour" to "Обзорная экскурсия по городу",
        "Cultural Discovery Package" to "Культурные открытия",
        "Cultural Discovery" to "Культурные открытия",
        "Family City Trip" to "Семейная поездка в город",
        "Family Vacation Package" to "Семейный отпуск",
        "Food and Wine Weekend" to "Гастрономический уик-энд",
        "Guide Tour" to "Тур с гидом",
        "History and Architecture" to "История и архитектура",
        "Owner Check" to "Проверочный тур",
        "Partner Tour" to "Партнёрский тур",
        "Weekend Getaway" to "Уик-энд",
        "Weekend in the Capital" to "Уик-энд в столице"
    )

    private val REGIONS: Map<String, String> = mapOf(
        "Europe & Central Asia" to "Европа и Центральная Азия",
        "Sub-Saharan Africa" to "Африка к югу от Сахары",
        "Latin America & Caribbean" to "Латинская Америка и Карибский бассейн",
        "East Asia & Pacific" to "Восточная Азия и Тихоокеанский регион",
        "Middle East, North Africa, Afghanistan & Pakistan" to
            "Ближний Восток, Северная Африка, Афганистан и Пакистан",
        "South Asia" to "Южная Азия",
        "North America" to "Северная Америка"
    )

    private val INCOMES: Map<String, String> = mapOf(
        "High income" to "высокий",
        "Upper middle income" to "выше среднего",
        "Lower middle income" to "ниже среднего",
        "Low income" to "низкий"
    )

    private val CONTINENTS: Map<String, String> = mapOf(
        "Asia" to "Азия",
        "Antarctic" to "Антарктика",
        "Americas" to "Америка",
        "Europe" to "Европа",
        "Oceania" to "Океания",
        "Africa" to "Африка"
    )

    private val VOUCHER_TITLES: Map<String, String> = mapOf(
        "Test Voucher" to "Тестовый ваучер",
        "Smoke Voucher" to "Тестовый ваучер"
    )

    /** Исправления падежей в уже русских заголовках туров. */
    private val TITLE_FIXES: List<Pair<String, String>> = listOf(
        "из Венеция" to "из Венеции",
        "из Сингапур" to "из Сингапура",
        "из Афины" to "из Афин",
        "из Майами" to "из Майами",
        "из Барселона" to "из Барселоны",
        "из Сидней" to "из Сиднея"
    )

    private val CITY_IN_COUNTRY_RE = Regex("^(.+?) — город в стране (.+?)\\.(.*)$")
    private val REGION_INCOME_RE = Regex("^\\s*Регион: (.+?)\\.\\s*Уровень дохода: (.+?)\\.?\\s*$")
    private val DESTINATION_IN_RE = Regex("^Destination in (.+?) \\((.+?)\\)\\. Population: (\\d+)$")
    private val PARTNER_RE = Regex("от партнёра ([A-Za-z0-9_]+)\\.")
    private val TOUR_DESC_COUNTRY_RE = Regex("^(.+?)\\s+в\\s+(.+?)\\s+\\((.+?)\\)\\s+от\\s+(.+)$")

    private val TOKEN_REGEX: Regex = run {
        val keys = (COUNTRIES.keys + CITIES.keys)
            .distinct()
            .sortedByDescending { it.length }
            .joinToString("|") { Regex.escape(it) }
        Regex("(?<![\\p{L}])($keys)(?![\\p{L}])")
    }

    /** Название страны для показа: английские варианты переводятся, русские остаются как есть. */
    fun countryRu(value: String?): String? {
        if (value == null) return null
        val trimmed = value.trim()
        if (trimmed.isEmpty()) return value
        return COUNTRIES[trimmed] ?: trimmed
    }

    /** Название города для показа. */
    fun cityRu(value: String?): String? {
        if (value == null) return null
        val trimmed = value.trim()
        if (trimmed.isEmpty()) return value
        return CITIES[trimmed] ?: trimmed
    }

    fun tourTitleRu(title: String?): String? {
        if (title.isNullOrBlank()) return title
        var result = title.trim()

        // Английский префикс до разделителя " - " / " — ".
        val dashIndex = result.indexOf(" — ").takeIf { it >= 0 }
            ?: result.indexOf(" - ").takeIf { it >= 0 }
        if (dashIndex != null) {
            val rawPrefix = result.substring(0, dashIndex).trim()
            val tail = result.substring(dashIndex + 3).trim()
            val translatedPrefix = translatePrefix(rawPrefix)
            var localizedTail = TOKEN_REGEX.replace(tail) { m -> CITIES[m.value] ?: COUNTRIES[m.value] ?: m.value }
            localizedTail = applyTitleFixes(localizedTail)
            result = if (localizedTail.isBlank()) translatedPrefix else "$translatedPrefix — $localizedTail"
        } else {
            result = translatePrefix(result)
        }
        return applyTitleFixes(result)
    }

    private fun translatePrefix(prefix: String): String {
        TOUR_PREFIXES[prefix]?.let { return it }
        // "Guide Tour 1712586799" -> "Тур с гидом 1712586799"
        for ((en, ru) in TOUR_PREFIXES) {
            if (prefix.startsWith("$en ")) {
                val suffix = prefix.removePrefix(en)
                return "$ru$suffix"
            }
        }
        return prefix
    }

    private fun applyTitleFixes(value: String): String {
        var result = value
        TITLE_FIXES.forEach { (from, to) ->
            if (from != to) result = result.replace(from, to)
        }
        return result
    }

    /**
     * Локализует произвольный текст каталога: описания направлений, туров,
     * ваучеров. Английские названия городов и стран заменяются на русские,
     * служебные шаблоны (регион, доход, население, партнёр) переводятся.
     */
    fun localizeCatalogText(text: String?): String? {
        if (text.isNullOrBlank()) return text
        val trimmed = text.trim()

        // 1. "CITY — город в стране COUNTRY. Регион: ... Уровень дохода: ..."
        CITY_IN_COUNTRY_RE.matchEntire(trimmed)?.let { m ->
            val city = cityRu(m.groupValues[1])
            val country = countryRu(m.groupValues[2])
            val tail = m.groupValues[3]
            val localizedTail = if (tail.isBlank()) "" else translateRegionTail(tail)
            return "$city — город в стране $country.$localizedTail".let(::finalizeText)
        }

        // 2. "Destination in COUNTRY (Continent). Population: N"
        DESTINATION_IN_RE.matchEntire(trimmed)?.let { m ->
            val country = countryRu(m.groupValues[1])
            val continent = CONTINENTS[m.groupValues[2]] ?: m.groupValues[2]
            val population = m.groupValues[3]
            return "Направление $country ($continent). Население: $population"
        }

        // 3. "Удивительное место CITY в стране COUNTRY"
        Regex("^Удивительное место (.+) в стране (.+)$").matchEntire(trimmed)?.let { m ->
            return "Удивительное место ${cityRu(m.groupValues[1])} в стране ${countryRu(m.groupValues[2])}"
        }

        // 4. "Авторский тур в CITY (COUNTRY) от местного гида."
        TOUR_DESC_COUNTRY_RE.matchEntire(trimmed)?.let { m ->
            val city = cityRu(m.groupValues[2])
            val country = countryRu(m.groupValues[3])
            return "${m.groupValues[1]} в $city ($country) от ${m.groupValues[4]}"
        }

        return finalizeText(trimmed)
    }

    private fun translateRegionTail(tail: String): String {
        val m = REGION_INCOME_RE.matchEntire(tail) ?: return tail
        val region = REGIONS[m.groupValues[1]] ?: m.groupValues[1]
        val income = INCOMES[m.groupValues[2]] ?: m.groupValues[2]
        return " Регион: $region. Уровень дохода: $income."
    }

    private fun finalizeText(input: String): String {
        var text = TOKEN_REGEX.replace(input) { m -> CITIES[m.value] ?: COUNTRIES[m.value] ?: m.value }
        text = PARTNER_RE.replace(text) { m ->
            val partner = when (m.groupValues[1]) {
                "excursion_msp_server" -> "экскурсионного партнёра"
                "hotel_msp_server" -> "партнёра по отелям"
                "cruise_msp_server" -> "круизного партнёра"
                else -> "проверенного партнёра"
            }
            "от $partner."
        }
        return applyTitleFixes(text)
    }

    /** Заголовок ваучера: известные тестовые названия + общая локализация. */
    fun voucherTitleRu(title: String?): String? {
        if (title.isNullOrBlank()) return title
        val trimmed = title.trim()
        VOUCHER_TITLES[trimmed]?.let { return it }
        return tourTitleRu(trimmed)
    }

    /** Заголовок тура (алиас с более говорящим именем для UI). */
    fun tourTitle(title: String?): String? = tourTitleRu(title)

    /** Строка «страна · город» без дублирования и с русскими названиями. */
    fun placeLine(country: String?, city: String?): String {
        return listOfNotNull(countryRu(country), cityRu(city))
            .mapNotNull { it?.takeIf(String::isNotBlank) }
            .distinct()
            .joinToString(" · ")
    }
}
