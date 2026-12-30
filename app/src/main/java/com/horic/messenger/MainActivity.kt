package com.horic.messenger

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.horic.messenger.data.*
import kotlinx.coroutines.launch

private val Bg = Color(0xFF090D18)
private val Panel = Color(0xFF141B2B)
private val Accent = Color(0xFF8B7CFF)
private val Muted = Color(0xFF9AA6BC)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("horic", MODE_PRIVATE)
        setContent {
            var token by remember { mutableStateOf(prefs.getString("token", null)) }
            var profile by remember { mutableStateOf<Profile?>(null) }
            var screen by remember { mutableStateOf("home") }
            var selected by remember { mutableStateOf<Chat?>(null) }
            var dark by remember { mutableStateOf(true) }
            val scope = rememberCoroutineScope()
            val api = ApiFactory.api
            val auth = "Bearer ${token ?: ""}"
            MaterialTheme(colorScheme = darkScheme()) {
                LaunchedEffect(token) { if (token != null) runCatching { profile = api.me(auth) }.onFailure { token=null; prefs.edit().remove("token").apply() } }
                Surface(Modifier.fillMaxSize(), color=Bg) {
                    when {
                        token == null -> AuthScreen(
                            onAuth = { phone, pass, name, invite, register ->
                                scope.launch {
                                    runCatching {
                                        val body=AuthBody(phone,pass,name,invite.ifBlank { null })
                                        val result=if(register) api.register(body) else api.login(body)
                                        token=result.access_token; prefs.edit().putString("token",token).apply()
                                        profile=api.me("Bearer $token")
                                    }.onFailure { /* handled by AuthScreen callback below */ }
                                }
                            }
                        )
                        screen == "settings" -> SettingsScreen(profile, dark, {dark=it}, { name, visible ->
                            scope.launch { runCatching { profile=api.update(auth,ProfilePatch(name.ifBlank{null},visible)) } }
                        }, { token=null; profile=null; prefs.edit().clear().apply(); screen="home" }, {screen="home"})
                        selected != null -> ChatScreen(selected!!, profile?.id ?: -1, api, auth, {selected=null})
                        else -> HomeScreen(profile, api, auth, {selected=it}, {screen="settings"}, {
                            scope.launch { runCatching { val inv=api.invite(auth); android.widget.Toast.makeText(this@MainActivity,"Ключ: ${inv.code}",android.widget.Toast.LENGTH_LONG).show() } }
                        }, {
                            scope.launch { runCatching { api.lookup(auth,LookupBody(it)); }.onSuccess { screen="home" } }
                        })
                    }
                }
            }
        }
    }
}

@Composable private fun darkScheme() = darkColorScheme(primary=Accent, background=Bg, surface=Panel)

@Composable
private fun AuthScreen(onAuth:(String,String,String,String,Boolean)->Unit) {
    var phone by remember { mutableStateOf("") }; var pass by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }; var invite by remember { mutableStateOf("") }
    var register by remember { mutableStateOf(true) }; var error by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().background(Bg).padding(24.dp), verticalArrangement=Arrangement.Center) {
        Text("HORIC", color=Accent, fontSize=38.sp, fontWeight=FontWeight.Black)
        Text("MESSENGER", color=Color.White, fontSize=18.sp, letterSpacing=4.sp)
        Spacer(Modifier.height(28.dp))
        Text(if(register) "Создать аккаунт" else "С возвращением", color=Color.White, fontSize=24.sp, fontWeight=FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        HField(phone,{phone=it},"Номер телефона",KeyboardType.Phone)
        HField(pass,{pass=it},"Пароль", password=true)
        if(register) {
            HField(name,{name=it},"Имя")
            HField(invite,{invite=it},"Ключ приглашения (необязательно)")
        }
        if(error.isNotBlank()) Text(error,color=Color.Red)
        Button(onClick={ if(phone.isBlank()||pass.length<8) error="Введите номер и пароль минимум из 8 символов" else onAuth(phone,pass,name.ifBlank{"Пользователь"},invite,register) },
            modifier=Modifier.fillMaxWidth().padding(top=12.dp), colors=ButtonDefaults.buttonColors(containerColor=Accent)) {
            Text(if(register) "Зарегистрироваться" else "Войти")
        }
        TextButton(onClick={register=!register}) { Text(if(register) "Уже есть аккаунт? Войти" else "Создать аккаунт",color=Muted) }
        Text("Номер используется как логин. SMS-подтверждение пока не подключено.",color=Muted,fontSize=11.sp)
    }
}

@Composable private fun HField(value:String,onChange:(String)->Unit,label:String,type:KeyboardType=KeyboardType.Text,password:Boolean=false) {
    OutlinedTextField(value,onChange,label={Text(label)},modifier=Modifier.fillMaxWidth().padding(vertical=5.dp),
        singleLine=true, keyboardOptions=KeyboardOptions(keyboardType=type),
        visualTransformation=if(password) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        colors=OutlinedTextFieldDefaults.colors(focusedTextColor=Color.White,unfocusedTextColor=Color.White,
            focusedBorderColor=Accent,unfocusedBorderColor=Color(0xFF35415A),focusedLabelColor=Accent,
            unfocusedLabelColor=Muted,cursorColor=Accent))
}

@Composable private fun HomeScreen(profile:Profile?,api:Api,auth:String,onOpen:(Chat)->Unit,onSettings:()->Unit,onInvite:()->Unit,onAdd:(String)->Unit) {
    var chats by remember { mutableStateOf(emptyList<Chat>()) }; var query by remember { mutableStateOf("") }
    var addPhone by remember { mutableStateOf(false) }; var phone by remember { mutableStateOf("") }
    val scope= rememberCoroutineScope()
    LaunchedEffect(Unit) { runCatching { chats=api.chats(auth) } }
    Column(Modifier.fillMaxSize().background(Bg)) {
        Row(Modifier.fillMaxWidth().padding(20.dp),verticalAlignment=Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Text("HORIC",color=Accent,fontSize=27.sp,fontWeight=FontWeight.Black); Text("MESSENGER",color=Muted,fontSize=10.sp,letterSpacing=3.sp) }
            IconButton(onClick=onInvite){Icon(Icons.Default.Key,null,tint=Accent)}
            IconButton(onClick={addPhone=true}){Icon(Icons.Default.PersonAdd,null,tint=Color.White)}
            IconButton(onClick=onSettings){Icon(Icons.Default.Settings,null,tint=Color.White)}
        }
        Text("Привет, ${profile?.display_name ?: "..." }",color=Color.White,fontSize=22.sp,fontWeight=FontWeight.Bold,modifier=Modifier.padding(horizontal=20.dp))
        Text("Твои сообщения",color=Muted,modifier=Modifier.padding(start=20.dp,top=4.dp,bottom=16.dp))
        if(addPhone) AlertDialog(onDismissRequest={addPhone=false},title={Text("Новый контакт")},text={
            OutlinedTextField(phone,{phone=it},label={Text("Номер телефона")})
        },confirmButton={TextButton(onClick={onAdd(phone);addPhone=false;phone=""}){Text("Добавить")}},dismissButton={TextButton(onClick={addPhone=false}){Text("Отмена")}})
        if(chats.isEmpty()) Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center) {
            Column(horizontalAlignment=Alignment.CenterHorizontally) {
                Icon(Icons.Default.Forum,null,tint=Accent,modifier=Modifier.size(54.dp))
                Text("Пока здесь тихо",color=Color.White,fontSize=20.sp,fontWeight=FontWeight.Bold)
                Text("Добавь друга по номеру или пригласи ключом",color=Muted,fontSize=12.sp)
            }
        } else LazyColumn { items(chats){ c ->
            Row(Modifier.fillMaxWidth().clickable{onOpen(c)}.padding(horizontal=18.dp,vertical=12.dp),verticalAlignment=Alignment.CenterVertically) {
                Box(Modifier.size(48.dp).background(Panel,RoundedCornerShape(16.dp)),contentAlignment=Alignment.Center){Text(c.display_name.take(1).uppercase(),color=Accent,fontSize=20.sp)}
                Column(Modifier.padding(start=12.dp).weight(1f)) { Text(c.display_name,color=Color.White,fontWeight=FontWeight.SemiBold); Text(c.last_message,color=Muted,fontSize=13.sp,maxLines=1) }
                Icon(Icons.Default.ChevronRight,null,tint=Muted)
            }
        } }
    }
}

@Composable private fun ChatScreen(chat:Chat,myId:Int,api:Api,auth:String,onBack:()->Unit) {
    var messages by remember { mutableStateOf(emptyList<Msg>()) }; var draft by remember { mutableStateOf("") }
    val scope= rememberCoroutineScope()
    LaunchedEffect(chat.id) { runCatching { messages=api.messages(auth,chat.id) } }
    Column(Modifier.fillMaxSize().background(Bg)) {
        Row(Modifier.fillMaxWidth().background(Panel).padding(12.dp),verticalAlignment=Alignment.CenterVertically) {
            IconButton(onClick=onBack){Icon(Icons.Default.ArrowBack,null,tint=Color.White)}
            Column { Text(chat.display_name,color=Color.White,fontWeight=FontWeight.Bold); Text("личный чат",color=Muted,fontSize=11.sp) }
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(12.dp),reverseLayout=false) {
            items(messages){ m ->
                Row(Modifier.fillMaxWidth(),horizontalArrangement=if(m.sender_id==myId) Arrangement.End else Arrangement.Start) {
                    Box(Modifier.padding(vertical=4.dp).widthIn(max=290.dp).background(if(m.sender_id==myId) Color(0xFF5146A5) else Panel,RoundedCornerShape(16.dp)).padding(12.dp)) {
                        Text(m.body,color=Color.White)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(10.dp),verticalAlignment=Alignment.CenterVertically) {
            OutlinedTextField(draft,{draft=it},modifier=Modifier.weight(1f),placeholder={Text("Сообщение…")},shape=RoundedCornerShape(24.dp))
            IconButton(onClick={val msg=draft.trim(); if(msg.isNotEmpty()) scope.launch { runCatching { api.send(auth,MessageBody(chat.id,msg)); messages=api.messages(auth,chat.id); draft="" } } }) {
                Icon(Icons.Default.Send,null,tint=Accent)
            }
        }
    }
}

@Composable private fun SettingsScreen(profile:Profile?,dark:Boolean,onDark:(Boolean)->Unit,onSave:(String,Boolean)->Unit,onLogout:()->Unit,onBack:()->Unit) {
    var name by remember(profile) { mutableStateOf(profile?.display_name ?: "") }
    var visible by remember(profile) { mutableStateOf(profile?.show_phone ?: false) }
    Column(Modifier.fillMaxSize().background(Bg).padding(20.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically){ IconButton(onClick=onBack){Icon(Icons.Default.ArrowBack,null,tint=Color.White)}; Text("Настройки",color=Color.White,fontSize=24.sp,fontWeight=FontWeight.Bold) }
        Text("Профиль",color=Accent,fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=18.dp))
        HField(name,{name=it},"Имя")
        Text("Номер: ${profile?.phone ?: ""}",color=Muted)
        Text("Внешний вид",color=Accent,fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=22.dp))
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Text("Тёмная тема",color=Color.White,modifier=Modifier.weight(1f)); Switch(dark,onDark)}
        Text("Конфиденциальность",color=Accent,fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=18.dp))
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Text("Показывать мой номер в профиле",color=Color.White,modifier=Modifier.weight(1f)); Switch(visible,{visible=it})}
        Button(onClick={onSave(name,visible)},modifier=Modifier.fillMaxWidth().padding(top=22.dp),colors=ButtonDefaults.buttonColors(containerColor=Accent)){Text("Сохранить")}
        OutlinedButton(onClick=onLogout,modifier=Modifier.fillMaxWidth().padding(top=8.dp)){Text("Выйти из аккаунта")}
    }
}
