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
    private var ready=false
    private var pendingWords=""
    private var latestStartId=0
    private val channel="goodday_voice"

    override fun onCreate(){
        super.onCreate()
        if(Build.VERSION.SDK_INT>=26){
            val c=NotificationChannel(channel,"Good Day - التذكيرات الصوتية",NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(c)
        }
        engine=TextToSpeech(this,this)
        engine?.setOnUtteranceProgressListener(object:UtteranceProgressListener(){
            override fun onStart(id:String?){}
            override fun onDone(id:String?){stopSelfResult(latestStartId)}
            @Deprecated("Deprecated") override fun onError(id:String?){stopSelfResult(latestStartId)}
        })
    }
    override fun onStartCommand(i:Intent?,flags:Int,startId:Int):Int{
        latestStartId=startId
        pendingWords=i?.getStringExtra("message").orEmpty()
        val n=if(Build.VERSION.SDK_INT>=26)Notification.Builder(this,channel)else Notification.Builder(this)
        startForeground(8,n.setContentTitle("Good Day ☀️").setContentText(pendingWords.ifBlank{"لديك تذكير جديد"}).setSmallIcon(android.R.drawable.ic_lock_idle_alarm).build())
        if(ready) speak(pendingWords)
        return START_NOT_STICKY
    }
    override fun onInit(status:Int){
        if(status==TextToSpeech.SUCCESS){
            val result=engine?.setLanguage(Locale("ar")) ?: TextToSpeech.ERROR
            ready=result!=TextToSpeech.ERROR && result!=TextToSpeech.LANG_MISSING_DATA && result!=TextToSpeech.LANG_NOT_SUPPORTED
            val chosen=getSharedPreferences("gd",0).getString("voice_name","")
            if(!chosen.isNullOrBlank()) engine?.voices?.firstOrNull{it.name==chosen}?.let{engine?.voice=it}
            engine?.setSpeechRate(1f)
            if(ready && pendingWords.isNotBlank()) speak(pendingWords)
        }
    }
    private fun speak(words:String){
        if(words.isBlank()){stopSelfResult(latestStartId);return}
        engine?.speak(words,TextToSpeech.QUEUE_FLUSH,null,"gd-"+latestStartId)
    }
    override fun onDestroy(){engine?.stop();engine?.shutdown();super.onDestroy()}
    override fun onBind(i:Intent?):IBinder?=null
}