package com.tsdc.vinilos.network.dto

data class ArtistDto(
    val id: Int,
    val name: String?,
    val image: String?,
    val description: String?,
    val birthDate: String?,
    val creationDate: String?,
    val albums: List<com.tsdc.vinilos.model.Album> = emptyList()
)
