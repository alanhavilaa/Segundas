package com.example.staffportal

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

class DetailActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val userName = intent.getStringExtra("EXTRA_USER_NAME") ?: getString(R.string.user_role_default)
        val employeeId = intent.getStringExtra("EXTRA_EMPLOYEE_ID") ?: "EMP-4092"

        setContent {
            DetailScreen(
                userName = userName,
                employeeId = employeeId,
                onBack = { finish() }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(userName: String, employeeId: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val shareMessage = stringResource(R.string.share_text_template, userName, employeeId)
    val chooserTitle = stringResource(R.string.share_chooser_title)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.detail_activity_title), color = colorResource(R.color.white)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.btn_back),
                            tint = colorResource(R.color.white)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colorResource(R.color.brand_primary)
                )
            )
        },
        containerColor = colorResource(R.color.bg_light)
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = colorResource(R.color.surface_white)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(R.string.detail_header),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colorResource(R.color.brand_primary)
                    )
                    Text(
                        text = userName,
                        style = MaterialTheme.typography.titleMedium,
                        color = colorResource(R.color.brand_accent),
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = stringResource(R.string.profile_id_label, employeeId),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorResource(R.color.text_gray)
                    )
                    HorizontalDivider()
                    Text(
                        text = stringResource(R.string.detail_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorResource(R.color.text_dark)
                    )
                }
            }

            Button(
                onClick = {
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareMessage)
                    }
                    context.startActivity(Intent.createChooser(sendIntent, chooserTitle))
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colorResource(R.color.brand_accent))
            ) {
                Icon(Icons.Default.Share, contentDescription = null, tint = colorResource(R.color.white))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.btn_share_info), color = colorResource(R.color.white))
            }
        }
    }
}
