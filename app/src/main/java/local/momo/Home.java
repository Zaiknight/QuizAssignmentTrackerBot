package local.momo;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.time.*;
import java.time.format.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

public class Home extends Activity {
    LinearLayout root,results;
    EditText ask;
    CheckBox focus;
    Button access,allow;
    long selected=-1;
    Vault vault;
    int version;
    final int ink=0xff213a35,green=0xff146552;
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    LinearLayout stack(boolean horizontal){
        LinearLayout v=new LinearLayout(this);
        v.setOrientation(horizontal?0:1);return v;
    }
    GradientDrawable bg(int color){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(18));return d;
    }
    TextView label(LinearLayout target,String s,int size,int color){
        TextView v=new TextView(this);v.setText(s);v.setTextColor(color);v.setTextSize(size);
        v.setPadding(dp(10),dp(7),dp(10),dp(7));target.addView(v);return v;
    }
    Button button(LinearLayout target,String s,Runnable fn){
        Button b=new Button(this);b.setAllCaps(false);b.setText(s);b.setTextColor(Color.WHITE);
        b.setTextSize(14);b.setBackground(bg(green));b.setOnClickListener(v->fn.run());
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(48));
        if(target.getOrientation()==0){p.width=0;p.weight=1;}
        p.setMargins(dp(2),dp(4),dp(2),dp(4));target.addView(b,p);return b;
    }
    protected void onCreate(Bundle state){
        super.onCreate(state);vault=Vault.get(this);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        ScrollView page=new ScrollView(this);page.setBackgroundColor(0xfff4f6ef);
        page.setOnApplyWindowInsetsListener((v,i)->{
            Insets x=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.ime());
            v.setPadding(x.left,x.top,x.right,x.bottom);return i;
        });
        root=stack(false);root.setPadding(dp(14),dp(16),dp(14),dp(30));page.addView(root);
        setContentView(page);
        LinearLayout head=stack(true);root.addView(head);
        ImageView mascot=new ImageView(this);
        mascot.setImageResource(R.drawable.momo_happy);
        mascot.setContentDescription("Open quick questions");
        mascot.setOnClickListener(v->startActivity(new Intent(this,QuickAsk.class)));
        head.addView(mascot,dp(68),dp(68));
        LinearLayout intro=stack(false);head.addView(intro);
        label(intro,"Momo",27,ink).setTypeface(Typeface.DEFAULT_BOLD);
        label(intro,"Your private study partner",14,green);
        ask=new EditText(this);ask.setHint("What’s important tomorrow?");ask.setSingleLine();
        ask.setTextColor(ink);ask.setHintTextColor(0xff647970);root.addView(ask);
        LinearLayout row=stack(true);root.addView(row);
        button(row,"Tomorrow",()->runQuery("Tomorrow",false));
        button(row,"Catch up",()->runQuery("Summary",true));
        button(row,"Ask Momo",()->runQuery(ask.getText().toString(),true));
        row=stack(true);root.addView(row);
        button(row,"Study plan",()->runQuery("Study",true));
        button(row,"Reminders",()->runQuery("Reminders",false));
        allow=button(root,"Allow study alerts",this::permission);
        focus=new CheckBox(this);focus.setText("Exam mode  •  study and schedule changes");
        focus.setTextColor(ink);root.addView(focus);
        focus.setChecked(getPreferences(0).getBoolean("exam",false));
        focus.setOnCheckedChangeListener((v,b)->{
            getPreferences(0).edit().putBoolean("exam",b).apply();runQuery("Important",false);
        });
        row=stack(true);root.addView(row);
        button(row,"+ Save note",this::note);
        button(row,"Saved",()->{focus.setChecked(false);runQuery("Saved",false);});
        button(row,"Privacy",this::privacy);
        access=button(root,"Connect WhatsApp, Outlook and Teams",this::privacy);
        button(root,"Set up Gemini Nano",()->new AlertDialog.Builder(this)
            .setTitle("Prepare offline AI?")
            .setMessage("Android may need to download model files. Use Wi-Fi. You can still search without AI.")
            .setNegativeButton("Cancel",null).setPositiveButton("Prepare",(d,w)->{
                Toast.makeText(this,"Preparing Nano…",Toast.LENGTH_SHORT).show();
                Nano.worker.execute(()->{
                    String status;
                    try{Nano.setup();status="Nano ready";}
                    catch(Exception e){status="Could not prepare Nano. Check AICore and Wi-Fi.";}
                    String message=status;
                    runOnUiThread(()->Toast.makeText(this,message,Toast.LENGTH_LONG).show());
                });
            }).show());
        button(root,"GitHub updates  ·  v"+BuildConfig.VERSION_NAME,this::updates);
        results=stack(false);root.addView(results);
    }
    protected void onResume(){
        super.onResume();
        boolean ok=getSystemService(NotificationManager.class).isNotificationListenerAccessGranted(new ComponentName(this,Listener.class));
        access.setVisibility(ok?View.GONE:View.VISIBLE);
        allow.setVisibility(Alerts.enabled(this)?View.GONE:View.VISIBLE);
        Vault.io.execute(()->Alerts.refresh(this));
        selected=getIntent().getLongExtra("entry",-1);
        if(selected>0&&getIntent().getBooleanExtra("edit",false)){
            getIntent().removeExtra("edit");
            long id=selected;
            Vault.io.execute(()->{
                Index item=vault.find(id);
                if(item!=null)runOnUiThread(()->{if(!isDestroyed())editTime(item,Alerts.time(this,id));});
            });
        }
        if(selected>0){runQuery("Announcement",false);return;}
        runQuery("Important",false);
    }
    void permission(){
        if(checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED
            && !getPreferences(0).getBoolean("requested",false)){
            getPreferences(0).edit().putBoolean("requested",true).apply();
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},10);
        }else startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()));
    }
    void editTime(Index x,long current){
        LocalDateTime start=current>0?LocalDateTime.ofInstant(Instant.ofEpochMilli(current),ZoneId.systemDefault()):LocalDateTime.now().plusHours(1);
        LocalDate date=current==0&&x.day!=null&&!x.day.isBefore(LocalDate.now())?x.day:start.toLocalDate();
        new DatePickerDialog(this,(picker,y,m,d)->{
            TimePickerDialog pick=new TimePickerDialog(this,(v,h,min)->{
                long when=LocalDateTime.of(y,m+1,d,h,min).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
                if(when<=System.currentTimeMillis()){
                    Toast.makeText(this,"Choose a future time",Toast.LENGTH_LONG).show();return;
                }
                updateReminder(x.id,when);
            },start.getHour(),start.getMinute(),true);
            pick.setTitle("Remind me around");pick.show();
        },date.getYear(),date.getMonthValue()-1,date.getDayOfMonth()).show();
    }
    void updateReminder(long id,long t){
        Vault.io.execute(()->{
            Alerts.set(this,id,t);
            runOnUiThread(()->{
                Toast.makeText(this,t==0?"Reminder cancelled":"Reminder around "+Alerts.format(t),Toast.LENGTH_LONG).show();
                runQuery("Reminders",false);
            });
        });
    }
    void updates(){
        AlertDialog.Builder dialog=new AlertDialog.Builder(this)
            .setTitle("Momo v"+BuildConfig.VERSION_NAME)
            .setNegativeButton("Close",null);
        if(BuildConfig.DEBUG){
            dialog.setMessage("This debug copy uses separate storage. Install Momo.apk from GitHub for regular updates.");
        }else{
            dialog.setMessage("Compare your version with the latest release on GitHub. If it is newer, open Momo.apk and choose Update. Keep Momo installed to retain your notes and settings.")
                .setPositiveButton("Download APK",(d,w)->openRelease("/download/Momo.apk"));
        }
        dialog.setNeutralButton("View release",(d,w)->openRelease("")).show();
    }
    void openRelease(String suffix){
        String url="https://github.com/Zaiknight/QuizAssignmentTrackerBot/releases/latest"+suffix;
        try{
            startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse(url)));
        }catch(ActivityNotFoundException e){
            Toast.makeText(this,"Open the Momo release in a web browser.",Toast.LENGTH_LONG).show();
        }
    }
    void privacy(){
        new AlertDialog.Builder(this).setTitle("Your notification access")
        .setMessage("Android grants broad notification access. Momo filters for WhatsApp, Outlook and Teams. Text and sender names stay in private app storage. Unpinned entries expire on use after 30 days unless a reminder is pending. Saved notes stay until deleted. Deleted messages may remain here. Study alerts are approximate and changes need review. Turn off access to stop new capture. AI uses on-device Gemini Nano.")
        .setPositiveButton("Android settings",(d,w)->startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)))
        .setNeutralButton("Erase all",(d,w)->erase(-1)).setNegativeButton("Close",null).show();
    }
    void note(){
        EditText input=new EditText(this);input.setHint("Home: paste address or map link");
        new AlertDialog.Builder(this).setTitle("Remember a detail").setView(input)
        .setPositiveButton("Save",(d,w)->{
            String s=input.getText().toString().trim();
            Vault.io.execute(()->vault.add("My note",s,System.currentTimeMillis(),true));
            focus.setChecked(false);runQuery("Saved",false);
        }).setNegativeButton("Cancel",null).show();
    }
    void erase(long id){
        new AlertDialog.Builder(this).setTitle(id<0?"Erase all messages and notes?":"Remove this copy?")
        .setPositiveButton("Erase",(d,w)->{
            Vault.io.execute(()->{Alerts.set(this,id,0);vault.remove(id);});runQuery("Important",false);
        }).setNegativeButton("Cancel",null).show();
    }
    void runQuery(String input,boolean ai){
        if(ai&&Agenda.structured(input)&&!input.equals("Study")){
            startActivity(new Intent(this,QuickAsk.class).putExtra("question",input));return;
        }
        int token=++version;
        long target=selected;
        boolean study=focus.isChecked();
        String q=input.isBlank()?"Summary":input.trim();
        results.removeAllViews();label(results,"Checking local messages…",15,green);
        Vault.io.execute(()->{
            List<Index> all=vault.all(), matches=new ArrayList<>();
            Map<Long,Integer> scores=new HashMap<>();
            LocalDate now=LocalDate.now();
            for(Index x:all){
                int score=x.score(q,now,study);
                if(q.equals("Announcement"))score=x.id==target?1:-1;
                if(q.equals("Reminders"))score=Alerts.time(this,x.id)>0?1:-1;
                if(q.equals("Study")&&x.day!=null&&x.day.isBefore(now)&&!x.change)score=-1;
                if(score>=0){scores.put(x.id,score);matches.add(x);}
            }
            matches.sort((a,b)->Integer.compare(scores.get(b.id),scores.get(a.id)));
            if(q.equals("Reminders"))matches.sort((a,b)->Long.compare(Alerts.time(this,a.id),Alerts.time(this,b.id)));
            runOnUiThread(()->{
                if(token!=version||isDestroyed())return;
                results.removeAllViews();
                label(results,q+"  ·  "+matches.size()+" matches",19,ink);
                if(matches.isEmpty()){
                    label(results,"Nothing matched. Check the original app or save a note.",16,green);return;
                }
                TextView answer=label(results,"Possible plans and updates. Check dates against the original text.",15,green);
                StringBuilder evidence=new StringBuilder();
                int count=0;
                for(Index x:matches){
                    if(!q.equals("Reminders") && (count==20||evidence.length()>5000))break;
                    String stamp=x.sent.format(DateTimeFormatter.ofPattern("dd MMM yyyy · HH:mm"));
                    String ref="["+(++count)+"] "+x.source+" · "+stamp;
                    evidence.append(ref).append(" ").append(x.body,0,Math.min(650,x.body.length())).append("\n");
                    LinearLayout card=stack(false);card.setBackground(bg(Color.WHITE));
                    card.setPadding(dp(6),dp(7),dp(6),dp(7));results.addView(card);
                    label(card,(x.change?"CHECK UPDATE   ":"")+(x.day==null?"":"Possible date · "+x.day+"\n")+ref,13,green);
                    label(card,x.body,17,ink).setTextIsSelectable(true);
                    long t=Alerts.time(this,x.id);
                    if(t>0)label(card,"Reminder around "+Alerts.format(t),15,green);
                    LinearLayout actions=stack(true);card.addView(actions);
                    button(actions,t>0?"Change time":"Remind me",()->editTime(x,t));
                    if(t>0)button(actions,"Cancel alert",()->updateReminder(x.id,0));
                    TextView del=label(card,"Remove copy",13,green);del.setOnClickListener(v->erase(x.id));
                    results.addView(new View(this),1,dp(10));
                }
                label(results,"Showing "+count+" of "+matches.size()+" ranked matches from "+all.size()+" local entries. Search by group or keyword to narrow.",14,green);
                if(!ai)return;
                answer.setText("Reading the excerpts below on your Pixel…");
                Nano.worker.execute(()->{
                    String result;
                    try{result="Gemini Nano · verify against excerpts\n"+Nano.answer(q.equals("Study")?"Create a short study plan ordered by upcoming quizzes and assignments. Suggest one practice question using any listed topic. Label suggestions separately from announcements.":q.equalsIgnoreCase("Summary")?"Summarize important plans and changes":q,evidence.toString());}
                    catch(Exception e){result="Gemini Nano unavailable. Showing local matches only.";}
                    String output=result;
                    runOnUiThread(()->{if(token==version)answer.setText(output);});
                });
            });
        });
    }
}
