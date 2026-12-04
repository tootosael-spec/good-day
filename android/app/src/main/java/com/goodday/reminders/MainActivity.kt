package com.goodday.reminders

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

data class Reminder(val id:Int,val title:String,val message:String,val hour:Int,val minute:Int,val daily:Boolean,val enabled:Boolean=true) {
    fun json()=JSONObject().apply { put("id",id);put("title",title);put("message",message);put("hour",hour);put("minute",minute);put("daily",daily);put("enabled",enabled) }
}
object Data {
    fun all(c:Context):MutableList<Reminder>{
        val a=JSONArray(c.getSharedPreferences("gd",0).getString("items","[]"))
        return MutableList(a.length()){ val o=a.getJSONObject(it); Reminder(o.getInt("id"),o.getString("title"),o.getString("message"),o.getInt("hour"),o.getInt("minute"),o.optBoolean("daily",true),o.optBoolean("enabled",true)) }
    }
    fun save(c:Context,l:List<Reminder>){val a=JSONArray();l.forEach{a.put(it.json())};c.getSharedPreferences("gd",0).edit().putString("items",a.toString()).apply()}
}
object Alarms {
    fun set(c:Context,r:Reminder){
        if(!r.enabled)return
        val i=Intent(c,AlarmReceiver::class.java).putExtra("id",r.id).putExtra("message",r.message).putExtra("daily",r.daily)
        val p=PendingIntent.getBroadcast(c,r.id,i,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val t=Calendar.getInstance().apply{set(Calendar.HOUR_OF_DAY,r.hour);set(Calendar.MINUTE,r.minute);set(Calendar.SECOND,0);set(Calendar.MILLISECOND,0);if(timeInMillis<=System.currentTimeMillis())add(Calendar.DAY_OF_YEAR,1)}
        val am=c.getSystemService(AlarmManager::class.java)
        if(Build.VERSION.SDK_INT>=31 && am.canScheduleExactAlarms()) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,t.timeInMillis,p)
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,t.timeInMillis,p)
    }
    fun cancel(c:Context,r:Reminder){val p=PendingIntent.getBroadcast(c,r.id,Intent(c,AlarmReceiver::class.java),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE);c.getSystemService(AlarmManager::class.java).cancel(p)}
    fun restore(c:Context){Data.all(c).filter{it.enabled}.forEach{set(c,it)}}
}
class MainActivity:Activity(){
    lateinit var list:LinearLayout
    override fun onCreate(b:Bundle?){super.onCreate(b);window.statusBarColor=0xff205b32.toInt()
        val root=LinearLayout(this).apply{orientation=1;setPadding(20,24,20,20);setBackgroundColor(0xfff4f7f4.toInt())}
        root.addView(TextView(this).apply{text="☀️ Good Day\nيومك يبدأ بخطوة جميلة";textSize=25f;gravity=Gravity.CENTER;setTextColor(0xff205b32.toInt())})
        root.addView(Button(this).apply{text="＋ إضافة تذكير";setOnClickListener{add()}})
        root.addView(Button(this).apply{text="تفعيل أذونات التنبيه";setOnClickListener{permissions()}})
        list=LinearLayout(this).apply{orientation=1};root.addView(ScrollView(this).apply{addView(list)},LinearLayout.LayoutParams(-1,0,1f))
        setContentView(root);render()
        if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS),10)
    }
    fun add(){
        val box=LinearLayout(this).apply{orientation=1}
        val title=EditText(this).apply{hint="اسم التذكير"}
        val msg=EditText(this).apply{hint="الرسالة التي سينطقها الهاتف"}
        val daily=CheckBox(this).apply{text="يتكرر يومياً";isChecked=true}
        var h=8;var m=0
        val time=Button(this).apply{text="اختيار الوقت";setOnClickListener{TimePickerDialog(this@MainActivity,{_,hh,mm->h=hh;m=mm;text="الوقت %02d:%02d".format(h,m)},h,m,true).show()}}
        box.addView(title);box.addView(msg);box.addView(time);box.addView(daily)
        AlertDialog.Builder(this).setTitle("تذكير جديد").setView(box).setPositiveButton("حفظ"){_,_->
            val n=title.text.toString().trim()
            if(n.isNotEmpty()){val r=Reminder((System.currentTimeMillis()%Int.MAX_VALUE).toInt(),n,msg.text.toString().ifBlank{n},h,m,daily.isChecked);val a=Data.all(this);a.add(r);Data.save(this,a);Alarms.set(this,r);render()}
        }.setNegativeButton("إلغاء",null).show()
    }
    fun render(){list.removeAllViews();val all=Data.all(this)
        if(all.isEmpty())list.addView(TextView(this).apply{text="لا توجد تذكيرات بعد.";textSize=18f;setPadding(8,30,8,30)})
        all.forEach{r->val row=LinearLayout(this).apply{orientation=1;setPadding(12,10,12,10);setBackgroundColor(-1)}
            row.addView(TextView(this).apply{text="🔔 ${r.title}  %02d:%02d".format(r.hour,r.minute);textSize=18f;setTextColor(0xff205b32.toInt())})
            row.addView(TextView(this).apply{text=r.message})
            row.addView(LinearLayout(this).apply{
                addView(Button(this@MainActivity).apply{text=if(r.enabled)"إيقاف" else "تشغيل";setOnClickListener{val u=r.copy(enabled=!r.enabled);Data.save(this@MainActivity,Data.all(this@MainActivity).map{if(it.id==r.id)u else it});if(u.enabled)Alarms.set(this@MainActivity,u)else Alarms.cancel(this@MainActivity,r);render()}})
                addView(Button(this@MainActivity).apply{text="حذف";setOnClickListener{Alarms.cancel(this@MainActivity,r);Data.save(this@MainActivity,Data.all(this@MainActivity).filterNot{it.id==r.id});render()}})
            })
            list.addView(row)
        }
    }
    fun permissions(){if(Build.VERSION.SDK_INT>=31){val am=getSystemService(AlarmManager::class.java);if(!am.canScheduleExactAlarms())startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:$packageName")))else Toast.makeText(this,"إذن التنبيه الدقيق مفعّل",0).show()}else Toast.makeText(this,"التنبيه متاح",0).show()}
}
class AlarmReceiver:BroadcastReceiver(){
    override fun onReceive(c:Context,i:Intent){val m=i.getStringExtra("message").orEmpty();val s=Intent(c,SpeechService::class.java).putExtra("message",m);if(Build.VERSION.SDK_INT>=26)c.startForegroundService(s)else c.startService(s)
        if(i.getBooleanExtra("daily",true)){val id=i.getIntExtra("id",-1);Data.all(c).firstOrNull{it.id==id&&it.enabled}?.let{Alarms.set(c,it)}}
    }
}
class BootReceiver:BroadcastReceiver(){override fun onReceive(c:Context,i:Intent){Alarms.restore(c)}}
