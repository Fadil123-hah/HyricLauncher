package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute

@Serializable
data object SearchRoute

@Serializable
data object LibraryRoute

@Serializable
data object StudiosRoute

@Serializable
data object ProfileRoute

@Serializable
data class ArtistRoute(val artistId: String, val artistName: String)

@Serializable
data class AlbumRoute(val albumId: String, val titleHint: String, val artistHint: String)

@Serializable
data class PlaylistRoute(val playlistId: String)

@Serializable
data object PosterStudioRoute

@Serializable
data object BeatStudioRoute

@Serializable
data object SettingsRoute

@Serializable
data object AuthRoute
