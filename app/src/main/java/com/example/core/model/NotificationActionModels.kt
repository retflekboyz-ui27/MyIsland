package com.example.core.model

enum class MuteDuration(val millis: Long?) {
  ONE_HOUR(3_600_000L),
  TODAY(null),
  FOREVER(Long.MAX_VALUE),
}

enum class MuteTarget {
  CONVERSATION,
  APP,
}

data class MuteRule(
  val key: String,
  val label: String,
  val target: MuteTarget,
  val expiresAtEpochMs: Long,
)
