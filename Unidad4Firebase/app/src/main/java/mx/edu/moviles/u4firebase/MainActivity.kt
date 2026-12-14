package mx.edu.moviles.u4firebase

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.initialize
import kotlinx.coroutines.launch
import java.util.UUID

private object NavRoutes {
    const val AUTH = "auth"
    const val CONTACTS_LIST = "contacts_list"
    const val ADD_CONTACT = "add_contact"
    const val EDIT_CONTACT = "edit_contact/{contactId}"
    fun editContact(contactId: String) = "edit_contact/$contactId"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Inicialización de Firebase y App Check con Play Integrity
        Firebase.initialize(context = this)
        Firebase.appCheck.installAppCheckProviderFactory(
            PlayIntegrityAppCheckProviderFactory.getInstance()
        )

        setContent {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = colorResource(R.color.bg_lavender)
            ) {
                MainScreen()
            }
        }
    }
}

@Composable
fun MainScreen() {
    val context = LocalContext.current
    val navController = rememberNavController()
    val auth = remember { FirebaseAuth.getInstance() }
    val firestore = remember { FirebaseFirestore.getInstance() }
    val rtdb = remember { FirebaseDatabase.getInstance().getReference("contacts_live") }

    var currentUser by remember { mutableStateOf(auth.currentUser) }
    val contacts = remember { mutableStateListOf<Contact>() }
    var rtdbActiveCount by remember { mutableIntStateOf(0) }

    val msgSaved = stringResource(R.string.msg_saved_ok)
    val msgUpdated = stringResource(R.string.msg_updated_ok)
    val msgDeleted = stringResource(R.string.msg_deleted_ok)

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    DisposableEffect(currentUser?.uid) {
        val uid = currentUser?.uid
        if (uid == null) {
            contacts.clear()
            rtdbActiveCount = 0
            return@DisposableEffect onDispose { }
        }

        val firestoreReg = firestore.collection("contacts")
            .whereEqualTo("userId", uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Toast.makeText(context, "Firestore: ${error.message}", Toast.LENGTH_LONG).show()
                    return@addSnapshotListener
                }
                contacts.clear()
                snapshot?.documents?.forEach { doc ->
                    val item = doc.toObject(Contact::class.java)
                    if (item != null) {
                        if (item.id.isBlank()) item.id = doc.id
                        contacts.add(item)
                    }
                }
            }

        val userRtdbRef = rtdb.child(uid)
        val rtdbListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                rtdbActiveCount = snapshot.childrenCount.toInt()
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(context, "Realtime DB: ${error.message}", Toast.LENGTH_LONG).show()
            }
        }
        userRtdbRef.addValueEventListener(rtdbListener)

        onDispose {
            firestoreReg.remove()
            userRtdbRef.removeEventListener(rtdbListener)
        }
    }

    val startDestination = if (currentUser != null) NavRoutes.CONTACTS_LIST else NavRoutes.AUTH

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(NavRoutes.AUTH) {
            LaunchedEffect(currentUser) {
                if (currentUser != null) {
                    navController.navigate(NavRoutes.CONTACTS_LIST) {
                        popUpTo(NavRoutes.AUTH) { inclusive = true }
                    }
                }
            }
            AuthScreen(
                auth = auth,
                onAuthSuccess = {
                    navController.navigate(NavRoutes.CONTACTS_LIST) {
                        popUpTo(NavRoutes.AUTH) { inclusive = true }
                    }
                }
            )
        }

        composable(NavRoutes.CONTACTS_LIST) {
            LaunchedEffect(currentUser) {
                if (currentUser == null) {
                    navController.navigate(NavRoutes.AUTH) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            }
            if (currentUser != null) {
                ContactsListScreen(
                    contacts = contacts,
                    rtdbCount = rtdbActiveCount,
                    onLogout = {
                        auth.signOut()
                        navController.navigate(NavRoutes.AUTH) {
                            popUpTo(NavRoutes.CONTACTS_LIST) { inclusive = true }
                        }
                    },
                    onAddClick = { navController.navigate(NavRoutes.ADD_CONTACT) },
                    onContactClick = { contact ->
                        navController.navigate(NavRoutes.editContact(contact.id))
                    },
                    onTestCrashlytics = {
                        FirebaseCrashlytics.getInstance()
                            .log("Test Crash ejecutado por usuario: ${currentUser?.email}")
                        throw RuntimeException("Test Crash (Unidad 4 Firebase)")
                    }
                )
            }
        }

        composable(NavRoutes.ADD_CONTACT) {
            val uid = currentUser?.uid.orEmpty()
            ContactFormScreen(
                isEditMode = false,
                initialContact = Contact(userId = uid),
                onBack = { navController.popBackStack() },
                onSaveContact = { newContact ->
                    val docId = UUID.randomUUID().toString()
                    val record = newContact.copy(id = docId, userId = uid)

                    firestore.collection("contacts").document(docId)
                        .set(record)
                        .addOnSuccessListener {
                            rtdb.child(uid).child(docId).setValue(record)
                            Toast.makeText(context, msgSaved, Toast.LENGTH_SHORT).show()
                            navController.popBackStack()
                        }
                        .addOnFailureListener { e ->
                            Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                        }
                },
                onDeleteContact = null
            )
        }

        composable(
            route = NavRoutes.EDIT_CONTACT,
            arguments = listOf(navArgument("contactId") { type = NavType.StringType })
        ) { backStackEntry ->
            val contactId = backStackEntry.arguments?.getString("contactId").orEmpty()
            val uid = currentUser?.uid.orEmpty()
            val existing = contacts.find { it.id == contactId }

            if (existing != null) {
                ContactFormScreen(
                    isEditMode = true,
                    initialContact = existing,
                    onBack = { navController.popBackStack() },
                    onSaveContact = { updated ->
                        val record = updated.copy(id = existing.id, userId = uid)
                        firestore.collection("contacts").document(existing.id)
                            .set(record)
                            .addOnSuccessListener {
                                rtdb.child(uid).child(existing.id).setValue(record)
                                Toast.makeText(context, msgUpdated, Toast.LENGTH_SHORT).show()
                                navController.popBackStack()
                            }
                            .addOnFailureListener { e ->
                                Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                            }
                    },
                    onDeleteContact = {
                        firestore.collection("contacts").document(existing.id)
                            .delete()
                            .addOnSuccessListener {
                                rtdb.child(uid).child(existing.id).removeValue()
                                Toast.makeText(context, msgDeleted, Toast.LENGTH_SHORT).show()
                                navController.popBackStack()
                            }
                            .addOnFailureListener { e ->
                                Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                            }
                    }
                )
            }
        }
    }
}

@Composable
fun AuthScreen(
    auth: FirebaseAuth,
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }

    val errEmpty = stringResource(R.string.auth_err_empty)
    val errGoogleConfig = stringResource(R.string.auth_err_google_config)
    val webClientId = stringResource(R.string.default_web_client_id)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colorResource(R.color.bg_lavender))
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(colorResource(R.color.purple_soft))
                .border(2.dp, colorResource(R.color.purple_primary), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                tint = colorResource(R.color.purple_primary),
                modifier = Modifier.size(38.dp)
            )
        }

        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.auth_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = colorResource(R.color.text_dark)
        )
        Text(
            text = stringResource(R.string.auth_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = colorResource(R.color.text_secondary),
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = colorResource(R.color.card_surface)),
            border = BorderStroke(1.dp, colorResource(R.color.border_light)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text(stringResource(R.string.auth_email_label)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Email,
                            contentDescription = null,
                            tint = colorResource(R.color.purple_accent)
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(stringResource(R.string.auth_password_label)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Password,
                            contentDescription = null,
                            tint = colorResource(R.color.purple_accent)
                        )
                    },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        val mail = email.trim()
                        val pass = password.trim()
                        if (mail.isEmpty() || pass.length < 6) {
                            Toast.makeText(context, errEmpty, Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        loading = true
                        auth.signInWithEmailAndPassword(mail, pass)
                            .addOnSuccessListener {
                                loading = false
                                onAuthSuccess()
                            }
                            .addOnFailureListener { e ->
                                loading = false
                                Toast.makeText(context, e.message, Toast.LENGTH_LONG).show()
                            }
                    },
                    enabled = !loading,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorResource(R.color.purple_primary),
                        contentColor = colorResource(R.color.white)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(stringResource(R.string.auth_btn_login), fontWeight = FontWeight.SemiBold)
                }

                OutlinedButton(
                    onClick = {
                        val mail = email.trim()
                        val pass = password.trim()
                        if (mail.isEmpty() || pass.length < 6) {
                            Toast.makeText(context, errEmpty, Toast.LENGTH_SHORT).show()
                            return@OutlinedButton
                        }
                        loading = true
                        auth.createUserWithEmailAndPassword(mail, pass)
                            .addOnSuccessListener {
                                loading = false
                                onAuthSuccess()
                            }
                            .addOnFailureListener { e ->
                                loading = false
                                Toast.makeText(context, e.message, Toast.LENGTH_LONG).show()
                            }
                    },
                    enabled = !loading,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, colorResource(R.color.purple_primary)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(
                        text = stringResource(R.string.auth_btn_register),
                        color = colorResource(R.color.purple_primary),
                        fontWeight = FontWeight.SemiBold
                    )
                }

                HorizontalDivider(color = colorResource(R.color.border_light))

                OutlinedButton(
                    onClick = {
                        if (webClientId.startsWith("REEMPLAZA")) {
                            Toast.makeText(context, errGoogleConfig, Toast.LENGTH_LONG).show()
                            return@OutlinedButton
                        }
                        scope.launch {
                            try {
                                loading = true
                                val credentialManager = CredentialManager.create(context)
                                val googleIdOption = GetGoogleIdOption.Builder()
                                    .setFilterByAuthorizedAccounts(false)
                                    .setServerClientId(webClientId)
                                    .build()
                                val request = GetCredentialRequest.Builder()
                                    .addCredentialOption(googleIdOption)
                                    .build()
                                val result = credentialManager.getCredential(context, request)
                                val googleCred = GoogleIdTokenCredential.createFrom(result.credential.data)
                                val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
                                auth.signInWithCredential(firebaseCred)
                                    .addOnSuccessListener {
                                        loading = false
                                        onAuthSuccess()
                                    }
                                    .addOnFailureListener { e ->
                                        loading = false
                                        Toast.makeText(context, e.message, Toast.LENGTH_LONG).show()
                                    }
                            } catch (e: Exception) {
                                loading = false
                                Toast.makeText(context, "Google Sign-In: ${e.message}", Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    enabled = !loading,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AccountCircle,
                        contentDescription = null,
                        tint = colorResource(R.color.purple_accent)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.auth_btn_google),
                        color = colorResource(R.color.text_dark)
                    )
                }
            }
        }
    }
}

/**
 * Figura 5: Pantalla de consulta de registros (Contacts Firestore + Auth OK + Realtime DB banner + Test Crashlytics + FAB +)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactsListScreen(
    contacts: List<Contact>,
    rtdbCount: Int,
    onLogout: () -> Unit,
    onAddClick: () -> Unit,
    onContactClick: (Contact) -> Unit,
    onTestCrashlytics: () -> Unit
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val filteredContacts = remember(contacts, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) contacts
        else contacts.filter {
            it.fullName.lowercase().contains(q) || it.empresa.lowercase().contains(q)
        }
    }

    Scaffold(
        containerColor = colorResource(R.color.bg_lavender),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.contacts_title),
                        fontWeight = FontWeight.SemiBold,
                        color = colorResource(R.color.text_dark)
                    )
                },
                actions = {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colorResource(R.color.purple_soft),
                        border = BorderStroke(1.dp, colorResource(R.color.purple_primary))
                    ) {
                        Text(
                            text = stringResource(R.string.auth_ok_badge),
                            color = colorResource(R.color.purple_primary),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    IconButton(onClick = onLogout) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = stringResource(R.string.cd_logout),
                            tint = colorResource(R.color.purple_primary)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colorResource(R.color.bg_lavender)
                )
            )
        },
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colorResource(R.color.bg_lavender))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OutlinedButton(
                    onClick = onTestCrashlytics,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, colorResource(R.color.danger_border)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = colorResource(R.color.danger_soft_bg),
                        contentColor = colorResource(R.color.danger_red)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text(
                        text = stringResource(R.string.btn_test_crashlytics),
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(Modifier.width(16.dp))

                FloatingActionButton(
                    onClick = onAddClick,
                    shape = CircleShape,
                    containerColor = colorResource(R.color.purple_accent),
                    contentColor = colorResource(R.color.white)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = stringResource(R.string.cd_add)
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Buscador por nombre o empresa
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = stringResource(R.string.search_hint),
                        color = colorResource(R.color.text_secondary)
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = stringResource(R.string.cd_search),
                        tint = colorResource(R.color.purple_accent)
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colorResource(R.color.card_surface),
                    unfocusedContainerColor = colorResource(R.color.card_surface),
                    unfocusedBorderColor = colorResource(R.color.border_light),
                    focusedBorderColor = colorResource(R.color.purple_accent)
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // Indicador verde de Realtime Database en vivo (Figura 5)
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = colorResource(R.color.rtdb_green_bg),
                border = BorderStroke(1.dp, colorResource(R.color.rtdb_green_border)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(colorResource(R.color.rtdb_green_text))
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.rtdb_status_fmt, rtdbCount),
                        color = colorResource(R.color.rtdb_green_text),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            if (filteredContacts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.empty_contacts),
                        color = colorResource(R.color.text_secondary),
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 12.dp)
                ) {
                    items(filteredContacts, key = { it.id }) { contact ->
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = colorResource(R.color.card_surface)
                            ),
                            border = BorderStroke(1.dp, colorResource(R.color.border_light)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onContactClick(contact) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(colorResource(R.color.purple_soft))
                                        .border(
                                            1.dp,
                                            colorResource(R.color.purple_primary),
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = contact.initials,
                                        color = colorResource(R.color.purple_primary),
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Spacer(Modifier.width(14.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = contact.fullName,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colorResource(R.color.text_dark),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    if (contact.empresa.isNotBlank()) {
                                        Text(
                                            text = contact.empresa,
                                            color = colorResource(R.color.purple_accent),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                    if (contact.telefono.isNotBlank()) {
                                        Text(
                                            text = contact.telefono,
                                            color = colorResource(R.color.text_secondary),
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }

                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = colorResource(R.color.purple_accent)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Figura 2 (Add new contact), Figura 3 (Edit contact) y Figura 4 (AlertDialog Eliminar registro)
 * Incluye las 9 claves solicitadas con sus íconos representativos:
 * Nombre, Apellido, Teléfono, Correo electrónico, Empresa, Estado, Ciudad, Dirección y Código Postal.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactFormScreen(
    isEditMode: Boolean,
    initialContact: Contact,
    onBack: () -> Unit,
    onSaveContact: (Contact) -> Unit,
    onDeleteContact: (() -> Unit)?
) {
    val context = LocalContext.current

    var nombre by rememberSaveable { mutableStateOf(initialContact.nombre) }
    var apellido by rememberSaveable { mutableStateOf(initialContact.apellido) }
    var telefono by rememberSaveable { mutableStateOf(initialContact.telefono) }
    var correo by rememberSaveable { mutableStateOf(initialContact.correo) }
    var empresa by rememberSaveable { mutableStateOf(initialContact.empresa) }
    var estado by rememberSaveable { mutableStateOf(initialContact.estado) }
    var ciudad by rememberSaveable { mutableStateOf(initialContact.ciudad) }
    var direccion by rememberSaveable { mutableStateOf(initialContact.direccion) }
    var codigoPostal by rememberSaveable { mutableStateOf(initialContact.codigoPostal) }

    var isEditingEnabled by rememberSaveable { mutableStateOf(!isEditMode) }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }

    val validationMsg = stringResource(R.string.validation_required)

    Scaffold(
        containerColor = colorResource(R.color.bg_lavender),
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = stringResource(
                            if (isEditMode) R.string.edit_contact_title else R.string.add_contact_title
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = colorResource(R.color.text_dark)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = colorResource(R.color.purple_primary)
                        )
                    }
                },
                actions = {
                    if (isEditMode && !isEditingEnabled) {
                        IconButton(onClick = { isEditingEnabled = true }) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = stringResource(R.string.cd_edit),
                                tint = colorResource(R.color.purple_primary)
                            )
                        }
                    } else {
                        IconButton(onClick = {
                            if (nombre.isBlank() || apellido.isBlank() || correo.isBlank()) {
                                Toast.makeText(context, validationMsg, Toast.LENGTH_SHORT).show()
                                return@IconButton
                            }
                            onSaveContact(
                                Contact(
                                    id = initialContact.id,
                                    userId = initialContact.userId,
                                    nombre = nombre.trim(),
                                    apellido = apellido.trim(),
                                    telefono = telefono.trim(),
                                    correo = correo.trim(),
                                    empresa = empresa.trim(),
                                    estado = estado.trim(),
                                    ciudad = ciudad.trim(),
                                    direccion = direccion.trim(),
                                    codigoPostal = codigoPostal.trim()
                                )
                            )
                        }) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = stringResource(R.string.cd_save),
                                tint = colorResource(R.color.purple_primary)
                            )
                        }
                    }

                    if (isEditMode && onDeleteContact != null) {
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = stringResource(R.string.cd_delete),
                                tint = colorResource(R.color.purple_primary)
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = colorResource(R.color.bg_lavender)
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Avatar superior (Figura 2 y Figura 3)
            if (isEditMode) {
                val previewInitials =
                    (nombre.firstOrNull()?.uppercaseChar()?.toString().orEmpty() +
                        apellido.firstOrNull()?.uppercaseChar()?.toString().orEmpty()).ifBlank { "CT" }

                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(colorResource(R.color.purple_soft))
                        .border(2.dp, colorResource(R.color.purple_primary), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = previewInitials,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colorResource(R.color.purple_primary)
                    )
                }
                Text(
                    text = "$nombre $apellido".trim(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colorResource(R.color.text_dark)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(colorResource(R.color.avatar_circle)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = colorResource(R.color.avatar_glyph),
                        modifier = Modifier.size(50.dp)
                    )
                }
            }

            // Tarjeta contenedora con las 9 claves e íconos representativos
            Card(
                colors = CardDefaults.cardColors(containerColor = colorResource(R.color.card_surface)),
                border = BorderStroke(1.dp, colorResource(R.color.border_light)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ContactKeyField(
                        icon = Icons.Default.Person,
                        label = stringResource(R.string.field_first_name),
                        value = nombre,
                        enabled = isEditingEnabled,
                        onValueChange = { nombre = it }
                    )
                    ContactKeyField(
                        icon = Icons.Default.Badge,
                        label = stringResource(R.string.field_last_name),
                        value = apellido,
                        enabled = isEditingEnabled,
                        onValueChange = { apellido = it }
                    )
                    ContactKeyField(
                        icon = Icons.Default.Phone,
                        label = stringResource(R.string.field_phone),
                        value = telefono,
                        enabled = isEditingEnabled,
                        keyboardType = KeyboardType.Phone,
                        onValueChange = { telefono = it }
                    )
                    ContactKeyField(
                        icon = Icons.Default.Email,
                        label = stringResource(R.string.field_email),
                        value = correo,
                        enabled = isEditingEnabled,
                        keyboardType = KeyboardType.Email,
                        onValueChange = { correo = it }
                    )
                    ContactKeyField(
                        icon = Icons.Default.Business,
                        label = stringResource(R.string.field_company),
                        value = empresa,
                        enabled = isEditingEnabled,
                        onValueChange = { empresa = it }
                    )
                    ContactKeyField(
                        icon = Icons.Default.Map,
                        label = stringResource(R.string.field_state),
                        value = estado,
                        enabled = isEditingEnabled,
                        onValueChange = { estado = it }
                    )
                    ContactKeyField(
                        icon = Icons.Default.LocationCity,
                        label = stringResource(R.string.field_city),
                        value = ciudad,
                        enabled = isEditingEnabled,
                        onValueChange = { ciudad = it }
                    )
                    ContactKeyField(
                        icon = Icons.Default.Home,
                        label = stringResource(R.string.field_address),
                        value = direccion,
                        enabled = isEditingEnabled,
                        onValueChange = { direccion = it }
                    )
                    ContactKeyField(
                        icon = Icons.Default.MarkunreadMailbox,
                        label = stringResource(R.string.field_zip),
                        value = codigoPostal,
                        enabled = isEditingEnabled,
                        keyboardType = KeyboardType.Number,
                        onValueChange = { codigoPostal = it }
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    // Figura 4: Diálogo de confirmación para eliminar registro
    if (showDeleteDialog && onDeleteContact != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = colorResource(R.color.card_surface),
            shape = RoundedCornerShape(16.dp),
            icon = {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(colorResource(R.color.danger_soft_bg))
                        .border(1.dp, colorResource(R.color.danger_red), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = null,
                        tint = colorResource(R.color.danger_red)
                    )
                }
            },
            title = {
                Text(
                    text = stringResource(R.string.delete_dialog_title),
                    fontWeight = FontWeight.Bold,
                    color = colorResource(R.color.text_dark),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(
                            R.string.delete_dialog_body_fmt,
                            "$nombre $apellido".trim()
                        ),
                        textAlign = TextAlign.Center,
                        color = colorResource(R.color.text_dark)
                    )
                    Text(
                        text = stringResource(R.string.delete_dialog_sub),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorResource(R.color.text_secondary)
                    )
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showDeleteDialog = false },
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.btn_cancel),
                        color = colorResource(R.color.text_dark)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteContact()
                    },
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorResource(R.color.danger_red),
                        contentColor = colorResource(R.color.white)
                    )
                ) {
                    Text(
                        text = stringResource(R.string.btn_delete),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        )
    }
}

@Composable
fun ContactKeyField(
    icon: ImageVector,
    label: String,
    value: String,
    enabled: Boolean,
    keyboardType: KeyboardType = KeyboardType.Text,
    onValueChange: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(colorResource(R.color.purple_accent)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colorResource(R.color.white),
                modifier = Modifier.size(16.dp)
            )
        }

        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            label = { Text(label) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colorResource(R.color.purple_accent),
                unfocusedBorderColor = colorResource(R.color.border_light),
                disabledBorderColor = colorResource(R.color.border_light),
                disabledTextColor = colorResource(R.color.text_dark),
                disabledLabelColor = colorResource(R.color.text_secondary)
            ),
            modifier = Modifier.weight(1f)
        )
    }
}
