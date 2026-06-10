package com.antiscroll.app.data

data class Quote(val text: String, val category: String)

object QuoteRepository {
    val ALL_QUOTES = listOf(
        Quote("Every second you scroll, your dreams wait.", "Discipline"),
        Quote("Discipline hurts less than regret.", "Discipline"),
        Quote("You were born for more than endless scrolling.", "Purpose"),
        Quote("Your future is watching your habits.", "Habits"),
        Quote("Comfort destroys ambition.", "Discipline"),
        Quote("One day or day one. Decide.", "Action"),
        Quote("Attention is the currency of success.", "Focus"),
        Quote("Weak minds seek distraction. Strong minds seek purpose.", "Mindset"),
        Quote("The life you want is hidden behind the distractions you avoid.", "Focus"),
        Quote("Your goals deserve your focus.", "Goals"),
        Quote("Every swipe costs you something you cannot see.", "Awareness"),
        Quote("The algorithm wants your life. Don't give it.", "Awareness"),
        Quote("Champions don't scroll their mornings away.", "Excellence"),
        Quote("Your mind is a garden. Stop feeding it weeds.", "Mindset"),
        Quote("The scroll never ends. Your time does.", "Time"),
        Quote("Close the app. Open your life.", "Action"),
        Quote("Stop watching others live. Start living.", "Action"),
        Quote("Master your attention and you master your life.", "Focus"),
        Quote("Your potential is infinite. Your distraction is optional.", "Purpose"),
        Quote("Nothing great was ever built by scrolling.", "Excellence"),
        Quote("Boredom is the birthplace of greatness.", "Creativity"),
        Quote("Your brain was built to create, not consume.", "Purpose"),
        Quote("Discipline is choosing what you want most over what you want now.", "Discipline"),
        Quote("A focused hour builds more than a distracted decade.", "Focus"),
        Quote("Today's sacrifice is tomorrow's achievement.", "Discipline"),
        Quote("The present moment is where your life is actually lived.", "Presence"),
        Quote("Every time you resist the urge, you grow stronger.", "Discipline"),
        Quote("Do the hard thing. Everything else will feel easy.", "Discipline"),
        Quote("When you scroll, they win. When you focus, you win.", "Awareness"),
        Quote("Clarity comes from action, not distraction.", "Clarity"),
    )
    fun getRandom(): Quote = ALL_QUOTES.random()
}
