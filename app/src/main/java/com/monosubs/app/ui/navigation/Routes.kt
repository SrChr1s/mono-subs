package com.monosubs.app.ui.navigation

import kotlinx.serialization.Serializable

@Serializable object Home
@Serializable object Subscriptions
@Serializable object Stats
@Serializable object Settings
@Serializable data class SubscriptionEdit(val id: Long = 0)
@Serializable data class SubscriptionDetail(val id: Long)
