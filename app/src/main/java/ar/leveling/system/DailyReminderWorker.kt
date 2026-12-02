package ar.leveling.system
import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.Worker
import androidx.work.WorkerParameters
class DailyReminderWorker(c:Context,p:WorkerParameters):Worker(c,p){
 override fun doWork():Result{
  if(Build.VERSION.SDK_INT>=33&&ContextCompat.checkSelfPermission(applicationContext,Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)return Result.success()
  val manager=applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
  if(Build.VERSION.SDK_INT>=26)manager.createNotificationChannel(NotificationChannel("leveling_daily","LEVELING",NotificationManager.IMPORTANCE_DEFAULT))
  val n=NotificationCompat.Builder(applicationContext,"leveling_daily").setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("LEVELING • Misión diaria").setContentText("Tus objetivos del Sistema siguen disponibles. Registrá tu progreso.").setAutoCancel(true).build()
  manager.notify(1001,n);return Result.success()
 }
}