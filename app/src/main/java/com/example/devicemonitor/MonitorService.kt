package com.example.devicemonitor

import android.app.*
import android.appwidget.AppWidgetManager
import android.content.*
import android.content.pm.ServiceInfo
import android.os.*
import androidx.core.app.NotificationCompat

class MonitorService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private val loop = object : Runnable { override fun run() { refreshWidgets(); val p=getSharedPreferences("widget_settings", MODE_PRIVATE); if(p.getBoolean("monitoring",false)) handler.postDelayed(this, p.getInt("interval",15).coerceIn(5,60)*1000L) else stopSelf() } }
    override fun onCreate() { super.onCreate(); val channel=NotificationChannel("device_monitor", "Device Monitor", NotificationManager.IMPORTANCE_LOW); getSystemService(NotificationManager::class.java).createNotificationChannel(channel); val n=NotificationCompat.Builder(this,"device_monitor").setSmallIcon(android.R.drawable.ic_menu_info_details).setContentTitle("Device Monitor").setContentText("端末情報を監視中").setOngoing(true).build(); if(Build.VERSION.SDK_INT>=29) startForeground(41,n,ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC) else startForeground(41,n) }
    // Android 15: dataSyncタイプのFGSは24時間で最大6時間。タイムアウト時に自分で止める
    override fun onTimeout(startId:Int, fgsType:Int) { stopSelf() }
    override fun onStartCommand(intent: Intent?, flags:Int, startId:Int):Int { handler.removeCallbacks(loop); handler.post(loop); return START_STICKY }
    private fun refreshWidgets() { val mgr=AppWidgetManager.getInstance(this); val ids=mgr.getAppWidgetIds(ComponentName(this,MonitorWidgetProvider::class.java)); ids.forEach { MonitorWidgetProvider.updateOne(this,mgr,it) } }
    override fun onDestroy(){ handler.removeCallbacks(loop); super.onDestroy() }
    override fun onBind(intent:Intent?):IBinder?=null
}

class MonitorBootReceiver : BroadcastReceiver() { override fun onReceive(context:Context,intent:Intent) { if(intent.action==Intent.ACTION_BOOT_COMPLETED && context.getSharedPreferences("widget_settings",0).getBoolean("monitoring",false)) { try { context.startForegroundService(Intent(context,MonitorService::class.java)) } catch(_:Exception) { /* Android 15ではBOOT_COMPLETEDからdataSync FGSを開始できない場合がある */ } } } }
