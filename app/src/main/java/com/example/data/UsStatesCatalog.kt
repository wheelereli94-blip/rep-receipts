package com.example.data

import com.example.data.model.StateMeta

object UsStatesCatalog {

    val allStates: List<StateMeta> = listOf(
        StateMeta("AL", "Alabama", "01", 7, listOf(350..369)),
        StateMeta("AK", "Alaska", "02", 1, listOf(995..999)),
        StateMeta("AZ", "Arizona", "04", 9, listOf(850..865)),
        StateMeta("AR", "Arkansas", "05", 4, listOf(716..729)),
        StateMeta("CA", "California", "06", 52, listOf(900..961)),
        StateMeta("CO", "Colorado", "08", 8, listOf(800..816)),
        StateMeta("CT", "Connecticut", "09", 5, listOf(60..69)),
        StateMeta("DE", "Delaware", "10", 1, listOf(197..199)),
        StateMeta("FL", "Florida", "12", 28, listOf(320..349)),
        StateMeta("GA", "Georgia", "13", 14, listOf(300..319, 398..399)),
        StateMeta("HI", "Hawaii", "15", 2, listOf(967..968)),
        StateMeta("ID", "Idaho", "16", 2, listOf(832..838)),
        StateMeta("IL", "Illinois", "17", 17, listOf(600..629)),
        StateMeta("IN", "Indiana", "18", 9, listOf(460..479)),
        StateMeta("IA", "Iowa", "19", 4, listOf(500..528)),
        StateMeta("KS", "Kansas", "20", 4, listOf(660..679)),
        StateMeta("KY", "Kentucky", "21", 6, listOf(400..427)),
        StateMeta("LA", "Louisiana", "22", 6, listOf(700..714)),
        StateMeta("ME", "Maine", "23", 2, listOf(39..49)),
        StateMeta("MD", "Maryland", "24", 8, listOf(206..219)),
        StateMeta("MA", "Massachusetts", "25", 9, listOf(10..27)),
        StateMeta("MI", "Michigan", "26", 13, listOf(480..499)),
        StateMeta("MN", "Minnesota", "27", 8, listOf(550..567)),
        StateMeta("MS", "Mississippi", "28", 4, listOf(386..397)),
        StateMeta("MO", "Missouri", "29", 8, listOf(630..658)),
        StateMeta("MT", "Montana", "30", 2, listOf(590..599)),
        StateMeta("NE", "Nebraska", "31", 3, listOf(680..693)),
        StateMeta("NV", "Nevada", "32", 4, listOf(889..898)),
        StateMeta("NH", "New Hampshire", "33", 2, listOf(30..38)),
        StateMeta("NJ", "New Jersey", "34", 12, listOf(70..89)),
        StateMeta("NM", "New Mexico", "35", 3, listOf(870..884)),
        StateMeta("NY", "New York", "36", 26, listOf(100..149)),
        StateMeta("NC", "North Carolina", "37", 14, listOf(270..289)),
        StateMeta("ND", "North Dakota", "38", 1, listOf(580..588)),
        StateMeta("OH", "Ohio", "39", 15, listOf(430..459)),
        StateMeta("OK", "Oklahoma", "40", 5, listOf(730..749)),
        StateMeta("OR", "Oregon", "41", 6, listOf(970..979)),
        StateMeta("PA", "Pennsylvania", "42", 17, listOf(150..196)),
        StateMeta("RI", "Rhode Island", "44", 2, listOf(28..29)),
        StateMeta("SC", "South Carolina", "45", 7, listOf(290..299)),
        StateMeta("SD", "South Dakota", "46", 1, listOf(570..577)),
        StateMeta("TN", "Tennessee", "47", 9, listOf(370..385)),
        StateMeta("TX", "Texas", "48", 38, listOf(750..799, 885..885)),
        StateMeta("UT", "Utah", "49", 4, listOf(840..847)),
        StateMeta("VT", "Vermont", "50", 1, listOf(50..59)),
        StateMeta("VA", "Virginia", "51", 11, listOf(201..201, 220..246)),
        StateMeta("WA", "Washington", "53", 10, listOf(980..994)),
        StateMeta("WV", "West Virginia", "54", 2, listOf(247..268)),
        StateMeta("WI", "Wisconsin", "55", 8, listOf(530..549)),
        StateMeta("WY", "Wyoming", "56", 1, listOf(820..831))
    )

    private val byCode = allStates.associateBy { it.code }
    private val byFips = allStates.associateBy { it.fips }

    fun findByCode(code: String): StateMeta? = byCode[code.uppercase()]

    fun findByFips(fips: String): StateMeta? = byFips[fips.padStart(2, '0')]

    fun findByZip(zip5: String): StateMeta? {
        val cleaned = zip5.trim().take(5)
        if (cleaned.length != 5 || !cleaned.all { it.isDigit() }) return null
        val prefix = cleaned.substring(0, 3).toIntOrNull() ?: return null
        return allStates.firstOrNull { state ->
            state.zipPrefixes.any { prefix in it }
        }
    }

    fun estimateDistrictForZip(state: StateMeta, zip5: String): Int {
        return ZipDistrictResolver.resolveFallbackZip(state, zip5).primaryDistrict
    }
}
