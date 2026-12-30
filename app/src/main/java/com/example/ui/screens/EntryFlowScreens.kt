package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.auth.onGoogleSignInClicked
import com.example.data.AngolaLocations
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    var visible by remember { mutableStateOf(false) }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 550),
        label = "splashAlpha"
    )
    LaunchedEffect(Unit) {
        visible = true
        delay(1200)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .alpha(alpha)
                .padding(horizontal = 32.dp)
                .offset(y = (-40).dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TeuGostoBrandMark(size = 112.dp)
            Spacer(Modifier.height(20.dp))
            Text(
                text = "Beleza Domicílio",
                style = MaterialTheme.typography.displaySmall.copy(fontSize = 32.sp),
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "O teu estilo, a tua escolha.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Bottom curved burgundy and gold wave matching brand mockup
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .align(Alignment.BottomCenter)
        ) {
            val w = size.width
            val h = size.height
            val goldPath = Path().apply {
                moveTo(0f, h * 0.25f)
                cubicTo(w * 0.35f, h * 0.05f, w * 0.55f, h * 0.65f, w, h * 0.48f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(goldPath, color = TgGold)

            val burgundyPath = Path().apply {
                moveTo(0f, h * 0.42f)
                cubicTo(w * 0.32f, h * 0.72f, w * 0.68f, h * 0.22f, w, h * 0.45f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(burgundyPath, color = TgBurgundyDark)
        }
    }
}

private data class OnboardingPage(
    val imageKey: String,
    val title: String,
    val subtitle: String
)

@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val pages = remember {
        listOf(
            OnboardingPage(
                imageKey = "drawable:img_onboarding_beauty",
                title = "Descobre profissionais de beleza",
                subtitle = "Manicure, Pedicure, Barbearia e Cabeleireira num só lugar."
            ),
            OnboardingPage(
                imageKey = "drawable:img_work_manicure",
                title = "Conhece os trabalhos realizados",
                subtitle = "Explora fotografias reais de portfólios e avalia o estilo de cada profissional."
            ),
            OnboardingPage(
                imageKey = "drawable:img_work_hair",
                title = "Marca serviços facilmente",
                subtitle = "Consulta horários disponíveis, preços em Kz e acompanha cada marcação."
            )
        )
    }
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { index ->
            val page = pages[index]
            Box(modifier = Modifier.fillMaxSize()) {
                BundleImage(
                    source = page.imageKey,
                    contentDescription = page.title,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.25f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.82f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 148.dp)
                ) {
                    Text(
                        text = page.title,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 27.sp,
                            lineHeight = 33.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = TgWhite
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = page.subtitle,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TgWhite.copy(alpha = 0.88f)
                    )
                }
            }
        }

        // Skip button
        TextButton(
            onClick = onFinish,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .heightIn(min = 48.dp)
                .testTag("onboarding_skip_button")
        ) {
            Text(
                text = "Pular",
                style = MaterialTheme.typography.labelLarge,
                color = TgWhite
            )
        }

        // Pager dots & action button
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(pages.size) { index ->
                    val selected = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .width(if (selected) 24.dp else 8.dp)
                            .clip(CircleShape)
                            .background(if (selected) TgWhite else TgWhite.copy(alpha = 0.45f))
                    )
                }
            }
            val isLast = pagerState.currentPage == pages.lastIndex
            PrimaryButton(
                text = if (isLast) "Começar" else "Continuar",
                onClick = {
                    if (isLast) {
                        onFinish()
                    } else {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    }
                },
                testTag = "onboarding_continue_button",
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Subtle top-left curved brand accent matching mockup
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
                .align(Alignment.TopCenter)
        ) {
            val w = size.width
            val h = size.height
            val goldPath = Path().apply {
                moveTo(0f, 0f)
                lineTo(w * 0.58f, 0f)
                quadraticTo(w * 0.25f, h * 0.42f, 0f, h * 0.92f)
                close()
            }
            drawPath(goldPath, color = TgGold)

            val redPath = Path().apply {
                moveTo(0f, 0f)
                lineTo(w * 0.48f, 0f)
                quadraticTo(w * 0.20f, h * 0.34f, 0f, h * 0.72f)
                close()
            }
            drawPath(redPath, color = TgBurgundyDark)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(64.dp))
            TeuGostoBrandMark(size = 84.dp)
            Spacer(Modifier.height(16.dp))
            Text(
                text = "Beleza Domicílio",
                style = MaterialTheme.typography.displaySmall.copy(fontSize = 28.sp),
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "O teu estilo, a tua escolha.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(Modifier.height(32.dp))
            Text(
                text = "Bem-vindo ao Beleza Domicílio",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Descobre profissionais de beleza em Angola ou divulga o teu trabalho com facilidade.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(28.dp))

            // Primary Google Sign-In card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    val feedback = LocalAppFeedback.current
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Acesso rápido e seguro",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "Utiliza a tua conta Google para entrar como cliente ou profissional e proteger as tuas marcações.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (!errorMessage.isNullOrBlank()) {
                        Surface(
                            color = TgErrorSoft,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMessage ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = TgError,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    GoogleSignInButton(
                        text = "Entrar com Google",
                        loading = isLoading,
                        onClick = {
                            errorMessage = null
                            isLoading = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isLoading = false
                                    feedback.success()
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    feedback.error()
                                    errorMessage = msg
                                },
                                scope = scope,
                                onAuthCancelled = { isLoading = false }
                            )
                        },
                        testTag = "google_sign_in_button",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // 4 Official categories summary row
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp, horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    AuthFeatureItem(Icons.Outlined.AutoAwesome, "Manicure")
                    AuthFeatureItem(Icons.Outlined.Spa, "Pedicure")
                    AuthFeatureItem(Icons.Outlined.ContentCut, "Barbearia")
                    AuthFeatureItem(Icons.Outlined.FaceRetouchingNatural, "Cabeleireira")
                }
            }

            Spacer(Modifier.height(24.dp))
            Text(
                text = "Ao entrar, aceitas os Termos de Utilização e a Política de Privacidade do Beleza Domicílio.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun AuthFeatureItem(icon: ImageVector, label: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun AccountSetupScreen(
    initialName: String,
    isBusy: Boolean,
    onComplete: (role: String, fullName: String, phone: String, province: String, municipality: String, neighborhood: String) -> Unit
) {
    var step by remember { mutableIntStateOf(0) }
    var selectedRole by remember { mutableStateOf("client") }
    var fullName by remember { mutableStateOf(initialName) }
    var phone by remember { mutableStateOf("") }
    var province by remember { mutableStateOf("Luanda") }
    var municipality by remember { mutableStateOf("Luanda") }
    var neighborhood by remember { mutableStateOf("") }
    var acceptedTerms by remember { mutableStateOf(true) }
    var provinceMenuOpen by remember { mutableStateOf(false) }
    var muniMenuOpen by remember { mutableStateOf(false) }

    val municipalities = AngolaLocations.provinces[province] ?: listOf("Luanda")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        CompactTopBar(
            title = if (step == 0) "Tipo de conta" else "Configurar perfil",
            onBack = if (step == 1) ({ step = 0 }) else null
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (step == 0) {
                Text(
                    text = "Como pretendes usar o Beleza Domicílio?",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Podes alterar ou expandir a tua conta mais tarde nas definições.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))

                RoleChoiceCard(
                    title = "Sou Cliente",
                    subtitle = "Quero encontrar profissionais de beleza, explorar trabalhos e marcar serviços.",
                    icon = Icons.Outlined.Search,
                    selected = selectedRole == "client",
                    onClick = { selectedRole = "client" },
                    testTag = "role_client_card"
                )
                RoleChoiceCard(
                    title = "Sou Profissional / Salão",
                    subtitle = "Quero divulgar os meus trabalhos, gerir serviços e receber marcações de clientes.",
                    icon = Icons.Outlined.Storefront,
                    selected = selectedRole == "professional",
                    onClick = { selectedRole = "professional" },
                    testTag = "role_pro_card"
                )
            } else {
                Text(
                    text = "Dados iniciais",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TgTextPrimary
                )
                Text(
                    text = "Preenche os teus dados básicos para personalizar a experiência em Angola.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TgTextSecondary
                )

                TgTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = "Nome completo",
                    leadingIcon = Icons.Outlined.Person,
                    testTag = "setup_name_input"
                )
                TgTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = "Telefone (opcional)",
                    placeholder = "Ex: +244 923 000 000",
                    leadingIcon = Icons.Outlined.Phone,
                    testTag = "setup_phone_input"
                )

                // Province dropdown
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = province,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Província") },
                        trailingIcon = { Icon(Icons.Outlined.ArrowDropDown, null) },
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = TgBurgundy,
                            unfocusedBorderColor = TgBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { provinceMenuOpen = true }
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable { provinceMenuOpen = true }
                    )
                    DropdownMenu(
                        expanded = provinceMenuOpen,
                        onDismissRequest = { provinceMenuOpen = false }
                    ) {
                        AngolaLocations.provinces.keys.forEach { p ->
                            DropdownMenuItem(
                                text = { Text(p) },
                                onClick = {
                                    province = p
                                    municipality = AngolaLocations.provinces[p]?.firstOrNull().orEmpty()
                                    provinceMenuOpen = false
                                }
                            )
                        }
                    }
                }

                // Municipality dropdown
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = municipality,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Município") },
                        trailingIcon = { Icon(Icons.Outlined.ArrowDropDown, null) },
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = TgBurgundy,
                            unfocusedBorderColor = TgBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable { muniMenuOpen = true }
                    )
                    DropdownMenu(
                        expanded = muniMenuOpen,
                        onDismissRequest = { muniMenuOpen = false }
                    ) {
                        municipalities.forEach { m ->
                            DropdownMenuItem(
                                text = { Text(m) },
                                onClick = {
                                    municipality = m
                                    muniMenuOpen = false
                                }
                            )
                        }
                    }
                }

                TgTextField(
                    value = neighborhood,
                    onValueChange = { neighborhood = it },
                    label = "Bairro (opcional)",
                    leadingIcon = Icons.Outlined.LocationOn,
                    testTag = "setup_neighborhood_input"
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clickable { acceptedTerms = !acceptedTerms }
                ) {
                    Checkbox(
                        checked = acceptedTerms,
                        onCheckedChange = { acceptedTerms = it },
                        colors = CheckboxDefaults.colors(checkedColor = TgBurgundy)
                    )
                    Text(
                        text = "Aceito os Termos de Utilização e a Política de Privacidade.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TgTextPrimary
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            if (step == 0) {
                PrimaryButton(
                    text = "Continuar",
                    onClick = { step = 1 },
                    testTag = "setup_next_button",
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                PrimaryButton(
                    text = "Concluir registo",
                    loading = isBusy,
                    enabled = fullName.trim().length >= 2 && acceptedTerms,
                    onClick = {
                        onComplete(selectedRole, fullName, phone, province, municipality, neighborhood)
                    },
                    testTag = "setup_finish_button",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun RoleChoiceCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) TgBurgundySoft else TgWhite,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) TgBurgundy else TgBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) TgBurgundy else TgBackgroundAlt),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) TgWhite else TgBurgundy,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = TgTextPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TgTextSecondary)
            }
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .border(2.dp, if (selected) TgBurgundy else TgBorder, CircleShape)
                    .background(if (selected) TgBurgundy else Color.Transparent),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(Icons.Outlined.Check, contentDescription = null, tint = TgWhite, modifier = Modifier.size(14.dp))
                }
            }
        }
    }
}
