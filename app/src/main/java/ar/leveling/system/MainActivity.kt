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
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.Duration
import java.util.concurrent.TimeUnit

private val android.content.Context.store by preferencesDataStore("leveling")
private val bg=Color(0xFF050B16); private val panel=Color(0xFF10243A); private val cyan=Color(0xFF42C8FF); private val white=Color(0xFFEAF6FF); private val muted=Color(0xFF8DA9C4)
private val dateKey=stringPreferencesKey("date"); private val pushKey=intPreferencesKey("push"); private val sitKey=intPreferencesKey("sit"); private val squatKey=intPreferencesKey("squat"); private val runKey=intPreferencesKey("run")
private val expKey=intPreferencesKey("exp"); private val coinsKey=intPreferencesKey("coins"); private val actionsKey=longPreferencesKey("actions"); private val daysKey=intPreferencesKey("days"); private val streakKey=intPreferencesKey("streak"); private val lastDoneKey=stringPreferencesKey("last_done"); private val challengeKey=stringPreferencesKey("challenge_day"); private val challengesKey=intPreferencesKey("challenges"); private val rewardedKey=stringPreferencesKey("rewarded")
data class Player(val push:Int=0,val sit:Int=0,val squat:Int=0,val run:Int=0,val exp:Int=0,val coins:Int=0,val actions:Long=0,val days:Int=0,val streak:Int=0,val challenges:Int=0,val joined:Boolean=false){
 val level get()=exp/500+1
 val rank get()=when(level){in 1..4->"E";in 5..9->"D";in 10..16->"C";in 17..24->"B";in 25..34->"A";in 35..49->"S";else->"NACIONAL"}
 val score get()=actions+exp+days*500L+streak*100L+challenges*250L
}
class MainActivity:ComponentActivity(){
 private val permission=registerForActivityResult(ActivityResultContracts.RequestPermission()){}
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState)
  val now=LocalDateTime.now()
  var next=LocalDateTime.of(LocalDate.now(),LocalTime.of(20,30))
  if(!next.isAfter(now))next=next.plusDays(1)
  val delay=Duration.between(now,next).toMillis().coerceAtLeast(0)
  val request=PeriodicWorkRequestBuilder<DailyReminderWorker>(24,TimeUnit.HOURS).setInitialDelay(delay,TimeUnit.MILLISECONDS).build()
  WorkManager.getInstance(this).enqueueUniquePeriodicWork("leveling-reminder",ExistingPeriodicWorkPolicy.UPDATE,request)
  if(Build.VERSION.SDK_INT>=33&&ContextCompat.checkSelfPermission(this,Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)permission.launch(Manifest.permission.POST_NOTIFICATIONS)
  setContent{App(this)}
 }
}
private fun playerFlow(c:android.content.Context)=c.store.data.map{d->
 val today=LocalDate.now().toString()
 if(d[dateKey]!=today)Player(exp=d[expKey]?:0,coins=d[coinsKey]?:0,actions=d[actionsKey]?:0L,days=d[daysKey]?:0,streak=d[streakKey]?:0,challenges=d[challengesKey]?:0,joined=d[challengeKey]==today)
 else Player(d[pushKey]?:0,d[sitKey]?:0,d[squatKey]?:0,d[runKey]?:0,d[expKey]?:0,d[coinsKey]?:0,d[actionsKey]?:0L,d[daysKey]?:0,d[streakKey]?:0,d[challengesKey]?:0,d[challengeKey]==today)
}
@Composable private fun App(c:android.content.Context){
 val p by playerFlow(c).collectAsState(Player()); val scope=rememberCoroutineScope(); var tab by remember{mutableIntStateOf(0)}
 suspend fun action(which:String,delta:Int){c.store.edit{d->
  val today=LocalDate.now().toString()
  if(d[dateKey]!=today){d[dateKey]=today;d[pushKey]=0;d[sitKey]=0;d[squatKey]=0;d[runKey]=0}
  val key=when(which){"push"->pushKey;"sit"->sitKey;"squat"->squatKey;else->runKey}; val cap=if(which=="run")10000 else 100
  val old=d[key]?:0; val next=(old+delta).coerceIn(0,cap); val gain=(next-old).coerceAtLeast(0); d[key]=next
  if(gain>0){d[expKey]=(d[expKey]?:0)+(if(which=="run")gain/100 else gain);d[actionsKey]=(d[actionsKey]?:0L)+gain}
  val done=(d[pushKey]?:0)>=100&&(d[sitKey]?:0)>=100&&(d[squatKey]?:0)>=100&&(d[runKey]?:0)>=10000
  if(done&&d[rewardedKey]!=today){d[rewardedKey]=today;d[expKey]=(d[expKey]?:0)+500;d[coinsKey]=(d[coinsKey]?:0)+100;d[daysKey]=(d[daysKey]?:0)+1;d[streakKey]=if(d[lastDoneKey]==LocalDate.now().minusDays(1).toString())(d[streakKey]?:0)+1 else 1;d[lastDoneKey]=today}
 }}
 MaterialTheme(colorScheme=darkColorScheme(primary=cyan,background=bg,surface=panel)){
  Scaffold(containerColor=bg,bottomBar={NavigationBar(containerColor=Color(0xFF081321)){listOf("Sistema","Misiones","Liga","Jugador").forEachIndexed{i,s->NavigationBarItem(selected=tab==i,onClick={tab=i},icon={Text(listOf("⌂","⚔","♛","◉")[i],color=cyan)},label={Text(s)})}}}){pad->
   when(tab){1->Missions(p,pad){k,n->scope.launch{action(k,n)}};2->League(p,pad);3->Profile(p,pad);else->Home(p,pad,{tab=1},{scope.launch{c.store.edit{d->val today=LocalDate.now().toString();if(d[challengeKey]!=today){d[challengeKey]=today;d[challengesKey]=(d[challengesKey]?:0)+1;d[expKey]=(d[expKey]?:0)+50}}}})}
  }
 }
}
private data class Mission(val key:String,val title:String,val value:Int,val target:Int)
private fun missions(p:Player)=listOf(Mission("push","Flexiones",p.push,100),Mission("sit","Abdominales",p.sit,100),Mission("squat","Sentadillas",p.squat,100),Mission("run","Carrera",p.run,10000))
@Composable private fun Home(p:Player,pad:PaddingValues,open:()->Unit,challenge:()->Unit){
 Column(Modifier.fillMaxSize().padding(pad).padding(18.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
  Text("SYSTEM INTERFACE",color=cyan,letterSpacing=3.sp)
  BoxCard{Text("PLAYER STATUS",color=cyan);Text("LEVEL ${p.level}",color=white,fontSize=34.sp,fontWeight=FontWeight.Black);Text("RANK ${p.rank} • ${p.exp} EXP",color=cyan);Text("COINS ${p.coins}  •  RACHA ${p.streak} días",color=muted);Text("Objetivos completados: ${missions(p).count{it.value>=it.target}}/4",color=white)}
  BoxCard{Text("DAILY QUEST",color=cyan);Text("100 flexiones • 100 abdominales • 100 sentadillas • 10 km",color=white);Text("Misión original de Jinwoo • límite de 24 horas",color=muted);ActionButton("ABRIR MISIONES",open)}
  BoxCard{Text("DESAFÍO DIARIO",color=cyan);Text("Participá y sumá puntos de competencia.",color=white);ActionButton("PARTICIPAR  +50 EXP",challenge)}
 }
}
@Composable private fun Missions(p:Player,pad:PaddingValues,change:(String,Int)->Unit){
 LazyColumn(Modifier.fillMaxSize().padding(pad).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(bottom=20.dp)){
  item{Text("DAILY QUEST",color=cyan);Text("Preparación para volverse fuerte",color=white,fontSize=23.sp,fontWeight=FontWeight.Black);Text("100 flexiones, 100 abdominales, 100 sentadillas y 10 km en 24 horas.",color=muted)}
  items(missions(p)){m->BoxCard{
   Text(m.title.uppercase(),color=cyan,fontWeight=FontWeight.Bold)
   Text(if(m.key=="run")"${String.format("%.1f",m.value/1000f)} / 10 km" else "${m.value} / 100 repeticiones",color=white)
   LinearProgressIndicator(progress={m.value.toFloat()/m.target},color=cyan,trackColor=Color(0xFF1A3047),modifier=Modifier.fillMaxWidth())
   Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){OutlinedButton(onClick={change(m.key,if(m.key=="run")-100 else -1)},enabled=m.value>0){Text("−")};ActionButton(if(m.key=="run")"+100 m" else "+1 rep"){change(m.key,if(m.key=="run")100 else 1)}}
  }}
  item{Text("Registrá únicamente lo que hiciste. Detenete ante dolor, mareos o malestar.",color=muted,fontSize=11.sp)}
 }
}
@Composable private fun League(p:Player,pad:PaddingValues){
 Column(Modifier.fillMaxSize().padding(pad).padding(18.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
  Text("HUNTER LEAGUE",color=cyan);Text("Competencia",color=white,fontSize=26.sp,fontWeight=FontWeight.Black)
  BoxCard{Text("PUNTUACIÓN PERSONAL",color=cyan);Text(p.score.toString(),color=white,fontSize=34.sp,fontWeight=FontWeight.Black);Text("Acciones + EXP + días completos + racha + desafíos.",color=muted)}
  BoxCard{Text("RANKING GLOBAL",color=cyan);Text("Pendiente de conectar cuentas y servidor. No mostramos puestos ficticios.",color=white)}
 }
}
@Composable private fun Profile(p:Player,pad:PaddingValues){
 Column(Modifier.fillMaxSize().padding(pad).padding(18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
  Text("PLAYER PROFILE",color=cyan);Text("Cazador",color=white,fontSize=26.sp,fontWeight=FontWeight.Black)
  BoxCard{listOf("Nivel" to p.level.toString(),"Rango" to p.rank,"EXP" to p.exp.toString(),"Monedas" to p.coins.toString(),"Acciones" to p.actions.toString(),"Misiones completas" to p.days.toString(),"Racha" to p.streak.toString(),"Desafíos" to p.challenges.toString()).forEach{Text(it.first+" : "+it.second,color=white)}}
 }
}
@Composable private fun BoxCard(content:@Composable ColumnScope.()->Unit){Column(Modifier.fillMaxWidth().background(panel,RoundedCornerShape(14.dp)).border(1.dp,cyan.copy(alpha=.25f),RoundedCornerShape(14.dp)).padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp),content=content)}
@Composable private fun ActionButton(label:String,onClick:()->Unit){Button(onClick=onClick,colors=ButtonDefaults.buttonColors(containerColor=Color(0xFF287BFF))){Text(label,color=white,fontWeight=FontWeight.Bold)}}
