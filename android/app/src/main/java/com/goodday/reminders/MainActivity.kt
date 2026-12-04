package com.goodday.reminders

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

private const val GREEN = 0xFF176B45.toInt()
private const val DARK = 0xFF173B2B.toInt()
private const val MUTED = 0xFF718078.toInt()
private const val BG = 0xFFF4F7F4.toInt()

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
    private lateinit var list:LinearLayout
    private lateinit var countLabel:TextView
    override fun onCreate(b:Bundle?){
        super.onCreate(b)
        window.statusBarColor=DARK
        window.navigationBarColor=BG
        val root=LinearLayout(this).apply{orientation=1;setBackgroundColor(BG)}
        val scroll=ScrollView(this).apply{setFillViewport(true)}
        val content=LinearLayout(this).apply{orientation=1;setPadding(20,22,20,28)}
        val hero=LinearLayout(this).apply{orientation=1;gravity=Gravity.CENTER_VERTICAL;setPadding(22,24,22,24);background=shape(DARK,24)}
        hero.addView(label("GOOD DAY  ☀",13,0xFFB9E5C9.toInt(),true))
        hero.addView(label("خلّ يومك أجمل",27,0xFFFFFFFF.toInt(),true).apply{setPadding(0,8,0,4)})
        hero.addView(label("تذكيراتك اليومية بصوت هاتفك",14,0xFFD7E9DE.toInt(),false))
        content.addView(hero,LinearLayout.LayoutParams(-1,-2))
        val heading=LinearLayout(this).apply{gravity=Gravity.CENTER_VERTICAL;orientation=0;setPadding(2,22,2,12)}
        heading.addView(label("تذكيراتك",21,DARK,true),LinearLayout.LayoutParams(0,-2,1f))
        countLabel=label("",13,MUTED,false);heading.addView(countLabel)
        content.addView(heading)
        content.addView(button("＋   إضافة تذكير جديد",GREEN){addReminder()},LinearLayout.LayoutParams(-1,54).apply{bottomMargin=10})
        val permission=button("إعداد أذونات التنبيه",0xFFE5EFE8.toInt()){permissions()}
        permission.setTextColor(DARK)
        content.addView(permission,LinearLayout.LayoutParams(-1,48).apply{bottomMargin=16})
        list=LinearLayout(this).apply{orientation=1}
        content.addView(list)
        content.addView(label("يستخدم Good Day أصوات تحويل النص إلى كلام الموجودة في هاتفك.",12,MUTED,false).apply{setPadding(4,18,4,0)})
        scroll.addView(content);root.addView(scroll);setContentView(root)
        render()
        if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS),10)
    }
    private fun dp(v:Int)= (v*resources.displayMetrics.density).toInt()
    private fun shape(color:Int,radius:Int)=GradientDrawable().apply{setColor(color);cornerRadius=dp(radius).toFloat()}
    private fun label(s:String,size:Int,color:Int,bold:Boolean)=TextView(this).apply{text=s;textSize=size.toFloat();setTextColor(color);typeface=if(bold)Typeface.create("sans-serif",Typeface.BOLD) else Typeface.create("sans-serif",Typeface.NORMAL)}
    private fun button(s:String,color:Int,action:()->Unit)=Button(this).apply{text=s;textSize=15f;isAllCaps=false;typeface=Typeface.DEFAULT_BOLD;setTextColor(if(color==GREEN)0xFFFFFFFF.toInt() else DARK);background=shape(color,16);stateListAnimator=null;setOnClickListener{action()}}
    private fun addReminder(){
        val box=LinearLayout(this).apply{orientation=1;setPadding(dp(8),dp(4),dp(8),0)}
        val title=EditText(this).apply{hint="مثلاً: شرب الماء";textSize=16f;setSingleLine(true)}
        val msg=EditText(this).apply{hint="ما العبارة التي تريد سماعها؟";textSize=15f;minLines=2;gravity=Gravity.TOP}
        val daily=CheckBox(this).apply{text="يتكرر كل يوم";isChecked=true;setTextColor(DARK)}
        var h=8;var m=0
        val timeText=label("◷   08:00",16,GREEN,true).apply{gravity=Gravity.CENTER;setPadding(0,dp(12),0,dp(12))}
        val time=button("اختيار وقت التذكير",0xFFE5EFE8.toInt()){
            TimePickerDialog(this,{_,hh,mm->h=hh;m=mm;timeText.text="◷   "+String.format("%02d:%02d",h,m)},h,m,true).show()
        }
        time.setTextColor(DARK)
        box.addView(title);box.addView(msg);box.addView(time);box.addView(timeText);box.addView(daily)
        AlertDialog.Builder(this).setTitle("تذكير جديد").setView(box).setPositiveButton("حفظ"){_,_->
            val n=title.text.toString().trim()
            if(n.isNotEmpty()){
                val r=Reminder((System.currentTimeMillis()%Int.MAX_VALUE).toInt(),n,msg.text.toString().ifBlank{n},h,m,daily.isChecked)
                val a=Data.all(this);a.add(r);Data.save(this,a);Alarms.set(this,r);render()
            }else Toast.makeText(this,"اكتب اسم التذكير أولاً",Toast.LENGTH_SHORT).show()
        }.setNegativeButton("إلغاء",null).show()
    }
    private fun render(){
        list.removeAllViews()
        val all=Data.all(this)
        countLabel.text=all.count{it.enabled}.toString()+" نشط"
        if(all.isEmpty()){
            val empty=LinearLayout(this).apply{orientation=1;gravity=Gravity.CENTER;setPadding(18,dp(30),18,dp(30));background=shape(0xFFFFFFFF.toInt(),20)}
            empty.addView(label("☀",34,GREEN,true).apply{gravity=Gravity.CENTER})
            empty.addView(label("لا توجد تذكيرات حتى الآن",17,DARK,true).apply{gravity=Gravity.CENTER;setPadding(0,dp(10),0,dp(5))})
            empty.addView(label("أضف أول تذكير، ودع هاتفك يذكّرك به.",13,MUTED,false).apply{gravity=Gravity.CENTER})
            list.addView(empty);return
        }
        all.forEach{r->
            val card=LinearLayout(this).apply{orientation=1;setPadding(dp(16),dp(14),dp(16),dp(12));background=shape(0xFFFFFFFF.toInt(),20)}
            val top=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER_VERTICAL}
            top.addView(label(if(r.enabled)"●" else "○",14,if(r.enabled)GREEN else MUTED,true))
            top.addView(label("  "+r.title,17,DARK,true),LinearLayout.LayoutParams(0,-2,1f))
            top.addView(label(String.format("%02d:%02d",r.hour,r.minute),18,GREEN,true))
            card.addView(top)
            card.addView(label(r.message,14,MUTED,false).apply{setPadding(0,dp(8),0,dp(8))})
            val foot=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER_VERTICAL}
            foot.addView(label(if(r.daily)"يومي" else "مرة واحدة",12,MUTED,false),LinearLayout.LayoutParams(0,-2,1f))
            val toggle=TextView(this).apply{text=if(r.enabled)"إيقاف" else "تشغيل";textSize=13f;setTextColor(GREEN);setPadding(dp(12),dp(8),dp(12),dp(8));setOnClickListener{
                val u=r.copy(enabled=!r.enabled);val updated=Data.all(this@MainActivity).map{if(it.id==r.id)u else it};Data.save(this@MainActivity,updated)
                if(u.enabled)Alarms.set(this@MainActivity,u)else Alarms.cancel(this@MainActivity,r);render()
            }}
            val delete=TextView(this).apply{text="حذف";textSize=13f;setTextColor(0xFFB54747.toInt());setPadding(dp(12),dp(8),dp(4),dp(8));setOnClickListener{
                AlertDialog.Builder(this@MainActivity).setMessage("هل تريد حذف هذا التذكير؟").setNegativeButton("إلغاء",null).setPositiveButton("حذف"){_,_->Alarms.cancel(this@MainActivity,r);Data.save(this@MainActivity,Data.all(this@MainActivity).filterNot{it.id==r.id});render()}.show()
            }}
            foot.addView(toggle);foot.addView(delete);card.addView(foot)
            list.addView(card,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(12)})
        }
    }
    private fun permissions(){
        if(Build.VERSION.SDK_INT>=31){
            val am=getSystemService(AlarmManager::class.java)
            if(!am.canScheduleExactAlarms())startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+packageName)))
            else Toast.makeText(this,"إذن التنبيه الدقيق مفعّل",Toast.LENGTH_SHORT).show()
        }else Toast.makeText(this,"التنبيه متاح على هذا الإصدار",Toast.LENGTH_SHORT).show()
    }
}
class AlarmReceiver:BroadcastReceiver(){
    override fun onReceive(c:Context,i:Intent){
        val m=i.getStringExtra("message").orEmpty()
        val s=Intent(c,SpeechService::class.java).putExtra("message",m)
        if(Build.VERSION.SDK_INT>=26)c.startForegroundService(s)else c.startService(s)
        if(i.getBooleanExtra("daily",true)){
            val id=i.getIntExtra("id",-1)
            Data.all(c).firstOrNull{it.id==id&&it.enabled}?.let{Alarms.set(c,it)}
        }
    }
}
class BootReceiver:BroadcastReceiver(){override fun onReceive(c:Context,i:Intent){Alarms.restore(c)}}
