package com.vodavodochka.osureplayviewer.network.hinamizawa.models

import com.google.gson.annotations.SerializedName
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ReversedBeatmap(
    @SerializedName("accuracy") @SerialName("accuracy") val accuracy: Double? = null,
    @SerializedName("ar") @SerialName("ar") val ar: Double? = null,
    @SerializedName("beatmapset") @SerialName("beatmapset") val beatmapset: Beatmapset? = null,
    @SerializedName("beatmapset_id") @SerialName("beatmapset_id") val beatmapsetId: Long? = null,
    @SerializedName("bpm") @SerialName("bpm") val bpm: Double? = null,
    @SerializedName("checksum") @SerialName("checksum") val checksum: String? = null,
    @SerializedName("convert") @SerialName("convert") val convert: Boolean? = null,
    @SerializedName("count_circles") @SerialName("count_circles") val countCircles: Int? = null,
    @SerializedName("count_sliders") @SerialName("count_sliders") val countSliders: Int? = null,
    @SerializedName("count_spinners") @SerialName("count_spinners") val countSpinners: Int? = null,
    @SerializedName("cs") @SerialName("cs") val cs: Double? = null,
    @SerializedName("current_user_playcount") @SerialName("current_user_playcount") val currentUserPlaycount: Int? = null,
    @SerializedName("deleted_at") @SerialName("deleted_at") val deletedAt: String? = null,
    @SerializedName("difficulty_rating") @SerialName("difficulty_rating") val difficultyRating: Double? = null,
    @SerializedName("drain") @SerialName("drain") val drain: Double? = null,
    @SerializedName("failtimes") @SerialName("failtimes") val failtimes: Failtimes? = null,
    @SerializedName("hit_length") @SerialName("hit_length") val hitLength: Int? = null,
    @SerializedName("id") @SerialName("id") val id: Long? = null,
    @SerializedName("is_scoreable") @SerialName("is_scoreable") val isScoreable: Boolean? = null,
    @SerializedName("last_updated") @SerialName("last_updated") val lastUpdated: String? = null,
    @SerializedName("lazer_only") @SerialName("lazer_only") val lazerOnly: Boolean? = null,
    @SerializedName("max_combo") @SerialName("max_combo") val maxCombo: Int? = null,
    @SerializedName("mode") @SerialName("mode") val mode: String? = null,
    @SerializedName("mode_int") @SerialName("mode_int") val modeInt: Int? = null,
    @SerializedName("owners") @SerialName("owners") val owners: List<BeatmapOwner>? = null,
    @SerializedName("passcount") @SerialName("passcount") val passcount: Int? = null,
    @SerializedName("playcount") @SerialName("playcount") val playcount: Int? = null,
    @SerializedName("ranked") @SerialName("ranked") val ranked: Int? = null,
    @SerializedName("status") @SerialName("status") val status: String? = null,
    @SerializedName("total_length") @SerialName("total_length") val totalLength: Int? = null,
    @SerializedName("url") @SerialName("url") val url: String? = null,
    @SerializedName("user_id") @SerialName("user_id") val userId: Long? = null,
    @SerializedName("version") @SerialName("version") val version: String? = null
)

@Serializable
data class Beatmapset(
    @SerializedName("anime_cover") @SerialName("anime_cover") val animeCover: Boolean? = null,
    @SerializedName("artist") @SerialName("artist") val artist: String? = null,
    @SerializedName("artist_unicode") @SerialName("artist_unicode") val artistUnicode: String? = null,
    @SerializedName("availability") @SerialName("availability") val availability: BeatmapsetAvailability? = null,
    @SerializedName("bpm") @SerialName("bpm") val bpm: Double? = null,
    @SerializedName("can_be_hyped") @SerialName("can_be_hyped") val canBeHyped: Boolean? = null,
    @SerializedName("covers") @SerialName("covers") val covers: BeatmapsetCovers? = null,
    @SerializedName("creator") @SerialName("creator") val creator: String? = null,
    @SerializedName("deleted_at") @SerialName("deleted_at") val deletedAt: String? = null,
    @SerializedName("discussion_enabled") @SerialName("discussion_enabled") val discussionEnabled: Boolean? = null,
    @SerializedName("discussion_locked") @SerialName("discussion_locked") val discussionLocked: Boolean? = null,
    @SerializedName("favourite_count") @SerialName("favourite_count") val favouriteCount: Int? = null,
    @SerializedName("genre_id") @SerialName("genre_id") val genreId: Int? = null,
    @SerializedName("hype") @SerialName("hype") val hype: HypeInfo? = null,
    @SerializedName("id") @SerialName("id") val id: Long? = null,
    @SerializedName("is_scoreable") @SerialName("is_scoreable") val isScoreable: Boolean? = null,
    @SerializedName("language_id") @SerialName("language_id") val languageId: Int? = null,
    @SerializedName("last_updated") @SerialName("last_updated") val lastUpdated: String? = null,
    @SerializedName("legacy_thread_url") @SerialName("legacy_thread_url") val legacyThreadUrl: String? = null,
    @SerializedName("nominations_summary") @SerialName("nominations_summary") val nominationsSummary: NominationsSummary? = null,
    @SerializedName("nsfw") @SerialName("nsfw") val nsfw: Boolean? = null,
    @SerializedName("offset") @SerialName("offset") val offset: Int? = null,
    @SerializedName("play_count") @SerialName("play_count") val playCount: Int? = null,
    @SerializedName("preview_url") @SerialName("preview_url") val previewUrl: String? = null,
    @SerializedName("ranked") @SerialName("ranked") val ranked: Int? = null,
    @SerializedName("ranked_date") @SerialName("ranked_date") val rankedDate: String? = null,
    @SerializedName("rating") @SerialName("rating") val rating: Double? = null,
    @SerializedName("ratings") @SerialName("ratings") val ratings: List<Int>? = null,
    @SerializedName("source") @SerialName("source") val source: String? = null,
    @SerializedName("spotlight") @SerialName("spotlight") val spotlight: Boolean? = null,
    @SerializedName("status") @SerialName("status") val status: String? = null,
    @SerializedName("storyboard") @SerialName("storyboard") val storyboard: Boolean? = null,
    @SerializedName("submitted_date") @SerialName("submitted_date") val submittedDate: String? = null,
    @SerializedName("tags") @SerialName("tags") val tags: String? = null,
    @SerializedName("title") @SerialName("title") val title: String? = null,
    @SerializedName("title_unicode") @SerialName("title_unicode") val titleUnicode: String? = null,
    @SerializedName("track_id") @SerialName("track_id") val trackId: Long? = null,
    @SerializedName("user_id") @SerialName("user_id") val userId: Long? = null,
    @SerializedName("video") @SerialName("video") val video: Boolean? = null
)

@Serializable
data class BeatmapsetAvailability(
    @SerializedName("download_disabled") @SerialName("download_disabled") val downloadDisabled: Boolean? = null,
    @SerializedName("more_information") @SerialName("more_information") val moreInformation: String? = null
)

@Serializable
data class BeatmapsetCovers(
    @SerializedName("card") @SerialName("card") val card: String? = null,
    @SerializedName("card@2x") @SerialName("card@2x") val card2x: String? = null,
    @SerializedName("cover") @SerialName("cover") val cover: String? = null,
    @SerializedName("cover@2x") @SerialName("cover@2x") val cover2x: String? = null,
    @SerializedName("list") @SerialName("list") val list: String? = null,
    @SerializedName("list@2x") @SerialName("list@2x") val list2x: String? = null,
    @SerializedName("slimcover") @SerialName("slimcover") val slimcover: String? = null,
    @SerializedName("slimcover@2x") @SerialName("slimcover@2x") val slimcover2x: String? = null
)

@Serializable
data class HypeInfo(
    @SerializedName("current") @SerialName("current") val current: Int? = null,
    @SerializedName("required") @SerialName("required") val required: Int? = null
)

@Serializable
data class NominationsSummary(
    @SerializedName("current") @SerialName("current") val current: Int? = null,
    @SerializedName("eligible_main_rulesets") @SerialName("eligible_main_rulesets") val eligibleMainRulesets: List<String>? = null,
    @SerializedName("required_meta") @SerialName("required_meta") val requiredMeta: RequiredMeta? = null
)

@Serializable
data class RequiredMeta(
    @SerializedName("main_ruleset") @SerialName("main_ruleset") val mainRuleset: Int? = null,
    @SerializedName("non_main_ruleset") @SerialName("non_main_ruleset") val nonMainRuleset: Int? = null
)

@Serializable
data class Failtimes(
    @SerializedName("exit") @SerialName("exit") val exit: List<Int>? = null,
    @SerializedName("fail") @SerialName("fail") val fail: List<Int>? = null
)

@Serializable
data class BeatmapOwner(
    @SerializedName("id") @SerialName("id") val id: Long? = null,
    @SerializedName("username") @SerialName("username") val username: String? = null
)

@Serializable
data class BeatmapUrl(
    val url: String
)

@Serializable
data class BeatmapDownloadLink(
    @SerialName(value = "download_url")
    val downloadUrl: String
)
