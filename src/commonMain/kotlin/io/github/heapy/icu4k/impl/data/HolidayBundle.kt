// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 1996-2010, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl.data

import io.github.heapy.icu4k.impl.JavaBundleClassResult
import io.github.heapy.icu4k.impl.MapJavaResourceBundle
import io.github.heapy.icu4k.util.Calendar
import io.github.heapy.icu4k.util.EasterHoliday
import io.github.heapy.icu4k.util.HebrewHoliday
import io.github.heapy.icu4k.util.Holiday
import io.github.heapy.icu4k.util.SimpleHoliday
import io.github.heapy.icu4k.util.ULocale
import io.github.heapy.icu4k.util.UResourceBundle

/** ICU 78.3 HolidayBundle class data. Parent selection remains in ResourceBundleWrapper. */
internal object HolidayBundle {
    const val BASE_NAME = "com.ibm.icu.impl.data.HolidayBundle"

    fun forLocale(locale: ULocale): UResourceBundle = UResourceBundle.getBundleInstance(BASE_NAME, locale)

    fun load(name: String): JavaBundleClassResult {
        val values = when (name.removePrefix(BASE_NAME)) {
            "" -> mapOf<String, Any>(
                "" to "",
            )
            "_da" -> mapOf<String, Any>(
                "Armistice Day" to "våbenhvile",
                "Ascension" to "himmelfart",
                "Boxing Day" to "anden juledag",
                "Christmas Eve" to "juleaften",
                "Easter" to "påske",
                "Epiphany" to "helligtrekongersdag",
                "Good Friday" to "langfredag",
                "Halloween" to "allehelgensaften",
                "Maundy Thursday" to "skærtorsdag",
                "Palm Sunday" to "palmesøndag",
                "Pentecost" to "pinse",
                "Shrove Tuesday" to "hvidetirsdag",
            )
            "_da_DK" -> mapOf<String, Any>(
                "holidays" to arrayOf<Holiday>(
                    SimpleHoliday.NEW_YEARS_DAY,
                    SimpleHoliday(Calendar.APRIL, 30, -Calendar.FRIDAY, "General Prayer Day"),
                    SimpleHoliday(Calendar.JUNE, 5, "Constitution Day"), SimpleHoliday.CHRISTMAS_EVE,
                    SimpleHoliday.CHRISTMAS, SimpleHoliday.BOXING_DAY, SimpleHoliday.NEW_YEARS_EVE,
                    EasterHoliday.MAUNDY_THURSDAY, EasterHoliday.GOOD_FRIDAY, EasterHoliday.EASTER_SUNDAY,
                    EasterHoliday.EASTER_MONDAY, EasterHoliday.ASCENSION, EasterHoliday.WHIT_MONDAY,
                ),
            )
            "_de" -> mapOf<String, Any>(
                "All Saints' Day" to "Allerheiligen",
                "All Souls' Day" to "Allerseelen",
                "Armistice Day" to "Waffenstillstandstag",
                "Ascension" to "Christi Himmelfahrt",
                "Ash Wednesday" to "Aschermittwoch",
                "Assumption" to "Mariä Himmelfahrt",
                "Boxing Day" to "2. Weihnachtstag",
                "Carnival" to "Karneval",
                "Christmas" to "Weihnachtstag",
                "Civic Holiday" to "Bürgerfeiertag",
                "Constitution Day" to "Verfassungstag",
                "Corpus Christi" to "Fronleichnam",
                "Day of Prayer and Repentance" to "Buß- und Bettag",
                "Easter Monday" to "Ostermonntag",
                "Easter Sunday" to "Ostersonntag",
                "Epiphany" to "Heilige 3 Könige",
                "Father's Day" to "Vatertag",
                "Flag Day" to "Jahrestag der Nationalflagge",
                "German Unity Day" to "Tag der deutschen Einheit",
                "Good Friday" to "Karfreitag",
                "Halloween" to "Abend vor Allerheiligen",
                "Immaculate Conception" to "Mariä Empfängnis",
                "Independence Day" to "Unabhängigkeitstag",
                "Labor Day" to "Tag der Arbeit",
                "Liberation Day" to "Befreiungstag",
                "Mardi Gras" to "Faschingsdienstag",
                "Maundy Thursday" to "Gründonnerstag",
                "May Day" to "Maifeiertag",
                "Memorial Day" to "Tag des Gedenkens",
                "Mother's Day" to "Muttertag",
                "National Holiday" to "Nationalfeiertag",
                "New Year's Day" to "Neujahr",
                "New Year's Eve" to "Silvesterabend",
                "Palm Sunday" to "Palmsonntag",
                "Pentecost" to "Pfingsten",
                "Presidents' Day" to "Präsidentstag",
                "Remembrance Day" to "Volkstrauertag",
                "Revolution Day" to "Jahrestag der Revolution",
                "Rose Monday" to "Rosenmontag",
                "St. Stephen's Day" to "Stephanitag",
                "Shrove Tuesday" to "Faschingsdienstag",
                "Spring Holiday" to "Tag des Frühlings",
                "Summer Bank Holiday" to "Bankfeiertag",
                "Thanksgiving" to "Dankfest",
                "Unity Day" to "Einheitstag",
                "Veterans' Day" to "Veteranstag",
                "Victory Day" to "Tag der Befreiung",
                "Washington's Birthday" to "Washingtons Geburtstag",
                "Whit Monday" to "Pfingstmontag",
                "Whit Sunday" to "Pfingstsonntag",
            )
            "_de_AT" -> mapOf<String, Any>(
                "holidays" to arrayOf<Holiday>(
                    SimpleHoliday.NEW_YEARS_DAY,
                    SimpleHoliday.EPIPHANY,
                    EasterHoliday.GOOD_FRIDAY,
                    EasterHoliday.EASTER_SUNDAY,
                    EasterHoliday.EASTER_MONDAY,
                    EasterHoliday.ASCENSION,
                    EasterHoliday.WHIT_SUNDAY,
                    EasterHoliday.WHIT_MONDAY,
                    EasterHoliday.CORPUS_CHRISTI,
                    SimpleHoliday.ASSUMPTION,
                    SimpleHoliday.ALL_SAINTS_DAY,
                    SimpleHoliday.IMMACULATE_CONCEPTION,
                    SimpleHoliday.CHRISTMAS,
                    SimpleHoliday.ST_STEPHENS_DAY,
                    SimpleHoliday(Calendar.MAY, 1, 0, "National Holiday"),
                    SimpleHoliday(Calendar.OCTOBER, 31, -Calendar.MONDAY, "National Holiday"),
                ),
                "Christmas" to "Christtag",
                "New Year's Day" to "Neujahrstag",
            )
            "_de_DE" -> mapOf<String, Any>(
                "holidays" to arrayOf<Holiday>(
                    SimpleHoliday.NEW_YEARS_DAY,
                    SimpleHoliday.MAY_DAY,
                    SimpleHoliday(Calendar.JUNE, 15, Calendar.WEDNESDAY, "Memorial Day"),
                    SimpleHoliday(Calendar.OCTOBER, 3, 0, "Unity Day"),
                    SimpleHoliday.ALL_SAINTS_DAY,
                    SimpleHoliday(Calendar.NOVEMBER, 18, 0, "Day of Prayer and Repentance"),
                    SimpleHoliday.CHRISTMAS,
                    SimpleHoliday.BOXING_DAY,
                    EasterHoliday.GOOD_FRIDAY,
                    EasterHoliday.EASTER_SUNDAY,
                    EasterHoliday.EASTER_MONDAY,
                    EasterHoliday.ASCENSION,
                    EasterHoliday.WHIT_SUNDAY,
                    EasterHoliday.WHIT_MONDAY,
                ),
            )
            "_el" -> mapOf<String, Any>(
                "Assumption" to "15 Αύγούστου",
                "Boxing Day" to "Δεύτερη μέρα τών Χριστουγέννων",
                "Christmas" to "Χριστούγεννα",
                "Clean Monday" to "Καθαρή Δευτέρα",
                "Easter Monday" to "Δεύτερη μέρα τού Πάσχα",
                "Epiphany" to "Έπιφάνεια",
                "Good Friday" to "Μεγάλη Παρασκευή",
                "May Day" to "Πρωτομαγιά",
                "New Year's Day" to "Πρωτοχρονιά",
                "Ochi Day" to "28 Όκτωβρίου",
                "Whit Monday" to "Δεύτερη μέρα τού Πεντηκοστή",
            )
            "_el_GR" -> mapOf<String, Any>(
                "holidays" to arrayOf<Holiday>(
                    SimpleHoliday.NEW_YEARS_DAY,
                    SimpleHoliday.EPIPHANY,
                    SimpleHoliday(Calendar.MARCH, 25, 0, "Independence Day"),
                    SimpleHoliday.MAY_DAY,
                    SimpleHoliday.ASSUMPTION,
                    SimpleHoliday(Calendar.OCTOBER, 28, 0, "Ochi Day"),
                    SimpleHoliday.CHRISTMAS,
                    SimpleHoliday.BOXING_DAY,
                    EasterHoliday(-2, true, "Good Friday"),
                    EasterHoliday( 0, true, "Easter Sunday"),
                    EasterHoliday( 1, true, "Easter Monday"),
                    EasterHoliday(50, true, "Whit Monday"),
                ),
            )
            "_en" -> mapOf<String, Any>(
                "" to "",
            )
            "_en_CA" -> mapOf<String, Any>(
                "holidays" to arrayOf<Holiday>(
                    SimpleHoliday.NEW_YEARS_DAY,
                    SimpleHoliday(Calendar.MAY, 19, 0, "Victoria Day"),
                    SimpleHoliday(Calendar.JULY, 1, 0, "Canada Day"),
                    SimpleHoliday(Calendar.AUGUST, 1, Calendar.MONDAY, "Civic Holiday"),
                    SimpleHoliday(Calendar.SEPTEMBER, 1, Calendar.MONDAY, "Labor Day"),
                    SimpleHoliday(Calendar.OCTOBER, 8, Calendar.MONDAY, "Thanksgiving"),
                    SimpleHoliday(Calendar.NOVEMBER, 11, 0, "Remembrance Day"),
                    SimpleHoliday.CHRISTMAS,
                    SimpleHoliday.BOXING_DAY,
                    SimpleHoliday.NEW_YEARS_EVE,
                ),
                "Labor Day" to "Labour Day",
            )
            "_en_GB" -> mapOf<String, Any>(
                "holidays" to arrayOf<Holiday>(
                    SimpleHoliday.NEW_YEARS_DAY,
                    SimpleHoliday.MAY_DAY,
                    SimpleHoliday(Calendar.MAY, 31, -Calendar.MONDAY, "Spring Holiday"),
                    SimpleHoliday(Calendar.AUGUST, 31, -Calendar.MONDAY, "Summer Bank Holiday"),
                    SimpleHoliday.CHRISTMAS,
                    SimpleHoliday.BOXING_DAY,
                    SimpleHoliday(Calendar.DECEMBER, 31, -Calendar.MONDAY, "Christmas Holiday"),
                    EasterHoliday.GOOD_FRIDAY,
                    EasterHoliday.EASTER_SUNDAY,
                    EasterHoliday.EASTER_MONDAY,
                ),
                "Labor Day" to "Labour Day",
            )
            "_en_US" -> mapOf<String, Any>(
                "holidays" to arrayOf<Holiday>(
                    SimpleHoliday.NEW_YEARS_DAY,
                    SimpleHoliday(Calendar.JANUARY, 15, Calendar.MONDAY, "Martin Luther King Day", 1986),
                    SimpleHoliday(Calendar.FEBRUARY, 15, Calendar.MONDAY, "Presidents' Day", 1976),
                    SimpleHoliday(Calendar.FEBRUARY, 22, "Washington's Birthday", 1776, 1975),
                    EasterHoliday.GOOD_FRIDAY,
                    EasterHoliday.EASTER_SUNDAY,
                    SimpleHoliday(Calendar.MAY, 8, Calendar.SUNDAY, "Mother's Day", 1914),
                    SimpleHoliday(Calendar.MAY, 31, -Calendar.MONDAY, "Memorial Day", 1971),
                    SimpleHoliday(Calendar.MAY, 30, "Memorial Day", 1868, 1970),
                    SimpleHoliday(Calendar.JUNE, 15, Calendar.SUNDAY, "Father's Day", 1956),
                    SimpleHoliday(Calendar.JULY, 4, "Independence Day", 1776),
                    SimpleHoliday(Calendar.SEPTEMBER, 1, Calendar.MONDAY, "Labor Day", 1894),
                    SimpleHoliday(Calendar.NOVEMBER, 2, Calendar.TUESDAY, "Election Day"),
                    SimpleHoliday(Calendar.OCTOBER, 8, Calendar.MONDAY, "Columbus Day", 1971),
                    SimpleHoliday(Calendar.OCTOBER, 31, "Halloween"),
                    SimpleHoliday(Calendar.NOVEMBER, 11, "Veterans' Day", 1918),
                    SimpleHoliday(Calendar.NOVEMBER, 22, Calendar.THURSDAY, "Thanksgiving", 1863),
                    SimpleHoliday.CHRISTMAS,
                ),
            )
            "_es" -> mapOf<String, Any>(
                "All Saints' Day" to "Todos los Santos",
                "Armistice Day" to "Día del Armisticio",
                "Ascension" to "Ascensión",
                "Benito Juárez Day" to "Día de la Benito Juárez",
                "Boxing Day" to "Día en que se dan Aguinaldos Navideños",
                "Canada Day" to "Día del Canadá",
                "Christmas Eve" to "Víspera de Navidad",
                "Christmas" to "Navidad",
                "Constitution Day" to "Día de la Constitución",
                "Day of the Dead" to "Día de los Muertos",
                "Easter Sunday" to "Pascua",
                "Easter Monday" to "Pascua Lunes",
                "Epiphany" to "Epifanía",
                "Father's Day" to "Día del Padre",
                "Flag Day" to "Día de la Bandera",
                "Good Friday" to "Viernes Santo",
                "Halloween" to "víspera de Todos los Santos",
                "Independence Day" to "Día de la Independencia",
                "Labor Day" to "Día de Trabajadores",
                "Maundy Thursday" to "Jueves Santo",
                "May Day" to "Primero de Mayo",
                "Memorial Day" to "Día de la Rememoración",
                "Mother's Day" to "Día de la Madre",
                "New Year's Day" to "Año Nuevo",
                "Palm Sunday" to "Domingo de Ramos",
                "Pentecost" to "Pentecostés",
                "Presidents' Day" to "Día de Presidentes",
                "Revolution Day" to "Día de la Revolución",
                "Shrove Tuesday" to "Martes de Carnaval",
                "Thanksgiving" to "Día de Acción de Gracias",
                "Veterans' Day" to "Día de Veteranos",
                "Victoria Day" to "Día de Victoria",
                "Whit Sunday" to "Pentecostés",
            )
            "_es_MX" -> mapOf<String, Any>(
                "holidays" to arrayOf<Holiday>(
                    SimpleHoliday.NEW_YEARS_DAY,
                    SimpleHoliday(Calendar.FEBRUARY, 5, 0, "Constitution Day"),
                    SimpleHoliday(Calendar.MARCH, 21, 0, "Benito Juárez Day"),
                    SimpleHoliday.MAY_DAY,
                    SimpleHoliday(Calendar.MAY, 5, 0, "Cinco de Mayo"),
                    SimpleHoliday(Calendar.JUNE, 1, 0, "Navy Day"),
                    SimpleHoliday(Calendar.SEPTEMBER, 16, 0, "Independence Day"),
                    SimpleHoliday(Calendar.OCTOBER, 12, 0, "Día de la Raza"),
                    SimpleHoliday.ALL_SAINTS_DAY,
                    SimpleHoliday(Calendar.NOVEMBER, 2, 0, "Day of the Dead"),
                    SimpleHoliday(Calendar.NOVEMBER, 20, 0, "Revolution Day"),
                    SimpleHoliday(Calendar.DECEMBER, 12, 0, "Flag Day"),
                    SimpleHoliday.CHRISTMAS,
                ),
            )
            "_fr" -> mapOf<String, Any>(
                "All Saints' Day" to "Toussaint",
                "Armistice Day" to "Jour de l'Armistice",
                "Ascension" to "Ascension",
                "Bastille Day" to "Fête de la Bastille",
                "Benito Juárez Day" to "Fête de Benito Juárez",
                "Boxing Day" to "Lendemain de Noël",
                "Christmas Eve" to "Veille de Noël",
                "Christmas" to "Noël",
                "Easter Monday" to "Pâques lundi",
                "Easter Sunday" to "Pâques",
                "Epiphany" to "l'Épiphanie",
                "Flag Day" to "Fête du Drapeau",
                "Good Friday" to "Vendredi Saint",
                "Halloween" to "Veille de la Toussaint",
                "All Saints' Day" to "Toussaint",
                "Independence Day" to "Fête Indépendance",
                "Maundy Thursday" to "Jeudi Saint",
                "Mother's Day" to "Fête des mères",
                "National Day" to "Fête Nationale",
                "New Year's Day" to "Jour de l'an",
                "Palm Sunday" to "les Rameaux",
                "Pentecost" to "Pentecôte",
                "Shrove Tuesday" to "Mardi Gras",
                "St. Stephen's Day" to "Saint-Étienne",
                "Victoria Day" to "Fête de la Victoria",
                "Victory Day" to "Fête de la Victoire",
            )
            "_fr_CA" -> mapOf<String, Any>(
                "holidays" to arrayOf<Holiday>(
                    SimpleHoliday(Calendar.JANUARY, 1, 0, "New Year's Day"),
                    SimpleHoliday(Calendar.MAY, 19, 0, "Victoria Day"),
                    SimpleHoliday(Calendar.JUNE, 24, 0, "National Day"),
                    SimpleHoliday(Calendar.JULY, 1, 0, "Canada Day"),
                    SimpleHoliday(Calendar.AUGUST, 1, Calendar.MONDAY, "Civic Holiday"),
                    SimpleHoliday(Calendar.SEPTEMBER, 1, Calendar.MONDAY, "Labour Day"),
                    SimpleHoliday(Calendar.OCTOBER, 8, Calendar.MONDAY, "Thanksgiving"),
                    SimpleHoliday(Calendar.NOVEMBER, 11, 0, "Remembrance Day"),
                    SimpleHoliday.CHRISTMAS,
                    SimpleHoliday.BOXING_DAY,
                    SimpleHoliday.NEW_YEARS_EVE,
                    EasterHoliday.GOOD_FRIDAY,
                    EasterHoliday.EASTER_SUNDAY,
                    EasterHoliday.EASTER_MONDAY,
                ),
            )
            "_fr_FR" -> mapOf<String, Any>(
                "holidays" to arrayOf<Holiday>(
                    SimpleHoliday.NEW_YEARS_DAY,
                    SimpleHoliday(Calendar.MAY, 1, 0, "Labor Day"),
                    SimpleHoliday(Calendar.MAY, 8, 0, "Victory Day"),
                    SimpleHoliday(Calendar.JULY, 14, 0, "Bastille Day"),
                    SimpleHoliday.ASSUMPTION,
                    SimpleHoliday.ALL_SAINTS_DAY,
                    SimpleHoliday(Calendar.NOVEMBER, 11, 0, "Armistice Day"),
                    SimpleHoliday.CHRISTMAS,
                    EasterHoliday.EASTER_SUNDAY,
                    EasterHoliday.EASTER_MONDAY,
                    EasterHoliday.ASCENSION,
                    EasterHoliday.WHIT_SUNDAY,
                    EasterHoliday.WHIT_MONDAY,
                ),
            )
            "_it" -> mapOf<String, Any>(
                "All Saints' Day" to "Ognissanti",
                "Armistice Day" to "armistizio",
                "Ascension" to "ascensione",
                "Ash Wednesday" to "mercoledì delle ceneri",
                "Boxing Day" to "Santo Stefano",
                "Christmas" to "natale",
                "Easter Sunday" to "pasqua",
                "Epiphany" to "Epifania",
                "Good Friday" to "venerdì santo",
                "Halloween" to "vigilia di Ognissanti",
                "Maundy Thursday" to "giovedì santo",
                "New Year's Day" to "anno nuovo",
                "Palm Sunday" to "domenica delle palme",
                "Pentecost" to "di Pentecoste",
                "Shrove Tuesday" to "martedi grasso",
                "St. Stephen's Day" to "Santo Stefano",
                "Thanksgiving" to "Giorno del Ringraziamento",
            )
            "_it_IT" -> mapOf<String, Any>(
                "holidays" to arrayOf<Holiday>(
                    SimpleHoliday.NEW_YEARS_DAY,
                    SimpleHoliday.EPIPHANY,
                    SimpleHoliday(Calendar.APRIL, 1, 0, "Liberation Day"),
                    SimpleHoliday(Calendar.MAY, 1, 0, "Labor Day"),
                    SimpleHoliday.ASSUMPTION,
                    SimpleHoliday.ALL_SAINTS_DAY,
                    SimpleHoliday.IMMACULATE_CONCEPTION,
                    SimpleHoliday.CHRISTMAS,
                    SimpleHoliday(Calendar.DECEMBER, 26, 0, "St. Stephens Day"),
                    SimpleHoliday.NEW_YEARS_EVE,
                    EasterHoliday.EASTER_SUNDAY,
                    EasterHoliday.EASTER_MONDAY,
                ),
            )
            "_iw" -> mapOf<String, Any>(
                "" to "",
            )
            "_iw_IL" -> mapOf<String, Any>(
                "holidays" to arrayOf<Holiday>(
                    HebrewHoliday.ROSH_HASHANAH,
                    HebrewHoliday.YOM_KIPPUR,
                    HebrewHoliday.HANUKKAH,
                    HebrewHoliday.PURIM,
                    HebrewHoliday.PASSOVER,
                    HebrewHoliday.SHAVUOT,
                    HebrewHoliday.SELIHOT,
                ),
            )
            "_ja_JP" -> mapOf<String, Any>(
                "holidays" to arrayOf<Holiday>(
                    SimpleHoliday(Calendar.FEBRUARY, 11, 0, "National Foundation Day"),
                ),
            )
            else -> return JavaBundleClassResult.LoadProperties
        }
        return JavaBundleClassResult.Found(MapJavaResourceBundle(values, name))
    }
}
