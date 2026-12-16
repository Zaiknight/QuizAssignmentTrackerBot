package local.momo;

import java.time.*;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.regex.*;

final class Index {
    static final Pattern STUDY = words("quiz(?:zes)?|tests?|exams?|papers?|midterms?|mids?|finals?|syllabus|viva|date ?sheet|assignments?|labs?|cep|marks|seating|portion|parcha|imtihaan");
    static final Pattern CHANGE = words("extended|extension|cancel(?:led|ed)?|postponed?|rescheduled?|moved|shifted|correction|updated?|instead|delayed|nahi|no quiz");
    static final Pattern OTHER = words("appointments?|doctor|dentist|clinic|hospital|deadline|due|submit|submission|meeting|class|interview|urgent|reminder|location|address|maps|pickup");
    static final Pattern DATE = words("day after tomorrow|in (?:two|2) days|(?:jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec)[a-z]* +[0-3]?\\d(?:st|nd|rd|th)?(?:,? +20\\d\\d)?|tomorrow|tmrw|tmr|today|tonight|kal|aaj|mon(?:day)?|tue(?:sday)?|wed(?:nesday)?|thu(?:rsday)?|fri(?:day)?|sat(?:urday)?|sun(?:day)?|[0-3]?\\d(?:st|nd|rd|th)?(?:[/-][01]?\\d| +(?:jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec)[a-z]*)(?:[ /-]+20\\d\\d)?");
    static Pattern words(String s){ return Pattern.compile("\\b(?:"+s+")\\b",Pattern.CASE_INSENSITIVE); }
    static LocalDate date(String body, LocalDate sent){
        Matcher m=DATE.matcher(body.toLowerCase(Locale.ROOT));
        if(!m.find())return null;
        String s=m.group();
        if(s.equals("day after tomorrow")||s.startsWith("in "))return sent.plusDays(2);
        if(s.matches("tomorrow|tmrw|tmr|kal"))return sent.plusDays(1);
        if(s.matches("today|tonight|aaj"))return sent;
        for(DayOfWeek d:DayOfWeek.values())
            if(s.startsWith(d.name().toLowerCase(Locale.ROOT).substring(0,3)))
                return sent.with(TemporalAdjusters.nextOrSame(d));
        if(Character.isLetter(s.charAt(0)))
            s=s.replaceFirst("([a-z]+) +([0-9]+)(?:st|nd|rd|th)?,?","$2 $1");
        try{
            String[] p=s.replaceFirst("(?<=\\d)(st|nd|rd|th)","").split("[ /-]+");
            int month=Character.isDigit(p[1].charAt(0))?Integer.parseInt(p[1]):
                1+"janfebmaraprmayjunjulaugsepoctnovdec".indexOf(p[1].substring(0,3))/3;
            LocalDate result=LocalDate.of(p.length>2?Integer.parseInt(p[2]):sent.getYear(),month,Integer.parseInt(p[0]));
            return p.length==2 && result.isBefore(sent.minusMonths(6))?result.plusYears(1):result;
        }catch(RuntimeException e){return null;}
    }
    final long id;
    final String source, body;
    final LocalDateTime sent;
    final LocalDate day;
    final boolean exam,change,pin;
    Index(long i,String s,String b,LocalDateTime t,boolean saved){
        id=i;source=s;body=b;sent=t;pin=saved;
        day=date(b,t.toLocalDate());
        exam=STUDY.matcher(b).find()||Study.TASK.matcher(b).find();change=CHANGE.matcher(b).find();
    }
    int score(String query, LocalDate today,boolean study){
        String q=query.toLowerCase(Locale.ROOT);
        LocalDate wanted=date(q,today);
        boolean academic=study||words("exam|exams|study").matcher(q).find();
        if(q.equals("summary") && sent.toLocalDate().isBefore(today.minusDays(1)))return -1;
        if(q.equals("important") && day!=null && day.isBefore(today) && !change)return -1;
        if(academic && !exam && !change)return -1;
        if(wanted!=null && !wanted.equals(day) && !(change && !sent.toLocalDate().isBefore(today.minusDays(1))))return -1;
        boolean other=OTHER.matcher(body).find();
        int hits=0,terms=0;
        String hay=(source+" "+body).toLowerCase(Locale.ROOT);
        for(String w:DATE.matcher(q).replaceAll(" ").split("[^\\p{L}\\p{N}]+")){
            if(w.length()<2||w.matches("is|my|the|where|what|when|how|are|do|have|me|tell|for|in|on|at|to|of|and|any|about|little|important|summary|summarize|messages|exams?|study|show|please|saved|from|did|say|that|miss|catch|up"))continue;
            terms++;
            if(hay.contains(w))hits++;
        }
        if(terms>0 && hits==0 && wanted==null && !academic)return -1;
        if(q.equals("saved")&&!pin)return -1;
        if(q.equals("important")&&!exam&&!other&&!change&&day==null)return -1;
        return hits*20+(wanted!=null && wanted.equals(day)?15:0)+(change?9:0)+(exam?6:0)+(other?5:0)+(day!=null?3:0)+(pin?1:0);
    }
}
