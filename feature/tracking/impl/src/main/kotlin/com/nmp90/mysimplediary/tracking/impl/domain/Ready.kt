package com.nmp90.mysimplediary.tracking.impl.domain

/** The nine ready ones. Their names are not stored, so that they follow the language of the app. */
enum class Ready(val id: String, val character: String) {
    Feeling("feeling", "cat"), Sleep("sleep", "sleepy-dog"), Food("food", "bowl"), Energy("energy", "sun"), Movement("movement", "butterfly"), Calm("calm", "cloud"), Water("water", "drop"), Habit("habit", "flower-pot"), Health("health", "heart");
    companion object { /** What a new diary asks about. */ val FIRST = listOf(Feeling, Sleep, Food); fun of(id: String) = entries.firstOrNull { it.id == id } }
}
