package com.example.littlelemon
import androidx.compose.ui.unit.sp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.Button
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import androidx.room.Room
import com.example.littlelemon.ui.theme.LittleLemonTheme
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.android.Android
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.http.ContentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

class MainActivity : ComponentActivity() {
    private val httpClient = HttpClient(Android) {
        install(ContentNegotiation) {
            json(
                json = Json { ignoreUnknownKeys = true; isLenient = true },
                contentType = ContentType("text", "plain")
            )
        }
    }

    private val database by lazy {
        Room.databaseBuilder(applicationContext, AppDatabase::class.java, "database").build()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            LittleLemonTheme(darkTheme = false) {
                val databaseMenuItems by database.menuItemDao().getAll()
                    .observeAsState(emptyList())

                var orderMenuItems by remember { mutableStateOf(false) }

                var menuItems = if (orderMenuItems) {
                    databaseMenuItems.sortedBy { it.title }
                } else {
                    databaseMenuItems
                }

                Column(
                    modifier = Modifier
                        .padding(16.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.logo),
                        contentDescription = "logo",
                        modifier = Modifier.padding(50.dp)
                    )

                    Button(
                        onClick = { orderMenuItems = true },
 colors = androidx.compose.material.ButtonDefaults.buttonColors(backgroundColor = androidx.compose.ui.graphics.Color(0xFFF4CE14), contentColor = androidx.compose.ui.graphics.Color.Black),
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text("Tap to Order By Name")
                    }

                    var searchPhrase by remember { mutableStateOf("") }
var selected by remember { mutableStateOf(setOf<String>()) }
Row(modifier = Modifier.fillMaxWidth()) {
    listOf("Appetizers", "Salads", "Beverages").forEach { name ->
        val on = name in selected
        Button(
            onClick = { selected = if (on) selected - name else selected + name },
            colors = androidx.compose.material.ButtonDefaults.buttonColors(
                backgroundColor = androidx.compose.ui.graphics.Color(if (on) 0xFF495E57 else 0xFFF4CE14),
                contentColor = if (on) androidx.compose.ui.graphics.Color.White else androidx.compose.ui.graphics.Color.Black
            ),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(2.dp),
            modifier = Modifier.weight(1f).padding(4.dp)
        ) { Text(name, fontSize = 12.sp, letterSpacing = 0.sp, maxLines = 1) }
    }
}

                    OutlinedTextField(
                        value = searchPhrase,
                        onValueChange = { searchPhrase = it },
                        label = { Text("Search") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 50.dp, end = 50.dp)
                    )

                    if (searchPhrase.isNotEmpty()) {
                        menuItems = menuItems.filter {
                            it.title.contains(searchPhrase, ignoreCase = true)
                        }
                    }

if (selected.isNotEmpty()) {
    menuItems = menuItems.filter { categoryOf(it.id) in selected }
}
MenuItemsList(menuItems, !orderMenuItems)
                }
            }
        }

        lifecycleScope.launch(Dispatchers.IO) {
            if (database.menuItemDao().isEmpty()) {
                saveMenuToDatabase(fetchMenu())
            }
        }
    }

    private suspend fun fetchMenu(): List<MenuItemNetwork> {
        val url =
            "https://raw.githubusercontent.com/Meta-Mobile-Developer-PC/Working-With-Data-API/main/littleLemonSimpleMenu.json"
        return httpClient.get(url).body<MenuNetwork>().menu
    }

    private fun saveMenuToDatabase(menuItemsNetwork: List<MenuItemNetwork>) {
        val menuItemsRoom = menuItemsNetwork.map { it.toMenuItemRoom() }
        database.menuItemDao().insertAll(*menuItemsRoom.toTypedArray())
    }
}

private fun categoryOf(id: Int) = when {
    id <= 4 -> "Appetizers"
    id <= 8 -> "Salads"
    else -> "Beverages"
}

@Composable
private fun MenuItemsList(items: List<MenuItemRoom>, showHeaders: Boolean) {
    LazyColumn(modifier = Modifier.fillMaxHeight().padding(top = 8.dp)) {
        items(items = items, itemContent = { menuItem ->
            val i = items.indexOf(menuItem)
            val category = categoryOf(menuItem.id)
            Column {
                if (showHeaders && (i == 0 || categoryOf(items[i - 1].id) != category)) {
                    Text(category, fontSize = 18.sp,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                        modifier = Modifier.padding(top = 8.dp))
                }
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(menuItem.title)
                    Text(modifier = Modifier.weight(1f).padding(5.dp),
                        textAlign = TextAlign.Right,
                        text = "%.2f".format(menuItem.price))
                }
            }
        })
    }
}
