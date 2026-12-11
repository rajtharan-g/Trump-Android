package com.r2vstudios.trump.domain.model

private val inviteCodePattern = Regex(
    """(?:/join/|[?&]code=|\bcode:\s*)([A-Z0-9]{4,8})\b""",
    RegexOption.IGNORE_CASE
)
private val roomCodeInputPattern = Regex("[A-Z0-9]{0,8}")

internal fun extractRoomInviteCode(input: String): String {
    val normalized = input.trim().uppercase()
    return inviteCodePattern.find(normalized)?.groupValues?.get(1)
        ?: normalized.takeIf(roomCodeInputPattern::matches).orEmpty()
}
