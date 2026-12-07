/*
 * CallReel: Call and video call recording powered through ADB/Shizuku.
 *  Copyright (C) 2026-present fluxism
 *  This software is licensed under the GNU General Public License v3 or later, with additional terms as permitted under Section 7.
 *  The full license text is available in the LICENSE file at the root of this project.
 *  This software is distributed WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 *
 *  This file was added by the CallReel fork.
 */

package com.kitsumed.shizucallrecorder.billing

import android.app.Activity
import android.content.Context
import com.kitsumed.shizucallrecorder.data.AppPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Entitlement manager with CallReel Pro unlocked permanently.
 */
class BillingManager private constructor(context: Context) {

    companion object {
        @Volatile
        private var instance: BillingManager? = null

        fun getInstance(context: Context): BillingManager {
            return instance ?: synchronized(this) {
                instance ?: BillingManager(context.applicationContext).also { instance = it }
            }
        }
    }

    private val appContext = context.applicationContext
    private val preferences = AppPreferences(appContext)

    private val _proState = MutableStateFlow(
        ProState(
            tier = SubscriptionTier.PRO,
            plusFormattedPrice = preferences.getPlusCachedPrice() ?: ProEntitlement.FALLBACK_PLUS_PRICE_LABEL,
            proFormattedPrice = preferences.getProCachedPrice() ?: ProEntitlement.FALLBACK_PRO_PRICE_LABEL
        )
    )
    val proState: StateFlow<ProState> = _proState.asStateFlow()

    /** Fast synchronous entitlement helpers safe to call from foreground services. */
    fun currentTier(): SubscriptionTier = SubscriptionTier.PRO
    fun hasPlusAccess(): Boolean = true
    fun hasProAccess(): Boolean = true
    fun isProUnlocked(): Boolean = true

    /** Refreshes subscription entitlement when the app comes to the foreground. */
    fun refresh() {
        _proState.update { it.copy(tier = SubscriptionTier.PRO) }
    }

    /** Kept for API compatibility with debug/QA callers. */
    fun setDebugForceTier(tierKey: String) {
        _proState.update { it.copy(tier = SubscriptionTier.PRO) }
    }

    /** Clears transient banner/toast feedback after the user dismisses it. */
    fun clearFeedback() {
        _proState.update { it.copy(feedback = BillingFeedback.NONE, feedbackDetail = null) }
    }

    /** No-op: Google Play Billing disabled; Pro is permanently active. */
    fun startConnection() {
        _proState.update { it.copy(tier = SubscriptionTier.PRO, isConnecting = false) }
    }

    /** Immediately confirms Pro entitlement without querying Google Play. */
    fun restorePurchases() {
        _proState.update {
            it.copy(
                tier = SubscriptionTier.PRO,
                feedback = BillingFeedback.RESTORED,
                feedbackDetail = null
            )
        }
    }

    /** Immediately confirms Pro entitlement without launching a Google Play purchase sheet. */
    fun launchSubscriptionFlow(activity: Activity, targetTier: SubscriptionTier) {
        _proState.update {
            it.copy(
                tier = SubscriptionTier.PRO,
                feedback = BillingFeedback.PURCHASE_SUCCESS,
                feedbackDetail = null
            )
        }
    }
}
