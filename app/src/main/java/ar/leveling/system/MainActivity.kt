package ar.leveling.system

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import androidx.work.*
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

private val android.content.Context.store by preferencesDataStore("leveling")
private val bg=Color(0xFF050B16)
private val panel=Color(0xFF0B192A)
private val panel2=Color(0xFF10243A)
private val cyan=Color(0xFF42C8FF)
private val white=Color(0xFFEAF6FF)
private val muted=Color(0xFF8DA9C4)
private val green=Color(0xFF55E6AE)
private val gold=Color(0xFFFFD36A)

private val dateKey=stringPreferencesKey("date")
private val pushKey=intPreferencesKey("push")
private val sitKey=intPreferencesKey("sit")
private val squatKey=intPreferencesKey("squat")
private val runKey=intPreferencesKey("run")
private val expKey=intPreferencesKey("exp")
private val coinsKey=intPreferencesKey("coins")
private val actionsKey=longPreferencesKey("actions")
private val daysKey=intPreferencesKey("days")
private val streakKey=intPreferencesKey("streak")
private val lastDoneKey=stringPreferencesKey("last_done")
private val challengeKey=stringPreferencesKey("challenge_day")
private val challengesKey=intPreferencesKey("challenges")
private val rewardedKey=stringPreferencesKey("rewarded")
private val inventoryKey=stringSetPreferencesKey("inventory")
private val equippedKey=stringPreferencesKey("equipped_title")
private val claimedKey=stringSetPreferencesKey("claimed_achievements")
private val challengeProgressKey=intPreferencesKey("challenge_progress")
private val challengeRewardKey=stringPreferencesKey("challenge_rewarded_week")

data class Player(
 val push:Int=0,val sit:Int=0,val squat:Int=0,val run:Int=0,
 val exp:Int=0,val coins:Int=0,val actions:Long=0,val days:Int=0,
 val streak:Int=0,val challenges:Int=0,val joined:Boolean=false,
 val inventory:Set<String> = emptySet(),val equipped:String="Despertado",
 val claimed:Set<String> = emptySet(),val challengeProgress:Int=0
){
 val level get()=exp/500+1
 val rank get()=when(level){in 1..4->"E";in 5..9->"D";in 10..16->"C";in 17..24->"B";in 25..34->"A";in 35..49->"S";else->"NACIONAL"}
 val score get()=actions+exp+days*500L+streak*100L+challenges*250L
 val dailyDone get()=push>=100&&sit>=100&&squat>=100&&run>=10000
}
class MainActivity:ComponentActivity(){
 private val permission=registerForActivityResult(ActivityResultContracts.RequestPermission()){}
 override fun onCreate(savedInstanceState:Bundle?){
  super.onCreate(savedInstanceState)
  val now=LocalDateTime.now()
  var next=LocalDateTime.of(LocalDate.now(),LocalTime.of(20,30))
  if(!next.isAfter(now))next=next.plusDays(1)
  val delay=Duration.between(now,next).toMillis().coerceAtLeast(0)
  val request=PeriodicWorkRequestBuilder<DailyReminderWorker>(24,TimeUnit.HOURS).setInitialDelay(delay,TimeUnit.MILLISECONDS).build()
  WorkManager.getInstance(this).enqueueUniquePeriodicWork("leveling-reminder",ExistingPeriodicWorkPolicy.UPDATE,request)
  if(Build.VERSION.SDK_INT>=33&&ContextCompat.checkSelfPermission(this,Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)permission.launch(Manifest.permission.POST_NOTIFICATIONS)
  setContent{LevelingApp(this)}
 }
}
private fun playerFlow(c:android.content.Context)=c.store.data.map{d->
 val today=LocalDate.now().toString()
 Player(
  push=if(d[dateKey]==today)d[pushKey]?:0 else 0,
  sit=if(d[dateKey]==today)d[sitKey]?:0 else 0,
  squat=if(d[dateKey]==today)d[squatKey]?:0 else 0,
  run=if(d[dateKey]==today)d[runKey]?:0 else 0,
  exp=d[expKey]?:0,coins=d[coinsKey]?:0,actions=d[actionsKey]?:0L,
  days=d[daysKey]?:0,streak=d[streakKey]?:0,challenges=d[challengesKey]?:0,
  joined=d[challengeKey]==today,inventory=d[inventoryKey]?: emptySet(),
  equipped=d[equippedKey]?: "Despertado",claimed=d[claimedKey]?: emptySet(),
  challengeProgress=d[challengeProgressKey]?:0
 )
}
private fun weekId():String=LocalDate.now().with(java.time.DayOfWeek.MONDAY).toString()

@Composable private fun LevelingApp(c:android.content.Context){
 val p by playerFlow(c).collectAsState(Player())
 val scope=rememberCoroutineScope()
 var tab by remember{mutableIntStateOf(0)}
 var notice by remember{mutableStateOf("")}

 suspend fun addAction(which:String,delta:Int){
  c.store.edit{d->
   val today=LocalDate.now().toString()
   if(d[dateKey]!=today){d[dateKey]=today;d[pushKey]=0;d[sitKey]=0;d[squatKey]=0;d[runKey]=0}
   val key=when(which){"push"->pushKey;"sit"->sitKey;"squat"->squatKey;else->runKey}
   val cap=if(which=="run")10000 else 100
   val old=d[key]?:0
   val next=(old+delta).coerceIn(0,cap)
   val gain=(next-old).coerceAtLeast(0)
   d[key]=next
   if(gain>0){
    d[expKey]=(d[expKey]?:0)+(if(which=="run")gain/100 else gain)
    d[actionsKey]=(d[actionsKey]?:0L)+gain
    d[challengeProgressKey]=(d[challengeProgressKey]?:0)+gain
   }
   val done=(d[pushKey]?:0)>=100&&(d[sitKey]?:0)>=100&&(d[squatKey]?:0)>=100&&(d[runKey]?:0)>=10000
   if(done&&d[rewardedKey]!=today){
    d[rewardedKey]=today
    d[expKey]=(d[expKey]?:0)+500
    d[coinsKey]=(d[coinsKey]?:0)+100
    d[daysKey]=(d[daysKey]?:0)+1
    d[streakKey]=if(d[lastDoneKey]==LocalDate.now().minusDays(1).toString())(d[streakKey]?:0)+1 else 1
    d[lastDoneKey]=today
   }
  }
 }
 suspend fun joinChallenge(){
  c.store.edit{d->
   val today=LocalDate.now().toString()
   if(d[challengeKey]!=today){d[challengeKey]=today;d[challengesKey]=(d[challengesKey]?:0)+1;d[expKey]=(d[expKey]?:0)+50}
  }
 }
 suspend fun claimAchievement(id:String,xp:Int,coins:Int){
  c.store.edit{d->
   val claimed=(d[claimedKey]?: emptySet()).toMutableSet()
   if(claimed.add(id)){d[claimedKey]=claimed;d[expKey]=(d[expKey]?:0)+xp;d[coinsKey]=(d[coinsKey]?:0)+coins}
  }
 }
 suspend fun buy(item:String,cost:Int){
  c.store.edit{d->
   val inv=(d[inventoryKey]?: emptySet()).toMutableSet()
   val balance=d[coinsKey]?:0
   if(item !in inv&&balance>=cost){inv.add(item);d[inventoryKey]=inv;d[coinsKey]=balance-cost}
  }
 }
 suspend fun equip(item:String){c.store.edit{d->if(item in (d[inventoryKey]?:emptySet())||item=="Despertado")d[equippedKey]=item}}

 MaterialTheme(colorScheme=darkColorScheme(primary=cyan,background=bg,surface=panel)){
  Scaffold(containerColor=bg,bottomBar={
   NavigationBar(containerColor=Color(0xFF081321)){
    listOf("Sistema","Misiones","Logros","Inventario","Tienda","Desafíos","Jugador").forEachIndexed{i,label->
     NavigationBarItem(selected=tab==i,onClick={tab=i},icon={Text(listOf("⌂","⚔","✦","▣","◇","♛","◉")[i],color=cyan)},label={Text(label,fontSize=9.sp)})
    }
   }
  }){pad->
   when(tab){
    1->MissionScreen(p,pad){key,n->scope.launch{addAction(key,n)}}
    2->AchievementsScreen(p,pad){id,xp,coins->scope.launch{claimAchievement(id,xp,coins)}}
    3->InventoryScreen(p,pad){item->scope.launch{equip(item)}}
    4->ShopScreen(p,pad){item,cost->scope.launch{buy(item,cost)}}
    5->ChallengeScreen(p,pad,{scope.launch{joinChallenge();notice="DESAFÍO REGISTRADO • +50 EXP"}},{scope.launch{c.store.edit{d->val w=weekId();if(d[challengeRewardKey]!=w&&(d[challengeProgressKey]?:0)>=1000){d[challengeRewardKey]=w;d[expKey]=(d[expKey]?:0)+250;d[coinsKey]=(d[coinsKey]?:0)+75;d[challengeProgressKey]=0;notice="RECOMPENSA SEMANAL • +250 EXP • +75 MONEDAS"}}}})
    6->ProfileScreen(p,pad)
    else->Dashboard(p,pad,{tab=1},{tab=5})
   }
  }
 }
 if(notice.isNotBlank())AlertDialog(onDismissRequest={notice=""},confirmButton={TextButton(onClick={notice=""}){Text("ACEPTAR",color=cyan)}},title={Text("SYSTEM",color=cyan)},text={Text(notice,color=white)},containerColor=panel)
}

private data class Mission(val key:String,val title:String,val detail:String,val value:Int,val target:Int)
private fun missions(p:Player)=listOf(
 Mission("push","Flexiones","100 repeticiones",p.push,100),
 Mission("sit","Abdominales","100 repeticiones",p.sit,100),
 Mission("squat","Sentadillas","100 repeticiones",p.squat,100),
 Mission("run","Carrera","10 kilómetros",p.run,10000)
)
private data class Achievement(val id:String,val title:String,val detail:String,val xp:Int,val coins:Int,val unlocked:Boolean)
private fun achievements(p:Player)=listOf(
 Achievement("first_rep","Primer paso","Registrá tu primera repetición o tramo.",50,10,p.actions>=1),
 Achievement("first_quest","Despertar","Completá tu primera misión diaria.",150,40,p.days>=1),
 Achievement("streak3","Disciplina inicial","Alcanzá una racha de 3 días.",200,50,p.streak>=3),
 Achievement("streak7","Cazador constante","Alcanzá una racha de 7 días.",500,120,p.streak>=7),
 Achievement("actions1000","Mil acciones","Acumulá 1.000 acciones registradas.",250,60,p.actions>=1000),
 Achievement("challenges5","Espíritu competitivo","Participá en 5 desafíos.",300,80,p.challenges>=5),
 Achievement("level10","Poder creciente","Alcanzá el nivel 10.",400,100,p.level>=10)
)
private data class ShopItem(val id:String,val title:String,val description:String,val price:Int)
private val shopItems=listOf(
 ShopItem("title_shadow","Sombra","Título de cazador",150),
 ShopItem("title_iron","Acero","Título de cazador",250),
 ShopItem("frame_cyan","Marco Neón","Marco visual de perfil",300),
 ShopItem("theme_void","Tema Vacío","Apariencia oscura especial",500),
 ShopItem("title_monarch","Monarca","Título legendario",1000)
)

@Composable private fun Dashboard(p:Player,pad:PaddingValues,openMissions:()->Unit,openChallenges:()->Unit){
 LazyColumn(Modifier.fillMaxSize().padding(pad).padding(horizontal=18.dp),contentPadding=PaddingValues(vertical=20.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
  item{
   Text("SYSTEM INTERFACE  /  PLAYER CONNECTED",color=cyan,fontSize=10.sp,letterSpacing=2.sp)
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text("PLAYER STATUS",color=white,fontSize=23.sp,fontWeight=FontWeight.Black);RankTag(p.rank)}
  }
  item{PanelCard{
   Text("LEVEL  ${p.level}",color=white,fontSize=34.sp,fontWeight=FontWeight.Black)
   Text("RANK ${p.rank}  •  ${p.exp} EXP",color=cyan,fontWeight=FontWeight.Bold)
   ProgressBar((p.exp%500)/500f)
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){MiniStat("MONEDAS",p.coins.toString());MiniStat("RACHA","${p.streak} días");MiniStat("MISIONES",p.days.toString())}
   Text("TÍTULO EQUIPADO: ${p.equipped}",color=muted,fontSize=11.sp)
  }}
  item{PanelCard{
   Text("DAILY QUEST",color=cyan,fontWeight=FontWeight.Bold)
   Text("100 flexiones • 100 abdominales • 100 sentadillas • 10 km",color=white)
   Text("Límite de misión: 24 horas",color=muted,fontSize=11.sp)
   Text("${missions(p).count{it.value>=it.target}} / 4 objetivos completos",color=gold,fontWeight=FontWeight.Bold)
   ActionButton("ABRIR MISIONES",openMissions)
  }}
  item{PanelCard{
   Text("DESAFÍO SEMANAL",color=cyan,fontWeight=FontWeight.Bold)
   Text("Acumulá 1.000 acciones registradas esta semana.",color=white)
   ProgressBar(p.challengeProgress/1000f)
   Text("${p.challengeProgress.coerceAtMost(1000)} / 1.000 acciones • recompensa: 250 EXP + 75 monedas",color=muted,fontSize=11.sp)
   ActionButton("VER DESAFÍOS",openChallenges)
  }}
 }
}
@Composable private fun MissionScreen(p:Player,pad:PaddingValues,change:(String,Int)->Unit){
 LazyColumn(Modifier.fillMaxSize().padding(pad).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(bottom=20.dp)){
  item{Text("DAILY QUEST",color=cyan,letterSpacing=3.sp);Text("La misión del Sistema",color=white,fontSize=25.sp,fontWeight=FontWeight.Black);Text("Completá los cuatro objetivos dentro de 24 horas. Podés dividir las repeticiones en las series que necesites.",color=muted,fontSize=12.sp)}
  items(missions(p)){m->PanelCard{
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(m.title.uppercase(),color=cyan,fontWeight=FontWeight.Bold);Text(if(m.value>=m.target)"COMPLETADO" else "ACTIVO",color=if(m.value>=m.target)green else gold,fontSize=10.sp)}
   Text(m.detail,color=muted,fontSize=12.sp)
   ProgressBar(m.value.toFloat()/m.target)
   Text(if(m.key=="run")"${"%.1f".format(m.value/1000f)} / 10 km" else "${m.value} / 100 repeticiones",color=white,fontWeight=FontWeight.Bold)
   Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
    OutlinedButton(onClick={change(m.key,if(m.key=="run")-100 else -1)},enabled=m.value>0){Text("−")}
    ActionButton(if(m.key=="run")"+100 m" else "+1 rep"){change(m.key,if(m.key=="run")100 else 1)}
   }
  }}
  item{Text("Registrá actividad real. No hace falta hacer todas las repeticiones de una vez. Descansá y detenete si sentís dolor o mareos.",color=muted,fontSize=11.sp)}
 }
}
@Composable private fun AchievementsScreen(p:Player,pad:PaddingValues,claim:(String,Int,Int)->Unit){
 LazyColumn(Modifier.fillMaxSize().padding(pad).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(bottom=20.dp)){
  item{Text("ACHIEVEMENTS",color=cyan,letterSpacing=3.sp);Text("Registro de cazador",color=white,fontSize=25.sp,fontWeight=FontWeight.Black);Text("Desbloqueá hitos y reclamá sus recompensas una sola vez.",color=muted,fontSize=12.sp)}
  items(achievements(p)){a->PanelCard{
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(a.title,color=white,fontWeight=FontWeight.Bold);Text(if(a.unlocked)"DESBLOQUEADO" else "BLOQUEADO",color=if(a.unlocked)green else muted,fontSize=9.sp)}
   Text(a.detail,color=muted,fontSize=12.sp)
   Text("+${a.xp} EXP  •  +${a.coins} monedas",color=cyan,fontSize=11.sp)
   if(a.unlocked&&a.id !in p.claimed)ActionButton("RECLAMAR RECOMPENSA"){claim(a.id,a.xp,a.coins)}
   else if(a.id in p.claimed)Text("RECOMPENSA RECLAMADA",color=green,fontSize=10.sp)
  }}
 }
}
@Composable private fun InventoryScreen(p:Player,pad:PaddingValues,equip:(String)->Unit){
 LazyColumn(Modifier.fillMaxSize().padding(pad).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
  item{Text("INVENTORY",color=cyan,letterSpacing=3.sp);Text("Colección",color=white,fontSize=25.sp,fontWeight=FontWeight.Black);Text("Objetos cosméticos y títulos que ya desbloqueaste.",color=muted,fontSize=12.sp)}
  item{PanelCard{Text("TÍTULO ACTUAL",color=cyan);Text(p.equipped,color=white,fontSize=22.sp,fontWeight=FontWeight.Bold)}}
  if(p.inventory.isEmpty())item{PanelCard{Text("Inventario vacío",color=white);Text("Conseguí objetos en la tienda usando monedas del Sistema.",color=muted,fontSize=12.sp)}}
  items(p.inventory.toList().sorted()){id->PanelCard{
   Text(itemTitle(id),color=white,fontWeight=FontWeight.Bold)
   Text(itemDescription(id),color=muted,fontSize=12.sp)
   if(p.equipped==itemTitle(id))Text("EQUIPADO",color=green,fontSize=10.sp) else ActionButton("EQUIPAR"){equip(itemTitle(id))}
  }}
 }
}
@Composable private fun ShopScreen(p:Player,pad:PaddingValues,buy:(String,Int)->Unit){
 LazyColumn(Modifier.fillMaxSize().padding(pad).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
  item{Text("SYSTEM SHOP",color=cyan,letterSpacing=3.sp);Text("Tienda del cazador",color=white,fontSize=25.sp,fontWeight=FontWeight.Black);Text("Saldo: ${p.coins} monedas",color=gold,fontWeight=FontWeight.Bold)}
  items(shopItems){item->PanelCard{
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(item.title,color=white,fontWeight=FontWeight.Bold);Text("${item.price} ◈",color=gold,fontWeight=FontWeight.Bold)}
   Text(item.description,color=muted,fontSize=12.sp)
   when{
    item.id in p.inventory->Text("YA ESTÁ EN TU INVENTARIO",color=green,fontSize=10.sp)
    p.coins<item.price->Text("TE FALTAN ${item.price-p.coins} MONEDAS",color=muted,fontSize=10.sp)
    else->ActionButton("COMPRAR"){buy(item.id,item.price)}
   }
  }}
 }
}
@Composable private fun ChallengeScreen(p:Player,pad:PaddingValues,join:()->Unit,claim:()->Unit){
 LazyColumn(Modifier.fillMaxSize().padding(pad).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
  item{Text("HUNTER CHALLENGES",color=cyan,letterSpacing=3.sp);Text("Pruebas de cazador",color=white,fontSize=25.sp,fontWeight=FontWeight.Black);Text("Los desafíos personales se guardan localmente. La competencia global se habilitará al conectar el servidor.",color=muted,fontSize=12.sp)}
  item{PanelCard{
   Text("DESAFÍO DIARIO",color=cyan,fontWeight=FontWeight.Bold)
   Text("Inscribite en la prueba de hoy.",color=white)
   Text("Recompensa por participar: 50 EXP. Una participación por día.",color=muted,fontSize=12.sp)
   if(p.joined)Text("YA PARTICIPASTE HOY",color=green,fontWeight=FontWeight.Bold) else ActionButton("UNIRME AL DESAFÍO",join)
  }}
  item{PanelCard{
   Text("DESAFÍO SEMANAL",color=cyan,fontWeight=FontWeight.Bold)
   Text("Registrá 1.000 acciones durante la semana.",color=white)
   ProgressBar(p.challengeProgress/1000f)
   Text("${p.challengeProgress.coerceAtMost(1000)} / 1.000 acciones",color=muted)
   Text("Premio: 250 EXP + 75 monedas.",color=gold,fontSize=12.sp)
   ActionButton("RECLAMAR SI COMPLETÉ"){claim()}
  }}
 }
}
@Composable private fun ProfileScreen(p:Player,pad:PaddingValues){
 LazyColumn(Modifier.fillMaxSize().padding(pad).padding(18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
  item{Text("PLAYER PROFILE",color=cyan,letterSpacing=3.sp);Text("Cazador",color=white,fontSize=26.sp,fontWeight=FontWeight.Black)}
  item{PanelCard{
   Text("LV. ${p.level}  •  RANK ${p.rank}",color=cyan,fontWeight=FontWeight.Bold)
   Text("Título: ${p.equipped}",color=white)
   listOf("EXP total" to p.exp.toString(),"Monedas" to p.coins.toString(),"Acciones registradas" to p.actions.toString(),"Misiones diarias completas" to p.days.toString(),"Racha actual" to "${p.streak} días","Desafíos participados" to p.challenges.toString(),"Puntuación" to p.score.toString()).forEach{StatLine(it.first,it.second)}
  }}
 }
}
private fun itemTitle(id:String)=shopItems.firstOrNull{it.id==id}?.title?:id
private fun itemDescription(id:String)=shopItems.firstOrNull{it.id==id}?.description?:"Objeto del inventario"
@Composable private fun PanelCard(content:@Composable ColumnScope.()->Unit){
 Column(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(panel2,panel)),RoundedCornerShape(15.dp)).border(1.dp,cyan.copy(alpha=.22f),RoundedCornerShape(15.dp)).padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp),content=content)
}
@Composable private fun ProgressBar(value:Float){
 Box(Modifier.fillMaxWidth().height(8.dp).background(Color(0xFF1A3047),RoundedCornerShape(20.dp))){
  Box(Modifier.fillMaxWidth(value.coerceIn(0f,1f)).fillMaxHeight().background(Brush.horizontalGradient(listOf(Color(0xFF287BFF),cyan)),RoundedCornerShape(20.dp)))
 }
}
@Composable private fun RankTag(rank:String){Surface(color=panel2,shape=RoundedCornerShape(8.dp)){Text("RANK $rank",color=cyan,modifier=Modifier.padding(9.dp),fontWeight=FontWeight.Black)}}
@Composable private fun MiniStat(label:String,value:String){Column{Text(label,color=muted,fontSize=9.sp);Text(value,color=white,fontWeight=FontWeight.Bold)}}
@Composable private fun StatLine(label:String,value:String){Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(label,color=muted,fontSize=11.sp);Text(value,color=white,fontWeight=FontWeight.Bold)}}
@Composable private fun ActionButton(label:String,onClick:()->Unit){Button(onClick=onClick,colors=ButtonDefaults.buttonColors(containerColor=Color(0xFF287BFF)),shape=RoundedCornerShape(9.dp)){Text(label,color=white,fontWeight=FontWeight.Bold)}}
