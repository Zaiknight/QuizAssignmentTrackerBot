package local.momo;

import android.app.*;
import android.content.*;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.text.InputType;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import java.time.*;
import java.util.*;

public class QuickAsk extends Activity {
    LinearLayout results;
    EditText query;
    ImageView pet;
    ScrollView scroll;
    String current="Upcoming";
    long selected;
    int revision;
    boolean wink;
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    GradientDrawable shape(int color,int radius){
        GradientDrawable bg=new GradientDrawable();
        bg.setColor(getColor(color));bg.setCornerRadius(dp(radius));return bg;
    }
    LinearLayout group(boolean horizontal){
        LinearLayout l=new LinearLayout(this);
        l.setOrientation(horizontal?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
        if(horizontal)l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }
    TextView text(LinearLayout parent,String title,int sp,int color){
        TextView v=new TextView(this);v.setText(title);v.setTextSize(sp);v.setTextColor(getColor(color));
        v.setPadding(dp(8),dp(4),dp(8),dp(4));parent.addView(v);return v;
    }
    void button(LinearLayout row,String title,boolean primary,Runnable run){
        TextView v=text(row,title,14,primary?R.color.on_accent:R.color.on_pill);
        v.setGravity(Gravity.CENTER);v.setMinHeight(dp(48));v.setMinWidth(dp(48));
        v.setPadding(dp(14),0,dp(14),0);
        v.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        v.setBackground(shape(primary?R.color.accent:R.color.pill,28));
        v.setOnClickListener(t->run.run());
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2);
        lp.setMargins(0,dp(3),dp(6),dp(3));v.setLayoutParams(lp);
    }
    LinearLayout chips(LinearLayout parent){
        HorizontalScrollView h=new HorizontalScrollView(this);h.setHorizontalScrollBarEnabled(false);
        LinearLayout row=group(true);h.addView(row);parent.addView(h,new LinearLayout.LayoutParams(-1,-2));return row;
    }
    protected void onCreate(Bundle b){
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        setFinishOnTouchOutside(true);
        LinearLayout panel=group(false);panel.setBackground(shape(R.color.surface,30));
        panel.setPadding(dp(14),dp(10),dp(14),dp(12));
        LinearLayout head=group(true);panel.addView(head);
        pet=new ImageView(this);pet.setImageResource(R.drawable.momo_happy);
        pet.setContentDescription("Momo. Show the next 48 hours");
        head.addView(pet,dp(54),dp(54));
        pet.setOnClickListener(v->{query.setText("");search("Imminent", -1);});
        TextView title=text(head,"Ask Momo",21,R.color.ink);
        title.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
        button(head,"Close",false,this::finish);
        LinearLayout bar=group(true);bar.setBackground(shape(R.color.panel,32));panel.addView(bar);
        query=new EditText(this);query.setHint("What’s due tomorrow?");
        query.setTextColor(getColor(R.color.ink));query.setHintTextColor(getColor(R.color.muted));
        query.setTextSize(16);query.setBackground(null);query.setSingleLine();
        query.setPadding(dp(14),0,dp(6),0);query.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        query.setImeOptions(EditorInfo.IME_ACTION_SEARCH|EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        bar.addView(query,new LinearLayout.LayoutParams(0,dp(52),1));
        query.setOnEditorActionListener((v,a,e)->{submit();return true;});
        button(bar,"Ask",true,this::submit);
        LinearLayout row=chips(panel);
        for(String s:new String[]{"Next 48h","Quizzes tomorrow","Assignments","Upcoming","Done"})
            button(row,s,false,()->{query.setText("");search(s.equals("Next 48h")?"Imminent":s,-1);});
        button(row,"Course weights",false,this::weights);
        scroll=new ScrollView(this);results=group(false);scroll.addView(results);
        panel.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        setContentView(panel);
        int w=getWindowManager().getCurrentWindowMetrics().getBounds().width();
        int h=getWindowManager().getCurrentWindowMetrics().getBounds().height();
        getWindow().setLayout(Math.min(w-dp(20),dp(470)),Math.min(h-dp(40),dp(472)));
        String q=getIntent().getStringExtra("question");
        long id=getIntent().getLongExtra("entry",-1);
        if(b!=null){q=b.getString("q");id=b.getLong("id");query.setText(b.getString("text"));}
        if(id<0&&(q==null||q.isEmpty())){
            query.requestFocus();
            getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE|WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        search(q==null||q.isBlank()?"Upcoming":q,id);
    }
    protected void onSaveInstanceState(Bundle out){
        super.onSaveInstanceState(out);
        out.putString("q",current);out.putString("text",query.getText().toString());out.putLong("id",selected);
    }
    void submit(){
        String s=query.getText().toString().trim();
        search(s.isEmpty()?"Upcoming":s,-1);
    }
    void weights(){
        Set<Integer> active=MomoWidget.boosts(this);
        boolean[] checked=new boolean[Agenda.COURSES.length];
        for(int i:active)checked[i]=true;
        new AlertDialog.Builder(this).setTitle("Prioritize courses (+8 points)")
            .setMultiChoiceItems(Agenda.COURSES,checked,(d,i,on)->checked[i]=on)
            .setPositiveButton("Apply",(d,i)->{
                SharedPreferences.Editor ed=MomoWidget.prefs(this).edit();
                for(int j=0;j<checked.length;j++)ed.putBoolean("boost"+j,checked[j]);
                ed.apply();MomoWidget.changed(this);search(current,selected);
            }).setNegativeButton("Cancel",null).show();
    }
    void search(String q,long id){
        current=q;selected=id;int token=++revision;
        pet.animate().cancel();pet.setRotation(-14);pet.animate().rotation(0).setDuration(360)
            .setInterpolator(new android.view.animation.OvershootInterpolator()).start();
        pet.setImageResource((wink=!wink)?R.drawable.momo_wink:R.drawable.momo_focus);
        results.removeAllViews();text(results,"Checking your inbox…",14,R.color.muted);
        Vault.io.execute(()->{
            List<Index> all=Vault.get(this).all();
            LocalDateTime now=LocalDateTime.now();
            Set<Long> done=MomoWidget.done(this);Set<Integer> boosts=MomoWidget.boosts(this);
            List<Agenda.Item> list=new ArrayList<>();
            boolean generic=id<0&&!q.equals("Done")&&!Agenda.structured(q);
            if(id>=0||q.equals("Done")){
                for(Index x:all)if(id>=0?x.id==id:done.contains(x.id))list.add(new Agenda.Item(x,now,boosts));
            }else if(generic){
                Map<Long,Integer> scores=new HashMap<>();
                for(Index x:all){
                    int score=x.score(q,now.toLocalDate(),false);
                    if(score>=0){scores.put(x.id,score);list.add(new Agenda.Item(x,now,boosts));}
                }
                list.sort(Comparator.comparingInt(it->-scores.get(it.x.id)));
            }else list=Agenda.rank(all,now,q,boosts,done);
            List<Agenda.Item> answer=list;
            runOnUiThread(()->{
                if(isDestroyed()||token!=revision)return;
                results.removeAllViews();scroll.scrollTo(0,0);
                TextView summary=text(results,id>=0?"Original announcement":(q.equals("Imminent")?"Next 48 hours":q)+" · "+answer.size(),15,R.color.muted);
                if(answer.isEmpty()){
                    text(results,"No matching items captured. Check the original app for missing or changed announcements.",16,R.color.ink);
                    LinearLayout actions=chips(results);button(actions,"Open Momo",true,()->open(-1));return;
                }
                StringBuilder evidence=new StringBuilder();
                for(int i=0;i<Math.min(20,answer.size());i++){
                    Agenda.Item it=answer.get(i);Index x=it.x;
                    if(generic&&evidence.length()<4500)evidence.append("["+(i+1)+"] "+x.sent+" "+x.source+" ").append(x.body,0,Math.min(500,x.body.length())).append("\n");
                    LinearLayout card=group(false);card.setBackground(shape(R.color.panel,20));card.setPadding(dp(6),dp(8),dp(6),dp(8));
                    LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(6);results.addView(card,lp);
                    text(card,generic?"["+(i+1)+"] "+x.source:it.title,17,R.color.ink).setTypeface(Typeface.DEFAULT_BOLD);
                    if(!generic){
                        text(card,it.when,15,R.color.accent);
                        text(card,x.source+" · "+x.sent.toLocalDate(),13,R.color.muted);
                        if(id>=0)text(card,"Priority "+it.points+" / 100 · "+it.why,13,R.color.muted);
                    }
                    TextView body=text(card,x.body,15,R.color.ink);body.setTextIsSelectable(true);
                    if(id<0)body.setMaxLines(3);
                    LinearLayout actions=chips(card);
                    if(id<0)button(actions,"Details",true,()->search("Upcoming",x.id));
                    button(actions,"Remind me",id>=0,()->open(x.id));
                    if(!generic){
                        boolean complete=done.contains(x.id);
                        button(actions,complete?"Restore":"Mark done",false,()->complete(x.id,complete));
                        if(id>=0)button(actions,"Course weights",false,this::weights);
                    }
                }
                if(answer.size()>20)text(results,"Showing the first 20. Narrow by course or date.",14,R.color.muted);
                if(generic)Nano.worker.execute(()->{
                    try{
                        String s=Nano.answer(q,evidence.toString());
                        runOnUiThread(()->{if(token==revision&&!isDestroyed())summary.setText("Momo · verify below\n"+s);});
                    }catch(Exception ignored){ /* The original excerpts remain visible. */ }
                });
            });
        });
    }
    void open(long id){
        startActivity(new Intent(this,Home.class).putExtra("entry",id).putExtra("edit",id>=0));finish();
    }
    void complete(long id,boolean restore){
        Vault.io.execute(()->{
            SharedPreferences.Editor e=MomoWidget.prefs(this).edit();
            if(restore)e.remove("done:"+id);else{
                e.putBoolean("done:"+id,true);
                Alerts.set(this,id,0);
            }
            e.apply();MomoWidget.changed(this);
            runOnUiThread(()->{
                if(isDestroyed())return;
                Toast.makeText(this,restore?"Restored without a reminder":"Done · reminder cleared",Toast.LENGTH_SHORT).show();
                search("Upcoming",-1);
            });
        });
    }
}
