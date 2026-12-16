package local.momo;
import java.time.*;
import java.util.*;
import java.util.regex.*;

final class Study {
    static String app(String pkg){
        switch(pkg){
            case "com.whatsapp":return "WhatsApp";
            case "com.microsoft.office.outlook":return "Outlook";
            case "com.microsoft.teams":return "Teams";
            default:return null;
        }
    }
    static final Pattern TASK=Index.words("quiz(?:zes)?|assignments?|homework|coursework|lab reports?|submissions?|midterms?|exams?|viva");
    static final Pattern CAUTION=Index.words("no|not|cancel\\w*|extended|extension|reschedul\\w*|postpon\\w*|grades?|graded|marks|results?|submitted|completed|maybe|tentative|kal|yesterday|last|next|nahi|tonight|utc|gmt");
    static final Pattern CLOCK=Pattern.compile("(?i)(?<![\\d:/-])([01]?\\d|2[0-3])(?::([0-5]\\d))?\\s*([ap]\\.?m\\.?)?(?![\\w:/-])");
    static LocalTime clock(String text){
        Matcher m=CLOCK.matcher(text);
        LocalTime found=null;
        while(m.find()){
            if(m.group(2)==null && m.group(3)==null)continue;
            if(found!=null)return null;
            int hour=Integer.parseInt(m.group(1));
            if(m.group(3)!=null){
                if(hour==0||hour>12)return null;
                hour=hour%12+(Character.toLowerCase(m.group(3).charAt(0))=='p'?12:0);
            }
            found=LocalTime.of(hour,m.group(2)==null?0:Integer.parseInt(m.group(2)));
        }
        return found;
    }
    static LocalDateTime suggest(Index x,LocalDateTime now){
        String text=x.body;
        Matcher dates=Index.DATE.matcher(text);
        if(x.day==null||x.change||text.contains("?")||CAUTION.matcher(text).find()||
            !dates.find()||dates.find()||x.day.isBefore(now.toLocalDate()))return null;
        LocalTime time=clock(text);
        LocalDateTime before=x.day.minusDays(1).atTime(20,0);
        if(time==null)return before.isAfter(now)?before:null;
        LocalDateTime due=x.day.atTime(time);
        if(before.isAfter(now)&&before.isBefore(due.minusHours(2)))return before;
        return due.minusHours(2).isAfter(now)?due.minusHours(2):null;
    }
}
