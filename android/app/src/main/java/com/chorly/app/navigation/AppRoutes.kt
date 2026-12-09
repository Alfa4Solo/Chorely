
package com.chorly.app.navigation

object AppRoutes {
    const val SPLASH = "splash"
    const val EMAIL = "email"
    const val CHECK_MAIL = "check_mail"
    const val NAME = "name"
    const val PRIVACY_POLICY = "privacy_policy"
    const val SETTINGS = "settings"

    const val FAMILY_ONBOARDING = "family_onboarding"
    const val CREATE_FAMILY = "create_family"
    const val JOIN_FAMILY = "join_family"
    const val FAMILY_MEMBERS = "family_members"

    // Основные вкладки
    const val TASKS = "tasks"
    const val POINTS = "points"
    const val POINTS_HISTORY = "points_history"
    const val WISHES = "wishes"

    // Экраны желаний
    const val ADD_WISH = "add_wish"
    const val WISH_APPROVAL = "wish_approval"
    const val MY_GOAL = "my_goal"
    const val CHOOSE_GOAL = "choose_goal"
    const val WISH_PURCHASE = "wish_purchase"

    // Профили участников
    const val PROFILE = "profile/{userId}"

    fun profile(userId: Long) = "profile/$userId"

    const val HEALTH = "health"
}
