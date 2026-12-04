package com.goodday.reminders

import android.app.*
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

class SpeechService:Service(),TextToSpeech.OnInitListener{
    private var engine:TextToSpeech?=null
    private var words=""
    private val channel="goodday_voice"
    override fun onCreate(){super.onCreate();if(Build.VERSION.SDK_INT>=26){val c=NotificationChannel(channel,"Good Day - التذكيرات الصوتية",NotificationManager.IMPORTANCE_HIGH);getSystemService(NotificationManager::class.java).createNotificationChannel(c)};engine=TextToSpeech(this,this)}
    override fun onStartCommand(i:Intent?,flags:Int,startId:Int):Int{
        words=i?.getStringExtra("message").orEmpty()
        val n=if(Build.VERSION.SDK_INT>=26)Notification.Builder(this,channel)else Notification.Builder(this)
        startForeground(8,n.setContentTitle("Good Day ☀️").setContentText(words).setSmallIcon(android.R.drawable.ic_lock_idle_alarm).build())
        return START_NOT_STICKY
    }
    override fun onInit(status:Int){
        if(status==TextToSpeech.SUCCESS){engine?.language=Locale("ar");engine?.setSpeechRate(1f)
            engine?.setOnUtteranceProgressListener(object:UtteranceProgressListener(){
                override fun onStart(id:String?){}
                override fun onDone(id:String?){stopSelf()}
                @Deprecated("Deprecated") override fun onError(id:String?){stopSelf()}
            })
            if(words.isNotBlank())engine?.speak(words,TextToSpeech.QUEUE_FLUSH,null,"gd-voice")else stopSelf()
        }else stopSelf()
    }
    override fun onDestroy(){engine?.stop();engine?.shutdown();super.onDestroy()}
    override fun onBind(i:Intent?):IBinder?=null
}
