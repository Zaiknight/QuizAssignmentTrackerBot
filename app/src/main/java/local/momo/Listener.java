package local.momo;
import android.app.Notification;
import android.service.notification.*;
import java.util.*;

public class Listener extends NotificationListenerService {
    void store(String app,String source,String body,long stamp){
        if(body.isBlank())return;
        Vault v=Vault.get(this);
        long id=v.add(app+" / "+source,body,stamp,false);
        if(id>0 && stamp>=System.currentTimeMillis()-86400000L){
            Index x=v.find(id);
            if(x!=null)Alerts.inspect(this,x);
        }
    }
    public void onNotificationPosted(StatusBarNotification entry){
        String app=Study.app(entry.getPackageName());
        if(app==null)return;
        Notification n=entry.getNotification();
        if((n.flags & Notification.FLAG_GROUP_SUMMARY)!=0)return;
        if(Notification.CATEGORY_CALL.equals(n.category)||Notification.CATEGORY_SERVICE.equals(n.category))return;
        Vault.io.execute(()->{
            String title=Objects.toString(n.extras.getCharSequence(Notification.EXTRA_TITLE),"");
            Notification.MessagingStyle style=null;
            try {
                Notification.Style recovered=Notification.Builder.recoverBuilder(this,n).getStyle();
                if(recovered instanceof Notification.MessagingStyle)style=(Notification.MessagingStyle)recovered;
            }catch(RuntimeException ignored){}
            if(style!=null&&!style.getMessages().isEmpty()){
                String chat=style.getConversationTitle()==null?title:style.getConversationTitle().toString();
                for(Notification.MessagingStyle.Message m:style.getMessages()){
                    if(m.getText()==null)continue;
                    String who=m.getSenderPerson()==null?"":Objects.toString(m.getSenderPerson().getName(),"");
                    store(app,chat+(who.isEmpty()||chat.equals(who)?"":" / "+who),m.getText().toString(),
                          m.getTimestamp()>0?m.getTimestamp():entry.getPostTime());
                }
            }else{
                LinkedHashSet<String> lines=new LinkedHashSet<>();
                if(!app.equals("WhatsApp"))lines.add(title);
                for(String key:new String[]{Notification.EXTRA_TITLE_BIG,Notification.EXTRA_TEXT,Notification.EXTRA_BIG_TEXT}){
                    CharSequence part=n.extras.getCharSequence(key);
                    if(part!=null){
                        String piece=part.toString();
                        lines.removeIf(old->piece.startsWith(old));
                        if(lines.stream().noneMatch(old->old.startsWith(piece)))lines.add(piece);
                    }
                }
                CharSequence[] extra=n.extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES);
                if(extra!=null)for(CharSequence part:extra)if(part!=null)lines.add(part.toString());
                store(app,title,String.join("\n",lines).trim(),entry.getPostTime());
            }
            Vault.get(this).prune();
        });
    }
}

