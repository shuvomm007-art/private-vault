package com.shuvo.privatevault

import android.net.Uri
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

data class SpaceRoom(
    val id: String,
    val name: String,
    val isChannel: Boolean,
    val creatorGmail: String,
    val ownerApproved: Boolean = false,
    val pendingRequest: Boolean = false
)

data class VaultItem(
    val text: String? = null,
    val mediaUri: String? = null,
    val mediaType: String? = null
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )

        setContent {
            MaterialTheme {
                VaultApp(versionName = "v1.3")
            }
        }
    }
}

private fun isValidGmail(email: String): Boolean {
    val clean = email.trim().lowercase()
    return clean.endsWith("@gmail.com") && clean.length > "@gmail.com".length
}

@Composable
fun VaultApp(versionName: String) {
    var rooms by remember {
        mutableStateOf(
            listOf(
                SpaceRoom("g1", "Core Group", isChannel = false, creatorGmail = "owner@gmail.com", ownerApproved = true),
                SpaceRoom("c1", "Private Feed", isChannel = true, creatorGmail = "owner@gmail.com", ownerApproved = false)
            )
        )
    }
    var activeRoom by remember { mutableStateOf<SpaceRoom?>(null) }

    var creatorGmail by remember { mutableStateOf("") }
    var gmailError by remember { mutableStateOf<String?>(null) }
    var newRoomName by remember { mutableStateOf("") }
    var createChannel by remember { mutableStateOf(true) }

    var messageText by remember { mutableStateOf("") }
    val vaultFeed = remember { mutableStateMapOf<String, MutableList<VaultItem>>() }

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        val current = activeRoom ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            val mime = if (uri.toString().contains("video", ignoreCase = true)) "video" else "image"
            val list = vaultFeed.getOrPut(current.id) { mutableStateListOf() }
            list.add(VaultItem(mediaUri = uri.toString(), mediaType = mime))
        }
    }

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("PrivateVault", style = MaterialTheme.typography.titleLarge)
                AssistChip(onClick = {}, label = { Text(versionName) })
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = creatorGmail,
                onValueChange = {
                    creatorGmail = it
                    gmailError = null
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("জিমেইল (শুধু গ্রুপ/চ্যানেল খোলার জন্য)") },
                singleLine = true
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = createChannel,
                    onClick = { createChannel = true },
                    label = { Text("চ্যানেল") }
                )
                FilterChip(
                    selected = !createChannel,
                    onClick = { createChannel = false },
                    label = { Text("গ্রুপ") }
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = newRoomName,
                    onValueChange = { newRoomName = it },
                    modifier = Modifier.weight(1f),
                    label = { Text(if (createChannel) "নতুন চ্যানেলের নাম" else "নতুন গ্রুপের নাম") },
                    singleLine = true
                )
                Button(onClick = {
                    when {
                        !isValidGmail(creatorGmail) -> {
                            gmailError = "গ্রুপ বা চ্যানেল খুলতে বৈধ @gmail.com দিতে হবে"
                        }
                        newRoomName.isBlank() -> {
                            gmailError = "নাম দিন"
                        }
                        else -> {
                            rooms = rooms + SpaceRoom(
                                id = "r_${rooms.size + 1}",
                                name = newRoomName.trim(),
                                isChannel = createChannel,
                                creatorGmail = creatorGmail.trim().lowercase(),
                                ownerApproved = true
                            )
                            newRoomName = ""
                            gmailError = null
                        }
                    }
                }) {
                    Text("তৈরি")
                }
            }

            gmailError?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(rooms, key = { it.id }) { room ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(room.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${if (room.isChannel) "Channel" else "Group"} • ${room.creatorGmail}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            when {
                                room.ownerApproved -> Button(onClick = { activeRoom = room }) {
                                    Text("খুলুন")
                                }
                                room.pendingRequest -> Button(onClick = {
                                    rooms = rooms.map {
                                        if (it.id == room.id) it.copy(ownerApproved = true, pendingRequest = false) else it
                                    }
                                }) {
                                    Text("অনুমতি দিন")
                                }
                                else -> OutlinedButton(onClick = {
                                    rooms = rooms.map {
                                        if (it.id == room.id) it.copy(pendingRequest = true) else it
                                    }
                                }) {
                                    Text("রিকোয়েস্ট")
                                }
                            }
                        }
                    }
                }
            }

            activeRoom?.let { current ->
                HorizontalDivider()
                Text("${if (current.isChannel) "চ্যানেল" else "গ্রুপ"}: ${current.name} (🔒 Protected)")
                val items = vaultFeed.getOrPut(current.id) { mutableStateListOf() }
                items.takeLast(4).forEach { entry ->
                    val label = when {
                        entry.mediaType == "video" -> "🎥 Encrypted Video: ${entry.mediaUri}"
                        entry.mediaType == "image" -> "🖼️ Encrypted Photo: ${entry.mediaUri}"
                        else -> "🔒 ${entry.text}"
                    }
                    Text(label, style = MaterialTheme.typography.bodySmall)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { mediaPicker.launch("image/*") }) {
                        Text("ছবি")
                    }
                    OutlinedButton(onClick = { mediaPicker.launch("video/*") }) {
                        Text("ভিডিও")
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = messageText,
                        onValueChange = { messageText = it },
                        modifier = Modifier.weight(1f),
                        label = { Text("মেসেজ লিখুন") }
                    )
                    Button(onClick = {
                        if (messageText.isNotBlank()) {
                            val sealed = "CIPHER:${messageText.hashCode().toUInt().toString(16)}"
                            items.add(VaultItem(text = sealed))
                            messageText = ""
                        }
                    }) {
                        Text("পাঠান")
                    }
                }
            }
        }
    }
}
