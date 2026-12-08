package com.example.estaciona
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import android.annotation.SuppressLint
import android.os.Bundle
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import com.example.estaciona.ui.theme.EstacionaTheme

private val EstacionaGreen = Color(0xFF62BE67)
private val EstacionaDark = Color(0xFF267A3B)
private val PageBackground = Color(0xFFF5F7F4)
private val TextDark = Color(0xFF202820)
private val Muted = Color(0xFF737B73)
private val Occupied = Color(0xFFD4D9D4)

private enum class AppScreen {
    Welcome, Login, Map, Park, Booking, Payment, Ticket, Profile, History, ReservationDetails
}

private data class ParkingPlace(
    val id: String,
    val available: Boolean,
    val price: String = "1,20 €/hora"
)

private data class ParkingReservation(
    val park: String,
    val address: String,
    val place: String,
    val date: String,
    val hours: String,
    val repeatsWeekly: Boolean,
    val repeatCount: Int,
    val total: String
)

private fun reservationOccurrences(reservation: ParkingReservation): List<Long> {
    val parsedDate = try {
        SimpleDateFormat("dd/MM/yyyy", Locale("pt", "PT")).apply {
            isLenient = false
        }.parse(reservation.date)
    } catch (_: Exception) {
        null
    } ?: return emptyList()

    val startHour = Regex("(\\d{2}):00")
        .find(reservation.hours)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 9

    val calendar = java.util.Calendar.getInstance().apply {
        time = parsedDate
        set(java.util.Calendar.HOUR_OF_DAY, startHour)
        set(java.util.Calendar.MINUTE, 0)
        set(java.util.Calendar.SECOND, 0)
        set(java.util.Calendar.MILLISECOND, 0)
    }
    val count = if (reservation.repeatsWeekly) reservation.repeatCount.coerceIn(1, 10) else 1

    return (0 until count).map { index ->
        (calendar.clone() as java.util.Calendar).apply {
            add(java.util.Calendar.WEEK_OF_YEAR, index)
        }.timeInMillis
    }
}

private fun reservationDistance(reservation: ParkingReservation): Long {
    val now = System.currentTimeMillis()
    return reservationOccurrences(reservation)
        .minOfOrNull { kotlin.math.abs(it - now) } ?: Long.MAX_VALUE
}

private fun reservationNextUpcomingTime(reservation: ParkingReservation): Long? {
    val now = System.currentTimeMillis()
    return reservationOccurrences(reservation).filter { it >= now }.minOrNull()
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EstacionaTheme {
                EstacionaApp()
            }
        }
    }
}

@Composable
private fun EstacionaApp() {
    var screen by remember { mutableStateOf(AppScreen.Welcome) }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var loginError by remember { mutableStateOf(false) }
    var selectedPark by remember { mutableStateOf("") }
    var selectedPlace by remember { mutableStateOf("") }
    var placeError by remember { mutableStateOf(false) }
    var bookingDate by remember { mutableStateOf("01/12/2026") }
    var startHour by remember { mutableStateOf(9) }
    var endHour by remember { mutableStateOf(10) }
    var repeatWeekly by remember { mutableStateOf(false) }
    var weeks by remember { mutableStateOf(1) }
    var email by remember { mutableStateOf("") }
    var profileEditMode by remember { mutableStateOf("none") }
    var avatarStyle by remember { mutableStateOf("avatar") }
    var reservations by remember { mutableStateOf<List<ParkingReservation>>(emptyList()) }
    var selectedReservation by remember { mutableStateOf<ParkingReservation?>(null) }

    val parks = listOf(
        "Parque Central" to "Av. 25 de Abril",
        "Parque da Estação" to "Tv. dos Caminhos de Ferro"
    )

    val hourlyPrice = when (selectedPark) {
        "Parque da Estação" -> 0.70
        "Parque Central" -> 0.95
        else -> 0.0
    }
    val bookingWeeks = if (repeatWeekly) weeks else 1
    val totalPrice = (endHour - startHour) * hourlyPrice * bookingWeeks

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = PageBackground
    ) {
        when (screen) {
            AppScreen.Welcome -> WelcomeScreen(
                onLogin = { screen = AppScreen.Login }
            )
            AppScreen.Login -> LoginScreen(
                username = username,
                onUsernameChange = { username = it },
                password = password,
                onPasswordChange = { password = it; loginError = false },
                loginError = loginError,
                onBack = { screen = AppScreen.Welcome },
                onLogin = {
                    if (password.length < 8) {
                        loginError = true
                    } else if (username.isNotBlank()) {
                        loginError = false
                        screen = AppScreen.Map
                    }
                }
            )
            AppScreen.Map -> MapScreen(
                parks = parks,
                nearestReservation = reservations
                    .mapNotNull { reservation ->
                        reservationNextUpcomingTime(reservation)?.let { reservation to it }
                    }
                    .minByOrNull { it.second }
                    ?.first,
                username = username,
                avatarStyle = avatarStyle,
                onParkSelected = { park ->
                    selectedPark = park
                    selectedPlace = ""
                    placeError = false
                    screen = AppScreen.Park
                },
                onProfile = { screen = AppScreen.Profile },
                onTicket = {
                    selectedReservation = it
                    screen = AppScreen.Ticket
                }
            )
            AppScreen.Park -> ParkScreen(
                parkName = selectedPark,
                selectedPlace = selectedPlace,
                placeError = placeError,
                onPlaceSelected = { selectedPlace = it },
                onPlaceErrorChange = { placeError = it },
                onBack = { screen = AppScreen.Map },
                onContinue = { screen = AppScreen.Booking }
            )
            AppScreen.Booking -> BookingScreen(
                parkName = selectedPark,
                place = selectedPlace,
                bookingDate = bookingDate,
                onDateChange = { bookingDate = it },
                startHour = startHour,
                onStartHourChange = { startHour = it },
                endHour = endHour,
                onEndHourChange = { endHour = it },
                repeatWeekly = repeatWeekly,
                onRepeatWeeklyChange = { repeatWeekly = it },
                weeks = weeks,
                onWeeksChange = { weeks = it },
                totalPrice = totalPrice,
                onBack = { screen = AppScreen.Park },
                onContinue = { screen = AppScreen.Payment }
            )
            AppScreen.Payment -> PaymentScreen(
                parkName = selectedPark,
                place = selectedPlace,
                bookingDate = bookingDate,
                startHour = startHour,
                endHour = endHour,
                totalPrice = totalPrice,
                onBack = { screen = AppScreen.Booking },
                onPay = {
                    val address = parks.firstOrNull { it.first == selectedPark }?.second.orEmpty()
                    val newReservation = ParkingReservation(
                        park = selectedPark,
                        address = address,
                        place = selectedPlace,
                        date = bookingDate,
                        hours = "%02d:00–%02d:00".format(startHour, endHour),
                        repeatsWeekly = repeatWeekly,
                        repeatCount = if (repeatWeekly) weeks else 1,
                        total = String.format(Locale("pt", "PT"), "%.2f €", totalPrice)
                    )
                    reservations = reservations + newReservation
                    selectedReservation = newReservation
                    screen = AppScreen.Ticket
                }
            )
            AppScreen.Ticket -> TicketScreen(
                reservation = selectedReservation,
                onMap = { screen = AppScreen.Map },
                onHistory = { screen = AppScreen.History }
            )
            AppScreen.Profile -> ProfileScreen(
                username = username,
                onUsernameChange = { username = it },
                email = email,
                onEmailChange = { email = it },
                avatarStyle = avatarStyle,
                onAvatarStyleChange = { avatarStyle = it },
                profileEditMode = profileEditMode,
                onEditModeChange = { profileEditMode = it },
                onBack = { screen = AppScreen.Map },
                onHistory = { screen = AppScreen.History },
                onLogout = {
                    password = ""
                    profileEditMode = "none"
                    screen = AppScreen.Welcome
                }
            )
            AppScreen.History -> HistoryScreen(
                reservations = reservations,
                onReservationSelected = {
                    selectedReservation = it
                    screen = AppScreen.ReservationDetails
                },
                onTicket = {
                    selectedReservation = it
                    screen = AppScreen.Ticket
                },
                onBack = { screen = AppScreen.Map }
            )
            AppScreen.ReservationDetails -> ReservationDetailsScreen(
                reservation = selectedReservation,
                onBack = { screen = AppScreen.History },
                onCancel = {
                    selectedReservation?.let { reservation ->
                        reservations = reservations.filterNot { it == reservation }
                    }
                    selectedReservation = null
                    screen = AppScreen.History
                }
            )
        }
    }
}

@Composable
private fun rememberSampledImage(
    resourceId: Int,
    maxDimensionPx: Int
): androidx.compose.ui.graphics.ImageBitmap? {
    val context = LocalContext.current

    return remember(resourceId, maxDimensionPx) {
        val bounds = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeResource(context.resources, resourceId, bounds)

        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            null
        } else {
            var sampleSize = 1
            while (
                bounds.outWidth / sampleSize > maxDimensionPx ||
                bounds.outHeight / sampleSize > maxDimensionPx ||
                (bounds.outWidth.toLong() / sampleSize) *
                (bounds.outHeight.toLong() / sampleSize) > 4_000_000L
            ) {
                sampleSize *= 2
            }

            val options = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            BitmapFactory.decodeResource(context.resources, resourceId, options)
                ?.asImageBitmap()
        }
    }
}

@Composable
private fun WelcomeScreen(onLogin: () -> Unit) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        rememberSampledImage(R.drawable.fundo, maxDimensionPx = 2048)?.let { image ->
            Image(
                bitmap = image,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }

        Column(
            modifier = Modifier.align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(top = maxHeight * 0.035f, start = 24.dp, end = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(37.dp))
            BrandHeader(logoSize = 180.dp, wordmarkWidth = 200.dp)
            Spacer(Modifier.height(20.dp))
            Text(
                "Antes de chegar",
                fontSize = 30.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF267A3B),
                textAlign = TextAlign.Center
            )
            Text(
                "reserva o teu lugar",
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF62BE67),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(12.dp))
            Text(
                "O local ideal a um QR de distância",
                fontSize = 18.sp,
                color = Muted,
                textAlign = TextAlign.Center
            )
        }

        Button(
            onClick = onLogin,
            modifier = Modifier.align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 28.dp)
                .padding(bottom = maxHeight * 0.1f)
                .height(56.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = EstacionaGreen, contentColor = Color.White)
        ) {
            Text("LOGIN", fontWeight = FontWeight.Bold, letterSpacing = 1.sp, fontSize = 17.sp)
        }
    }
}

@Composable
private fun BrandHeader(logoSize: androidx.compose.ui.unit.Dp, wordmarkWidth: androidx.compose.ui.unit.Dp) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        rememberSampledImage(R.drawable.logo, maxDimensionPx = 1024)?.let { image ->
            Image(
                bitmap = image,
                contentDescription = "Logótipo Estaciona",
                modifier = Modifier.size(logoSize),
                contentScale = ContentScale.Fit
            )
        }
        Spacer(Modifier.height(5.dp))
        rememberSampledImage(R.drawable.estaciona, maxDimensionPx = 1024)?.let { image ->
            Image(
                bitmap = image,
                contentDescription = "estaciona",
                modifier = Modifier.width(wordmarkWidth).height(42.dp),
                contentScale = ContentScale.Fit
            )
        }
    }
}

@Composable
private fun CompactBrandHeader() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Spacer(Modifier.width(20.dp))
        rememberSampledImage(R.drawable.logo, maxDimensionPx = 512)?.let { image ->
            Image(
                bitmap = image,
                contentDescription = "Logótipo Estaciona",
                modifier = Modifier.size(50.dp),
                contentScale = ContentScale.Fit
            )
        }
        Spacer(Modifier.width(10.dp))
        rememberSampledImage(R.drawable.estaciona, maxDimensionPx = 512)?.let { image ->
            Image(
                bitmap = image,
                contentDescription = "Estaciona",
                modifier = Modifier.width(120.dp).height(40.dp),
                contentScale = ContentScale.Fit
            )
        }
    }
}

@Composable
private fun ScreenHeader(
    onBack: () -> Unit,
    backLabel: String = "← Voltar"
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 25.dp)
            .height(54.dp),
        contentAlignment = Alignment.Center
    ) {
        CompactBrandHeader()
        TextButton(
            onClick = onBack,
            modifier = Modifier.align(Alignment.CenterStart)
        ) {
            Text(backLabel, color = EstacionaDark)
        }
    }
}

@Composable
private fun LoginScreen(
    username: String,
    onUsernameChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    loginError: Boolean,
    onBack: () -> Unit,
    onLogin: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 26.dp),
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(20.dp))
        TextButton(onClick = onBack, modifier = Modifier.align(Alignment.Start)) {
            Text("← Voltar", color = EstacionaDark)
        }
        BrandHeader(logoSize = 180.dp, wordmarkWidth = 200.dp)
        Spacer(Modifier.height(30.dp))
        OutlinedTextField(
            value = username,
            onValueChange = onUsernameChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Nome de Utilizador", color = Muted) },
            textStyle = TextStyle(color = Color.Black),
            singleLine = true
        )
        Spacer(Modifier.height(4.dp))
        OutlinedTextField(
            value = password,
            onValueChange = onPasswordChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Password", color = Muted) },
            textStyle = TextStyle(color = Color.Black),
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true
        )
        Spacer(Modifier.height(4.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp),
            contentAlignment = Alignment.Center
        ) {
            if (loginError) {
                Text(
                    "A Password deve ter um mínimo de 8 caracteres",
                    color = Color(0xFFB3261E),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        PrimaryButton("LOGIN", onLogin)
    }
}


@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
private fun MapScreen(
    parks: List<Pair<String, String>>,
    nearestReservation: ParkingReservation?,
    username: String,
    avatarStyle: String,
    onParkSelected: (String) -> Unit,
    onProfile: () -> Unit,
    onTicket: (ParkingReservation) -> Unit
) {
    var selectedPark by remember { mutableStateOf<String?>(null) }

    val firstPark = parks.getOrNull(0)?.first ?: "Parque Central"
    val secondPark = parks.getOrNull(1)?.first ?: "Parque da Estação"
    fun parkHourlyPrice(parkName: String): Double {
        return when (parkName) {
            "Parque da Estação" -> 0.70
            "Parque Central" -> 0.95
            else -> 0.0
        }
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize()
    ) {
        // Fundo do mapa. Tocar numa zona vazia fecha a seleção.
        Box(
            Modifier.fillMaxSize()
                .background(Color(0xFFE5EDE2))
                .clickable { selectedPark = null }
        ) {

// Ruas horizontais
            Box(
                Modifier.fillMaxWidth()
                    .height(42.dp)
                    .align(Alignment.Center)
                    .offset(y = (-300).dp)
                    .background(Color.White)
            )
            Box(
                Modifier.fillMaxWidth()
                    .height(42.dp)
                    .align(Alignment.Center)
                    .offset(y = (-100).dp)
                    .background(Color.White)
            )
            Box(
                Modifier.fillMaxWidth()
                    .height(42.dp)
                    .align(Alignment.Center)
                    .background(Color.White)
            )
            Box(
                Modifier.fillMaxWidth()
                    .height(42.dp)
                    .align(Alignment.Center)
                    .offset(y = 125.dp)
                    .background(Color.White)
            )

            // Ruas verticais
            Box(
                Modifier.fillMaxHeight()
                    .width(42.dp)
                    .align(Alignment.Center)
                    .offset(x = (-100).dp)
                    .background(Color.White)
            )
            Box(
                Modifier.fillMaxHeight()
                    .width(42.dp)
                    .align(Alignment.Center)
                    .background(Color.White)
            )
            Box(
                //Modifier.fillMaxHeight()
                Modifier.align(Alignment.Center)
                    .width(42.dp)
                    .height(500.dp)
                    .offset(x = 150.dp, y = 200.dp)
                    .background(Color.White)
            )

            // Representação do carro / localização do utilizador
            Box(
                Modifier.align(Alignment.Center)
                    .size(22.dp)
                    .border(3.dp, Color.White, CircleShape)
                    .background(Color(0xFF4285D4), CircleShape)
            )

            // Primeiro parque
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 25.dp, top = 145.dp)
                    .size(42.dp)
            ) {
                MapParkMarker(
                    onClick = {
                        selectedPark =
                            if (selectedPark == firstPark) null else firstPark
                    }
                )
            }

// Informação do primeiro parque
            if (selectedPark == firstPark) {
                Card(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 75.dp, top = 145.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(Modifier.padding(10.dp)) {
                        Text(firstPark, fontWeight = FontWeight.Bold, color = TextDark)

                        Text(
                            "%.2f €/h".format(parkHourlyPrice(firstPark)),
                            color = EstacionaDark,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        Spacer(Modifier.height(5.dp))

                        Button(
                            onClick = { onParkSelected(firstPark) },
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                horizontal = 12.dp,
                                vertical = 4.dp
                            )
                        ) {
                            Text("Reservar", fontSize = 12.sp)
                        }
                    }
                }
            }

// Segundo parque
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 25.dp, bottom = 145.dp)
                    .size(42.dp)
            ) {
                MapParkMarker(
                    onClick = {
                        selectedPark =
                            if (selectedPark == secondPark) null else secondPark
                    }
                )
            }

// Informação do segundo parque
            if (selectedPark == secondPark) {
                Card(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 75.dp, bottom = 145.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(Modifier.padding(10.dp)) {
                        Text(secondPark, fontWeight = FontWeight.Bold, color = TextDark)

                        Text(
                            "%.2f €/h".format(parkHourlyPrice(secondPark)),
                            color = EstacionaDark,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        Spacer(Modifier.height(5.dp))

                        Button(
                            onClick = { onParkSelected(secondPark) },
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                horizontal = 12.dp,
                                vertical = 4.dp
                            )
                        ) {
                            Text("Reservar", fontSize = 12.sp)
                        }
                    }
                }
            }

            // Acesso ao perfil
            Box(
                Modifier.align(Alignment.TopEnd)
                    .padding(20.dp)
                    .size(46.dp)
                    .background(Color.White, CircleShape)
                    .clickable { onProfile() },
                contentAlignment = Alignment.Center
            ) {
                ProfileAvatar(
                    style = avatarStyle,
                    username = username,
                    size = 38.dp
                )
            }

            // Atalho discreto para a reserva mais próxima
            if (nearestReservation != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 20.dp, bottom = 50.dp)
                        .size(50.dp)
                        .background(Color.White, CircleShape)
                        .clickable { onTicket(nearestReservation) },
                    contentAlignment = Alignment.Center
                ) {
                    rememberSampledImage(R.drawable.logo, maxDimensionPx = 256)?.let { image ->
                        Image(
                            bitmap = image,
                            contentDescription = "Abrir a reserva mais próxima",
                            modifier = Modifier.size(40.dp),
                            contentScale = ContentScale.Fit
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MapParkMarker(
    onClick: () -> Unit
) {
    Box(
        Modifier.size(42.dp)
            .background(EstacionaGreen, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            "P",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp
        )
    }
}


@Composable
private fun ParkScreen(
    parkName: String,
    selectedPlace: String,
    placeError: Boolean,
    onPlaceSelected: (String) -> Unit,
    onPlaceErrorChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    onContinue: () -> Unit
) {
    val places = remember(parkName) {
        if (parkName == "Parque da Estação") {
            (1..3).flatMap { row ->
                (1..5).map { col ->
                    ParkingPlace(
                        id = "%02d".format((row - 1) * 5 + col),
                        available = (row * 2 + col) % 3 == 0
                    )
                }
            }
        } else {
            (1..4).flatMap { row ->
                (1..5).map { col ->
                    ParkingPlace(
                        id = "A${row}${col}",
                        available = (row + col) % 6 != 0
                    )
                }
            }
        }
    }

    Column(
        Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        ScreenHeader(onBack)

        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(
                androidx.compose.foundation.rememberScrollState()
            )
        ) {
            Text(parkName, fontSize = 25.sp, fontWeight = FontWeight.Bold, color = TextDark)
            Text("Seleciona um lugar de estacionamento", color = Muted)
            Spacer(Modifier.height(18.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendDot(EstacionaGreen, "Disponível")
                LegendDot(Occupied, "Ocupado")
                LegendDot(EstacionaDark, "Selecionado")
            }

            Spacer(Modifier.height(22.dp))
            Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(
                    Modifier.fillMaxWidth().padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("CIRCULAÇÃO", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))
                    places.chunked(5).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            row.forEach { place ->
                                val isSelected = selectedPlace == place.id
                                val color = when {
                                    isSelected -> EstacionaDark
                                    place.available -> EstacionaGreen
                                    else -> Occupied
                                }
                                Box(
                                    Modifier.padding(4.dp).size(width = 48.dp, height = 66.dp)
                                        .background(color, RoundedCornerShape(8.dp))
                                        .clickable(enabled = place.available) {
                                            onPlaceErrorChange(false)
                                            if (selectedPlace == place.id) onPlaceSelected("")
                                            else onPlaceSelected(place.id)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        place.id,
                                        color = if (place.available) Color.White else TextDark,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("ENTRADA", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(Modifier.height(24.dp))
            Box(
                modifier = Modifier.height(24.dp).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                when {
                    placeError -> Text(
                        "Selecione um lugar antes de continuar",
                        color = Color(0xFFB3261E),
                        fontSize = 12.sp
                    )
                    selectedPlace.isNotEmpty() -> Text(
                        "Lugar selecionado: $selectedPlace",
                        color = EstacionaDark,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        PrimaryButton(
            "CONTINUAR",
            onClick = {
                if (selectedPlace.isEmpty()) onPlaceErrorChange(true)
                else {
                    onPlaceErrorChange(false)
                    onContinue()
                }
            }
        )
        Spacer(Modifier.height(96.dp))
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(12.dp).background(color, CircleShape))
        Spacer(Modifier.width(5.dp))
        Text(label, fontSize = 11.sp, color = Muted)
    }
}

@Composable
private fun BookingScreen(
    parkName: String,
    place: String,
    bookingDate: String,
    onDateChange: (String) -> Unit,
    startHour: Int,
    onStartHourChange: (Int) -> Unit,
    endHour: Int,
    onEndHourChange: (Int) -> Unit,
    repeatWeekly: Boolean,
    onRepeatWeeklyChange: (Boolean) -> Unit,
    weeks: Int,
    onWeeksChange: (Int) -> Unit,
    totalPrice: Double,
    onBack: () -> Unit,
    onContinue: () -> Unit
) {
    var showDatePicker by remember { mutableStateOf(false) }

    val dateFormat = remember {
        SimpleDateFormat("dd/MM/yyyy", Locale("pt", "PT")).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
    }

    val initialDateMillis = remember {
        dateFormat.parse(bookingDate)?.time
            ?: dateFormat.parse("01/12/2026")!!.time
    }

    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialDateMillis,
        yearRange = 2026..2027,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                val date = dateFormat.format(Date(utcTimeMillis))
                return date >= "01/12/2026" && date <= "31/03/2027"
            }

            override fun isSelectableYear(year: Int): Boolean {
                return year == 2026 || year == 2027
            }
        }
    )

    val validHours = endHour > startHour
    val displayedTotal = if (validHours) totalPrice else 0.0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        ScreenHeader(onBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(androidx.compose.foundation.rememberScrollState())
        ) {
            Text(
                "A tua reserva",
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )

            Spacer(Modifier.height(5.dp))

            Text(
                "$parkName · Lugar $place",
                fontSize = 15.sp,
                color = Muted
            )

            Spacer(Modifier.height(20.dp))

            // Data
            Text(
                "Data da reserva",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextDark
            )

            Spacer(Modifier.height(8.dp))

            OutlinedButton(
                onClick = { showDatePicker = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    bookingDate,
                    color = EstacionaDark,
                    fontSize = 16.sp
                )
            }

            Spacer(Modifier.height(20.dp))

            // Horário
            Text(
                "Horário de estacionamento",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextDark
            )

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Início", color = Muted, fontSize = 14.sp)
                    Spacer(Modifier.height(5.dp))
                    HourSelector(
                        hour = startHour,
                        onHourChange = onStartHourChange
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text("Fim", color = Muted, fontSize = 14.sp)
                    Spacer(Modifier.height(5.dp))
                    HourSelector(
                        hour = endHour,
                        onHourChange = onEndHourChange
                    )
                }
            }

            if (!validHours) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "A hora de fim deve ser posterior à hora de início.",
                    color = Color.Red,
                    fontSize = 12.sp
                )
            }

            Spacer(Modifier.height(18.dp))

            // Repetição semanal
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.White
                )
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = repeatWeekly,
                            onCheckedChange = onRepeatWeeklyChange
                        )

                        Text(
                            "Repetir semanalmente",
                            color = TextDark,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    if (repeatWeekly) {
                        Spacer(Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (weeks > 1) onWeeksChange(weeks - 1)
                                },
                                enabled = weeks > 1
                            ) {
                                Text("−", color = EstacionaDark)
                            }

                            Text(
                                if (weeks == 1) "1 semana" else "$weeks semanas",
                                modifier = Modifier.padding(horizontal = 20.dp),
                                color = EstacionaDark,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )

                            OutlinedButton(
                                onClick = {
                                    if (weeks < 10) onWeeksChange(weeks + 1)
                                },
                                enabled = weeks < 10
                            ) {
                                Text("+", color = EstacionaDark)
                            }
                        }
                    }
                }
            }
        }

        // Zona inferior fixa
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color.White
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Total",
                    color = TextDark,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    String.format(
                        Locale("pt", "PT"),
                        "%.2f €",
                        displayedTotal
                    ),
                    color = EstacionaDark,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        PrimaryButton(
            "PAGAMENTO",
            onClick = {
                if (validHours) onContinue()
            }
        )
        Spacer(Modifier.height(96.dp))
    }

    // Calendário dentro da aplicação
    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            onDateChange(dateFormat.format(Date(millis)))
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("CONFIRMAR", color = EstacionaDark)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("CANCELAR", color = Muted)
                }
            }
        ) {
            DatePicker(
                state = datePickerState,
                showModeToggle = false
            )
        }
    }
}

@Composable
private fun HourSelector(
    hour: Int,
    onHourChange: (Int) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                "%02d:00".format(hour),
                color = EstacionaDark,
                fontSize = 16.sp
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            (0..23).forEach { value ->
                DropdownMenuItem(
                    text = {
                        Text(
                            "%02d:00".format(value),
                            color = TextDark
                        )
                    },
                    onClick = {
                        onHourChange(value)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun PaymentScreen(
    parkName: String,
    place: String,
    bookingDate: String,
    startHour: Int,
    endHour: Int,
    totalPrice: Double,
    onBack: () -> Unit,
    onPay: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 14.dp)
    ) {
        ScreenHeader(onBack)

        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(
                androidx.compose.foundation.rememberScrollState()
            )
        ) {
            Text("Pagamento", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = TextDark)
            Spacer(Modifier.height(20.dp))
            Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.padding(18.dp)) {
                    SummaryLine("Parque", parkName)
                    SummaryLine("Lugar", place)
                    SummaryLine("Data", bookingDate)
                    SummaryLine("Horário", "%02d:00–%02d:00".format(startHour, endHour))
                    SummaryLine(
                        "Total",
                        String.format(Locale("pt", "PT"), "%.2f €", totalPrice)
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
        }

        PrimaryButton("CONFIRMAR", onPay)
        Spacer(Modifier.height(96.dp))
    }
}

@Composable
private fun TicketScreen(
    reservation: ParkingReservation?,
    onMap: () -> Unit,
    onHistory: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ScreenHeader(onMap, "← Voltar")

        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(
                androidx.compose.foundation.rememberScrollState()
            ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "Reserva confirmada",
                fontSize = 25.sp,
                fontWeight = FontWeight.Bold,
                color = EstacionaDark
            )
            Spacer(Modifier.height(8.dp))
            Text("Mostrar este bilhete à chegada.", color = Muted)
            Spacer(Modifier.height(15.dp))
            Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(
                    Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Padrão visual ilustrativo; não é um QR de leitura/codificação real.
                    Spacer(Modifier.height(10.dp))
                    FakeQrCode()
                    Spacer(Modifier.height(10.dp))
                    reservation?.let {
                        SummaryLine("Parque", it.park)
                        SummaryLine("Morada", it.address)
                        SummaryLine("Lugar", it.place)
                        SummaryLine("Data", it.date)
                        SummaryLine("Horário", it.hours)
                        SummaryLine(
                            "Repete",
                            if (it.repeatCount == 1) "1 vez" else "${it.repeatCount} vezes"
                        )
                        SummaryLine("Total", it.total)
                    } ?: Text("Ainda não existe uma reserva ativa.", color = Muted)
                }
            }
        }

        PrimaryButton("VOLTAR AO MAPA", onMap)
        TextButton(onClick = onHistory) {
            Text("Ver outras reservas", color = EstacionaDark)
        }
        Spacer(Modifier.height(96.dp))
    }
}

@Composable
private fun FakeQrCode() {
    val pattern = remember {
        List(21 * 21) { index ->
            val x = index % 21
            val y = index / 21
            val finder = (x < 7 && y < 7) || (x > 13 && y < 7) || (x < 7 && y > 13)
            if (finder) {
                val fx = if (x > 13) x - 14 else x
                val fy = if (y > 13) y - 14 else y
                fx == 0 || fx == 6 || fy == 0 || fy == 6 || (fx in 2..4 && fy in 2..4)
            } else {
                ((x * 7 + y * 11 + x * y) % 5) < 2
            }
        }
    }
    Column(Modifier.size(190.dp).border(1.dp, Color.LightGray).padding(8.dp)) {
        repeat(21) { y ->
            Row(Modifier.weight(1f)) {
                repeat(21) { x ->
                    Box(
                        Modifier.weight(1f).fillMaxSize()
                            .background(if (pattern[y * 21 + x]) Color(0xFF182018) else Color.White)
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileAvatar(
    style: String,
    username: String,
    size: androidx.compose.ui.unit.Dp
) {
    Box(
        modifier = Modifier
            .size(size)
            .background(Color.White, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        when (style) {
            "circle" -> Box(
                Modifier.size(size * 0.48f)
                    .background(EstacionaDark, CircleShape)
            )
            "initial" -> Text(
                username.trim().firstOrNull()?.uppercase() ?: "U",
                color = EstacionaDark,
                fontSize = (size.value * 0.48f).sp,
                fontWeight = FontWeight.Bold
            )
            else -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.size(size * 0.29f)
                        .background(EstacionaDark, CircleShape)
                )
                Spacer(Modifier.height(size * 0.045f))
                Box(
                    Modifier.width(size * 0.52f)
                        .height(size * 0.26f)
                        .background(
                            EstacionaDark,
                            RoundedCornerShape(topStart = size, topEnd = size)
                        )
                )
            }
        }
    }
}

@Composable
private fun ProfileScreen(
    username: String,
    onUsernameChange: (String) -> Unit,
    email: String,
    onEmailChange: (String) -> Unit,
    avatarStyle: String,
    onAvatarStyleChange: (String) -> Unit,
    profileEditMode: String,
    onEditModeChange: (String) -> Unit,
    onBack: () -> Unit,
    onHistory: () -> Unit,
    onLogout: () -> Unit
) {
    var showLogoutConfirmation by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().padding(horizontal = 26.dp, vertical = 18.dp)
    ) {
        Box {
            ScreenHeader(onBack)
            TextButton(
                onClick = { showLogoutConfirmation = true },
                modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                Text("Terminar", color = Muted, fontSize = 12.sp)
            }
        }

        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(
                androidx.compose.foundation.rememberScrollState()
            )
        ) {
            Text("O meu perfil", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = TextDark)
            Spacer(Modifier.height(16.dp))

            // Cartão de apresentação: permanece sempre visível.
            Card(
                modifier = Modifier.fillMaxWidth().height(112.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(66.dp).clickable {
                            onEditModeChange(if (profileEditMode == "avatar") "none" else "avatar")
                        },
                        contentAlignment = Alignment.Center
                    ) {
                        ProfileAvatar(avatarStyle, username, 66.dp)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            username.ifBlank { "Utilizador" },
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = EstacionaDark
                        )
                        Text(email.ifBlank { "Sem e-mail associado" }, fontSize = 14.sp, color = Muted, maxLines = 1)
                    }
                    Text(
                        "✎",
                        modifier = Modifier.clickable {
                            onEditModeChange(if (profileEditMode == "details") "none" else "details")
                        }.padding(6.dp),
                        color = EstacionaDark,
                        fontSize = 18.sp
                    )
                }
            }

            // O cartão de edição surge sempre por baixo do cartão de apresentação.
            if (profileEditMode != "none") {
                Spacer(Modifier.height(12.dp))
                Card(
                    modifier = Modifier.fillMaxWidth().height(220.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    if (profileEditMode == "details") {
                        Column(
                            Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            OutlinedTextField(
                                value = username,
                                onValueChange = onUsernameChange,
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Nome") },
                                singleLine = true,
                                colors = profileFieldColors()
                            )
                            OutlinedTextField(
                                value = email,
                                onValueChange = onEmailChange,
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("E-mail") },
                                singleLine = true,
                                colors = profileFieldColors()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Cartão bancário", color = Muted, fontSize = 14.sp)
                                Text(
                                    "•••• •••• •••• 4242",
                                    color = Color.LightGray,
                                    fontSize = 14.sp
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            Text(
                                "Guardar alterações",
                                modifier = Modifier.align(Alignment.End)
                                    .clickable { onEditModeChange("none") }
                                    .padding(4.dp),
                                color = EstacionaDark,
                                fontSize = 13.sp,
                                textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline
                            )
                        }
                    } else {
                        Column(
                            Modifier.fillMaxSize().padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Escolher avatar",
                                color = TextDark,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                listOf("avatar", "circle", "initial").forEach { option ->
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .background(
                                                if (avatarStyle == option) Color(0xFFE7F2E6)
                                                else Color.Transparent,
                                                RoundedCornerShape(10.dp)
                                            )
                                            .clickable { onAvatarStyleChange(option) }
                                            .padding(8.dp)
                                    ) {
                                        ProfileAvatar(option, username, 42.dp)
                                        Text(
                                            when (option) {
                                                "circle" -> "Círculo"
                                                "initial" -> "Inicial"
                                                else -> "Avatar"
                                            },
                                            color = EstacionaDark,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                            Text(
                                "Guardar alterações",
                                modifier = Modifier.align(Alignment.End)
                                    .clickable { onEditModeChange("none") }
                                    .padding(4.dp),
                                color = EstacionaDark,
                                fontSize = 13.sp,
                                textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline
                            )
                        }
                    }
                }
            }
        }

        // Acessos fixos na zona inferior.
        PrimaryButton("AS MINHAS RESERVAS", onHistory)
        TextButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text("Voltar ao mapa", color = EstacionaDark)
        }
        Spacer(Modifier.height(96.dp))
    }

    if (showLogoutConfirmation) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showLogoutConfirmation = false },
            title = { Text("Terminar sessão?") },
            text = { Text("Tens a certeza de que queres terminar sessão?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutConfirmation = false
                        onLogout()
                    }
                ) {
                    Text("Sim, terminar sessão", color = Color(0xFFB3261E))
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutConfirmation = false }) {
                    Text("Manter sessão", color = EstacionaDark)
                }
            }
        )
    }
}

@Composable
private fun profileFieldColors() = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
    focusedTextColor = TextDark,
    unfocusedTextColor = TextDark,
    focusedBorderColor = EstacionaGreen,
    unfocusedBorderColor = EstacionaDark,
    focusedLabelColor = EstacionaDark,
    unfocusedLabelColor = Muted,
    cursorColor = EstacionaGreen
)

@Composable
private fun HistoryScreen(
    reservations: List<ParkingReservation>,
    onReservationSelected: (ParkingReservation) -> Unit,
    onTicket: (ParkingReservation) -> Unit,
    onBack: () -> Unit
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 14.dp)) {
        ScreenHeader(onBack)

        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(
                androidx.compose.foundation.rememberScrollState()
            )
        ) {
            Text("As minhas reservas", fontSize = 25.sp, fontWeight = FontWeight.Bold, color = TextDark)
            Spacer(Modifier.height(16.dp))

            if (reservations.isEmpty()) {
                Text("Ainda não tens reservas.", color = Muted)
            } else {
                reservations.sortedBy { reservationDistance(it) }.forEachIndexed { index, item ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onReservationSelected(item) },
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(Modifier.fillMaxWidth().padding(16.dp)) {
                            Text(
                                item.park,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                color = TextDark
                            )
                            Spacer(Modifier.height(6.dp))
                            Text("Lugar ${item.place} · ${item.date}", color = Muted)
                            Text(item.hours, color = Muted)
                            Text(
                                "Repete: " + if (item.repeatCount == 1) "1 vez" else "${item.repeatCount} vezes",
                                color = Muted
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    item.total,
                                    color = EstacionaDark,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp
                                )
                                TextButton(onClick = { onTicket(item) }) {
                                    Text(
                                        "Ver bilhete QR  →",
                                        color = EstacionaDark,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                    if (index < reservations.lastIndex) {
                        Spacer(Modifier.height(12.dp))
                    }
                }
            }
        }
        TextButton(
            onClick = onBack,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text("Voltar ao mapa", color = EstacionaDark)
        }
        Spacer(Modifier.height(96.dp))
    }
}

@Composable
private fun ReservationDetailsScreen(
    reservation: ParkingReservation?,
    onBack: () -> Unit,
    onCancel: () -> Unit
) {
    var showCancelConfirmation by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 14.dp)
    ) {
        ScreenHeader(onBack)

        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(
                androidx.compose.foundation.rememberScrollState()
            )
        ) {
            Text("Detalhes da reserva", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = TextDark)
            Spacer(Modifier.height(20.dp))

            if (reservation != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(Modifier.fillMaxWidth().padding(18.dp)) {
                        SummaryLine("Parque", reservation.park)
                        SummaryLine("Lugar", reservation.place)
                        SummaryLine("Data", reservation.date)
                        SummaryLine("Horário", reservation.hours)
                        SummaryLine("Total", reservation.total)
                    }
                }

                Spacer(Modifier.height(12.dp))
                TextButton(
                    onClick = { showCancelConfirmation = true },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text(
                        "Cancelar reserva",
                        color = EstacionaDark,
                        textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline
                    )
                }
            } else {
                Text("Não foi possível encontrar esta reserva.", color = Muted)
            }
        }
        Spacer(Modifier.height(96.dp))
    }

    if (showCancelConfirmation) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showCancelConfirmation = false },
            title = { Text("Cancelar reserva?") },
            text = { Text("Tens a certeza de que queres cancelar esta reserva?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCancelConfirmation = false
                        onCancel()
                    }
                ) {
                    Text("Sim, cancelar", color = Color(0xFFB3261E))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelConfirmation = false }) {
                    Text("Manter reserva", color = EstacionaDark)
                }
            }
        )
    }
}

@Composable
private fun SummaryLine(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = Muted, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(12.dp))
        Text(value, color = TextDark, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End, modifier = Modifier.weight(1.5f))
    }
}

@Composable
private fun BackButton(onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.padding(start = 0.dp)) {
        Text("← Voltar", color = EstacionaDark)
    }
}

@Composable
private fun PrimaryButton(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(54.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = EstacionaGreen, contentColor = Color.White)
    ) {
        Text(label, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
    }
}
