package local.momo;
import android.app.*;
import android.content.*;
import android.net.Uri;
import java.time.*;
import java.time.format.*;
import java.util.*;

public class Alerts extends BroadcastReceiver {
    static final String CHANNEL="study";
    static SharedPreferences prefs(Context c){return c.getSharedPreferences("studyTimes",0);}
    static long time(Context c,long id){return prefs(c).getLong(""+id,0);}
    static String format(long t){
        return Instant.ofEpochMilli(t).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("EEE d MMM, HH:mm"));
    }
    static boolean enabled(Context c){
        NotificationManager m=c.getSystemService(NotificationManager.class);
        m.createNotificationChannel(new NotificationChannel(CHANNEL,"Study reminders",NotificationManager.IMPORTANCE_HIGH));
        return m.areNotificationsEnabled()&&m.getNotificationChannel(CHANNEL).getImportance()!=NotificationManager.IMPORTANCE_NONE;
    }
    static void show(Context c,long id,String title,String text){
        if(!enabled(c))return;
        Intent open=new Intent(c,Home.class).setData(Uri.parse("momo://study/"+id)).putExtra("entry",id);
        PendingIntent tap=PendingIntent.getActivity(c,0,open,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        Notification n=new Notification.Builder(c,CHANNEL)
            .setSmallIcon(android.R.drawable.ic_popup_reminder).setContentTitle(title)
            .setContentText(text).setStyle(new Notification.BigTextStyle().bigText(text))
            .setVisibility(Notification.VISIBILITY_SECRET).setContentIntent(tap).setAutoCancel(true).build();
        try{c.getSystemService(NotificationManager.class).notify(""+id,1,n);}
        catch(SecurityException ignored){}
    }
    static void inspect(Context c,Index x){
        if(!Study.TASK.matcher(x.body).find())return;
        LocalDateTime next=Study.suggest(x,LocalDateTime.now());
        String action="Tap to review and set a reminder";
        if(next!=null){
            long t=next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
            set(c,x.id,t);action="Reminder around "+format(t)+" - tap to edit";
        }
        show(c,x.change?"Check a study update":"Possible study task",x,action);
    }
    private static void show(Context c,String title,Index x,String action){
        show(c,x.id,title,action+"\n"+x.source+"\n"+x.body.substring(0,Math.min(220,x.body.length())));
    }
    static synchronized void set(Context c,long id,long time){
        SharedPreferences.Editor e=prefs(c).edit();
        if(id<0)e.clear();else if(time==0)e.remove(""+id);else e.putLong(""+id,time);
        e.commit();
        NotificationManager m=c.getSystemService(NotificationManager.class);
        if(id<0)m.cancelAll();else m.cancel(""+id,1);
        arm(c);
    }
    static void arm(Context c){
        long first=Long.MAX_VALUE;
        for(Object t:prefs(c).getAll().values())first=Math.min(first,(Long)t);
        PendingIntent pi=PendingIntent.getBroadcast(c,0,new Intent(c,Alerts.class),PendingIntent.FLAG_IMMUTABLE);
        AlarmManager alarms=c.getSystemService(AlarmManager.class);
        if(first==Long.MAX_VALUE)alarms.cancel(pi);
        else alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,first,pi);
    }
    static synchronized void refresh(Context c){
        long now=System.currentTimeMillis();
        SharedPreferences.Editor e=prefs(c).edit();
        for(Map.Entry<String,?> item:prefs(c).getAll().entrySet()){
            if((Long)item.getValue()>now)continue;
            long id=Long.parseLong(item.getKey());
            Index x=Vault.get(c).find(id);
            if(x!=null)show(c,"Study reminder",x,"Check the latest announcement");
            e.remove(item.getKey());
        }
        e.commit();arm(c);
    }
    public void onReceive(Context c,Intent i){
        PendingResult pending=goAsync();
        Vault.io.execute(()->{try{refresh(c);}finally{pending.finish();}});
    }
}
