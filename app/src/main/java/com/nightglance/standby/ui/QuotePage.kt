package com.nightglance.standby.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

private val Quotes: List<Pair<String, String>> = listOf(
    "The best way to predict the future is to invent it." to "Alan Kay",
    "Simplicity is the ultimate sophistication." to "Leonardo da Vinci",
    "Well done is better than well said." to "Benjamin Franklin",
    "It always seems impossible until it is done." to "Nelson Mandela",
    "The journey of a thousand miles begins with one step." to "Lao Tzu",
    "Whether you think you can or you think you cannot, you are right." to "Henry Ford",
    "The only way to do great work is to love what you do." to "Steve Jobs",
    "In the middle of difficulty lies opportunity." to "Albert Einstein",
    "Happiness depends upon ourselves." to "Aristotle",
    "We suffer more often in imagination than in reality." to "Seneca",
    "Do what you can, with what you have, where you are." to "Theodore Roosevelt",
    "Fall seven times, stand up eight." to "Japanese proverb",
    "A ship in harbour is safe, but that is not what ships are for." to "John A. Shedd",
    "The future belongs to those who believe in their dreams." to "Eleanor Roosevelt",
    "You miss one hundred percent of the shots you do not take." to "Wayne Gretzky",
    "Knowing is not enough; we must apply." to "Johann Wolfgang von Goethe",
    "Small deeds done are better than great deeds planned." to "Peter Marshall",
    "What we think, we become." to "Buddha",
    "To begin, begin." to "William Wordsworth",
    "Courage is grace under pressure." to "Ernest Hemingway",
    "The wound is the place where the light enters you." to "Rumi",
    "Imagination is more important than knowledge." to "Albert Einstein",
    "Quality is not an act, it is a habit." to "Aristotle",
    "The secret of getting ahead is getting started." to "Mark Twain",
    "Very little is needed to make a happy life." to "Marcus Aurelius",
    "Dream big and dare to fail." to "Norman Vaughan",
    "Turn your wounds into wisdom." to "Oprah Winfrey",
    "Life is what happens when you are busy making other plans." to "John Lennon",
    "Nothing will work unless you do." to "Maya Angelou",
    "Action is the foundational key to all success." to "Pablo Picasso",
    "Waste no more time arguing what a good man should be. Be one." to "Marcus Aurelius",
    "Smooth seas do not make skilful sailors." to "African proverb",
    "One day or day one. You decide." to "Unknown",
    "Start where you are. Use what you have. Do what you can." to "Arthur Ashe",
    "Silence is a source of great strength." to "Lao Tzu",
    "Man is what he believes." to "Anton Chekhov",
    "Great things are done by a series of small things brought together." to "Vincent van Gogh",
    "It is never too late to be what you might have been." to "George Eliot",
    "The mind is everything. What you think you become." to "Buddha",
    "Try not to become a person of success, but of value." to "Albert Einstein",
    "Energy and persistence conquer all things." to "Benjamin Franklin",
    "Doubt kills more dreams than failure ever will." to "Suzy Kassem",
    "If you want to lift yourself up, lift up someone else." to "Booker T. Washington",
    "Rivers know this: there is no hurry, we shall get there." to "A. A. Milne",
    "Do not watch the clock. Do what it does. Keep going." to "Sam Levenson",
    "The best time to plant a tree was twenty years ago. The second best time is now." to "Chinese proverb",
    "How we spend our days is how we spend our lives." to "Annie Dillard",
    "A calm sea never made a skilled sailor." to "Old proverb",
    "He who has a why to live can bear almost any how." to "Friedrich Nietzsche",
    "Everything you can imagine is real." to "Pablo Picasso"
)

/** The same quote shows all day and changes with the date. */
private fun quoteForToday(): Pair<String, String> {
    val day = LocalDate.now().dayOfYear
    return Quotes[day % Quotes.size]
}

@Composable
fun QuotePage(modifier: Modifier = Modifier) {
    val tick = rememberTick(60_000L)
    val quote = remember(tick) { quoteForToday() }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("\u201C", color = Palette.Amber.copy(alpha = 0.55f), fontSize = 34.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.Serif)
        Text(
            text = quote.first,
            color = Palette.Text,
            fontSize = 14.sp,
            lineHeight = 21.sp,
            fontStyle = FontStyle.Italic,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp)
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = "\u2014 " + quote.second.uppercase(),
            color = Palette.Teal,
            fontSize = 9.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 2.sp,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text("QUOTE OF THE DAY", color = Palette.Outline, fontSize = 8.sp, letterSpacing = 3.sp)
    }
}
