package com.zpi.slowomir.voice.intent

import com.zpi.slowomir.overlay.commands.CommandArgument
import com.zpi.slowomir.overlay.commands.CommandIdentifier
import com.zpi.slowomir.voice.PolishTextNormalizer
import com.zpi.slowomir.voice.VoiceIntent
import javax.inject.Inject

/**
 * Performs an analysis of normalized speech input and transforms it into structurized [com.zpi.slowomir.voice.VoiceIntent]
 * containing command identifier and argument.
 */
class CommandIntentParser @Inject constructor(
    private val normalizer: PolishTextNormalizer
) {

    private val swipeTwoNumbersRegex = Regex(
        pattern = """^(?:przeciągnij|przesuń|wykonaj\s+gest|przesuń\s+palcem)\s+(?:z|od)?\s*(\d+)\s+do\s+(\d+)$""",
        option = RegexOption.IGNORE_CASE
    )

    private val pressNumberRegex = Regex(
        pattern = """^(?:kliknij|naciśnij|dotknij|wybierz\s+i\s+kliknij)\s+(?:pola|pole|numer)?\s*(\d+)$""",
        option = RegexOption.IGNORE_CASE
    )

    private val longPressNumberRegex = Regex(
        pattern = """^(?:naciśnij\s+i\s+przytrzymaj|długo\s+naciśnij|przytrzymaj|wykonaj\s+długie\s+naciśnięcie\s+na)\s+(?:pola|pole|numer)?\s*(\d+)$""",
        option = RegexOption.IGNORE_CASE
    )

    private val divideNumberRegex = Regex(
        pattern = """^(?:podziel|rozdziel)\s+(?:pola|pole|komórkę|numer)?\s*(\d+)$""",
        option = RegexOption.IGNORE_CASE
    )

    private val selectNumberRegex = Regex(
        pattern = """^(?:wybierz\s+pole\s+numer|wybierz\s+pole|wybierz|zaznacz\s+pole|pole)?\s*(\d+)$""",
        option = RegexOption.IGNORE_CASE
    )

    private val labelLongPressTextRegex = Regex(
        pattern = """^(?:naciśnij\s+i\s+przytrzymaj|długo\s+naciśnij|przytrzymaj)\s+(?:(?:na|w|przycisk|etykietę)\s+)?(.+)$""",
        option = RegexOption.IGNORE_CASE
    )

    private val labelPressTextRegex = Regex(
        pattern = """^(?:kliknij|naciśnij|dotknij|stuknij)\s+(?:(?:na|w|przycisk|etykietę)\s+)?(.+)$""",
        option = RegexOption.IGNORE_CASE
    )

    private val openAppRegex = Regex(
        pattern = """^(?:otwórz(?:\s+aplikację)?|uruchom|włącz(?:\s+aplikację)?|przejdź\s+do\s+aplikacji)\s+(.+)""",
        option = RegexOption.IGNORE_CASE
    )

    private val phoneCallRegex = Regex(
        pattern = """^(?:zadzwoń(?:\s+do)?|połącz(?:\s+z)?|wybierz\s+numer(?:\s+do)?|wykonaj\s+połączenie(?:\s+do)?)\s+(.+)""",
        option = RegexOption.IGNORE_CASE
    )

    private val smsWriteRegex = Regex(
        pattern = """^(?:sms(?:\s+do)?|napisz\s+sms(?:\s+do)?|wyślij\s+wiadomość(?:\s+do)?|utwórz\s+sms(?:\s+do)?|napisz\s+wiadomość\s+tekstową(?:\s+do)?|napisz(?:\s+do)?)\s+(.+)""",
        option = RegexOption.IGNORE_CASE
    )

    private val macroPlayRegex = Regex(
        pattern = """^(?:uruchom\s+makro|wykonaj\s+makro|odtwórz\s+makro|włącz\s+makro|makro)\s+(.+)""",
        option = RegexOption.IGNORE_CASE
    )

    private val macroDeleteRegex = Regex(
        pattern = """^(?:usuń|skasuj|wykasuj|kasuj)\s+makro(?:\s+numer)?\s+(\d+)$""",
        option = RegexOption.IGNORE_CASE
    )

    private val macroKeepRegex = Regex(
        pattern = """^zachowaj\s+(?:makro\s+)?(?:numer\s+)?(\d+)$""",
        option = RegexOption.IGNORE_CASE
    )

    private val swipeForceRegex = Regex("""^(.+?)\s+([1-5])$""")


    private val UNIT = """sekund\p{L}*|minut\p{L}*|min|godzin\p{L}*|s"""

    private val skipAmount ="""o\s+(?:(pół)\s+(minuty|godziny)|(\d+)(?:\s+($UNIT))?|(?:jedn\p{L}+\s+)?($UNIT))"""

    private val skipVerb = """(?:przewiń|przeskocz|przesuń\s+odtwarzanie)"""

    private val skipForwardExplicitRegex = Regex(
        """^$skipVerb\s+(?:(?:do|od)\s+przodu|naprzód|w\s+przód)\s+$skipAmount$""",
        RegexOption.IGNORE_CASE
    )

    private val skipBackwardExplicitRegex = Regex(
        """^(?:$skipVerb\s+(?:(?:do|od)\s+tyłu|w\s+tył|wstecz)|cofnij(?:\s+nagranie)?)\s+$skipAmount$""",
        RegexOption.IGNORE_CASE
    )

    private val skipForwardBareRegex = Regex(
        """^(?:(?:do|od)\s+przodu|naprzód|w\s+przód|przód)\s+$skipAmount$""",
        RegexOption.IGNORE_CASE
    )

    private val skipBackwardBareRegex = Regex(
        """^(?:(?:do|od)\s+tyłu|w\s+tył|tył)\s+$skipAmount$""",
        RegexOption.IGNORE_CASE
    )

    /** Converts a [skipAmount] match to seconds, or null if it cannot be read. */
    private fun skipSeconds(match: MatchResult): Int? {
        val g = match.groupValues
        fun multiplier(unit: String) = when {
            unit.startsWith("godz", ignoreCase = true) -> 3600
            unit.startsWith("min", ignoreCase = true) -> 60
            else -> 1
        }
        return when {
            g[1].isNotEmpty() -> if (g[2].startsWith("godz", ignoreCase = true)) 1800 else 30
            g[3].isNotEmpty() -> g[3].toIntOrNull()?.let { it * (if (g[4].isEmpty()) 1 else multiplier(g[4])) }
            g[5].isNotEmpty() -> multiplier(g[5])
            else -> null
        }
    }

    private fun parseSkip(text: String, context: Context): VoiceIntent? {
        val bare = context != Context.TEXT_EDIT
        val candidates = listOf(
            skipForwardExplicitRegex to CommandIdentifier.MEDIA_SKIP_FORWARD,
            skipBackwardExplicitRegex to CommandIdentifier.MEDIA_SKIP_BACKWARD,
        ) + if (bare) listOf(
            skipForwardBareRegex to CommandIdentifier.MEDIA_SKIP_FORWARD,
            skipBackwardBareRegex to CommandIdentifier.MEDIA_SKIP_BACKWARD,
        ) else emptyList()

        for ((regex, id) in candidates) {
            val seconds = regex.find(text)?.let(::skipSeconds)?.takeIf { it > 0 } ?: continue
            return VoiceIntent(id, CommandArgument.Number(seconds), text)
        }
        return null
    }


    enum class Context { DEFAULT, TEXT_EDIT, MEDIA }

    private val contextualPhrases: Map<String, Map<Context, CommandIdentifier>> = buildMap {
        val forward = mapOf(
            Context.TEXT_EDIT to CommandIdentifier.TEXT_CURSOR_FORWARD,
            Context.MEDIA to CommandIdentifier.MEDIA_SKIP_FORWARD,
        )
        val backward = mapOf(
            Context.TEXT_EDIT to CommandIdentifier.TEXT_CURSOR_BACKWARD,
            Context.MEDIA to CommandIdentifier.MEDIA_SKIP_BACKWARD,
        )

        listOf("do przodu", "przód", "w przód", "naprzód", "dalej").forEach { put(it, forward) }
        listOf("do tyłu", "tył", "w tył", "do tyłu").forEach { put(it, backward) }
    }

    fun parse(rawInput: String, context: Context = Context.DEFAULT): VoiceIntent? {
        val text = normalizer.normalize(rawInput)
        if (text.isBlank()) return null

        contextualPhrases[text]?.get(context)?.let { id ->
            return VoiceIntent(id, null, rawInput)
        }

        // 0. Media seek with an amount of seconds
        parseSkip(text, context)?.let { return it.copy(rawText = rawInput) }

        macroDeleteRegex.find(text)?.let { match ->
            match.groupValues[1].toIntOrNull()?.let { num ->
                return VoiceIntent(
                    identifier = CommandIdentifier.MACRO_DELETE,
                    argument = CommandArgument.Number(num),
                    rawText = rawInput
                )
            }
        }

        macroKeepRegex.find(text)?.let { match ->
            match.groupValues[1].toIntOrNull()?.let { num ->
                return VoiceIntent(
                    identifier = CommandIdentifier.MACRO_KEEP,
                    argument = CommandArgument.Number(num),
                    rawText = rawInput
                )
            }
        }

        // 1. Two-number patterns (CELL_SWIPE)
        swipeTwoNumbersRegex.find(text)?.let { match ->
            val num1 = match.groupValues[1].toIntOrNull()
            val num2 = match.groupValues[2].toIntOrNull()
            if (num1 != null && num2 != null) {
                return VoiceIntent(
                    identifier = CommandIdentifier.CELL_SWIPE,
                    argument = CommandArgument.TwoNumbers(num1, num2),
                    rawText = rawInput
                )
            }
        }

        // 2. Single-number patterns
        pressNumberRegex.find(text)?.let { match ->
            match.groupValues[1].toIntOrNull()?.let { num ->
                return VoiceIntent(
                    identifier = CommandIdentifier.CELL_PRESS,
                    argument = CommandArgument.Number(num),
                    rawText = rawInput
                )
            }
        }

        longPressNumberRegex.find(text)?.let { match ->
            match.groupValues[1].toIntOrNull()?.let { num ->
                return VoiceIntent(
                    identifier = CommandIdentifier.CELL_LONG_PRESS,
                    argument = CommandArgument.Number(num),
                    rawText = rawInput
                )
            }
        }


        selectNumberRegex.find(text)?.let { match ->
            match.groupValues[1].toIntOrNull()?.let { num ->
                return VoiceIntent(
                    identifier = CommandIdentifier.CELL_SELECT,
                    argument = CommandArgument.Number(num),
                    rawText = rawInput
                )
            }
        }

        // 3. Zero-argument commands (exact phrase match - must be checked before greedy text argument patterns)
        val noArgIdentifier = when (text) {
            "pokaż siatkę", "wyświetl siatkę", "włącz siatkę", "pokaż podział ekranu", "wyświetl pola" -> CommandIdentifier.GRID_SHOW
            "ukryj siatkę", "schowaj siatkę", "wyłącz siatkę", "usuń siatkę z ekranu", "nie pokazuj siatki" -> CommandIdentifier.GRID_HIDE
            "siatka", "siatkę" -> CommandIdentifier.GRID_TOGGLE
            "etykiety", "numery", "pokaż etykiety", "ukryj etykiety", "pokaż numery", "ukryj numery" -> CommandIdentifier.LABELS_TOGGLE
            "reset siatki", "zresetuj siatkę", "wyczyść podziały siatki", "przywróć siatkę", "zacznij siatkę od nowa", "resetuj siatkę" -> CommandIdentifier.GRID_RESET
            "podziel", "rozdziel" -> CommandIdentifier.CELL_DIVIDE
            "dodaj kolumnę" -> CommandIdentifier.GRID_ADD_COL
            "dodaj wiersz" -> CommandIdentifier.GRID_ADD_ROW
            "usuń kolumnę" -> CommandIdentifier.GRID_SUBTRACT_COL
            "usuń wiersz" -> CommandIdentifier.GRID_SUBTRACT_ROW
            "wyłącz", "wyłącz sterowanie", "uśpij nakładkę", "zatrzymaj sterowanie głosowe", "przejdź w stan uśpienia", "uśpij" -> CommandIdentifier.OVERLAY_STOP
            "słowomirek powstań", "słowomirek obudź się", "słowomirek wstań", "słowomirek aktywuj się", "włącz sterowanie słowomirek", "powstań" -> CommandIdentifier.OVERLAY_START
            "przewiń w górę", "przesuń w górę", "przewijaj w górę", "w górę", "przesuń ekran do góry", "do góry", "przesuń góra", "góra" -> CommandIdentifier.SWIPE_UP
            "przewiń w dół", "przesuń w dół", "przewijaj w dół", "w dół", "przesuń ekran na dół", "do dołu", "przesuń dół", "dół" -> CommandIdentifier.SWIPE_DOWN
            "przewiń w prawo", "przesuń w prawo", "przewijaj w prawo", "w prawo", "przesuń ekran w prawo", "przesuń prawo", "prawo" -> CommandIdentifier.SWIPE_RIGHT
            "przewiń w lewo", "przesuń w lewo", "przewijaj w lewo", "w lewo", "przesuń ekran w lewo", "przesuń lewo", "lewo" -> CommandIdentifier.SWIPE_LEFT
            "przybliżyć", "przybliż", "powiększ", "zwiększ powiększenie", "zbliż widok" -> CommandIdentifier.ZOOM_IN
            "oddalić", "oddal", "pomniejsz", "zmniejsz powiększenie", "oddal widok" -> CommandIdentifier.ZOOM_OUT
            "cofnij", "wróć", "wstecz", "wróć do poprzedniego ekranu", "przejdź wstecz" -> CommandIdentifier.NAVIGATE_BACK
            "ekran startowy", "przejdź na ekran główny", "ekran główny", "wróć do pulpitu", "przejdź do ekranu startowego", "główny ekran" -> CommandIdentifier.NAVIGATE_HOME
            "ostatnie aplikacje", "pokaż ostatnie aplikacje", "otwórz ostatnie aplikacje", "ostatnio używane aplikacje", "pokaż otwarte aplikacje", "ostatnie" -> CommandIdentifier.NAVIGATE_RECENT
            "aplikacje", "lista aplikacji", "pokaż listę aplikacji", "otwórz listę aplikacji", "wszystkie aplikacje", "pokaż wszystkie aplikacje", "otwórz wszystkie aplikacje", "szuflada aplikacji", "biblioteka aplikacji" -> CommandIdentifier.NAVIGATE_APP_LIBRARY
            "powiadomienia", "pokaż powiadomienia", "otwórz powiadomienia", "panel powiadomień", "rozwiń powiadomienia" -> CommandIdentifier.NOTIFICATIONS
            "szybkie ustawienia", "pokaż szybkie ustawienia", "otwórz szybkie ustawienia", "rozwiń szybkie ustawienia", "panel szybkich ustawień" -> CommandIdentifier.QUICK_SETTINGS
            "zablokuj", "zablokuj ekran", "zgaś i zablokuj ekran", "włącz blokadę ekranu", "zamknij ekran" -> CommandIdentifier.LOCK_SCREEN
            "zrzut ekranu", "zrób zrzut ekranu", "zrób screenshota", "zapisz zrzut ekranu", "przechwyć ekran", "screen" -> CommandIdentifier.SCREENSHOT
            "cofnij podział", "wróć do poprzedniego podziału", "usuń ostatni podział", "połącz podzielone pole" -> CommandIdentifier.CELL_UNDIVIDE
            "kliknij", "naciśnij", "dotknij", "wybierz zaznaczone pole", "kliknij zaznaczone", "stuknij" -> CommandIdentifier.CELL_PRESS
            "przytrzymaj", "naciśnij i przytrzymaj", "długo naciśnij", "przytrzymaj zaznaczone pole", "wykonaj długie naciśnięcie" -> CommandIdentifier.CELL_LONG_PRESS
            "pauza", "wstrzymaj", "zatrzymaj odtwarzanie", "zapauzuj", "wstrzymaj odtwarzanie", "zatrzymaj" -> CommandIdentifier.MEDIA_PAUSE
            "kontynuuj", "wznów", "odtwarzaj dalej", "włącz odtwarzanie", "wznów odtwarzanie", "odtwarzaj", "graj" -> CommandIdentifier.MEDIA_PLAY
            "głośniej", "zwiększ głośność", "podgłośnij", "daj głośniej", "podnieś głośność" -> CommandIdentifier.VOLUME_UP
            "ciszej", "zmniejsz głośność", "ścisz", "przycisz", "obniż głośność" -> CommandIdentifier.VOLUME_DOWN
            "przewiń do przodu", "przeskocz do przodu", "przesuń odtwarzanie do przodu", "przewiń nagranie w przód", "przeskocz kilka sekund naprzód" -> CommandIdentifier.MEDIA_SKIP_FORWARD
            "przewiń do tyłu", "przeskocz do tyłu", "przesuń odtwarzanie do tyłu", "przewiń nagranie wstecz", "cofnij nagranie o kilka sekund" -> CommandIdentifier.MEDIA_SKIP_BACKWARD
            "następna piosenka", "następny utwór", "przejdź do następnej piosenki", "włącz następny utwór", "kolejna piosenka" -> CommandIdentifier.MEDIA_NEXT_TRACK
            "poprzednia piosenka", "poprzedni utwór", "przejdź do poprzedniej piosenki", "włącz poprzedni utwór", "wcześniejsza piosenka" -> CommandIdentifier.MEDIA_PREVIOUS_TRACK
            "tak", "potwierdź", "zaakceptuj propozycję", "wykonaj sugerowaną akcję", "potwierdź sugestię", "zgadzam się na propozycję" -> CommandIdentifier.PREDICTION_CONFIRM
            "nie", "odrzuć sugestię", "odrzuć propozycję", "nie wykonuj sugestii", "anuluj sugerowaną akcję", "pomiń sugestię" -> CommandIdentifier.PREDICTION_DISMISS
            "pisz", "dyktuj", "rozpocznij dyktowanie", "wpisz tekst głosem", "zacznij pisać" -> CommandIdentifier.TEXT_ENTER
            "do przodu", "przesuń kursor do przodu", "kursor w prawo", "jeden znak w prawo", "przesuń o znak do przodu" -> CommandIdentifier.TEXT_CURSOR_FORWARD
            "do tyłu", "przesuń kursor do tyłu", "kursor w lewo", "jeden znak w lewo", "przesuń o znak wstecz" -> CommandIdentifier.TEXT_CURSOR_BACKWARD
            "następne słowo", "przejdź do następnego słowa", "kursor o słowo w prawo", "przesuń kursor do kolejnego słowa", "o słowo do przodu", "następny wyraz" -> CommandIdentifier.TEXT_CURSOR_NEXT_WORD
            "poprzednie słowo", "przejdź do poprzedniego słowa", "kursor o słowo w lewo", "przesuń kursor do wcześniejszego słowa", "o słowo do tyłu", "poprzedni wyraz" -> CommandIdentifier.TEXT_CURSOR_PREVIOUS_WORD
            "usuń", "usuń znak", "skasuj znak", "wykasuj literę", "usuń poprzedni znak" -> CommandIdentifier.TEXT_DELETE_CHARACTER
            "usuń słowo", "skasuj słowo", "usuń poprzednie słowo", "wykasuj słowo", "usuń wyraz" -> CommandIdentifier.TEXT_DELETE_WORD
            "zatwierdź", "zatwierdź tekst", "potwierdź wpisany tekst", "zakończ wpisywanie", "zaakceptuj tekst", "wyślij", "zatwierdź i wyślij", "zakończ i wyślij" -> CommandIdentifier.TEXT_CONFIRM
            "anuluj", "anuluj pisanie", "anuluj dyktowanie", "przerwij dyktowanie" -> CommandIdentifier.TEXT_CANCEL
            "edytuj", "edytuj tekst", "tryb edycji", "przejdź do edycji", "włącz edycję" -> CommandIdentifier.TEXT_EDIT
            "kropka", "wstaw kropkę", "dodaj kropkę", "postaw kropkę" -> CommandIdentifier.TEXT_PUNCTUATION_PERIOD
            "przecinek", "wstaw przecinek", "dodaj przecinek", "postaw przecinek" -> CommandIdentifier.TEXT_PUNCTUATION_COMMA
            "znak zapytania", "pytajnik", "wstaw znak zapytania", "dodaj znak zapytania", "wstaw pytajnik", "dodaj pytajnik" -> CommandIdentifier.TEXT_PUNCTUATION_QUESTION
            "wykrzyknik", "znak wykrzyknika", "wstaw wykrzyknik", "dodaj wykrzyknik", "wstaw znak wykrzyknika" -> CommandIdentifier.TEXT_PUNCTUATION_EXCLAMATION
            "schowaj klawiaturę", "ukryj klawiaturę", "zamknij klawiaturę", "wyłącz klawiaturę ekranową", "schowaj klawiaturę ekranową" -> CommandIdentifier.KEYBOARD_HIDE
            "pokaż klawiaturę", "wyświetl klawiaturę", "otwórz klawiaturę", "włącz klawiaturę ekranową", "pokaż klawiaturę ekranową" -> CommandIdentifier.KEYBOARD_SHOW
            "klawiatura", "przełącz klawiaturę" -> CommandIdentifier.KEYBOARD_TOGGLE
            "odbierz", "odbierz telefon", "odbierz połączenie", "przyjmij połączenie", "odbierz rozmowę" -> CommandIdentifier.PHONE_PICK_UP
            "odrzuć", "odrzuć połączenie", "nie odbieraj", "odmów połączenia", "odrzuć rozmowę" -> CommandIdentifier.PHONE_DECLINE
            "rozłącz", "zakończ połączenie", "rozłącz się", "zakończ rozmowę", "odłóż słuchawkę" -> CommandIdentifier.PHONE_END_CALL
            "głośnomówiący", "przełącz tryb głośnomówiący", "przełącz głośnik rozmowy", "włącz lub wyłącz głośnik rozmowy", "zmień tryb głośnomówiący", "włącz głośnomówiący", "wyłącz głośnomówiący", "włącz tryb głośnomówiący", "wyłącz tryb głośnomówiący", "włącz głośnik", "wyłącz głośnik", "przełącz na głośnik", "przełącz na słuchawkę", "przełącz głośnik", "słuchawka" -> CommandIdentifier.PHONE_SPEAKER
            "sms" -> CommandIdentifier.SMS_WRITE
            "nagraj makro", "rozpocznij nagrywanie makra", "zacznij nagrywać makro", "utwórz nowe makro", "zapisuj czynności jako makro" -> CommandIdentifier.MACRO_RECORD
            "zakończ makro", "zakończ nagrywanie makra", "zatrzymaj nagrywanie makra", "zapisz makro", "skończ nagrywać makro" -> CommandIdentifier.MACRO_FINISH
            "zatrzymaj makro", "przerwij makro", "stop makro", "zatrzymaj odtwarzanie makra", "przerwij odtwarzanie makra", "zatrzymaj odtwarzanie makro" -> CommandIdentifier.MACRO_STOP
            "makro", "makra",  "lista makr", "lista makro", "lista makra" , "pokaż makra", "pokaż makro","otwórz listę makr", "wyświetl makra","wyświetl makro"  -> CommandIdentifier.MACRO_SHOW
            "usuń ostatnią akcję", "usuń ostatnią komendę", "usuń ostatnią czynność", "skasuj ostatnią akcję", "skasuj ostatnią komendę", "usuń ostatnie polecenie", "cofnij ostatnią akcję", "cofnij ostatnią komendę" -> CommandIdentifier.MACRO_RECORDING_DELETE_LAST
            "schowaj makra", "schowaj makro", "schowaj listę", "zamknij listę", "zamknij makra" -> CommandIdentifier.MACRO_HIDE
            "wielki szczur potwór" -> CommandIdentifier.NAVIGATE_OPEN_URL

            else -> null
        }

        if (noArgIdentifier != null) {
            return VoiceIntent(
                identifier = noArgIdentifier,
                argument = null,
                rawText = rawInput
            )
        }

        // Tapping a label by the text inside it, e.g. "kliknij ustawienia"
        labelLongPressTextRegex.find(text)?.let { match ->
            return VoiceIntent(CommandIdentifier.LABEL_LONG_PRESS, CommandArgument.Text(match.groupValues[1]), rawInput)
        }
        labelPressTextRegex.find(text)?.let { match ->
            return VoiceIntent(CommandIdentifier.LABEL_PRESS, CommandArgument.Text(match.groupValues[1]), rawInput)
        }

        // Swipe with force, e.g. "w górę 3"
        swipeForceRegex.matchEntire(text)?.let { match ->
            val base = parse(match.groupValues[1])
            val force = match.groupValues[2].toIntOrNull()
            if (base != null && base.identifier in SWIPE_IDENTIFIERS && base.argument == null && force != null) {
                return VoiceIntent(base.identifier, CommandArgument.Number(force), rawInput)
            }
        }

        // Recording that does not start from the current app, e.g. "nagraj makro ogólne"
        if (text.endsWith(" ogólne") && parse(text.removeSuffix(" ogólne"))?.identifier == CommandIdentifier.MACRO_RECORD) {
            return VoiceIntent(CommandIdentifier.MACRO_RECORD, CommandArgument.Text(RECORD_GENERAL), rawInput)
        }

        divideNumberRegex.find(text)?.let { match ->
            match.groupValues[1].toIntOrNull()?.let { num ->
                return VoiceIntent(
                    identifier = CommandIdentifier.CELL_DIVIDE,
                    argument = CommandArgument.Number(num),
                    rawText = rawInput
                )
            }
        }

        // 4. Text argument patterns
        openAppRegex.find(text)?.let { match ->
            val appName = match.groupValues[1].trim()
            if (appName.isNotEmpty()) {
                return VoiceIntent(
                    identifier = CommandIdentifier.NAVIGATE_APP_OPEN,
                    argument = CommandArgument.Text(appName),
                    rawText = rawInput
                )
            }
        }

        phoneCallRegex.find(text)?.let { match ->
            val name = match.groupValues[1].trim()
            if (name.isNotEmpty()) {
                return VoiceIntent(
                    identifier = CommandIdentifier.PHONE_CALL,
                    argument = CommandArgument.Text(name),
                    rawText = rawInput
                )
            }
        }

        smsWriteRegex.find(text)?.let { match ->
            val name = match.groupValues[1].trim()
            if (name.isNotEmpty()) {
                return VoiceIntent(
                    identifier = CommandIdentifier.SMS_WRITE,
                    argument = CommandArgument.Text(name),
                    rawText = rawInput
                )
            }
        }

        macroPlayRegex.find(text)?.let { match ->
            match.groupValues[1].toIntOrNull()?.let { num ->
                return VoiceIntent(
                    identifier = CommandIdentifier.MACRO_PLAY,
                    argument = CommandArgument.Number(num),
                    rawText = rawInput
                )
            }
        }

        return null
    }

    companion object {
        const val RECORD_GENERAL = "ogólne"
        private val SWIPE_IDENTIFIERS = setOf(
            CommandIdentifier.SWIPE_UP,
            CommandIdentifier.SWIPE_DOWN,
            CommandIdentifier.SWIPE_LEFT,
            CommandIdentifier.SWIPE_RIGHT,
        )
    }
}
