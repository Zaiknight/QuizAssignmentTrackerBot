package local.momo;

import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.util.SizeF;
import android.view.View;
import android.widget.RemoteViews;
import java.time.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

public class MomoWidget extends AppWidgetProvider {
    static final String[] FILTERS={"All","Today","Quizzes","Tomorrow"};
    static final int[] ROWS={R.id.task0,R.id.task1,R.id.task2};
    static final int[] NAMES={R.id.name0,R.id.name1,R.id.name2};
    static final int[] DATES={R.id.date0,R.id.date1,R.id.date2};
    static final int FLAGS=PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT;
    static final AtomicBoolean queued=new AtomicBoolean();

    static SharedPreferences prefs(Context c){return c.getSharedPreferences("dashboard",0);}
    static Set<Integer> boosts(Context c){
        Set<Integer> set=new HashSet<>();
        for(int i=0;i<Agenda.COURSES.length;i++)if(prefs(c).getBoolean("boost"+i,i==0))set.add(i);
        return set;
    }
    static Set<Long> done(Context c){
        Set<Long> ids=new HashSet<>();
        for(String key:prefs(c).getAll().keySet())if(key.startsWith("done:"))ids.add(Long.parseLong(key.substring(5)));
        return ids;
    }
    static void changed(Context ctx){
        Context c=ctx.getApplicationContext();
        if(queued.compareAndSet(false,true))new Handler(Looper.getMainLooper()).postDelayed(()->{
            queued.set(false);
            Vault.io.execute(()->render(c));
        },400);
    }
    public void onReceive(Context c,Intent i){
        String action=i.getAction();
        if(AppWidgetManager.ACTION_APPWIDGET_DELETED.equals(action)){
            int id=i.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,-1);
            prefs(c).edit().remove("page"+id).remove("mode"+id).apply();
            return;
        }
        PendingResult pending=goAsync();
        Vault.io.execute(()->{
            try{
                int id=i.getIntExtra("widget",-1);
                SharedPreferences p=prefs(c);
                if(id>=0&&"local.momo.FILTER".equals(action))
                    p.edit().putInt("mode"+id,(p.getInt("mode"+id,0)+1)%FILTERS.length).putInt("page"+id,0).apply();
                if(id>=0&&"local.momo.NEXT".equals(action))
                    p.edit().putInt("page"+id,p.getInt("page"+id,0)+1).apply();
                render(c);
            }finally{pending.finish();}
        });
    }
    static PendingIntent action(Context c,int id,String name){
        Intent i=new Intent(c,MomoWidget.class).setAction("local.momo."+name).putExtra("widget",id);
        return PendingIntent.getBroadcast(c,id,i,FLAGS);
    }
    static PendingIntent open(Context c,Class<?> activity,String q,long entry){
        Intent i=new Intent(c,activity).setData(Uri.parse("momo://open/"+entry+"/"+Uri.encode(q)))
            .putExtra("question",q).putExtra("entry",entry);
        return PendingIntent.getActivity(c,0,i,FLAGS);
    }
    static void render(Context c){
        AppWidgetManager manager=AppWidgetManager.getInstance(c);
        int[] ids=manager.getAppWidgetIds(new ComponentName(c,MomoWidget.class));
        if(ids.length==0)return;
        List<Index> all=Vault.get(c).all();
        SharedPreferences p=prefs(c);
        LocalDateTime now=LocalDateTime.now();
        for(int id:ids){
            String filter=FILTERS[p.getInt("mode"+id,0)];
            List<Agenda.Item> items=Agenda.rank(all,now,filter,boosts(c),done(c));
            int offset=p.getInt("page"+id,0);
            if(offset>=items.size()){offset=0;p.edit().remove("page"+id).apply();}
            Map<SizeF,RemoteViews> views=new LinkedHashMap<>();
            for(int n=1;n<=3;n++){
                views.put(new SizeF(200,156+60*(n-1)),layout(c,id,filter,items,offset,n));
            }
            manager.updateAppWidget(id,new RemoteViews(views));
        }
    }
    static RemoteViews layout(Context c,int id,String filter,List<Agenda.Item> items,int offset,int rows){
        RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.momo_widget);
        int size=items.size();
        boolean empty=size==0;
        v.setImageViewResource(R.id.avatar,empty?R.drawable.momo_happy:offset!=0?R.drawable.momo_wink:R.drawable.momo_focus);
        v.setTextViewText(R.id.count,empty?"Momo":size+(size==1?" item":" items"));
        v.setTextViewText(R.id.chip,filter+"  ▾");
        v.setContentDescription(R.id.filter,filter+". Tap to switch to "+FILTERS[(Arrays.asList(FILTERS).indexOf(filter)+1)%FILTERS.length]);
        v.setOnClickPendingIntent(R.id.filter,action(c,id,"FILTER"));
        v.setOnClickPendingIntent(R.id.open,open(c,Home.class,"", -1));
        v.setOnClickPendingIntent(R.id.ask,open(c,QuickAsk.class,"",-1));
        v.setOnClickPendingIntent(R.id.avatar,open(c,QuickAsk.class,"Upcoming",-1));
        v.setViewVisibility(R.id.next,size>rows?View.VISIBLE:View.GONE);
        v.setOnClickPendingIntent(R.id.next,action(c,id,"NEXT"));
        for(int i=0;i<3;i++){
            boolean visible=i<rows&&i<Math.max(1,size);
            v.setViewVisibility(ROWS[i],visible?View.VISIBLE:View.GONE);
            if(!visible)continue;
            if(empty){
                boolean connected=c.getSystemService(NotificationManager.class)
                    .isNotificationListenerAccessGranted(new ComponentName(c,Listener.class));
                v.setTextViewText(NAMES[i],connected?"No matching tasks":"Connect your apps");
                v.setTextViewText(DATES[i],connected?"Tap to check your inbox":"Tap to set up Momo");
                v.setOnClickPendingIntent(ROWS[i],open(c,Home.class,"",-1));
            }else{
                int pos=(offset+i)%size;
                Agenda.Item it=items.get(pos);
                v.setTextViewText(NAMES[i],it.title);
                v.setTextViewText(DATES[i],it.when);
                v.setContentDescription(ROWS[i],"Priority "+(pos+1)+". "+it.title+". "+it.when+". Open details");
                v.setOnClickPendingIntent(ROWS[i],open(c,QuickAsk.class,"",it.x.id));
            }
        }
        return v;
    }
}
