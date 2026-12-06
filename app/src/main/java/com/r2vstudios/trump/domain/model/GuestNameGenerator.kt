package com.r2vstudios.trump.domain.model

import kotlin.random.Random

object GuestNameGenerator {
    private val firstParts = listOf("Lucky", "Velvet", "Royal", "Swift", "Golden", "Clever", "Bold", "Merry")
    private val secondParts = listOf("Fox", "Raven", "Falcon", "Tiger", "Owl", "Ace", "Badger", "Clover")

    fun next(): String = "${firstParts.random()}${secondParts.random()} ${Random.nextInt(100, 1000)}"

    fun forId(id: String): String {
        val seed = id.hashCode().toLong()
        val first = Math.floorMod(seed, firstParts.size.toLong()).toInt()
        val second = Math.floorMod(seed ushr 8, secondParts.size.toLong()).toInt()
        val number = 100 + Math.floorMod(seed ushr 16, 900L).toInt()
        return "${firstParts[first]}${secondParts[second]} $number"
    }
}
