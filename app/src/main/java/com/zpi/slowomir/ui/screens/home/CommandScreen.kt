package com.zpi.slowomir.ui.screens.home

import com.zpi.slowomir.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private data class CommandItem(
    val name: String,
    val description: String,
)

private data class CommandSection(
    val title: String,
    val icon: ImageVector,
    val commands: List<CommandItem>,
)

private val navigationCommands: Map<String, String> = mapOf(
    "Ekran startowy" to "Powrót do głównego ekranu urządzenia.",
    "Wstecz" to "Powrót do poprzedniego widoku.",
    "Ostatnie" to "Otwarcie listy ostatnio używanych aplikacji.",
    "Aplikacje" to "Wyświetlenie listy wszystkich aplikacji.",
    "Otwórz [nazwa aplikacji]" to "Uruchomienie wybranej aplikacji.",
    "Powiadomienia" to "Otwarcie panelu powiadomień systemowych.",
    "Szybkie ustawienia" to "Otwarcie panelu szybkich ustawień.",
    "Zrzut ekranu" to "Wykonanie i zapisanie zrzutu ekranu.",
    "Zablokuj" to "Zablokowanie ekranu urządzenia.",
    "Słowomir" to "Wybudzenie SłowoMIRa.",
    "Wyłącz" to "Przejście SłowoMIRa w stan uśpienia.",
)

private val gestureCommands: Map<String, String> = mapOf(
    "Przewiń w górę" to "Przesunięcie zawartości ekranu do góry.",
    "Przewiń w dół" to "Przesunięcie zawartości ekranu w dół.",
    "Przewiń w lewo" to "Przesunięcie zawartości ekranu w lewo.",
    "Przewiń w prawo" to "Przesunięcie zawartości ekranu w prawo.",
    "Przybliż" to "Powiększenie widoku ekranu.",
    "Oddal" to "Pomniejszenie widoku ekranu.",
)

private val gridCommands: Map<String, String> = mapOf(
    "Pokaż siatkę" to "Wyświetlenie siatki nawigacyjnej na ekranie.",
    "Ukryj siatkę" to "Ukrycie siatki nawigacyjnej z ekranu.",
    "Siatka" to "Przełączenie widoczności siatki nawigacyjnej.",
    "[numer]" to "Zaznaczenie określonego pola siatki.",
    "Podziel" to "Podzielenie wskazanego pola siatki na mniejsze części.",
    "Cofnij podział" to "Połączenie ostatnio podzielonego pola siatki.",
    "Kliknij" to "Naciśnięcie zaznaczonego pola siatki lub numeru.",
    "Przytrzymaj" to "Długie naciśnięcie zaznaczonego pola lub numeru.",
    "Dodaj kolumnę" to "Zwiększenie liczby kolumn w siatce.",
    "Dodaj wiersz" to "Zwiększenie liczby wierszy w siatce.",
    "Usuń kolumnę" to "Zmniejszenie liczby kolumn w siatce.",
    "Usuń wiersz" to "Zmniejszenie liczby wierszy w siatce.",
    "Przywróć siatkę" to "Przywrócenie domyślnego podziału siatki.",
    )

private val labelCommands: Map<String, String> = mapOf(
    "Pokaż etykiety" to "Wyświetlenie etykiet tekstowych na ekranie.",
    "Ukryj etykiety" to "Ukrycie etykiet tekstowych z ekranu.",
    "Etykiety" to "Przełączenie widoczności etykiet.",
    "Kliknij [numer]" to "Naciśnięcie etykiety o podanym numerze.",
    "Przytrzymaj [numer]" to "Długie naciśnięcie etykiety o podanym numerze.",
    "Kliknij [nazwa]" to "Naciśnięcie elementu o podanej nazwie.",
    "Przytrzymaj [nazwa]" to "Długie naciśnięcie elementu o podanej nazwie.",
    )

private val textDictationCommands: Map<String, String> = mapOf(
    "Pisz" to "Rozpoczęcie dyktowania tekstu głosem.",
    "Zatwierdź" to "Zatwierdzenie i wysłanie dyktowanego tekstu.",
    "Anuluj" to "Anulowanie wpisywania tekstu.",
)

private val textEditingCommands: Map<String, String> = mapOf(
    "Edytuj" to "Włączenie trybu edycji tekstu.",
    "Do przodu" to "Przesunięcie kursora o jeden znak w prawo.",
    "Do tyłu" to "Przesunięcie kursora o jeden znak w lewo.",
    "Następne słowo" to "Przesunięcie kursora do następnego słowa.",
    "Poprzednie słowo" to "Przesunięcie kursora do poprzedniego słowa.",
    "Usuń" to "Usunięcie pojedynczego znaku przed kursorem.",
    "Usuń słowo" to "Usunięcie całego poprzedniego słowa.",
    "Kropka" to "Wstawienie kropki w miejscu kursora.",
    "Przecinek" to "Wstawienie przecinka w miejscu kursora.",
    "Znak zapytania" to "Wstawienie znaku zapytania.",
    "Wykrzyknik" to "Wstawienie znaku wykrzyknika.",
    "Zatwierdź" to "Zatwierdzenie i wysłanie dyktowanego tekstu.",
    "Anuluj" to "Anulowanie edycji tekstu.",
)

private val keyboardCommands: Map<String, String> = mapOf(
    "Pokaż klawiaturę" to "Wyświetlenie klawiatury ekranowej.",
    "Schowaj klawiaturę" to "Ukrycie klawiatury ekranowej.",
    "Klawiatura" to "Przełączenie widoczności klawiatury.",
)

private val mediaCommands: Map<String, String> = mapOf(
    "Graj" to "Wznowienie odtwarzania multimediów.",
    "Słowomir" to "Wstrzymanie odtwarzania multimediów.",
    "Następny utwór" to "Przełączenie na następny utwór.",
    "Poprzedni utwór" to "Przełączenie na poprzedni utwór.",
    "Przewiń do przodu" to "Przewinięcie odtwarzanego nagrania w przód.",
    "Przewiń do tyłu" to "Przewinięcie odtwarzanego nagrania w tył.",
    "Głośniej" to "Zwiększenie głośności dźwięku.",
    "Ciszej" to "Zmniejszenie głośności dźwięku.",
)

private val phoneCommands: Map<String, String> = mapOf(
    "Zadzwoń [kontakt]" to "Wykonanie połączenia telefonicznego do kontaktu.",
    "Napisz SMS [kontakt]" to "Utworzenie wiadomości tekstowej do kontaktu.",
    "Odbierz" to "Odebranie przychodzącego połączenia telefonicznego.",
    "Odrzuć" to "Odrzucenie przychodzącego połączenia telefonicznego.",
    "Rozłącz" to "Zakończenie trwającego połączenia telefonicznego.",
    "Głośnomówiący" to "Przełączenie trybu głośnomówiącego podczas rozmowy.",
)

private val macroCommands: Map<String, String> = mapOf(
    "Makro" to "Wyświetlenie listy makr.",
    "Zamknij" to "Ukrycie listy makr.",
    "Makro [numer]" to "Odtworzenie sekwencji komend z wybranego makra.",
    "Nagraj makro" to "Rozpoczęcie nagrywania makra w bieżącej aplikacji i jej sekcji.",
    "Zapisz makro" to "Zakończenie nagrywania i zapisanie makra.",
    "Zatrzymaj makro" to "Przerwanie odtwarzanego właśnie makra.",
    "Usuń ostatnią akcję" to "Usunięcie ostatnio nagranej czynności z makra podczas nagrywania.",
    "Nagraj makro ogólne" to "Rozpoczęcie nagrywania makra niezwiązanego z żadną aplikacją.",
    )

private val predictionCommands: Map<String, String> = mapOf(
    "Tak" to "Potwierdzenie i wykonanie sugerowanej akcji.",
    "Nie" to "Odrzucenie sugerowanej akcji.",
)

private val commandDictionaries: Map<String, Map<String, String>> = mapOf(
    "System" to navigationCommands,
    "Gesty" to gestureCommands,
    "Siatka" to gridCommands,
    "Etykiety" to labelCommands,
    "Dyktowanie tekstu" to textDictationCommands,
    "Edycja tekstu" to textEditingCommands,
    "Klawiatura" to keyboardCommands,
    "Multimedia i dźwięk" to mediaCommands,
    "Połączenia i wiadomości" to phoneCommands,
    "Makra" to macroCommands,
    "Potwierdzenie sugestii akcji" to predictionCommands,
)

private val sectionIcons: Map<String, ImageVector> = mapOf(
    "System" to Icons.Filled.PhoneAndroid,
    "Gesty" to Icons.Filled.TouchApp,
    "Siatka" to Icons.Filled.GridView,
    "Etykiety" to Icons.AutoMirrored.Filled.Label,
    "Dyktowanie tekstu" to Icons.Filled.Mic,
    "Edycja tekstu" to Icons.Filled.Edit,
    "Klawiatura" to Icons.Filled.Keyboard,
    "Multimedia i dźwięk" to Icons.AutoMirrored.Filled.VolumeUp,
    "Połączenia i wiadomości" to Icons.Filled.Phone,
    "Makra" to Icons.Filled.PlayArrow,
    "Potwierdzenie sugestii akcji" to Icons.Filled.CheckCircle,
)

private fun Map<String, String>.toCommandItems(): List<CommandItem> {
    return map { (name, description) ->
        CommandItem(name = name, description = description)
    }
}

private val commandSections: List<CommandSection> = commandDictionaries.map { (sectionTitle, commandsMap) ->
    CommandSection(
        title = sectionTitle,
        icon = sectionIcons[sectionTitle] ?: Icons.AutoMirrored.Rounded.List,
        commands = commandsMap.toCommandItems()
    )
}

@Composable
fun CommandsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    InfoScreenLayout(
        title = stringResource(R.string.commands_title),
        onBack = onBack,
        modifier = modifier,
    ) {
        commandSections.forEachIndexed { sectionIdx, section ->
            if (sectionIdx > 0) {
                Spacer(modifier = Modifier.height(24.dp))
            }
            SectionHeader(
                title = section.title,
                icon = section.icon
            )
            Spacer(modifier = Modifier.height(10.dp))
            SectionCard(commands = section.commands)
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun SectionHeader(
    title: String,
    icon: ImageVector,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    }
}

@Composable
private fun SectionCard(
    commands: List<CommandItem>
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            commands.forEachIndexed { index, command ->
                if (index > 0) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    )
                }
                CommandRow(command = command)
            }
        }
    }
}

@Composable
private fun CommandRow(
    command: CommandItem
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Text(
            text = command.name,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = command.description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
