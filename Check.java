package local.momo;
import java.time.*;
import java.util.*;
public class Check {
    static LocalDate today=LocalDate.of(2026,12,16);
    static Index msg(String s){return new Index(1,"CE",s,today.atTime(16,30),false);}
    static int checks;
    static void check(boolean ok){checks++;if(!ok)throw new AssertionError();}
    public static void main(String[] args){
        List<Index> group=new ArrayList<>();
        for(int i=0;i<300;i++)group.add(msg(i==143?"OS quiz tomorrow at nine":"lol "+i));
        check(group.stream().filter(x->x.score("What do I have tomorrow?",today,false)>=0).count()==1);
        check(group.get(143).score("Tomorrow",today,true)>0);
        check(group.get(143).score("Tomorrow",today.plusDays(1),false)<0);
        check(group.get(143).score("Today",today.plusDays(1),false)>0);
        check(msg("Kal lab viva hai").day.equals(today.plusDays(1)));
        check(msg("Dentist appointment on 18th December").day.equals(today.plusDays(2)));
        check(msg("Quiz on Friday").day.equals(today.plusDays(2)));
        check(msg("Paper 29/12/2026").day.equals(today.plusDays(13)));
        check(msg("Home: maps link").score("Where is my home?",today,false)>0);
        check(msg("Dentist appointment tomorrow").score("tomorrow",today,true)<0);
        check(msg("Postponed to Friday").score("Tomorrow",today,true)>0);
        check(msg("brother appointment 18 Dec").score("When is my little brother's appointment?",today,false)>0);
        check(msg("31/02").day==null);
        check("Teams".equals(Study.app("com.microsoft.teams")));
        check("Outlook".equals(Study.app("com.microsoft.office.outlook")));
        check("WhatsApp".equals(Study.app("com.whatsapp")));
        check(Study.app("com.microsoft.teams.fake")==null);
        LocalDateTime now=today.atTime(16,30);
        check(Study.suggest(msg("Quiz tomorrow at nine"),now).equals(today.atTime(20,0)));
        check(Study.suggest(msg("Assignment due tomorrow 9 AM"),today.atTime(21,0)).equals(today.plusDays(1).atTime(7,0)));
        check(Study.suggest(msg("Assignment today 11:59 pm"),now).equals(today.atTime(21,59)));
        check(Study.suggest(msg("Quiz tomorrow cancelled"),now)==null);
        check(Study.suggest(msg("Quiz tomorrow?"),now)==null);
        check(Study.suggest(msg("Assignment extended to Friday"),now)==null);
        check(Study.suggest(msg("Quiz Thursday or Friday"),now)==null);
        check(Study.suggest(msg("Quiz at 9"),now)==null);
        check(Study.suggest(msg("Quiz tomorrow at 9"),today.atTime(21,0))==null);
        check(Study.suggest(msg("Quiz today 5pm"),now)==null);
        check(Study.clock("12 AM").equals(LocalTime.MIDNIGHT));
        check(Study.clock("12 pm").equals(LocalTime.NOON));
        check(Study.clock("9am to 10am")==null);
        check(Study.TASK.matcher("New assignment: CE341").find());
        check(msg("Homework due Friday").score("Study",today,false)>0);
        check(msg("Assignment due Dec 18, 2026").day.equals(today.plusDays(2)));
        check(msg("Quiz December 21st").day.equals(today.plusDays(5)));
        check(msg("Quiz Jan 5").day.equals(LocalDate.of(2027,1,5)));
        Index micro=new Index(11,"Teams / Micro","Assignment 2 due today at 6 PM",now,false);
        Index soft=new Index(12,"Outlook","Software Engineering assignment due in two days",now,false);
        Index quiz=new Index(13,"WhatsApp / OS","Quiz 3 tomorrow at 9 AM",now,false);
        Index unknown=new Index(14,"School","Micro assignment",now,false);
        Index past=new Index(15,"CE","Quiz today at 10 AM",now,false);
        Index cancel=new Index(16,"CE","Quiz tomorrow cancelled",now,false);
        List<Index> inbox=List.of(soft,quiz,unknown,micro,past,cancel,micro);
        Set<Integer> boosted=Set.of(0);
        List<Agenda.Item> ranked=Agenda.rank(inbox,now,"Upcoming",boosted,Set.of());
        check(ranked.size()==4);
        check(ranked.get(0).x==micro);
        check(ranked.get(0).points==94);
        check(ranked.get(0).title.equals("Microprocessor Assignment 2"));
        check(ranked.get(1).x==quiz);
        check(ranked.get(2).x==soft);
        check(ranked.get(2).points==40);
        check(ranked.get(3).review);
        check(Agenda.rank(inbox,now,"What quizzes do I have due tomorrow?",boosted,Set.of()).size()==1);
        check(Agenda.rank(inbox,now,"What imminent things?",boosted,Set.of()).size()==2);
        check(Agenda.rank(inbox,now,"Assignments tomorrow",boosted,Set.of()).isEmpty());
        check(Agenda.rank(inbox,now,"Upcoming",boosted,Set.of(11L)).get(0).x==quiz);
        check(Agenda.rank(inbox,now,"Software assignments",boosted,Set.of()).get(0).x==soft);
        check(Agenda.rank(inbox,now,"Today",boosted,Set.of()).size()==1);
        check(Agenda.rank(inbox,now,"Quizzes tomorrow",boosted,Set.of()).get(0).title.equals("Operating Systems Quiz 3"));
        check(Agenda.rank(inbox,now.plusDays(1),"Today",boosted,Set.of()).isEmpty());
        check(Agenda.rank(inbox,now,"Upcoming",Set.of(1),Set.of()).get(2).points==48);
        check(Agenda.rank(inbox,now,"Upcoming",Set.of(1),Set.of()).get(0).x==micro);
        check(Agenda.rank(List.of(msg("Quiz day after tomorrow")),now,"Tomorrow",boosted,Set.of()).isEmpty());
        check(Agenda.rank(List.of(msg("Quiz tomorrow at nine")),now,"Tomorrow",boosted,Set.of()).get(0).time==null);
        System.out.println(checks+" checks passed");
    }
}



