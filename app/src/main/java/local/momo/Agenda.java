package local.momo;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.regex.*;

/** Pure Java so ranking and query semantics can be tested without Android. */
final class Agenda {
    static final String[] COURSES={"Microprocessor","Software Eng.","Operating Systems","Signals","Entrepreneurship","English"};
    static final Pattern[] SUBJECTS={
        Index.words("micro(?:processor(?:s)?| interfacing)?|pic18\\w*|mpi"),
        Index.words("software(?: engineering)?|swe|se"),
        Index.words("operating systems?|os|ostep"),
        Index.words("signals?|sns|ce\\s*341"),
        Index.words("entrepreneurship"),Index.words("english")
    };
    static final Pattern QUIZ=Index.words("quiz(?:zes)?|tests?");
    static final Pattern ASSIGN=Index.words("assignments?|homework|coursework|lab reports?|submissions?|submit|project|cep");
    static final Pattern EXAM=Index.words("midterms?|mids?|exams?|finals?|viva|papers?");
    static final Pattern IGNORE=Index.words("no quiz|cancel\\w*|submitted|graded|results?|completed|postponed indefinitely");
    static final Pattern SOON=Index.words("imminent|soon|urgent|next 48 hours|coming up");
    static final Pattern NUMBER=Pattern.compile("(?i)\\b(?:quiz|assignment|lab|project|test)\\s*#?([0-9]{1,2})\\b(?![/:-]|\\s*(?:am|pm|jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec))");
    static int course(String s){
        for(int i=0;i<SUBJECTS.length;i++)if(SUBJECTS[i].matcher(s).find())return i;
        return -1;
    }
    static String kind(String s){
        if(QUIZ.matcher(s).find())return "Quiz";
        if(ASSIGN.matcher(s).find())return "Assignment";
        if(EXAM.matcher(s).find())return "Exam";
        return "";
    }
    static boolean structured(String q){
        return !kind(q).isEmpty()||SOON.matcher(q).find()||Index.words("upcoming|priorities|deadlines?|due|today|tomorrow|tonight|tmrw|kal").matcher(q).find();
    }
    static final class Item {
        final Index x;
        final int course,points;
        final String type,title,when,why;
        final LocalTime time;
        final long days;
        final boolean review;
        Item(Index x,LocalDateTime now,Set<Integer> boosted){
            this.x=x;
            int detected=course(x.body);
            course=detected<0?course(x.source):detected;
            type=kind(x.body);
            Matcher number=NUMBER.matcher(x.body);
            title=(course<0?"":COURSES[course]+" ")+(type.isEmpty()?"Reminder":type)
                +(number.find()?" "+number.group(1):"");
            days=x.day==null?Long.MAX_VALUE:ChronoUnit.DAYS.between(now.toLocalDate(),x.day);
            time=Study.clock(x.body);
            Matcher dates=Index.DATE.matcher(x.body);
            review=x.change||x.body.contains("?")||days==Long.MAX_VALUE||
                (dates.find()&&dates.find())||Index.words("kal|tentative|maybe|next").matcher(x.body).find();
            int base=x.day==null?0:days==0?80:days==1?60:days==2?40:days<=7?25:10;
            int subject=boosted.contains(course)?8:0;
            int assessment=type.equals("Exam")?5:type.equals("Quiz")?3:0;
            int hours=time!=null && x.day!=null && !x.day.atTime(time).isBefore(now) &&
                !x.day.atTime(time).isAfter(now.plusHours(3))?6:0;
            points=base+subject+assessment+hours;
            String date=x.day==null?"Date unclear":days==0?"Today":days==1?"Tomorrow":x.day.format(DateTimeFormatter.ofPattern("EEE d MMM",Locale.ENGLISH));
            when=(review&&x.day!=null?"Check · ":"")+date+(time==null?"":" · "+time.format(DateTimeFormatter.ofPattern("h:mm a",Locale.ENGLISH)));
            why=base+" deadline"+(subject>0?" + 8 course":"")+(assessment>0?" + "+assessment+" assessment":"")+(hours>0?" + 6 within 3h":"");
        }
    }
    static List<Item> rank(List<Index> input,LocalDateTime now,String query,Set<Integer> boost,Set<Long> done){
        String type=kind(query);
        int course=course(query);
        LocalDate date=Index.date(query,now.toLocalDate());
        boolean soon=SOON.matcher(query).find();
        List<Item> result=new ArrayList<>();
        Set<String> seen=new HashSet<>();
        for(Index x:input){
            if(done.contains(x.id)||IGNORE.matcher(x.body).find())continue;
            if(kind(x.body).isEmpty()&&!(x.day!=null&&Index.OTHER.matcher(x.body).find()))continue;
            Item it=new Item(x,now,boost);
            if(!type.isEmpty()&&!it.type.equals(type)||course>=0&&course!=it.course)continue;
            if(date!=null&&!date.equals(x.day))continue;
            if(it.days<0||it.days==0&&it.time!=null&&it.time.isBefore(now.toLocalTime().withSecond(0).withNano(0)))continue;
            if(x.day==null&&x.sent.toLocalDate().isBefore(now.toLocalDate().minusDays(2)))continue;
            if(soon&&(it.days>2||it.days==2&&(it.time==null||it.time.isAfter(now.toLocalTime()))))continue;
            if(seen.add(x.source+"\n"+x.body+"\n"+x.day))result.add(it);
        }
        result.sort(Comparator.comparingInt((Item it)->it.points).reversed()
            .thenComparing(it->it.x.day,Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(it->it.time,Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(it->it.x.sent,Comparator.reverseOrder()));
        return result;
    }
}
