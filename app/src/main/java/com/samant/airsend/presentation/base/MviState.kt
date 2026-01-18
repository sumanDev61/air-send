package com.samant.airsend.presentation.base

/**
 * Base interface for MVI UI states
 * All screen states should implement this interface
 */
interface MviState

/**
 * Base interface for MVI Intents (user actions)
 * All screen intents should implement this interface
 */
interface MviIntent

/**
 * Base interface for MVI Effects (one-time events)
 * Effects are used for navigation, showing toasts, dialogs, etc.
 */
interface MviEffect
